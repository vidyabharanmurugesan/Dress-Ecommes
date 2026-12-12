package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.whatsapp.normalizeWhatsAppNumber
import com.example.data.whatsapp.openWhatsAppChat

private val WhatsAppGreen = Color(0xFF128C7E)
private val WhatsAppDarkText = Color(0xFF0A4D44)
private val WhatsAppSubtleText = Color(0xFF1F5E54)
private val WhatsAppContainerLight = Color(0xFFE7F7EE)
private val WhatsAppBorderLight = Color(0xFF8FD3B0)

@Composable
fun WhatsAppSellerBannerCard(
    shopName: String,
    sellerPhone: String,
    prefilledMessage: String,
    modifier: Modifier = Modifier,
    subtitle: String = "Ask about weave, zari details, blouse tailoring, or dispatch time.",
    onFeedback: ((String) -> Unit)? = null,
    testTag: String = "whatsapp_seller_card"
) {
    val context = LocalContext.current
    val hasValidPhone = normalizeWhatsAppNumber(sellerPhone) != null
    val resolvedShop = shopName.ifBlank { "Boutique Seller" }

    val handleLaunch = {
        val result = openWhatsAppChat(
            context = context,
            rawPhone = sellerPhone,
            message = prefilledMessage
        )
        result.onFailure { err ->
            val msg = err.localizedMessage ?: "Unable to open WhatsApp."
            if (onFeedback != null) {
                onFeedback(msg)
            } else {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (hasValidPhone) {
                WhatsAppContainerLight
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasValidPhone) WhatsAppBorderLight else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = { handleLaunch() })
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = if (hasValidPhone) WhatsAppGreen else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = if (hasValidPhone) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Chat with $resolvedShop on WhatsApp",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (hasValidPhone) WhatsAppDarkText else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (hasValidPhone) {
                            "${sellerPhone.trim()} • $subtitle"
                        } else {
                            "Seller has not added a WhatsApp phone number to this listing yet."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasValidPhone) {
                            WhatsAppSubtleText
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (hasValidPhone) {
                Button(
                    onClick = { handleLaunch() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White
                    ),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("${testTag}_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Message Seller on WhatsApp",
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AutoWhatsAppSellerToggleCard(
    shopName: String,
    sellerPhone: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "auto_whatsapp_checkout_card"
) {
    val hasValidPhone = normalizeWhatsAppNumber(sellerPhone) != null
    val resolvedShop = shopName.ifBlank { "Seller" }

    Surface(
        color = if (hasValidPhone && checked) WhatsAppContainerLight else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasValidPhone && checked) WhatsAppBorderLight else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = if (hasValidPhone && checked) WhatsAppGreen else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = null,
                    tint = if (hasValidPhone && checked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Auto-send Order to Seller WhatsApp",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (hasValidPhone && checked) WhatsAppDarkText else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (hasValidPhone) {
                        "Automatically notifies $resolvedShop (${sellerPhone.trim()}) with your order invoice & delivery address."
                    } else {
                        "$resolvedShop hasn't linked a WhatsApp number yet — you can still copy your order message after checkout."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasValidPhone && checked) {
                        WhatsAppSubtleText
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Switch(
                checked = hasValidPhone && checked,
                onCheckedChange = onCheckedChange,
                enabled = hasValidPhone,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = WhatsAppGreen
                ),
                modifier = Modifier.testTag("${testTag}_switch")
            )
        }
    }
}

@Composable
fun OrderPlacedWhatsAppDialog(
    orderNumber: String,
    sareeTitle: String,
    shopName: String,
    sellerPhone: String,
    whatsAppMessage: String,
    autoLaunchAttempted: Boolean,
    launchErrorMessage: String?,
    onViewOrderHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hasValidPhone = normalizeWhatsAppNumber(sellerPhone) != null
    val resolvedShop = shopName.ifBlank { "Boutique Seller" }

    val copyMessageToClipboard = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Saree Bazaar Order $orderNumber", whatsAppMessage))
        Toast.makeText(context, "Order message copied for WhatsApp", Toast.LENGTH_SHORT).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasValidPhone) WhatsAppContainerLight else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = if (hasValidPhone) WhatsAppGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Order $orderNumber Placed",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$sareeTitle • $resolvedShop",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = when {
                        !hasValidPhone -> MaterialTheme.colorScheme.surfaceContainerLow
                        launchErrorMessage != null -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                        else -> WhatsAppContainerLight
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = when {
                            !hasValidPhone -> MaterialTheme.colorScheme.outlineVariant
                            launchErrorMessage != null -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            else -> WhatsAppBorderLight
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (launchErrorMessage != null) {
                                Icons.Filled.WarningAmber
                            } else {
                                Icons.AutoMirrored.Filled.Chat
                            },
                            contentDescription = null,
                            tint = when {
                                !hasValidPhone -> MaterialTheme.colorScheme.onSurfaceVariant
                                launchErrorMessage != null -> MaterialTheme.colorScheme.error
                                else -> WhatsAppGreen
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = when {
                                !hasValidPhone ->
                                    "$resolvedShop has not added a WhatsApp number yet. Your order is live in Order History."
                                launchErrorMessage != null ->
                                    "$launchErrorMessage You can copy your itemized order message below and share it directly."
                                autoLaunchAttempted ->
                                    "WhatsApp was opened automatically with your itemized order message for $resolvedShop (${sellerPhone.trim()})."
                                else ->
                                    "Ready to send your itemized order summary to $resolvedShop (${sellerPhone.trim()}) on WhatsApp."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                !hasValidPhone -> MaterialTheme.colorScheme.onSurfaceVariant
                                launchErrorMessage != null -> MaterialTheme.colorScheme.onErrorContainer
                                else -> WhatsAppDarkText
                            }
                        )
                    }
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Seller WhatsApp Order Summary",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = whatsAppMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (hasValidPhone) {
                    Button(
                        onClick = {
                            openWhatsAppChat(
                                context = context,
                                rawPhone = sellerPhone,
                                message = whatsAppMessage
                            ).onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.localizedMessage ?: "Unable to open WhatsApp.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("order_placed_resend_whatsapp_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (autoLaunchAttempted && launchErrorMessage == null) {
                                "Open Seller WhatsApp Again"
                            } else {
                                "Send Order to Seller WhatsApp"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedButton(
                    onClick = copyMessageToClipboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("order_placed_copy_message_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy Order Message")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onViewOrderHistory,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("order_placed_view_history_button")
            ) {
                Text("View Order History")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Continue Shopping")
            }
        }
    )
}

@Composable
fun WhatsAppCompactButton(
    sellerPhone: String,
    prefilledMessage: String,
    modifier: Modifier = Modifier,
    label: String = "WhatsApp",
    onFeedback: ((String) -> Unit)? = null,
    testTag: String = "whatsapp_compact_button"
) {
    val context = LocalContext.current
    val hasValidPhone = normalizeWhatsAppNumber(sellerPhone) != null
    if (!hasValidPhone) return

    OutlinedButton(
        onClick = {
            openWhatsAppChat(
                context = context,
                rawPhone = sellerPhone,
                message = prefilledMessage
            ).onFailure { err ->
                val msg = err.localizedMessage ?: "Unable to open WhatsApp."
                if (onFeedback != null) {
                    onFeedback(msg)
                } else {
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        },
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = WhatsAppGreen
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Chat,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WhatsAppQuickIconButton(
    sellerPhone: String,
    prefilledMessage: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onFeedback: ((String) -> Unit)? = null,
    testTag: String = "whatsapp_icon_button"
) {
    val context = LocalContext.current
    val hasValidPhone = normalizeWhatsAppNumber(sellerPhone) != null
    if (!hasValidPhone) return

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhatsAppContainerLight,
        border = BorderStroke(1.dp, WhatsAppBorderLight),
        modifier = modifier
    ) {
        IconButton(
            onClick = {
                openWhatsAppChat(
                    context = context,
                    rawPhone = sellerPhone,
                    message = prefilledMessage
                ).onFailure { err ->
                    val msg = err.localizedMessage ?: "Unable to open WhatsApp."
                    if (onFeedback != null) {
                        onFeedback(msg)
                    } else {
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Chat,
                contentDescription = contentDescription,
                tint = WhatsAppGreen,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
