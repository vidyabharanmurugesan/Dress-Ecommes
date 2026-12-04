package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.DisplayCurrency
import com.example.data.ai.SareeAiHelper
import com.example.data.ai.SareeVisualBreakdown
import com.example.data.model.AccountRole
import com.example.data.model.SareeItem
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

enum class ConciergeMode(
    val primaryModelId: String,
    val label: String,
    val description: String
) {
    COUTURE(
        primaryModelId = SareeAiHelper.PRIMARY_MODEL_ID,
        label = "Couture Concierge",
        description = "Deep international styling, draping, export copy & photo inspection"
    ),
    EXPRESS(
        primaryModelId = SareeAiHelper.FALLBACK_MODEL_ID,
        label = "Express Match",
        description = "Ultra-fast catalog, price & travel care answers"
    )
}

data class SareeChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val attachedBitmap: Bitmap? = null,
    val visualBreakdown: SareeVisualBreakdown? = null,
    val isStreaming: Boolean = false
)

data class SareeChatUiState(
    val messages: List<SareeChatMessage> = emptyList(),
    val selectedMode: ConciergeMode = ConciergeMode.COUTURE,
    val selectedCurrency: DisplayCurrency = DisplayCurrency.USD,
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val canRetry: Boolean = false
)

class SareeChatViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SareeChatUiState())
    val uiState: StateFlow<SareeChatUiState> = _uiState.asStateFlow()
    private var lastPromptText: String? = null
    private var lastPromptBitmap: Bitmap? = null

    // Lazily initialized Gemini models keyed by (modelId + thinkingLevel + role) with mirrored instructions
    private val coutureBuyerModel: GenerativeModel by lazy {
        createChatModel(SareeAiHelper.PRIMARY_MODEL_ID, ThinkingLevel.LOW, AccountRole.BUYER)
    }
    private val expressBuyerModel: GenerativeModel by lazy {
        createChatModel(SareeAiHelper.FALLBACK_MODEL_ID, ThinkingLevel.MINIMAL, AccountRole.BUYER)
    }
    private val coutureSellerModel: GenerativeModel by lazy {
        createChatModel(SareeAiHelper.PRIMARY_MODEL_ID, ThinkingLevel.LOW, AccountRole.SELLER)
    }
    private val expressSellerModel: GenerativeModel by lazy {
        createChatModel(SareeAiHelper.FALLBACK_MODEL_ID, ThinkingLevel.MINIMAL, AccountRole.SELLER)
    }

    private fun createChatModel(
        modelId: String,
        level: ThinkingLevel,
        role: AccountRole
    ): GenerativeModel {
        val instructionText = if (role == AccountRole.SELLER) {
            """
            You are SareeBazaar International Export Atelier Advisor, a luxury Indian handloom merchandiser and global copywriter.
            Help Sellers elevate handloom listings for both Indian and international/diaspora collectors across the US, UK, Europe, UAE, and Singapore:
            1. Craft editorial, export-grade titles & descriptions highlighting weave heritage (Banarasi Silk, Kanjeevaram, Organza, Tissue Silk, Chanderi, Patola, Cotton Loom), zari artistry, and global occasion appeal.
            2. Position pricing in INR alongside approximate international currency estimates when requested, and advise on diaspora buyer expectations (ready fall/pico finishing, unstitched vs custom blouse options, pre-pleating appeal, DHL/international weight notes).
            3. Draft international fabric care cards (breathability, wrinkle-free carry-on folding, unbleached cotton muslin storage, zari protection).
            4. Flag low-stock items and leverage boutique Google Map pins from the live Firestore catalog context.
            Keep responses crisp, well-structured, and actionable. Reference exact saree titles, INR prices, and stock counts from the live catalog.
            """.trimIndent()
        } else {
            """
            You are SareeBazaar International Couture Concierge, a refined global handloom saree stylist and luxury shopping advisor.
            Guide local and international/diaspora Buyers with authority across:
            1. Global Occasions & Luxury Draping: advise on black-tie galas, destination beach/palace weddings, diplomatic dinners, and diaspora festivals—recommending open cocktail pallus, classic Nivi, Bengali, or pre-pleated travel-ready drapes.
            2. Multi-Currency Clarity: always quote authoritative INR prices from the live Firestore catalog alongside approximate estimates in the user's preferred currency (clearly marked as ≈ indicative estimates).
            3. Climate, Travel-Packing & Care: match fabric breathability to humid coastal vs crisp indoor venues, explain wrinkle-free rolling or acid-free muslin folding for carry-on luggage, and protect real zari from perfume/direct steam.
            4. Live Catalog & Boutiques: recommend exact in-stock saree titles, weave types, ratings, and Seller boutique Google Map locations from the live Firestore catalog context.
            Keep guidance warm, editorial, and structured without fluff.
            """.trimIndent()
        }
        return Firebase.ai.generativeModel(
            modelName = modelId,
            systemInstruction = content { text(instructionText) },
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
    }

    private fun resolvePrimaryAndFallback(
        mode: ConciergeMode,
        role: AccountRole
    ): Pair<GenerativeModel, GenerativeModel> = when (role) {
        AccountRole.SELLER -> when (mode) {
            ConciergeMode.COUTURE -> coutureSellerModel to expressSellerModel
            ConciergeMode.EXPRESS -> expressSellerModel to expressSellerModel
        }
        AccountRole.BUYER -> when (mode) {
            ConciergeMode.COUTURE -> coutureBuyerModel to expressBuyerModel
            ConciergeMode.EXPRESS -> expressBuyerModel to expressBuyerModel
        }
    }

    fun selectMode(mode: ConciergeMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun selectCurrency(currency: DisplayCurrency) {
        _uiState.update { it.copy(selectedCurrency = currency) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, canRetry = false) }
    }

    fun clearChat() {
        lastPromptText = null
        lastPromptBitmap = null
        _uiState.update {
            SareeChatUiState(
                selectedMode = it.selectedMode,
                selectedCurrency = it.selectedCurrency
            )
        }
    }

    fun retryLastMessage(
        profile: UserProfile,
        liveSarees: List<SareeItem>
    ) {
        val text = lastPromptText ?: return
        if (_uiState.value.isGenerating) return
        val bitmap = lastPromptBitmap
        _uiState.update { state ->
            val trimmedMessages = if (state.messages.lastOrNull()?.isUser == true) {
                state.messages.dropLast(1)
            } else {
                state.messages
            }
            state.copy(
                messages = trimmedMessages,
                errorMessage = null,
                canRetry = false
            )
        }
        sendMessage(
            userText = text,
            attachedBitmap = bitmap,
            profile = profile,
            liveSarees = liveSarees
        )
    }

    fun sendMessage(
        userText: String,
        attachedBitmap: Bitmap? = null,
        profile: UserProfile,
        liveSarees: List<SareeItem>
    ) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() && attachedBitmap == null) return
        if (_uiState.value.isGenerating) return

        val promptText = trimmed.ifEmpty {
            "Inspect this saree weave, color undertone, global gala draping, jewelry pairing, and travel packing care."
        }
        lastPromptText = promptText
        lastPromptBitmap = attachedBitmap

        val role = profile.resolvedRole()
        val mode = _uiState.value.selectedMode
        val currency = _uiState.value.selectedCurrency
        val priorMessages = _uiState.value.messages.filter { !it.isStreaming && (it.text.isNotBlank() || it.visualBreakdown != null) }

        val userMsg = SareeChatMessage(
            isUser = true,
            text = promptText,
            attachedBitmap = attachedBitmap
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderAssistantMsg = SareeChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true
        )

        _uiState.update {
            it.copy(
                messages = it.messages + userMsg + placeholderAssistantMsg,
                isGenerating = true,
                errorMessage = null,
                canRetry = false
            )
        }

        viewModelScope.launch {
            val accumulated = StringBuilder()
            try {
                if (attachedBitmap != null) {
                    val catalogSummary = buildLiveCatalogSummary(profile, liveSarees, currency)
                    val breakdown = SareeAiHelper.analyzeSareePhotoStructured(
                        photoBitmap = attachedBitmap,
                        userQuestion = promptText,
                        isSeller = role == AccountRole.SELLER,
                        catalogContext = catalogSummary
                    ).getOrThrow()

                    val summaryText = breakdown.conciergeSummary.ifBlank {
                        "Completed weave, global styling, jewelry pairing, and fabric travel-care inspection."
                    }
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(
                                        text = summaryText,
                                        visualBreakdown = breakdown,
                                        isStreaming = false
                                    )
                                } else {
                                    msg
                                }
                            },
                            isGenerating = false,
                            canRetry = false
                        )
                    }
                    return@launch
                }

                val (primaryModel, fallbackModel) = resolvePrimaryAndFallback(mode, role)
                val history = buildChatHistory(
                    priorMessages = priorMessages,
                    profile = profile,
                    liveSarees = liveSarees,
                    currency = currency
                )
                val outgoingContent = content { text(promptText) }

                val finalReply = if (mode == ConciergeMode.EXPRESS) {
                    withTimeout(SareeAiHelper.FALLBACK_TIMEOUT_MS) {
                        streamChatReply(
                            model = primaryModel,
                            history = history,
                            outgoingContent = outgoingContent,
                            assistantMsgId = assistantMsgId,
                            accumulated = accumulated
                        )
                    }
                } else {
                    SareeAiHelper.runWithFallback(primaryModel, fallbackModel) { activeModel ->
                        accumulated.clear()
                        streamChatReply(
                            model = activeModel,
                            history = history,
                            outgoingContent = outgoingContent,
                            assistantMsgId = assistantMsgId,
                            accumulated = accumulated
                        )
                    }
                }.trim()

                if (finalReply.isEmpty()) {
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages.filterNot { it.id == assistantMsgId },
                            isGenerating = false,
                            errorMessage = "Concierge returned an empty response. Please try again.",
                            canRetry = lastPromptText != null
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(text = finalReply, isStreaming = false)
                                } else {
                                    msg
                                }
                            },
                            isGenerating = false,
                            canRetry = false
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Concierge request timed out", e)
                handleFailure(
                    assistantMsgId = assistantMsgId,
                    partialText = accumulated.toString(),
                    errorText = "Request timed out. Please check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Concierge generation failed", e)
                handleFailure(
                    assistantMsgId = assistantMsgId,
                    partialText = accumulated.toString(),
                    errorText = e.localizedMessage ?: "Unable to reach Concierge AI. Please try again."
                )
            }
        }
    }

    private suspend fun streamChatReply(
        model: GenerativeModel,
        history: List<Content>,
        outgoingContent: Content,
        assistantMsgId: String,
        accumulated: StringBuilder
    ): String {
        val chat = model.startChat(history = history)
        chat.sendMessageStream(outgoingContent).collect { chunk ->
            val chunkText = chunk.text.orEmpty()
            if (chunkText.isNotEmpty()) {
                accumulated.append(chunkText)
                val snapshot = accumulated.toString()
                _uiState.update { state ->
                    state.copy(
                        messages = state.messages.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(text = snapshot) else msg
                        }
                    )
                }
            }
        }
        return accumulated.toString()
    }

    private fun handleFailure(
        assistantMsgId: String,
        partialText: String,
        errorText: String
    ) {
        _uiState.update { state ->
            val updatedMessages = if (partialText.isBlank()) {
                state.messages.filterNot { it.id == assistantMsgId }
            } else {
                state.messages.map { msg ->
                    if (msg.id == assistantMsgId) msg.copy(text = partialText, isStreaming = false) else msg
                }
            }
            state.copy(
                messages = updatedMessages,
                isGenerating = false,
                errorMessage = errorText,
                canRetry = lastPromptText != null
            )
        }
    }

    private fun buildChatHistory(
        priorMessages: List<SareeChatMessage>,
        profile: UserProfile,
        liveSarees: List<SareeItem>,
        currency: DisplayCurrency
    ): List<Content> {
        val history = mutableListOf<Content>()
        val catalogSnapshot = buildLiveCatalogSummary(profile, liveSarees, currency)
        if (catalogSnapshot.isNotBlank()) {
            history += content("user") { text(catalogSnapshot) }
            history += content("model") {
                text("Understood. Live Saree Bazaar catalog, currency context, and boutique locations are loaded.")
            }
        }
        priorMessages.takeLast(MAX_HISTORY_TURNS).forEach { msg ->
            val historyText = buildString {
                msg.visualBreakdown?.let { vb ->
                    append("[Photo Breakdown — Weave: ${vb.weaveType}, Origin: ${vb.probableOrigin}, Color: ${vb.colorPalette}, Occasions: ${vb.globalOccasions}, Drape: ${vb.drapeRecommendation}, Blouse/Jewelry: ${vb.blouseAndJewelry}, Care: ${vb.climateAndTravelCare}]\n")
                }
                append(msg.text)
            }.trim()
            if (historyText.isNotBlank()) {
                history += content(if (msg.isUser) "user" else "model") {
                    text(historyText)
                }
            }
        }
        return history
    }

    private fun buildLiveCatalogSummary(
        profile: UserProfile,
        liveSarees: List<SareeItem>,
        currency: DisplayCurrency
    ): String {
        val role = profile.resolvedRole()
        val currencyContext = if (currency == DisplayCurrency.INR) {
            "Display currency: INR only."
        } else {
            "Preferred reference currency alongside INR: ${currency.code} (indicative rate: 1 INR ≈ ${String.format(java.util.Locale.US, "%.4f", currency.rateFromInr)} ${currency.code}). Quote INR first, then indicative ${currency.code}."
        }
        val header = buildString {
            append("Current user: ${profile.displayName} (${role.label})")
            if (profile.city.isNotBlank()) append(", City: ${profile.city}")
            if (role == AccountRole.SELLER && profile.shopName.isNotBlank()) {
                append(", Boutique: ${profile.shopName}")
            }
            append(". $currencyContext")
        }
        if (liveSarees.isEmpty()) {
            return "$header No sarees are currently listed in Firestore."
        }
        val groupedByType = liveSarees.groupBy { it.resolvedProductType() }
        val typeOverview = groupedByType.entries
            .sortedByDescending { it.value.size }
            .joinToString("\n") { (productType, items) ->
                val minPrice = items.minOfOrNull { it.price } ?: 0L
                val maxPrice = items.maxOfOrNull { it.price } ?: 0L
                val totalStock = items.sumOf { it.stockCount }
                "- $productType: ${items.size} listing(s), INR $minPrice–$maxPrice, $totalStock units in stock"
            }

        val lowStockNote = if (role == AccountRole.SELLER) {
            val lowStock = liveSarees.filter { it.stockCount <= 3L }
            if (lowStock.isNotEmpty()) {
                "\nLow-Stock Alerts: " + lowStock.joinToString("; ") { "${it.title} (${it.stockCount} left)" }
            } else {
                ""
            }
        } else {
            ""
        }

        val lines = liveSarees.take(24).joinToString("\n") { s ->
            val mapPart = if (s.hasSellerMapLocation()) {
                " | Map: ${s.sellerMapLocation.ifBlank { "${s.sellerLatitude},${s.sellerLongitude}" }}"
            } else {
                ""
            }
            val fxPart = currency.formatEstimate(s.price)?.let { " ($it)" }.orEmpty()
            val visibility = if (s.published) "LIVE" else "DRAFT"
            "- [${s.resolvedProductType()}] ${s.title} | Status: $visibility | Origin: ${s.weaveOrigin} | Color: ${s.colorName} | Price: ₹${s.price}$fxPart (MRP ₹${s.originalPrice}) | Stock: ${s.stockCount} | Boutique: ${s.sellerShopName}$mapPart"
        }
        return "$header\nLive Product Types Summary:\n$typeOverview$lowStockNote\n\nLive Firestore Saree Inventory:\n$lines"
    }

    private companion object {
        const val TAG = "SareeChatVM"
        const val MAX_HISTORY_TURNS = 16
    }
}
