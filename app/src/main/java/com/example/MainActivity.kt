package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.signOutUser
import com.example.data.model.AccountRole
import com.example.data.notifications.SellerOrderNotifier
import com.example.data.remote.FirestoreProvider
import com.example.data.remote.configureAppCheck
import com.example.data.repository.SareeBazaarRepository
import com.example.ui.components.ProfileAccountDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuyerMarketplaceScreen
import com.example.ui.screens.RoleMismatchScreen
import com.example.ui.screens.SellerDashboardScreen
import com.example.ui.screens.SignupOnboardingScreen
import com.example.ui.theme.SareeBazaarTheme
import com.example.ui.viewmodel.SareeBazaarViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private var openSellerOrdersSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        if (intent?.getBooleanExtra(SellerOrderNotifier.EXTRA_OPEN_SELLER_ORDERS, false) == true) {
            openSellerOrdersSignal += 1
        }
        enableEdgeToEdge()
        setContent {
            SareeBazaarTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent(openSellerOrdersSignal = openSellerOrdersSignal)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(SellerOrderNotifier.EXTRA_OPEN_SELLER_ORDERS, false)) {
            openSellerOrdersSignal += 1
        }
    }
}

@Composable
fun AppContent(openSellerOrdersSignal: Int = 0) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var selectedAuthRole by remember { mutableStateOf(AccountRole.SELLER) }
    var loginAttemptRole by remember { mutableStateOf<AccountRole?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            currentUser = user
            if (user == null) {
                loginAttemptRole = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            initialSelectedRole = selectedAuthRole,
            onRoleSelected = { role -> selectedAuthRole = role },
            onAuthSuccess = { chosenRole ->
                loginAttemptRole = chosenRole
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedWorkspace(
                currentUserId = uid,
                initialDisplayName = user.displayName.orEmpty(),
                userEmail = user.email,
                loginAttemptRole = loginAttemptRole,
                openSellerOrdersSignal = openSellerOrdersSignal,
                onAcknowledgeRegisteredRole = { registeredRole ->
                    loginAttemptRole = registeredRole
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    initialDisplayName: String,
    userEmail: String?,
    loginAttemptRole: AccountRole?,
    openSellerOrdersSignal: Int = 0,
    onAcknowledgeRegisteredRole: (AccountRole) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SareeBazaarViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirestoreProvider.getDatabase(app)
                SareeBazaarViewModel(SareeBazaarRepository(db), currentUserId)
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val sellerProfileState by viewModel.sellerProfileState.collectAsStateWithLifecycle()
    val sellerSareesState by viewModel.sellerSareesState.collectAsStateWithLifecycle()
    val sellerOrdersState by viewModel.sellerOrdersState.collectAsStateWithLifecycle()
    val unseenNewOrderIds by viewModel.unseenNewOrderIds.collectAsStateWithLifecycle()
    val latestIncomingOrders by viewModel.latestIncomingOrders.collectAsStateWithLifecycle()
    val marketplaceSareesState by viewModel.marketplaceSareesState.collectAsStateWithLifecycle()
    val buyerOrdersState by viewModel.buyerOrdersState.collectAsStateWithLifecycle()
    val buyerWishlistState by viewModel.buyerWishlistState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAccountDialog by remember { mutableStateOf(false) }
    var startProfileInEditMode by remember { mutableStateOf(false) }
    var openOrderHistorySignal by remember { mutableStateOf(0) }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val performSignOut: () -> Unit = {
        showAccountDialog = false
        startProfileInEditMode = false
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Unable to connect to Saree Bazaar",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = performSignOut) {
                        Text("Sign Out & Retry")
                    }
                }
            }
        }
        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                SignupOnboardingScreen(
                    initialRole = loginAttemptRole ?: AccountRole.SELLER,
                    initialDisplayName = initialDisplayName,
                    userEmail = userEmail,
                    isBusy = isBusy,
                    feedbackMessage = feedbackMessage,
                    onCreateProfile = { name, email, shop, address, city, phone, role, logoKey, lat, lng, mapLabel ->
                        onAcknowledgeRegisteredRole(role)
                        viewModel.registerProfile(
                            displayName = name,
                            email = email,
                            shopName = shop,
                            address = address,
                            city = city,
                            phone = phone,
                            role = role,
                            brandLogoKey = logoKey,
                            latitude = lat,
                            longitude = lng,
                            mapLocationLabel = mapLabel
                        )
                    },
                    onSignOut = performSignOut
                )
            } else {
                    val registeredRole = profile.resolvedRole()
                    LaunchedEffect(viewModel, registeredRole) {
                        if (registeredRole == AccountRole.SELLER) {
                            SellerOrderNotifier.ensureChannel(context)
                            viewModel.newOrderNotificationEvents.collect { newOrders ->
                                SellerOrderNotifier.notifyNewOrders(context, newOrders)
                                val first = newOrders.firstOrNull()
                                if (first != null) {
                                    val alertText = if (newOrders.size == 1) {
                                        "New order ${first.orderNumber} from ${first.buyerName} (${first.quantity} pcs)!"
                                    } else {
                                        "${newOrders.size} new orders received!"
                                    }
                                    snackbarHostState.showSnackbar(alertText)
                                }
                            }
                        }
                    }
                    if (loginAttemptRole != null && loginAttemptRole != registeredRole) {
                    RoleMismatchScreen(
                        registeredRole = registeredRole,
                        attemptedRole = loginAttemptRole,
                        userEmail = userEmail,
                        onContinueToRegisteredPortal = {
                            onAcknowledgeRegisteredRole(registeredRole)
                        },
                        onSignOut = performSignOut
                    )
                } else {
                    when (registeredRole) {
                        AccountRole.SELLER -> {
                            SellerDashboardScreen(
                                profile = profile,
                                sellerProfileState = sellerProfileState,
                                sareesState = sellerSareesState,
                                ordersState = sellerOrdersState,
                                isBusy = isBusy,
                                snackbarHostState = snackbarHostState,
                                unseenNewOrderIds = unseenNewOrderIds,
                                latestIncomingOrders = latestIncomingOrders,
                                openOrdersSignal = openSellerOrdersSignal,
                                onAcknowledgeNewOrders = { orderId ->
                                    viewModel.acknowledgeNewOrders(orderId)
                                },
                                onOpenAccount = {
                                    startProfileInEditMode = false
                                    showAccountDialog = true
                                },
                                onSaveSellerProfile = { ownerName, businessName, tagline, bio, specialtyWeaves, yearsInBusiness, gstNumber, contactEmail, phone, whatsappNumber, websiteUrl, instagramHandle, businessAddress, city, stateRegion, pincode, businessHours, brandLogoKey, latitude, longitude, mapLocationLabel ->
                                    viewModel.saveSellerProfile(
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
                                        state = stateRegion,
                                        pincode = pincode,
                                        businessHours = businessHours,
                                        brandLogoKey = brandLogoKey,
                                        latitude = latitude,
                                        longitude = longitude,
                                        mapLocationLabel = mapLocationLabel
                                    )
                                },
                                onUpdateSellerLocation = { lat, lng, label, onComplete ->
                                    viewModel.updateSellerLocation(lat, lng, label, onComplete)
                                },
                                onSaveSaree = { sareeId, shopName, brandLogoKey, sellerEmail, sellerPhone, sellerAddress, title, fabric, origin, color, blouse, price, mrp, stock, existingStock, existingAdded, pub, img, desc, lat, lng, mapLoc, onComplete ->
                                    viewModel.saveSaree(
                                        sareeId = sareeId,
                                        sellerShopName = shopName,
                                        sellerBrandLogoKey = brandLogoKey,
                                        sellerEmail = sellerEmail,
                                        sellerPhone = sellerPhone,
                                        sellerAddress = sellerAddress,
                                        title = title,
                                        fabric = fabric,
                                        weaveOrigin = origin,
                                        colorName = color,
                                        blouseIncluded = blouse,
                                        price = price,
                                        originalPrice = mrp,
                                        stockCount = stock,
                                        existingStockCount = existingStock,
                                        existingAddedStockCount = existingAdded,
                                        published = pub,
                                        imageKey = img,
                                        description = desc,
                                        sellerLatitude = lat,
                                        sellerLongitude = lng,
                                        sellerMapLocation = mapLoc,
                                        onComplete = onComplete
                                    )
                                },
                                onAdjustStock = { saree, stock -> viewModel.adjustStock(saree, stock) },
                                onToggleSareePublished = { saree, published ->
                                    viewModel.toggleSareePublished(saree, published)
                                },
                                onQuickAddHeritageCollection = {
                                    viewModel.quickAddHeritageCollection(profile)
                                },
                                onDeleteSaree = { id -> viewModel.deleteSaree(id) },
                                onAdvanceOrderStatus = { order, nextStatus, note ->
                                    viewModel.advanceOrderStatus(order, nextStatus, note)
                                }
                            )
                        }
                        AccountRole.BUYER -> {
                            BuyerMarketplaceScreen(
                                profile = profile,
                                marketplaceState = marketplaceSareesState,
                                ordersState = buyerOrdersState,
                                wishlistState = buyerWishlistState,
                                isBusy = isBusy,
                                snackbarHostState = snackbarHostState,
                                currentUserId = currentUserId,
                                openOrderHistorySignal = openOrderHistorySignal,
                                onOpenAccount = {
                                    startProfileInEditMode = false
                                    showAccountDialog = true
                                },
                                onEditAddress = {
                                    startProfileInEditMode = true
                                    showAccountDialog = true
                                },
                                onToggleWishlist = { saree, isWishlisted ->
                                    viewModel.toggleWishlist(saree, isWishlisted)
                                },
                                onClearWishlist = { viewModel.clearWishlist() },
                                onPlaceOrder = { saree, buyerName, buyerEmail, buyerPhone, address, city, qty, resolvedSellerPhone, onComplete ->
                                    viewModel.placeOrder(
                                        saree = saree,
                                        buyerName = buyerName,
                                        buyerEmail = buyerEmail,
                                        buyerPhone = buyerPhone,
                                        deliveryAddress = address,
                                        deliveryCity = city,
                                        quantity = qty,
                                        resolvedSellerPhone = resolvedSellerPhone,
                                        onComplete = onComplete
                                    )
                                },
                                onCancelOrder = { order -> viewModel.cancelOrder(order) },
                                onObserveSellerProfile = { sellerId ->
                                    viewModel.observePublicSellerProfile(sellerId)
                                },
                                onSubmitReview = { sareeId, rating, comment, isUpdate ->
                                    viewModel.submitSareeReview(
                                        sareeId = sareeId,
                                        buyerName = profile.displayName,
                                        rating = rating,
                                        comment = comment,
                                        isUpdate = isUpdate
                                    )
                                },
                                onDeleteReview = { sareeId ->
                                    viewModel.deleteSareeReview(sareeId)
                                }
                            )
                        }
                    }

                    if (showAccountDialog) {
                        ProfileAccountDialog(
                            profile = profile,
                            userEmail = userEmail,
                            isBusy = isBusy,
                            startInEditMode = startProfileInEditMode,
                            onUpdateProfile = { name, email, shop, address, city, phone, logoKey, onComplete ->
                                viewModel.updateProfile(
                                    displayName = name,
                                    email = email,
                                    shopName = shop,
                                    address = address,
                                    city = city,
                                    phone = phone,
                                    brandLogoKey = logoKey,
                                    onComplete = {
                                        startProfileInEditMode = false
                                        onComplete()
                                    }
                                )
                            },
                            onOpenOrderHistory = if (registeredRole == AccountRole.BUYER) {
                                {
                                    showAccountDialog = false
                                    startProfileInEditMode = false
                                    openOrderHistorySignal += 1
                                }
                            } else null,
                            onSignOut = performSignOut,
                            onDismiss = {
                                showAccountDialog = false
                                startProfileInEditMode = false
                            }
                        )
                    }
                }
            }
        }
    }
}
