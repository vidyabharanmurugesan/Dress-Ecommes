package com.example.data.repository

import android.content.Context
import com.example.data.model.AccountRole
import com.example.data.model.BrandLogoKey
import com.example.data.model.HERITAGE_COLLECTION_PRESETS
import com.example.data.model.OrderStatus
import com.example.data.model.SareeImageKey
import com.example.data.model.SareeItem
import com.example.data.model.SareeOrder
import com.example.data.model.SellerProfile
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.remote.FirestoreProvider
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class SareeBazaarRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(FirestoreProvider.getDatabase(context))

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeSellerProfile(sellerId: String): Flow<SellerProfile?> = flow {
        val uid = requireUserId()
        require(sellerId.isNotBlank()) { "Seller ID is required." }
        val path = "sellerProfiles/$sellerId"
        emitAll(
            db.collection("sellerProfiles").document(sellerId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            SellerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeSellerSarees(sellerId: String): Flow<List<SareeItem>> = flow {
        val uid = requireUserId()
        check(uid == sellerId) { "Authenticated UID mismatch." }
        val path = "sarees"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", sellerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SareeItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observePublishedSarees(): Flow<List<SareeItem>> = flow {
        val uid = requireUserId()
        val path = "sarees"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SareeItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSellerOrders(sellerId: String): Flow<List<SareeOrder>> = flow {
        val uid = requireUserId()
        check(uid == sellerId) { "Authenticated UID mismatch." }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", sellerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SareeOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeBuyerOrders(buyerId: String): Flow<List<SareeOrder>> = flow {
        val uid = requireUserId()
        check(uid == buyerId) { "Authenticated UID mismatch." }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("buyerId", buyerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SareeOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeBuyerWishlist(buyerId: String): Flow<List<WishlistItem>> = flow {
        val uid = requireUserId()
        check(uid == buyerId) { "Authenticated UID mismatch." }
        val path = "users/$buyerId/wishlist"
        emitAll(
            db.collection("users").document(buyerId).collection("wishlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WishlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createUserProfile(
        displayName: String,
        email: String,
        shopName: String,
        address: String,
        city: String,
        phone: String,
        role: AccountRole,
        brandLogoKey: String = "",
        latitude: Double = 0.0,
        longitude: Double = 0.0,
        mapLocationLabel: String = ""
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim()
            val cleanEmail = email.trim()
            val cleanAddress = address.trim()
            val cleanShop = if (role == AccountRole.BUYER && shopName.trim().length < 2) {
                cleanAddress.take(80)
            } else {
                shopName.trim()
            }
            val cleanCity = city.trim()
            val cleanPhone = phone.trim()
            val cleanLogoKey = if (role == AccountRole.SELLER) {
                sanitizeBrandLogoValue(brandLogoKey, allowDefault = false)
            } else {
                ""
            }
            val cleanMapLabel = mapLocationLabel.trim().take(140)
            val cleanLat = latitude.coerceIn(-90.0, 90.0)
            val cleanLng = longitude.coerceIn(-180.0, 180.0)

            require(cleanName.length in 2..60) { "User name must be 2–60 characters." }
            require(cleanEmail.length in 5..100 && cleanEmail.contains("@")) {
                "Enter a valid email ID (5–100 characters)."
            }
            require(cleanShop.length in 2..80) { "Brand name must be 2–80 characters." }
            require(cleanLogoKey.length <= MAX_BRAND_LOGO_LENGTH) { "Brand logo image is too large." }
            require(cleanAddress.length in 4..160) { "Address must be 4–160 characters." }
            require(cleanCity.length in 2..50) { "City must be 2–50 characters." }
            require(cleanPhone.length in 7..20) { "Phone number must be 7–20 characters." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "email" to cleanEmail,
                "shopName" to cleanShop,
                "address" to cleanAddress,
                "city" to cleanCity,
                "phone" to cleanPhone,
                "role" to role.wireValue,
                "brandLogoKey" to cleanLogoKey,
                "latitude" to cleanLat,
                "longitude" to cleanLng,
                "mapLocationLabel" to cleanMapLabel,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSellerLocation(
        latitude: Double,
        longitude: Double,
        mapLocationLabel: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanLat = latitude.coerceIn(-90.0, 90.0)
            val cleanLng = longitude.coerceIn(-180.0, 180.0)
            val cleanLabel = mapLocationLabel.trim().take(140)
            require(cleanLat != 0.0 || cleanLng != 0.0 || cleanLabel.isNotBlank()) {
                "Capture GPS coordinates or enter your Google Map address."
            }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "latitude" to cleanLat,
                    "longitude" to cleanLng,
                    "mapLocationLabel" to cleanLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        email: String,
        shopName: String,
        address: String,
        city: String,
        phone: String,
        brandLogoKey: String = "",
        isSeller: Boolean = false
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim()
            val cleanEmail = email.trim()
            val cleanAddress = address.trim()
            val cleanShop = if (shopName.trim().length < 2) cleanAddress.take(80) else shopName.trim()
            val cleanCity = city.trim()
            val cleanPhone = phone.trim()
            val cleanLogoKey = sanitizeBrandLogoValue(brandLogoKey, allowDefault = false)

            require(cleanName.length in 2..60) { "User name must be 2–60 characters." }
            require(cleanEmail.length in 5..100 && cleanEmail.contains("@")) {
                "Enter a valid email ID (5–100 characters)."
            }
            require(cleanShop.length in 2..80) { "Brand or delivery label must be 2–80 characters." }
            require(cleanLogoKey.length <= MAX_BRAND_LOGO_LENGTH) { "Brand logo image is too large." }
            require(cleanAddress.length in 4..160) { "Address must be 4–160 characters." }
            require(cleanCity.length in 2..50) { "City must be 2–50 characters." }
            require(cleanPhone.length in 7..20) { "Phone number must be 7–20 characters." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "shopName" to cleanShop,
                    "address" to cleanAddress,
                    "city" to cleanCity,
                    "phone" to cleanPhone,
                    "brandLogoKey" to cleanLogoKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (isSeller) {
                val sellerSarees = db.collection("sarees")
                    .whereEqualTo("sellerId", uid)
                    .get()
                    .await()
                sellerSarees.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc ->
                        batch.update(
                            doc.reference,
                            mapOf(
                                "sellerShopName" to cleanShop,
                                "sellerBrandLogoKey" to cleanLogoKey,
                                "sellerEmail" to cleanEmail,
                                "sellerPhone" to cleanPhone,
                                "sellerAddress" to cleanAddress,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSellerProfile(
        ownerName: String,
        businessName: String,
        tagline: String,
        bio: String,
        specialtyWeaves: String,
        yearsInBusiness: Long,
        gstNumber: String,
        contactEmail: String,
        phone: String,
        whatsappNumber: String,
        websiteUrl: String,
        instagramHandle: String,
        businessAddress: String,
        city: String,
        state: String,
        pincode: String,
        businessHours: String,
        brandLogoKey: String,
        latitude: Double,
        longitude: Double,
        mapLocationLabel: String
    ): Result<Unit> {
        var docPath = "sellerProfiles/${auth.currentUser?.uid ?: "unauthenticated"}"
        var opType = OperationType.CREATE
        return try {
            val uid = requireUserId()
            val cleanOwner = ownerName.trim()
            val cleanBusiness = businessName.trim()
            val cleanTagline = tagline.trim().take(120)
            val cleanBio = bio.trim().take(500)
            val cleanSpecialties = specialtyWeaves.trim().take(140)
            val cleanGst = gstNumber.trim().uppercase().take(30)
            val cleanEmail = contactEmail.trim()
            val cleanPhone = phone.trim()
            val cleanWhatsapp = whatsappNumber.trim().take(20)
            val cleanWebsite = websiteUrl.trim().take(160)
            val cleanInstagram = instagramHandle.trim().take(60)
            val cleanAddress = businessAddress.trim()
            val cleanCity = city.trim()
            val cleanState = state.trim().take(50)
            val cleanPincode = pincode.trim().take(16)
            val cleanHours = businessHours.trim().take(100)
            val cleanLogoKey = sanitizeBrandLogoValue(brandLogoKey, allowDefault = false)
            val cleanLat = latitude.coerceIn(-90.0, 90.0)
            val cleanLng = longitude.coerceIn(-180.0, 180.0)
            val cleanMapLabel = mapLocationLabel.trim().take(140)

            require(cleanOwner.length in 2..60) { "Owner name must be 2–60 characters." }
            require(cleanBusiness.length in 2..80) { "Business name must be 2–80 characters." }
            require(yearsInBusiness in 0L..200L) { "Years in business must be between 0 and 200." }
            require(cleanEmail.length in 5..100 && cleanEmail.contains("@")) {
                "Enter a valid business contact email (5–100 characters)."
            }
            require(cleanPhone.length in 7..20) { "Business phone number must be 7–20 characters." }
            require(cleanAddress.length in 4..160) { "Business address must be 4–160 characters." }
            require(cleanCity.length in 2..50) { "City must be 2–50 characters." }
            require(cleanLogoKey.length <= MAX_BRAND_LOGO_LENGTH) { "Brand logo image is too large." }

            val profileRef = db.collection("sellerProfiles").document(uid)
            docPath = profileRef.path
            val existingSnap = profileRef.get().await()

            if (!existingSnap.exists()) {
                opType = OperationType.CREATE
                val createPayload = mapOf(
                    "sellerId" to uid,
                    "ownerName" to cleanOwner,
                    "businessName" to cleanBusiness,
                    "tagline" to cleanTagline,
                    "bio" to cleanBio,
                    "specialtyWeaves" to cleanSpecialties,
                    "yearsInBusiness" to yearsInBusiness,
                    "gstNumber" to cleanGst,
                    "contactEmail" to cleanEmail,
                    "phone" to cleanPhone,
                    "whatsappNumber" to cleanWhatsapp,
                    "websiteUrl" to cleanWebsite,
                    "instagramHandle" to cleanInstagram,
                    "businessAddress" to cleanAddress,
                    "city" to cleanCity,
                    "state" to cleanState,
                    "pincode" to cleanPincode,
                    "businessHours" to cleanHours,
                    "brandLogoKey" to cleanLogoKey,
                    "latitude" to cleanLat,
                    "longitude" to cleanLng,
                    "mapLocationLabel" to cleanMapLabel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.set(createPayload).await()
            } else {
                opType = OperationType.UPDATE
                val updatePayload = mapOf(
                    "ownerName" to cleanOwner,
                    "businessName" to cleanBusiness,
                    "tagline" to cleanTagline,
                    "bio" to cleanBio,
                    "specialtyWeaves" to cleanSpecialties,
                    "yearsInBusiness" to yearsInBusiness,
                    "gstNumber" to cleanGst,
                    "contactEmail" to cleanEmail,
                    "phone" to cleanPhone,
                    "whatsappNumber" to cleanWhatsapp,
                    "websiteUrl" to cleanWebsite,
                    "instagramHandle" to cleanInstagram,
                    "businessAddress" to cleanAddress,
                    "city" to cleanCity,
                    "state" to cleanState,
                    "pincode" to cleanPincode,
                    "businessHours" to cleanHours,
                    "brandLogoKey" to cleanLogoKey,
                    "latitude" to cleanLat,
                    "longitude" to cleanLng,
                    "mapLocationLabel" to cleanMapLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.update(updatePayload).await()
            }

            // Keep core account profile and active saree listings synchronized
            val syncedWhatsappOrPhone = cleanWhatsapp.ifBlank { cleanPhone }
            val userRef = db.collection("users").document(uid)
            userRef.update(
                mapOf(
                    "displayName" to cleanOwner,
                    "email" to cleanEmail,
                    "shopName" to cleanBusiness,
                    "address" to cleanAddress,
                    "city" to cleanCity,
                    "phone" to syncedWhatsappOrPhone,
                    "brandLogoKey" to cleanLogoKey,
                    "latitude" to cleanLat,
                    "longitude" to cleanLng,
                    "mapLocationLabel" to cleanMapLabel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val sellerSarees = db.collection("sarees")
                .whereEqualTo("sellerId", uid)
                .get()
                .await()
            sellerSarees.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "sellerShopName" to cleanBusiness,
                            "sellerBrandLogoKey" to cleanLogoKey,
                            "sellerEmail" to cleanEmail,
                            "sellerPhone" to syncedWhatsappOrPhone,
                            "sellerAddress" to cleanAddress,
                            "sellerLatitude" to cleanLat,
                            "sellerLongitude" to cleanLng,
                            "sellerMapLocation" to cleanMapLabel,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertSaree(
        sareeId: String?,
        sellerShopName: String,
        sellerBrandLogoKey: String = BrandLogoKey.LOTUS_LOOM.wireValue,
        sellerEmail: String = "",
        sellerPhone: String = "",
        sellerAddress: String = "",
        title: String,
        fabric: String,
        weaveOrigin: String,
        colorName: String,
        blouseIncluded: Boolean,
        price: Long,
        originalPrice: Long,
        stockCount: Long,
        existingStockCount: Long = 0L,
        existingAddedStockCount: Long = 0L,
        published: Boolean,
        imageKey: String,
        description: String,
        sellerLatitude: Double = 0.0,
        sellerLongitude: Double = 0.0,
        sellerMapLocation: String = ""
    ): Result<Unit> {
        val isCreate = sareeId.isNullOrBlank()
        var docPath = if (isCreate) "sarees" else "sarees/$sareeId"
        return try {
            val uid = requireUserId()
            val cleanShop = sellerShopName.trim()
            val cleanLogo = sanitizeBrandLogoValue(sellerBrandLogoKey, allowDefault = false)
            val cleanImageKey = sanitizeSareeImageValue(imageKey)
            val cleanSellerEmail = sellerEmail.trim().take(100)
            val cleanSellerPhone = sellerPhone.trim().take(20)
            val cleanSellerAddress = sellerAddress.trim().take(160)
            val cleanTitle = title.trim()
            val cleanFabric = fabric.trim()
            val cleanOrigin = weaveOrigin.trim()
            val cleanColor = colorName.trim()
            val cleanDesc = description.trim()
            val cleanLat = sellerLatitude.coerceIn(-90.0, 90.0)
            val cleanLng = sellerLongitude.coerceIn(-180.0, 180.0)
            val cleanMapLoc = sellerMapLocation.trim().take(140)

            require(cleanShop.length in 2..80) { "Brand name must be 2–80 characters." }
            require(cleanImageKey.length <= MAX_SAREE_IMAGE_LENGTH) { "Product image is too large." }
            require(cleanTitle.length in 3..80) { "Saree title must be 3–80 characters." }
            require(cleanFabric.length in 2..40) { "Fabric name must be 2–40 characters." }
            require(cleanOrigin.length in 2..40) { "Weave origin must be 2–40 characters." }
            require(cleanColor.length in 2..40) { "Color name must be 2–40 characters." }
            require(price in 100L..600_000L) { "Selling price must be ₹100 – ₹6,00,000." }
            require(originalPrice in price..700_000L) { "Original MRP must be at least selling price and under ₹7,00,000." }
            require(stockCount in 0L..10_000L) { "Stock count must be 0 – 10,000." }
            require(cleanDesc.length <= 300) { "Description must be 300 characters or fewer." }

            if (isCreate) {
                val docRef = db.collection("sarees").document()
                docPath = docRef.path
                val payload = mapOf(
                    "sellerId" to uid,
                    "sellerShopName" to cleanShop,
                    "sellerBrandLogoKey" to cleanLogo,
                    "sellerEmail" to cleanSellerEmail,
                    "sellerPhone" to cleanSellerPhone,
                    "sellerAddress" to cleanSellerAddress,
                    "title" to cleanTitle,
                    "fabric" to cleanFabric,
                    "weaveOrigin" to cleanOrigin,
                    "colorName" to cleanColor,
                    "blouseIncluded" to blouseIncluded,
                    "price" to price,
                    "originalPrice" to originalPrice,
                    "stockCount" to stockCount,
                    "addedStockCount" to stockCount,
                    "published" to published,
                    "imageKey" to cleanImageKey,
                    "description" to cleanDesc,
                    "sellerLatitude" to cleanLat,
                    "sellerLongitude" to cleanLng,
                    "sellerMapLocation" to cleanMapLoc,
                    "reviews" to emptyMap<String, Any>(),
                    "averageRating" to 0.0,
                    "reviewCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = db.collection("sarees").document(sareeId)
                docPath = docRef.path
                val restockDelta = (stockCount - existingStockCount).coerceAtLeast(0L)
                val updatedAddedStock = maxOf(existingAddedStockCount + restockDelta, stockCount)
                    .coerceIn(stockCount, 100_000L)
                docRef.update(
                    mapOf(
                        "sellerShopName" to cleanShop,
                        "sellerBrandLogoKey" to cleanLogo,
                        "sellerEmail" to cleanSellerEmail,
                        "sellerPhone" to cleanSellerPhone,
                        "sellerAddress" to cleanSellerAddress,
                        "title" to cleanTitle,
                        "fabric" to cleanFabric,
                        "weaveOrigin" to cleanOrigin,
                        "colorName" to cleanColor,
                        "blouseIncluded" to blouseIncluded,
                        "price" to price,
                        "originalPrice" to originalPrice,
                        "stockCount" to stockCount,
                        "addedStockCount" to updatedAddedStock,
                        "published" to published,
                        "imageKey" to cleanImageKey,
                        "description" to cleanDesc,
                        "sellerLatitude" to cleanLat,
                        "sellerLongitude" to cleanLng,
                        "sellerMapLocation" to cleanMapLoc,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isCreate) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun adjustSareeStock(saree: SareeItem, newStock: Long): Result<Unit> {
        val docPath = "sarees/${saree.id}"
        return try {
            requireUserId()
            require(saree.id.isNotBlank()) { "Saree ID is required." }
            require(newStock in 0L..10_000L) { "Stock count must be 0 – 10,000." }
            val delta = (newStock - saree.stockCount).coerceAtLeast(0L)
            val nextAdded = maxOf(saree.resolvedAddedStock() + delta, newStock).coerceIn(newStock, 100_000L)
            db.collection("sarees").document(saree.id)
                .update(
                    mapOf(
                        "stockCount" to newStock,
                        "addedStockCount" to nextAdded,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSareePublished(saree: SareeItem, published: Boolean): Result<Unit> {
        val docPath = "sarees/${saree.id}"
        return try {
            requireUserId()
            require(saree.id.isNotBlank()) { "Saree ID is required." }
            db.collection("sarees").document(saree.id)
                .update(
                    mapOf(
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun quickAddHeritageCollection(profile: UserProfile): Result<Int> {
        val docPath = "sarees"
        return try {
            val uid = requireUserId()
            check(profile.resolvedRole() == AccountRole.SELLER) {
                "Only Seller accounts can quick-add the Heritage Collection."
            }
            val cleanShop = profile.shopName.trim().ifBlank { "Heritage Looms" }.take(80)
            val cleanLogo = sanitizeBrandLogoValue(profile.resolvedBrandLogoRaw(), allowDefault = false)
            val cleanEmail = profile.email.trim().take(100)
            val cleanPhone = profile.phone.trim().take(20)
            val cleanAddress = profile.resolvedAddress().trim().take(160)
            val cleanLat = profile.latitude.coerceIn(-90.0, 90.0)
            val cleanLng = profile.longitude.coerceIn(-180.0, 180.0)
            val cleanMapLoc = profile.mapLocationLabel.trim().take(140)

            val existingSnap = db.collection("sarees")
                .whereEqualTo("sellerId", uid)
                .get()
                .await()
            val existingTitles = existingSnap.documents
                .mapNotNull { it.getString("title")?.trim()?.lowercase() }
                .toSet()

            val toInsert = HERITAGE_COLLECTION_PRESETS.filter { preset ->
                preset.title.trim().lowercase() !in existingTitles
            }
            if (toInsert.isEmpty()) {
                return Result.success(0)
            }

            val batch = db.batch()
            toInsert.forEach { preset ->
                val docRef = db.collection("sarees").document()
                val payload = mapOf(
                    "sellerId" to uid,
                    "sellerShopName" to cleanShop,
                    "sellerBrandLogoKey" to cleanLogo,
                    "sellerEmail" to cleanEmail,
                    "sellerPhone" to cleanPhone,
                    "sellerAddress" to cleanAddress,
                    "title" to preset.title,
                    "fabric" to preset.productType.displayName,
                    "weaveOrigin" to preset.weaveOrigin,
                    "colorName" to preset.colorName,
                    "blouseIncluded" to preset.blouseIncluded,
                    "price" to preset.price,
                    "originalPrice" to preset.originalPrice,
                    "stockCount" to preset.stockCount,
                    "addedStockCount" to preset.stockCount,
                    "published" to true,
                    "imageKey" to preset.imageKey.wireValue,
                    "description" to preset.description,
                    "sellerLatitude" to cleanLat,
                    "sellerLongitude" to cleanLng,
                    "sellerMapLocation" to cleanMapLoc,
                    "reviews" to emptyMap<String, Any>(),
                    "averageRating" to 0.0,
                    "reviewCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(toInsert.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSaree(sareeId: String): Result<Unit> {
        val docPath = "sarees/$sareeId"
        return try {
            requireUserId()
            require(sareeId.isNotBlank()) { "Saree ID is required." }
            db.collection("sarees").document(sareeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitSareeReview(
        sareeId: String,
        buyerName: String,
        rating: Int,
        comment: String
    ): Result<Unit> {
        val docPath = "sarees/$sareeId"
        return try {
            val uid = requireUserId()
            require(sareeId.isNotBlank()) { "Saree ID is required." }
            require(rating in 1..5) { "Select a star rating from 1 to 5." }
            val cleanName = buyerName.trim().ifBlank { "Verified Buyer" }.take(60)
            require(cleanName.length >= 2) { "Buyer name must be at least 2 characters." }
            val cleanComment = comment.trim()
            require(cleanComment.length in 3..300) {
                "Review comment must be 3–300 characters."
            }

            val sareeRef = db.collection("sarees").document(sareeId)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(sareeRef)
                if (!snapshot.exists()) {
                    throw IllegalStateException("This saree listing is no longer available.")
                }
                if (snapshot.getBoolean("published") != true) {
                    throw IllegalStateException("Only published sarees can be reviewed.")
                }

                val rawReviews = (snapshot.get("reviews") as? Map<*, *>) ?: emptyMap<Any?, Any?>()
                val nextReviews = mutableMapOf<String, Any>()
                var totalRating = 0L
                rawReviews.forEach { (key, value) ->
                    val k = key as? String
                    val v = value as? Map<*, *>
                    if (!k.isNullOrBlank() && v != null && k != uid) {
                        nextReviews[k] = v
                        totalRating += ((v["rating"] as? Number)?.toLong() ?: 5L).coerceIn(1L, 5L)
                    }
                }

                if (nextReviews.size >= MAX_SAREE_REVIEWS) {
                    throw IllegalStateException("This saree has reached the maximum of $MAX_SAREE_REVIEWS reviews.")
                }

                val nowMillis = System.currentTimeMillis().coerceAtLeast(1L)
                nextReviews[uid] = mapOf(
                    "buyerId" to uid,
                    "buyerName" to cleanName,
                    "rating" to rating.toLong(),
                    "comment" to cleanComment,
                    "updatedAtMillis" to nowMillis
                )
                totalRating += rating.toLong()

                val count = nextReviews.size.toLong()
                val avg = kotlin.math.round((totalRating.toDouble() / count.toDouble()) * 10.0) / 10.0

                transaction.update(
                    sareeRef,
                    mapOf(
                        "reviews" to nextReviews,
                        "averageRating" to avg,
                        "reviewCount" to count,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSareeReview(sareeId: String): Result<Unit> {
        val docPath = "sarees/$sareeId"
        return try {
            val uid = requireUserId()
            require(sareeId.isNotBlank()) { "Saree ID is required." }

            val sareeRef = db.collection("sarees").document(sareeId)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(sareeRef)
                if (!snapshot.exists()) {
                    throw IllegalStateException("This saree listing is no longer available.")
                }

                val rawReviews = (snapshot.get("reviews") as? Map<*, *>) ?: emptyMap<Any?, Any?>()
                if (!rawReviews.containsKey(uid)) {
                    return@runTransaction
                }

                val nextReviews = mutableMapOf<String, Any>()
                var totalRating = 0L
                rawReviews.forEach { (key, value) ->
                    val k = key as? String
                    val v = value as? Map<*, *>
                    if (!k.isNullOrBlank() && v != null && k != uid) {
                        nextReviews[k] = v
                        totalRating += ((v["rating"] as? Number)?.toLong() ?: 5L).coerceIn(1L, 5L)
                    }
                }

                val count = nextReviews.size.toLong()
                val avg = if (count > 0L) {
                    kotlin.math.round((totalRating.toDouble() / count.toDouble()) * 10.0) / 10.0
                } else {
                    0.0
                }

                transaction.update(
                    sareeRef,
                    mapOf(
                        "reviews" to nextReviews,
                        "averageRating" to avg,
                        "reviewCount" to count,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleWishlist(saree: SareeItem, currentlyWishlisted: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wishlist/${saree.id}"
        return try {
            val uid = requireUserId()
            require(saree.id.isNotBlank()) { "Saree ID is required." }
            val docRef = db.collection("users").document(uid)
                .collection("wishlist").document(saree.id)
            docPath = docRef.path
            if (currentlyWishlisted) {
                docRef.delete().await()
            } else {
                val cleanTitle = saree.title.trim().take(80)
                val cleanShop = saree.sellerShopName.trim().take(80)
                require(cleanTitle.length >= 3) { "Saree title must be at least 3 characters." }
                require(cleanShop.length >= 2) { "Seller shop name must be at least 2 characters." }
                val rawImage = sanitizeSareeImageValue(saree.resolvedImageRaw())
                val safeImage = if (rawImage.length <= MAX_SAREE_IMAGE_LENGTH) {
                    rawImage
                } else {
                    saree.resolvedImage().wireValue
                }
                val payload = mapOf(
                    "sareeId" to saree.id,
                    "title" to cleanTitle,
                    "sellerShopName" to cleanShop,
                    "price" to saree.price.coerceIn(100L, 600_000L),
                    "imageKey" to safeImage,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (currentlyWishlisted) OperationType.DELETE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun clearWishlist(): Result<Unit> {
        var collectionPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wishlist"
        return try {
            val uid = requireUserId()
            val wishlistRef = db.collection("users").document(uid).collection("wishlist")
            collectionPath = wishlistRef.path
            val snapshot = wishlistRef.get().await()
            snapshot.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, collectionPath)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        saree: SareeItem,
        buyerName: String,
        buyerEmail: String,
        buyerPhone: String,
        deliveryAddress: String,
        deliveryCity: String,
        quantity: Long,
        resolvedSellerPhone: String = saree.sellerPhone
    ): Result<String> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            require(saree.id.isNotBlank()) { "Invalid saree selection." }
            require(saree.published) { "This saree is currently unavailable." }
            require(quantity in 1L..100L) { "Quantity must be 1–100 sarees." }
            require(quantity <= saree.stockCount) { "Only ${saree.stockCount} piece(s) left in stock." }

            val cleanBuyer = buyerName.trim()
            val cleanEmail = buyerEmail.trim()
            val cleanPhone = buyerPhone.trim()
            val cleanAddress = deliveryAddress.trim()
            val cleanCity = deliveryCity.trim()
            val cleanLogo = sanitizeBrandLogoValue(saree.sellerBrandLogoKey, allowDefault = false)
            val cleanSellerPhone = resolvedSellerPhone.ifBlank { saree.sellerPhone }.trim().take(20)

            require(cleanBuyer.length in 2..60) { "Full name must be 2–60 characters." }
            require(cleanEmail.length in 5..100 && cleanEmail.contains("@")) {
                "Enter a valid email ID (5–100 characters)."
            }
            require(cleanPhone.length in 7..20) { "Phone number must be 7–20 characters." }
            require(cleanAddress.length in 4..160) { "Delivery address must be 4–160 characters." }
            require(cleanCity.length in 2..50) { "Delivery city must be 2–50 characters." }

            val orderNumber = "SB-${Random.nextInt(1000, 9999)}"
            val totalAmount = quantity * saree.price
            val docRef = db.collection("orders").document()
            docPath = docRef.path

            val payload = mapOf(
                "orderNumber" to orderNumber,
                "sareeId" to saree.id,
                "sareeTitle" to saree.title,
                "sareeImageKey" to sanitizeSareeImageValue(saree.resolvedImageRaw()),
                "sellerId" to saree.sellerId,
                "sellerShopName" to saree.sellerShopName,
                "sellerPhone" to cleanSellerPhone,
                "sellerBrandLogoKey" to cleanLogo,
                "buyerId" to uid,
                "buyerName" to cleanBuyer,
                "buyerEmail" to cleanEmail,
                "buyerPhone" to cleanPhone,
                "deliveryAddress" to cleanAddress,
                "deliveryCity" to cleanCity,
                "quantity" to quantity,
                "unitPrice" to saree.price,
                "totalAmount" to totalAmount,
                "status" to OrderStatus.PENDING.wireValue,
                "sellerNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(orderNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun advanceOrderStatus(
        order: SareeOrder,
        nextStatus: OrderStatus,
        sellerNote: String
    ): Result<Unit> {
        val docPath = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            check(uid == order.sellerId) { "Only the registered Seller can fulfill this order." }
            require(order.id.isNotBlank()) { "Order ID is required." }
            val cleanNote = sellerNote.trim().take(200)
            val currentStatus = order.resolvedStatus()
            require(!currentStatus.isTerminal) { "Completed or cancelled orders cannot be modified." }

            val isValidTransition = when (currentStatus) {
                OrderStatus.PENDING -> nextStatus == OrderStatus.CONFIRMED || nextStatus == OrderStatus.CANCELLED
                OrderStatus.CONFIRMED -> nextStatus == OrderStatus.DISPATCHED || nextStatus == OrderStatus.CANCELLED
                OrderStatus.DISPATCHED -> nextStatus == OrderStatus.DELIVERED
                OrderStatus.DELIVERED, OrderStatus.CANCELLED -> false
            }
            require(isValidTransition) { "Invalid status transition." }

            val orderRef = db.collection("orders").document(order.id)
            if (nextStatus == OrderStatus.CONFIRMED) {
                val sareeRef = db.collection("sarees").document(order.sareeId)
                db.runTransaction { transaction ->
                    val sareeSnap = transaction.get(sareeRef)
                    val currentStock = sareeSnap.getLong("stockCount") ?: 0L
                    if (sareeSnap.exists() && sareeSnap.getString("sellerId") == uid) {
                        if (currentStock < order.quantity) {
                            throw IllegalStateException(
                                "Insufficient stock ($currentStock left) for ${order.quantity} saree(s)."
                            )
                        }
                        transaction.update(
                            sareeRef,
                            mapOf(
                                "stockCount" to (currentStock - order.quantity).coerceAtLeast(0L),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    transaction.update(
                        orderRef,
                        mapOf(
                            "status" to nextStatus.wireValue,
                            "sellerNote" to cleanNote,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            } else {
                orderRef.update(
                    mapOf(
                        "status" to nextStatus.wireValue,
                        "sellerNote" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelPendingOrder(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID is required." }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to OrderStatus.CANCELLED.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    private fun sanitizeBrandLogoValue(raw: String, allowDefault: Boolean): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return if (allowDefault) BrandLogoKey.LOTUS_LOOM.wireValue else ""
        }
        if (trimmed.startsWith("data:image/")) {
            return trimmed
        }
        return BrandLogoKey.fromRaw(trimmed).wireValue
    }

    private fun sanitizeSareeImageValue(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("data:image/")) {
            return trimmed
        }
        return SareeImageKey.fromRaw(trimmed).wireValue
    }

    private companion object {
        const val MAX_BRAND_LOGO_LENGTH = 32_000
        const val MAX_SAREE_IMAGE_LENGTH = 160_000
        const val MAX_SAREE_REVIEWS = 50
    }
}
