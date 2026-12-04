package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.DisplayCurrency
import com.example.data.location.openGoogleMapsLocation
import com.example.data.model.AccountRole
import com.example.data.model.SareeItem
import com.example.data.model.UserProfile
import com.example.ui.components.ConciergeEditorialWelcome
import com.example.ui.components.ConciergeQuickPreset
import com.example.ui.components.ConciergeSareeRecommendationCard
import com.example.ui.components.ConciergeTuneMenuButton
import com.example.ui.components.SareeVisualBreakdownCard
import com.example.ui.viewmodel.ConciergeMode
import com.example.ui.viewmodel.SareeChatMessage
import com.example.ui.viewmodel.SareeChatViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

@Composable
fun SareeChatScreen(
    profile: UserProfile,
    liveSarees: List<SareeItem>,
    wishlistIds: Set<String> = emptySet(),
    onOpenSaree: ((SareeItem) -> Unit)? = null,
    onToggleWishlist: ((SareeItem, Boolean) -> Unit)? = null,
    chatViewModel: SareeChatViewModel = viewModel()
) {
    val uiState by chatViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var inputText by rememberSaveable { mutableStateOf("") }
    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val role = profile.resolvedRole()
    val isSeller = role == AccountRole.SELLER

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bitmap = loadScaledBitmap(context, uri, maxDimension = 1024)
                if (bitmap != null) {
                    pendingBitmap = bitmap
                }
            }
        }
    }

    LaunchedEffect(uiState.messages.size, uiState.messages.lastOrNull()?.text) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    val sendCurrentMessage: () -> Unit = {
        val textToSend = inputText
        val bitmapToSend = pendingBitmap
        if (textToSend.isNotBlank() || bitmapToSend != null) {
            inputText = ""
            pendingBitmap = null
            chatViewModel.sendMessage(
                userText = textToSend,
                attachedBitmap = bitmapToSend,
                profile = profile,
                liveSarees = liveSarees
            )
        }
    }

    val liveTypeCounts = remember(liveSarees) {
        liveSarees.groupBy { it.resolvedProductType() }
            .entries
            .sortedByDescending { it.value.size }
            .map { it.key to it.value.size }
    }

    val boutiqueLocations = remember(liveSarees) {
        liveSarees
            .filter { it.hasSellerMapLocation() }
            .distinctBy { it.sellerId.ifBlank { it.sellerShopName } }
            .take(4)
    }

    val quickPresets = remember(isSeller, liveTypeCounts, uiState.selectedCurrency) {
        val topType = liveTypeCounts.firstOrNull()?.first ?: "Banarasi Silk"
        val fxCode = uiState.selectedCurrency.code
        if (isSeller) {
            listOf(
                ConciergeQuickPreset(
                    chipLabel = "Global Export Listing Copy",
                    prompt = "Write international luxury export titles and story-driven descriptions for my $topType sarees tailored to global diaspora collectors."
                ),
                ConciergeQuickPreset(
                    chipLabel = "Price for INR & $fxCode Buyers",
                    prompt = "Analyze my live catalog pricing in INR alongside indicative $fxCode positioning, and suggest premium diaspora value-adds like fall/pico or pre-pleating."
                ),
                ConciergeQuickPreset(
                    chipLabel = "International Care Card",
                    prompt = "Draft a ready-to-print international shipping & fabric care insert covering travel folding, humid climate wear, and zari storage."
                ),
                ConciergeQuickPreset(
                    chipLabel = "Audit Low-Stock Weaves",
                    prompt = "Audit which heritage weaves in my inventory are low on stock and prioritize restock order."
                )
            )
        } else {
            listOf(
                ConciergeQuickPreset(
                    chipLabel = "Black-Tie Gala & Pre-Pleated Drape",
                    prompt = "Curate a black-tie international gala look from live stock with pre-pleated or open-pallu draping tips and jewelry pairing."
                ),
                ConciergeQuickPreset(
                    chipLabel = "Tropical Destination Wedding",
                    prompt = "Recommend breathable luxury sarees in stock for a humid coastal destination wedding with INR & $fxCode estimates."
                ),
                ConciergeQuickPreset(
                    chipLabel = "Wrinkle-Free Carry-On Packing",
                    prompt = "How should I fold and pack pure silk and organza sarees with zari borders in a carry-on suitcase for an international flight?"
                ),
                ConciergeQuickPreset(
                    chipLabel = "Diaspora Diwali & Temple Gold",
                    prompt = "Suggest heritage $topType or Kanjeevaram options available now with classic blouse cuts and heritage gold pairings."
                )
            )
        }
    }

    val currencyTag = if (uiState.selectedCurrency == DisplayCurrency.INR) {
        "INR"
    } else {
        "INR + ${uiState.selectedCurrency.code}"
    }

    Column(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Minimal distraction-free concierge header (no inline chip row clutter)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isSeller) "Export Atelier AI" else "Couture Concierge",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = currencyTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = buildString {
                                append("${liveSarees.size} live weaves")
                                if (uiState.selectedMode == ConciergeMode.EXPRESS) {
                                    append(" • Express Match")
                                } else {
                                    append(" • ${liveTypeCounts.size} craft categories")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ConciergeTuneMenuButton(
                        selectedMode = uiState.selectedMode,
                        selectedCurrency = uiState.selectedCurrency,
                        enabled = !uiState.isGenerating,
                        onSelectMode = chatViewModel::selectMode,
                        onSelectCurrency = chatViewModel::selectCurrency
                    )
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = { chatViewModel.clearChat() },
                            enabled = !uiState.isGenerating,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("saree_chat_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Clear conversation"
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Scrollable conversation thread
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("saree_chat_thread"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.messages.isEmpty()) {
                item(key = "chat_welcome") {
                    ConciergeEditorialWelcome(
                        isSeller = isSeller,
                        selectedCurrency = uiState.selectedCurrency,
                        quickPresets = quickPresets,
                        liveTypeCounts = liveTypeCounts,
                        boutiqueLocations = boutiqueLocations,
                        onSendPrompt = { prompt ->
                            chatViewModel.sendMessage(
                                userText = prompt,
                                profile = profile,
                                liveSarees = liveSarees
                            )
                        },
                        onOpenBoutiqueMap = { saree ->
                            openGoogleMapsLocation(
                                context = context,
                                latitude = saree.sellerLatitude,
                                longitude = saree.sellerLongitude,
                                label = saree.sellerMapLocation.ifBlank { saree.sellerShopName }
                            )
                        }
                    )
                }
            } else {
                items(
                    items = uiState.messages,
                    key = { it.id }
                ) { message ->
                    val matchedSarees = remember(
                        message.text,
                        message.visualBreakdown,
                        message.isStreaming,
                        liveSarees,
                        onOpenSaree
                    ) {
                        if (onOpenSaree == null || message.isUser || message.isStreaming) {
                            emptyList()
                        } else {
                            findMentionedLiveSarees(message, liveSarees)
                        }
                    }
                    ChatMessageBubble(
                        message = message,
                        selectedCurrency = uiState.selectedCurrency,
                        matchedSarees = matchedSarees,
                        wishlistIds = wishlistIds,
                        onOpenSaree = onOpenSaree,
                        onToggleWishlist = onToggleWishlist
                    )
                }
            }

            if (uiState.errorMessage != null) {
                item(key = "chat_error") {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = uiState.errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            if (uiState.canRetry) {
                                TextButton(
                                    onClick = {
                                        chatViewModel.retryLastMessage(
                                            profile = profile,
                                            liveSarees = liveSarees
                                        )
                                    },
                                    modifier = Modifier.testTag("saree_chat_retry_button")
                                ) {
                                    Text("Retry")
                                }
                            }
                            TextButton(onClick = { chatViewModel.clearError() }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }

        // Pending photo preview chip
        pendingBitmap?.let { bitmap ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Attached saree photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = "Photo ready for weave & jewelry breakdown",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { pendingBitmap = null },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove attached photo"
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Bottom composer row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !uiState.isGenerating,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("saree_chat_photo_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = "Attach saree photo",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        text = if (isSeller) {
                            "Ask about global listings, care cards…"
                        } else {
                            "Ask about galas, draping, travel care…"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendCurrentMessage() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("saree_chat_input")
            )

            Surface(
                shape = CircleShape,
                color = if (!uiState.isGenerating && (inputText.isNotBlank() || pendingBitmap != null)) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                }
            ) {
                IconButton(
                    onClick = sendCurrentMessage,
                    enabled = !uiState.isGenerating && (inputText.isNotBlank() || pendingBitmap != null),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("saree_chat_send_button")
                ) {
                    if (uiState.isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = if (inputText.isNotBlank() || pendingBitmap != null) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: SareeChatMessage,
    selectedCurrency: DisplayCurrency,
    matchedSarees: List<SareeItem> = emptyList(),
    wishlistIds: Set<String> = emptySet(),
    onOpenSaree: ((SareeItem) -> Unit)? = null,
    onToggleWishlist: ((SareeItem, Boolean) -> Unit)? = null
) {
    val isUser = message.isUser
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!isUser && message.visualBreakdown != null) {
            SareeVisualBreakdownCard(breakdown = message.visualBreakdown)
        }

        Surface(
            color = if (isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 540.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message.attachedBitmap?.let { bitmap ->
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Uploaded saree photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 180.dp, height = 135.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                } else if (message.isStreaming) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Curating bespoke atelier notes…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (matchedSarees.isNotEmpty() && onOpenSaree != null) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(matchedSarees, key = { "chat_rec_${message.id}_${it.id}" }) { saree ->
                    ConciergeSareeRecommendationCard(
                        saree = saree,
                        selectedCurrency = selectedCurrency,
                        isWishlisted = saree.id in wishlistIds,
                        onOpenSaree = onOpenSaree,
                        onToggleWishlist = onToggleWishlist
                    )
                }
            }
        }
    }
}

private fun findMentionedLiveSarees(
    message: SareeChatMessage,
    liveSarees: List<SareeItem>
): List<SareeItem> {
    val searchCorpus = buildString {
        append(message.text)
        message.visualBreakdown?.let { vb ->
            append(" ")
            append(vb.weaveType)
            append(" ")
            append(vb.probableOrigin)
            append(" ")
            append(vb.colorPalette)
        }
    }
    if (searchCorpus.isBlank()) return emptyList()

    val byTitle = liveSarees.filter { saree ->
        saree.title.isNotBlank() && searchCorpus.contains(saree.title, ignoreCase = true)
    }
    if (byTitle.isNotEmpty()) return byTitle.take(3)

    val byProductType = liveSarees.filter { saree ->
        val type = saree.resolvedProductType()
        saree.stockCount > 0L && type.isNotBlank() && searchCorpus.contains(type, ignoreCase = true)
    }
    return byProductType.take(2)
}

private suspend fun loadScaledBitmap(
    context: Context,
    uri: Uri,
    maxDimension: Int
): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val original = BitmapFactory.decodeStream(stream) ?: return@use null
            val largest = max(original.width, original.height)
            if (largest <= maxDimension) {
                original
            } else {
                val scale = maxDimension.toFloat() / largest.toFloat()
                val targetW = (original.width * scale).toInt().coerceAtLeast(1)
                val targetH = (original.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(original, targetW, targetH, true)
            }
        }
    }.getOrNull()
}
