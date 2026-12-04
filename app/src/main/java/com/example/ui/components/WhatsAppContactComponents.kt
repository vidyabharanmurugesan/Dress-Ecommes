package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
                        color = if (hasValidPhone) Color(0xFF0A4D44) else MaterialTheme.colorScheme.onSurface,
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
                            Color(0xFF1F5E54)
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
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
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
