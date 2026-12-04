package com.example.data.whatsapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.example.data.model.SareeItem
import com.example.data.model.SareeOrder

/**
 * Normalizes a seller phone number for WhatsApp `wa.me` links.
 * Strips formatting characters, strips leading `00`, and prepends India (`91`)
 * for standard 10-digit Indian mobile numbers (or 11-digit `0` + 10-digit numbers).
 */
fun normalizeWhatsAppNumber(rawPhone: String): String? {
    var digits = rawPhone.trim().filter(Char::isDigit)
    if (digits.startsWith("00") && digits.length > 10) {
        digits = digits.drop(2)
    }
    if (digits.length == 11 && digits.startsWith("0")) {
        digits = "91${digits.drop(1)}"
    } else if (digits.length == 10 && digits.first() in '6'..'9') {
        digits = "91$digits"
    }
    return digits.takeIf { it.length in 7..15 }
}

fun formatReadablePhone(rawPhone: String): String {
    val clean = rawPhone.trim()
    if (clean.isEmpty()) return ""
    return clean
}

fun buildSareeWhatsAppInquiry(
    saree: SareeItem,
    buyerName: String = ""
): String {
    val shop = saree.sellerShopName.ifBlank { "Seller" }
    val greeting = if (buyerName.isNotBlank()) {
        "Namaste $shop, this is ${buyerName.trim()}!"
    } else {
        "Namaste $shop!"
    }
    val typeLabel = saree.resolvedProductType()
    return "$greeting I'm interested in your $typeLabel saree \"${saree.title}\" (₹${saree.price}) on Saree Bazaar. Is it available for dispatch?"
}

fun buildOrderWhatsAppInquiry(order: SareeOrder): String {
    val shop = order.sellerShopName.ifBlank { "Seller" }
    return "Namaste $shop! Following up on my Saree Bazaar order ${order.orderNumber} for \"${order.sareeTitle}\" (${order.quantity} pc, status: ${order.resolvedStatus().displayLabel})."
}

fun openWhatsAppChat(
    context: Context,
    rawPhone: String,
    message: String
): Result<Unit> {
    val digits = normalizeWhatsAppNumber(rawPhone)
        ?: return Result.failure(
            IllegalStateException("Seller hasn't linked a valid WhatsApp phone number yet.")
        )

    val url = "https://wa.me/$digits?text=${Uri.encode(message)}".toUri()
    val packageCandidates = listOf("com.whatsapp", "com.whatsapp.w4b")

    for (pkg in packageCandidates) {
        val targetedIntent = Intent(Intent.ACTION_VIEW, url).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(targetedIntent)
            return Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            // Try next WhatsApp package or fallback to browser/chooser
        }
    }

    val genericIntent = Intent(Intent.ACTION_VIEW, url).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(genericIntent)
        Result.success(Unit)
    } catch (_: ActivityNotFoundException) {
        Result.failure(
            IllegalStateException("Install WhatsApp or a web browser to message the seller.")
        )
    }
}
