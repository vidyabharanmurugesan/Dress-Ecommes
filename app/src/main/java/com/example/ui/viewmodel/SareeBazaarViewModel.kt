package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountRole
import com.example.data.model.BrandLogoKey
import com.example.data.model.OrderStatus
import com.example.data.model.SareeItem
import com.example.data.model.SareeOrder
import com.example.data.model.SellerProfile
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.repository.SareeBazaarRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class SareeBazaarViewModel(
    private val repository: SareeBazaarRepository,
    val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow("Failed to load user profile")

    val sellerProfileState: StateFlow<UiState<SellerProfile?>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.resolvedRole() == AccountRole.SELLER) {
                repository.observeSellerProfile(currentUserId)
                    .map<SellerProfile?, UiState<SellerProfile?>> { UiState.Success(it) }
                    .catchFirestore("Failed to load seller business profile")
            } else {
                flowOf(UiState.Success(null))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun observePublicSellerProfile(sellerId: String): Flow<SellerProfile?> =
        if (sellerId.isBlank()) {
            flowOf(null)
        } else {
            repository.observeSellerProfile(sellerId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Unable to observe public seller profile", firestoreError ?: error)
                    emit(null)
                }
        }

    // Performance optimization: Only attach Seller Firestore listeners when signed in as a Seller account!
    val sellerSareesState: StateFlow<UiState<List<SareeItem>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.resolvedRole() == AccountRole.SELLER) {
                repository.observeSellerSarees(currentUserId)
                    .map<List<SareeItem>, UiState<List<SareeItem>>> { UiState.Success(it) }
                    .catchFirestore("Failed to load your saree inventory")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val knownSellerOrderIds = mutableSetOf<String>()
    private var hasSeededSellerOrders = false

    private val _unseenNewOrderIds = MutableStateFlow<Set<String>>(emptySet())
    val unseenNewOrderIds: StateFlow<Set<String>> = _unseenNewOrderIds.asStateFlow()

    private val _latestIncomingOrders = MutableStateFlow<List<SareeOrder>>(emptyList())
    val latestIncomingOrders: StateFlow<List<SareeOrder>> = _latestIncomingOrders.asStateFlow()

    private val _newOrderNotificationEvents = MutableSharedFlow<List<SareeOrder>>(extraBufferCapacity = 8)
    val newOrderNotificationEvents: SharedFlow<List<SareeOrder>> = _newOrderNotificationEvents.asSharedFlow()

    val sellerOrdersState: StateFlow<UiState<List<SareeOrder>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.resolvedRole() == AccountRole.SELLER) {
                repository.observeSellerOrders(currentUserId)
                    .onEach { orders -> handleRealTimeSellerOrdersSnapshot(orders) }
                    .map<List<SareeOrder>, UiState<List<SareeOrder>>> { UiState.Success(it) }
                    .catchFirestore("Failed to load seller orders")
            } else {
                resetNewOrderTracking()
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    // Performance optimization: Only attach Buyer Firestore listeners when signed in as a Buyer account!
    val marketplaceSareesState: StateFlow<UiState<List<SareeItem>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.resolvedRole() == AccountRole.BUYER) {
                repository.observePublishedSarees()
                    .map<List<SareeItem>, UiState<List<SareeItem>>> { UiState.Success(it) }
                    .catchFirestore("Failed to load saree marketplace")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val buyerOrdersState: StateFlow<UiState<List<SareeOrder>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.resolvedRole() == AccountRole.BUYER) {
                repository.observeBuyerOrders(currentUserId)
                    .map<List<SareeOrder>, UiState<List<SareeOrder>>> { UiState.Success(it) }
                    .catchFirestore("Failed to load your orders")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val buyerWishlistState: StateFlow<UiState<List<WishlistItem>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.resolvedRole() == AccountRole.BUYER) {
                repository.observeBuyerWishlist(currentUserId)
                    .map<List<WishlistItem>, UiState<List<WishlistItem>>> { UiState.Success(it) }
                    .catchFirestore("Failed to load wishlist")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun acknowledgeNewOrders(orderId: String? = null) {
        if (orderId == null) {
            _unseenNewOrderIds.value = emptySet()
            _latestIncomingOrders.value = emptyList()
        } else {
            _unseenNewOrderIds.update { it - orderId }
            _latestIncomingOrders.update { list -> list.filterNot { it.id == orderId } }
        }
    }

    private fun resetNewOrderTracking() {
        hasSeededSellerOrders = false
        knownSellerOrderIds.clear()
        _unseenNewOrderIds.value = emptySet()
        _latestIncomingOrders.value = emptyList()
    }

    private fun handleRealTimeSellerOrdersSnapshot(orders: List<SareeOrder>) {
        val currentIds = orders.mapNotNull { order -> order.id.takeIf { it.isNotBlank() } }
        if (!hasSeededSellerOrders) {
            knownSellerOrderIds.addAll(currentIds)
            hasSeededSellerOrders = true
            return
        }

        val newlyReceived = orders.filter { order ->
            order.id.isNotBlank() &&
                order.id !in knownSellerOrderIds &&
                order.resolvedStatus() != OrderStatus.CANCELLED
        }
        knownSellerOrderIds.addAll(currentIds)

        if (newlyReceived.isNotEmpty()) {
            _unseenNewOrderIds.update { existing -> existing + newlyReceived.map { it.id } }
            _latestIncomingOrders.update { existing ->
                (newlyReceived + existing).distinctBy { it.id }.take(5)
            }
            _newOrderNotificationEvents.tryEmit(newlyReceived)
        }
    }

    fun registerProfile(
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
    ) {
        launchAction(
            successMessage = "Welcome to Saree Bazaar (${role.label})!"
        ) {
            repository.createUserProfile(
                displayName = displayName,
                email = email,
                shopName = shopName,
                address = address,
                city = city,
                phone = phone,
                role = role,
                brandLogoKey = brandLogoKey,
                latitude = latitude,
                longitude = longitude,
                mapLocationLabel = mapLocationLabel
            )
        }
    }

    fun updateSellerLocation(
        latitude: Double,
        longitude: Double,
        mapLocationLabel: String,
        onComplete: () -> Unit = {}
    ) {
        launchAction(
            successMessage = "Boutique Google Map location saved",
            onSuccess = onComplete
        ) {
            repository.updateSellerLocation(latitude, longitude, mapLocationLabel)
        }
    }

    fun updateProfile(
        displayName: String,
        email: String,
        shopName: String,
        address: String,
        city: String,
        phone: String,
        brandLogoKey: String = "",
        onComplete: () -> Unit = {}
    ) {
        val isSeller = (profileState.value as? UiState.Success)?.data?.resolvedRole() == AccountRole.SELLER
        launchAction(
            successMessage = "Profile updated",
            onSuccess = onComplete
        ) {
            repository.updateUserProfile(
                displayName = displayName,
                email = email,
                shopName = shopName,
                address = address,
                city = city,
                phone = phone,
                brandLogoKey = brandLogoKey,
                isSeller = isSeller
            )
        }
    }

    fun saveSellerProfile(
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
        mapLocationLabel: String,
        onComplete: () -> Unit = {}
    ) {
        launchAction(
            successMessage = "Seller business profile saved to Firestore!",
            onSuccess = onComplete
        ) {
            repository.saveSellerProfile(
                ownerName = ownerName,
                businessName = businessName,
                tagline = tagline,
                bio = bio,
                specialtyWeaves = specialtyWeaves,
                yearsInBusiness = yearsInBusiness,
                gstNumber = gstNumber,
                contactEmail = contactEmail,
                phone = phone,
                whatsappNumber = whatsappNumber,
                websiteUrl = websiteUrl,
                instagramHandle = instagramHandle,
                businessAddress = businessAddress,
                city = city,
                state = state,
                pincode = pincode,
                businessHours = businessHours,
                brandLogoKey = brandLogoKey,
                latitude = latitude,
                longitude = longitude,
                mapLocationLabel = mapLocationLabel
            )
        }
    }

    fun saveSaree(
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
        sellerMapLocation: String = "",
        onComplete: () -> Unit = {}
    ) {
        launchAction(
            successMessage = if (sareeId == null) "Saree added & auto-loaded to inventory" else "Saree updated in inventory",
            onSuccess = onComplete
        ) {
            repository.upsertSaree(
                sareeId = sareeId,
                sellerShopName = sellerShopName,
                sellerBrandLogoKey = sellerBrandLogoKey,
                sellerEmail = sellerEmail,
                sellerPhone = sellerPhone,
                sellerAddress = sellerAddress,
                title = title,
                fabric = fabric,
                weaveOrigin = weaveOrigin,
                colorName = colorName,
                blouseIncluded = blouseIncluded,
                price = price,
                originalPrice = originalPrice,
                stockCount = stockCount,
                existingStockCount = existingStockCount,
                existingAddedStockCount = existingAddedStockCount,
                published = published,
                imageKey = imageKey,
                description = description,
                sellerLatitude = sellerLatitude,
                sellerLongitude = sellerLongitude,
                sellerMapLocation = sellerMapLocation
            )
        }
    }

    fun adjustStock(saree: SareeItem, newStock: Long) {
        launchAction(successMessage = "Stock updated to $newStock pcs") {
            repository.adjustSareeStock(saree, newStock)
        }
    }

    fun toggleSareePublished(saree: SareeItem, published: Boolean) {
        launchAction(
            successMessage = if (published) {
                "${saree.title} is now LIVE in Buyer Marketplace"
            } else {
                "${saree.title} moved to Drafts"
            }
        ) {
            repository.toggleSareePublished(saree, published)
        }
    }

    fun quickAddHeritageCollection(profile: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.quickAddHeritageCollection(profile)
            _isBusy.value = false
            result.onSuccess { count ->
                _feedbackMessage.value = if (count > 0) {
                    "Quick-added $count Heritage Collection saree(s) live!"
                } else {
                    "All 4 Heritage Collection sarees are already in your inventory."
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to add Heritage Collection"
            }
        }
    }

    fun deleteSaree(sareeId: String) {
        launchAction(successMessage = "Saree removed from inventory") {
            repository.deleteSaree(sareeId)
        }
    }

    fun toggleWishlist(saree: SareeItem, isWishlisted: Boolean) {
        launchAction(
            successMessage = if (isWishlisted) "Removed from wishlist" else "Saved to wishlist"
        ) {
            repository.toggleWishlist(saree, isWishlisted)
        }
    }

    fun clearWishlist() {
        launchAction(successMessage = "Wishlist cleared") {
            repository.clearWishlist()
        }
    }

    fun submitSareeReview(
        sareeId: String,
        buyerName: String,
        rating: Int,
        comment: String,
        isUpdate: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        launchAction(
            successMessage = if (isUpdate) "Review updated!" else "Thank you! Your review is live.",
            onSuccess = onComplete
        ) {
            repository.submitSareeReview(
                sareeId = sareeId,
                buyerName = buyerName,
                rating = rating,
                comment = comment
            )
        }
    }

    fun deleteSareeReview(
        sareeId: String,
        onComplete: () -> Unit = {}
    ) {
        launchAction(
            successMessage = "Your review was removed.",
            onSuccess = onComplete
        ) {
            repository.deleteSareeReview(sareeId)
        }
    }

    fun placeOrder(
        saree: SareeItem,
        buyerName: String,
        buyerEmail: String,
        buyerPhone: String,
        deliveryAddress: String,
        deliveryCity: String,
        quantity: Long,
        resolvedSellerPhone: String = saree.sellerPhone,
        onComplete: (orderNumber: String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.placeOrder(
                saree = saree,
                buyerName = buyerName,
                buyerEmail = buyerEmail,
                buyerPhone = buyerPhone,
                deliveryAddress = deliveryAddress,
                deliveryCity = deliveryCity,
                quantity = quantity,
                resolvedSellerPhone = resolvedSellerPhone
            )
            _isBusy.value = false
            result.onSuccess { orderNum ->
                _feedbackMessage.value = "Order $orderNum placed with ${saree.sellerShopName}!"
                onComplete(orderNum)
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to place order"
            }
        }
    }

    fun advanceOrderStatus(
        order: SareeOrder,
        nextStatus: OrderStatus,
        sellerNote: String
    ) {
        acknowledgeNewOrders(order.id)
        launchAction(successMessage = "Order ${order.orderNumber} marked ${nextStatus.displayLabel}") {
            repository.advanceOrderStatus(order, nextStatus, sellerNote)
        }
    }

    fun cancelOrder(order: SareeOrder) {
        launchAction(successMessage = "Order ${order.orderNumber} cancelled") {
            repository.cancelPendingOrder(order.id)
        }
    }

    private fun launchAction(
        successMessage: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = successMessage
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Action failed"
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catchFirestore(fallbackMessage)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<UiState<T>>.catchFirestore(fallbackMessage: String): Flow<UiState<T>> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, fallbackMessage, rootError)
            emit(UiState.Error(rootError.localizedMessage ?: fallbackMessage))
        }

    private companion object {
        const val TAG = "SareeBazaarVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
