package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

enum class DisplayCurrency(
    val code: String,
    val symbol: String,
    val label: String,
    val rateFromInr: Double
) {
    INR("INR", "₹", "INR (₹) Only", 1.0),
    USD("USD", "$", "USD ($) Estimate", 1.0 / 84.0),
    GBP("GBP", "£", "GBP (£) Estimate", 1.0 / 106.0),
    EUR("EUR", "€", "EUR (€) Estimate", 1.0 / 91.0),
    AED("AED", "AED ", "AED Estimate", 1.0 / 22.8),
    SGD("SGD", "S$", "SGD (S$) Estimate", 1.0 / 63.0);

    fun convertFromInr(inrAmount: Long): Long =
        (inrAmount.toDouble() * rateFromInr).roundToLong().coerceAtLeast(1L)

    fun formatEstimate(inrAmount: Long): String? {
        if (this == INR) return null
        val converted = convertFromInr(inrAmount)
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(converted)
        return "≈ $symbol$formatted $code"
    }
}

data class AiSareeDraft(
    val title: String,
    val productType: String,
    val weaveOrigin: String,
    val colorName: String,
    val suggestedPrice: Long,
    val suggestedMrp: Long,
    val description: String
)

data class SareeVisualBreakdown(
    val weaveType: String,
    val probableOrigin: String,
    val colorPalette: String,
    val globalOccasions: String,
    val drapeRecommendation: String,
    val blouseAndJewelry: String,
    val climateAndTravelCare: String,
    val conciergeSummary: String
)

object SareeAiHelper {
    private const val TAG = "SareeAiHelper"
    const val PRIMARY_MODEL_ID = "gemini-4-hydrogen"
    const val FALLBACK_MODEL_ID = "gemini-3.5-flash-lite"
    const val PRIMARY_TIMEOUT_MS = 25_000L
    const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private val listingDraftSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Refined international-ready handloom saree listing title, 3 to 65 characters"),
            "productType" to Schema.string(description = "Saree product type such as Banarasi Silk, Kanjeevaram, Organza, Tissue Silk, Chanderi, Patola, or Cotton Loom"),
            "weaveOrigin" to Schema.string(description = "Traditional weaving city or cluster in India, e.g. Varanasi, Kanchipuram, Jaipur, Chanderi"),
            "colorName" to Schema.string(description = "Evocative color shade name, e.g. Sindoor Crimson, Peacock Emerald, Rose Blush"),
            "suggestedPrice" to Schema.integer(description = "Recommended competitive retail price in INR between 1000 and 150000"),
            "suggestedMrp" to Schema.integer(description = "Recommended original MRP in INR greater than or equal to suggestedPrice"),
            "description" to Schema.string(description = "Export-grade 1 to 2 sentence craftsmanship, zari work, and global occasion drape description under 240 characters")
        )
    )

    private val visualBreakdownSchema = Schema.obj(
        properties = mapOf(
            "weaveType" to Schema.string(description = "Probable saree weave and fabric family, e.g. Kanjeevaram Mulberry Silk or Banarasi Katan"),
            "probableOrigin" to Schema.string(description = "Traditional Indian weaving cluster and zari/motif craftsmanship details"),
            "colorPalette" to Schema.string(description = "Evocative shade name and undertone classification (warm, cool, or neutral)"),
            "globalOccasions" to Schema.string(description = "Best international & diaspora occasions such as black-tie gala, destination wedding, or reception"),
            "drapeRecommendation" to Schema.string(description = "Specific drape silhouette e.g. open cocktail pallu, classic Nivi, or pre-pleated travel-ready styling"),
            "blouseAndJewelry" to Schema.string(description = "Tailored blouse cut/fabric and specific jewelry pairings (Polki, Temple Gold, Diamonds, Pearls)"),
            "climateAndTravelCare" to Schema.string(description = "Breathability by climate, wrinkle-free carry-on muslin folding, and zari storage care"),
            "conciergeSummary" to Schema.string(description = "Concise 2-sentence luxury concierge overview tailored to the user's request")
        )
    )

    private fun createDraftModel(modelId: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = listingDraftSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryDraftModel by lazy {
        createDraftModel(PRIMARY_MODEL_ID, ThinkingLevel.LOW)
    }

    private val fallbackDraftModel by lazy {
        createDraftModel(FALLBACK_MODEL_ID, ThinkingLevel.MINIMAL)
    }

    private fun createVisualBreakdownModel(modelId: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = visualBreakdownSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryVisualModel by lazy {
        createVisualBreakdownModel(PRIMARY_MODEL_ID, ThinkingLevel.LOW)
    }

    private val fallbackVisualModel by lazy {
        createVisualBreakdownModel(FALLBACK_MODEL_ID, ThinkingLevel.MINIMAL)
    }

    suspend fun generateSareeListingDraft(
        productTypeHint: String,
        titleHint: String,
        shopName: String,
        city: String,
        photoBitmap: Bitmap? = null
    ): Result<AiSareeDraft> {
        return try {
            val promptText = buildString {
                append("You are an international luxury Indian handloom saree merchandiser for boutique \"$shopName\"")
                if (city.isNotBlank()) append(" in $city")
                append(". Generate an editorial, export-ready saree listing JSON appealing to both Indian and global diaspora collectors.")
                if (productTypeHint.isNotBlank()) {
                    append(" Target product type: ${productTypeHint.trim()}.")
                }
                if (titleHint.isNotBlank()) {
                    append(" Seller title hint: ${titleHint.trim()}.")
                }
                if (photoBitmap != null) {
                    append(" Analyze the attached saree product photo closely for color, weave, border zari, and fabric texture.")
                }
                append(" Keep title <= 75 chars and description <= 240 chars. Price and MRP must be realistic Indian Rupee integers.")
            }

            val outgoing = content {
                if (photoBitmap != null) {
                    image(photoBitmap)
                }
                text(promptText)
            }

            val response = runWithFallback(primaryDraftModel, fallbackDraftModel) { model ->
                model.generateContent(outgoing)
            }
            val rawJson = response.text?.trim().orEmpty()
            if (rawJson.isEmpty()) {
                return Result.failure(IllegalStateException("Concierge returned an empty draft. Please try again."))
            }

            val json = JSONObject(rawJson)
            val title = json.optString("title").trim().take(80)
            val productType = json.optString("productType").trim().ifBlank { productTypeHint }.take(40)
            val weaveOrigin = json.optString("weaveOrigin").trim().ifBlank { city.ifBlank { "Varanasi" } }.take(40)
            val colorName = json.optString("colorName").trim().ifBlank { "Heritage Shade" }.take(40)
            val rawPrice = json.optLong("suggestedPrice", 6500L).coerceIn(100L, 600_000L)
            val rawMrp = json.optLong("suggestedMrp", rawPrice + 1800L)
                .coerceIn(rawPrice, 700_000L)
            val description = json.optString("description").trim().take(280)

            if (title.length < 3 || productType.length < 2) {
                return Result.failure(IllegalStateException("Generated listing draft was incomplete. Please try again."))
            }

            Result.success(
                AiSareeDraft(
                    title = title,
                    productType = productType,
                    weaveOrigin = weaveOrigin,
                    colorName = colorName,
                    suggestedPrice = rawPrice,
                    suggestedMrp = rawMrp,
                    description = description
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Listing draft timed out after fallback", e)
            Result.failure(IllegalStateException("Request timed out. Please check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Listing draft failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeSareePhotoStructured(
        photoBitmap: Bitmap,
        userQuestion: String,
        isSeller: Boolean,
        catalogContext: String
    ): Result<SareeVisualBreakdown> {
        return try {
            val roleGoal = if (isSeller) {
                "Assess this saree photo for an export boutique owner: weave authenticity, global occasion appeal, styling suggestions buyers can use, and international shipping/care notes."
            } else {
                "Inspect this saree photo as an international luxury saree concierge: identify the weave, undertone, global event styling, jewelry/blouse pairing, and travel/climate fabric care."
            }
            val promptText = buildString {
                append(roleGoal)
                if (userQuestion.isNotBlank()) {
                    append("\nUser request: $userQuestion")
                }
                if (catalogContext.isNotBlank()) {
                    append("\nRelevant live boutique catalog summary:\n$catalogContext")
                }
            }
            val outgoing = content {
                image(photoBitmap)
                text(promptText)
            }
            val response = runWithFallback(primaryVisualModel, fallbackVisualModel) { model ->
                model.generateContent(outgoing)
            }
            val rawJson = response.text?.trim().orEmpty()
            if (rawJson.isEmpty()) {
                return Result.failure(IllegalStateException("Visual analysis returned an empty response. Please try again."))
            }
            val json = JSONObject(rawJson)
            Result.success(
                SareeVisualBreakdown(
                    weaveType = json.optString("weaveType").trim().ifBlank { "Heritage Handloom Saree" },
                    probableOrigin = json.optString("probableOrigin").trim().ifBlank { "Artisan Weaving Cluster" },
                    colorPalette = json.optString("colorPalette").trim().ifBlank { "Rich Jewel Tone" },
                    globalOccasions = json.optString("globalOccasions").trim().ifBlank { "Gala Receptions & Destination Weddings" },
                    drapeRecommendation = json.optString("drapeRecommendation").trim().ifBlank { "Classic Nivi or Open Cocktail Pallu" },
                    blouseAndJewelry = json.optString("blouseAndJewelry").trim().ifBlank { "Structured raw-silk blouse with Polki or heritage gold accents" },
                    climateAndTravelCare = json.optString("climateAndTravelCare").trim().ifBlank { "Fold in unbleached cotton muslin; steam gently rather than direct iron on zari." },
                    conciergeSummary = json.optString("conciergeSummary").trim()
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Visual breakdown timed out", e)
            Result.failure(IllegalStateException("Visual weave inspection timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Visual breakdown failed", e)
            Result.failure(e)
        }
    }
}
