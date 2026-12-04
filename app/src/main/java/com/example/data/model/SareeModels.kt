package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccountRole(val wireValue: String, val label: String) {
    SELLER("seller", "Seller Side"),
    BUYER("buyer", "Buyer Side");

    companion object {
        fun fromRaw(raw: String?): AccountRole =
            entries.firstOrNull { it.wireValue == raw } ?: BUYER
    }
}

enum class OrderStatus(val wireValue: String, val displayLabel: String) {
    PENDING("pending", "Pending"),
    CONFIRMED("confirmed", "Confirmed"),
    DISPATCHED("dispatched", "Dispatched"),
    DELIVERED("delivered", "Delivered"),
    CANCELLED("cancelled", "Cancelled");

    val isTerminal: Boolean
        get() = this == DELIVERED || this == CANCELLED

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

enum class SareeImageKey(
    val wireValue: String,
    val label: String,
    @DrawableRes val drawableRes: Int
) {
    BANARASI_CRIMSON("banarasi_crimson", "Banarasi Crimson", R.drawable.img_saree_banarasi),
    KANJEEVARAM_EMERALD("kanjeevaram_emerald", "Kanjeevaram Emerald", R.drawable.img_saree_kanjeevaram),
    ORGANZA_BLUSH("organza_blush", "Chanderi Blush", R.drawable.img_saree_organza),
    BOUTIQUE_GOLD("boutique_gold", "Heritage Gold Drape", R.drawable.img_boutique_hero);

    companion object {
        fun fromRaw(raw: String?): SareeImageKey =
            entries.firstOrNull { it.wireValue == raw } ?: BANARASI_CRIMSON
    }
}

enum class BrandLogoKey(
    val wireValue: String,
    val label: String
) {
    LOTUS_LOOM("lotus_loom", "Lotus Loom"),
    ROYAL_PEACOCK("royal_peacock", "Royal Peacock"),
    ZARI_CROWN("zari_crown", "Zari Crown"),
    TEMPLE_ARCH("temple_arch", "Temple Arch"),
    ROSE_MANDALA("rose_mandala", "Rose Mandala"),
    HERITAGE_DIAMOND("heritage_diamond", "Heritage Zari");

    companion object {
        fun fromRaw(raw: String?): BrandLogoKey =
            entries.firstOrNull { it.wireValue == raw } ?: LOTUS_LOOM
    }
}

fun isUploadedImageValue(raw: String?): Boolean =
    !raw.isNullOrBlank() && raw.startsWith("data:image/")

fun isUploadedBrandLogoValue(raw: String?): Boolean = isUploadedImageValue(raw)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val shopName: String = "",
    val address: String = "",
    val city: String = "",
    val phone: String = "",
    val role: String = AccountRole.BUYER.wireValue,
    val brandLogoKey: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val mapLocationLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRole(): AccountRole = AccountRole.fromRaw(role)
    fun resolvedBrandLogo(): BrandLogoKey = BrandLogoKey.fromRaw(brandLogoKey)
    fun resolvedBrandLogoRaw(): String = brandLogoKey
    fun resolvedAddress(): String = address.ifBlank { shopName }
    fun hasMapPin(): Boolean = latitude != 0.0 || longitude != 0.0 || mapLocationLabel.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class SellerProfile(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val ownerName: String = "",
    val businessName: String = "",
    val tagline: String = "",
    val bio: String = "",
    val specialtyWeaves: String = "",
    val yearsInBusiness: Long = 0L,
    val gstNumber: String = "",
    val contactEmail: String = "",
    val phone: String = "",
    val whatsappNumber: String = "",
    val websiteUrl: String = "",
    val instagramHandle: String = "",
    val businessAddress: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val businessHours: String = "",
    val brandLogoKey: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val mapLocationLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedBrandLogo(): BrandLogoKey = BrandLogoKey.fromRaw(brandLogoKey)
    fun resolvedBrandLogoRaw(): String = brandLogoKey
    fun resolvedWhatsApp(): String = whatsappNumber.ifBlank { phone }
    fun hasMapPin(): Boolean = latitude != 0.0 || longitude != 0.0 || mapLocationLabel.isNotBlank()
    fun formattedFullAddress(): String = listOf(businessAddress, city, state, pincode)
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .joinToString(", ")
}

@Keep
@IgnoreExtraProperties
data class SareeReview(
    val buyerId: String = "",
    val buyerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val updatedAtMillis: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class SareeItem(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerShopName: String = "",
    val sellerBrandLogoKey: String = "",
    val sellerEmail: String = "",
    val sellerPhone: String = "",
    val sellerAddress: String = "",
    val title: String = "",
    val fabric: String = "",
    val weaveOrigin: String = "",
    val colorName: String = "",
    val blouseIncluded: Boolean = true,
    val price: Long = 0L,
    val originalPrice: Long = 0L,
    val stockCount: Long = 0L,
    val addedStockCount: Long = 0L,
    val published: Boolean = true,
    val imageKey: String = "",
    val description: String = "",
    val sellerLatitude: Double = 0.0,
    val sellerLongitude: Double = 0.0,
    val sellerMapLocation: String = "",
    val reviews: Map<String, SareeReview> = emptyMap(),
    val averageRating: Double = 0.0,
    val reviewCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedImage(): SareeImageKey = SareeImageKey.fromRaw(imageKey)
    fun resolvedImageRaw(): String = imageKey
    fun resolvedImageLabel(): String =
        if (isUploadedImageValue(imageKey)) "Seller Product Photo"
        else SareeImageKey.entries.firstOrNull { it.wireValue == imageKey }?.label ?: "Live Saree"
    fun resolvedBrandLogo(): BrandLogoKey = BrandLogoKey.fromRaw(sellerBrandLogoKey)
    fun resolvedBrandLogoRaw(): String = sellerBrandLogoKey
    fun resolvedAddedStock(): Long = maxOf(addedStockCount, stockCount)
    fun hasSellerMapLocation(): Boolean =
        sellerLatitude != 0.0 || sellerLongitude != 0.0 || sellerMapLocation.isNotBlank()

    fun discountPercent(): Int {
        if (originalPrice <= price || originalPrice <= 0L) return 0
        return (((originalPrice - price) * 100.0) / originalPrice).toInt().coerceIn(0, 95)
    }

    fun resolvedProductType(): String = fabric.trim().ifBlank { "Handloom Heritage" }

    fun sortedReviews(): List<SareeReview> =
        reviews.values.sortedByDescending { it.updatedAtMillis }

    fun resolvedReviewCount(): Int =
        if (reviews.isNotEmpty()) reviews.size else reviewCount.toInt().coerceAtLeast(0)

    fun resolvedAverageRating(): Double {
        if (reviews.isNotEmpty()) {
            val avg = reviews.values.map { it.rating.coerceIn(1L, 5L) }.average()
            return kotlin.math.round(avg * 10.0) / 10.0
        }
        return averageRating.coerceIn(0.0, 5.0)
    }

    fun starCounts(): Map<Int, Int> {
        val counts = mutableMapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0)
        reviews.values.forEach { rev ->
            val star = rev.rating.toInt().coerceIn(1, 5)
            counts[star] = (counts[star] ?: 0) + 1
        }
        return counts
    }
}

enum class SareeProductType(
    val displayName: String,
    val defaultOrigin: String,
    val defaultImageKey: SareeImageKey
) {
    BANARASI_SILK("Banarasi Silk", "Varanasi", SareeImageKey.BANARASI_CRIMSON),
    KANJEEVARAM("Kanjeevaram", "Kanchipuram", SareeImageKey.KANJEEVARAM_EMERALD),
    ORGANZA("Organza", "Jaipur", SareeImageKey.ORGANZA_BLUSH),
    TISSUE_SILK("Tissue Silk", "Chanderi", SareeImageKey.BOUTIQUE_GOLD),
    CHANDERI("Chanderi", "Chanderi", SareeImageKey.ORGANZA_BLUSH),
    PATOLA("Patola", "Patan", SareeImageKey.BANARASI_CRIMSON),
    COTTON_LOOM("Cotton Loom", "Chettinad", SareeImageKey.KANJEEVARAM_EMERALD);

    companion object {
        fun fromFabric(fabric: String): SareeProductType? {
            val clean = fabric.trim()
            return entries.firstOrNull { it.displayName.equals(clean, ignoreCase = true) }
        }
    }
}

data class HeritageCollectionPreset(
    val shortLabel: String,
    val title: String,
    val productType: SareeProductType,
    val weaveOrigin: String,
    val colorName: String,
    val blouseIncluded: Boolean,
    val price: Long,
    val originalPrice: Long,
    val stockCount: Long,
    val imageKey: SareeImageKey,
    val description: String
)

val HERITAGE_COLLECTION_PRESETS = listOf(
    HeritageCollectionPreset(
        shortLabel = "Banarasi Royal",
        title = "Royal Banarasi Katan Silk",
        productType = SareeProductType.BANARASI_SILK,
        weaveOrigin = "Varanasi",
        colorName = "Sindoor Crimson",
        blouseIncluded = true,
        price = 8800L,
        originalPrice = 12400L,
        stockCount = 8L,
        imageKey = SareeImageKey.BANARASI_CRIMSON,
        description = "Handwoven pure Katan silk featuring intricate kadhua gold zari floral jaal and a rich ceremonial pallu."
    ),
    HeritageCollectionPreset(
        shortLabel = "Kanjeevaram Bridal",
        title = "Kanjeevaram Temple Zari Silk",
        productType = SareeProductType.KANJEEVARAM,
        weaveOrigin = "Kanchipuram",
        colorName = "Peacock Emerald",
        blouseIncluded = true,
        price = 14500L,
        originalPrice = 18900L,
        stockCount = 6L,
        imageKey = SareeImageKey.KANJEEVARAM_EMERALD,
        description = "Pure mulberry silk interlocked using traditional korvai weaving with temple border gold zari motifs."
    ),
    HeritageCollectionPreset(
        shortLabel = "Organza Blush",
        title = "Jaipur Handpainted Pastel Organza",
        productType = SareeProductType.ORGANZA,
        weaveOrigin = "Jaipur",
        colorName = "Rosewater Blush",
        blouseIncluded = true,
        price = 5900L,
        originalPrice = 7800L,
        stockCount = 10L,
        imageKey = SareeImageKey.ORGANZA_BLUSH,
        description = "Featherlight sheer silk organza finished with delicate gota patti scallop edging and floral motifs."
    ),
    HeritageCollectionPreset(
        shortLabel = "Tissue Heritage",
        title = "Chanderi Zari Tissue Heirloom",
        productType = SareeProductType.TISSUE_SILK,
        weaveOrigin = "Chanderi",
        colorName = "Champagne Gold",
        blouseIncluded = true,
        price = 11200L,
        originalPrice = 14800L,
        stockCount = 5L,
        imageKey = SareeImageKey.BOUTIQUE_GOLD,
        description = "Luminous silk-zari tissue weave with heritage coin butis and hand-knotted tassels along the pallu."
    )
)

@Keep
@IgnoreExtraProperties
data class SareeOrder(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val sareeId: String = "",
    val sareeTitle: String = "",
    val sareeImageKey: String = "",
    val sellerId: String = "",
    val sellerShopName: String = "",
    val sellerPhone: String = "",
    val sellerBrandLogoKey: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val buyerEmail: String = "",
    val buyerPhone: String = "",
    val deliveryAddress: String = "",
    val deliveryCity: String = "",
    val quantity: Long = 1L,
    val unitPrice: Long = 0L,
    val totalAmount: Long = 0L,
    val status: String = OrderStatus.PENDING.wireValue,
    val sellerNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): OrderStatus = OrderStatus.fromRaw(status)
    fun resolvedImage(): SareeImageKey = SareeImageKey.fromRaw(sareeImageKey)
    fun resolvedImageRaw(): String = sareeImageKey
    fun resolvedBrandLogo(): BrandLogoKey = BrandLogoKey.fromRaw(sellerBrandLogoKey)
    fun resolvedBrandLogoRaw(): String = sellerBrandLogoKey
}

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val sareeId: String = "",
    val title: String = "",
    val sellerShopName: String = "",
    val price: Long = 0L,
    val imageKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun resolvedImage(): SareeImageKey = SareeImageKey.fromRaw(imageKey)
    fun resolvedImageRaw(): String = imageKey
}
