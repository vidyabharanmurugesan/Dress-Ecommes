package com.example.data.whatsapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.example.data.model.OrderStatus
import com.example.data.model.SareeItem
import com.example.data.model.SareeOrder
import java.text.NumberFormat
import java.util.Locale

/**
 * Normalizes a phone number for WhatsApp `wa.me` links.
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

/**
 * Resolves the best available WhatsApp phone number from prioritized candidates,
 * preferring the first candidate that normalizes cleanly to a valid WhatsApp number.
 */
fun resolveSellerWhatsAppPhone(vararg candidates: String): String {
    val valid = candidates.firstOrNull { normalizeWhatsAppNumber(it) != null }
    return valid?.trim() ?: candidates.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
}

fun formatReadablePhone(rawPhone: String): String {
    val clean = rawPhone.trim()
    if (clean.isEmpty()) return ""
    return clean
}

private fun formatWhatsAppInr(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
    return "₹${formatter.format(amount)}"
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
    return "$greeting I'm interested in your $typeLabel saree \"${saree.title}\" (${formatWhatsAppInr(saree.price)}) on Saree Bazaar. Is it available for dispatch?"
}

fun buildAutoBuyerOrderWhatsAppMessage(
    orderNumber: String,
    saree: SareeItem,
    quantity: Long,
    totalAmount: Long,
    buyerName: String,
    buyerPhone: String,
    buyerEmail: String,
    deliveryAddress: String,
    deliveryCity: String,
    buyerNote: String = ""
): String {
    val shop = saree.sellerShopName.ifBlank { "Boutique Seller" }
    val weaveLine = listOf(saree.resolvedProductType(), saree.colorName.trim(), saree.weaveOrigin.trim())
        .filter { it.isNotBlank() }
        .joinToString(" • ")

    return buildString {
        appendLine("Namaste $shop!")
        appendLine("I just placed a new order on Saree Bazaar:")
        appendLine()
        appendLine("Order ID: $orderNumber")
        appendLine("Saree: ${saree.title}")
        if (weaveLine.isNotBlank()) {
            appendLine("Details: $weaveLine")
        }
        appendLine("Quantity: $quantity pc${if (quantity > 1L) "s" else ""} × ${formatWhatsAppInr(saree.price)}")
        appendLine("Total Amount: ${formatWhatsAppInr(totalAmount)}")
        appendLine()
        appendLine("Buyer: ${buyerName.trim()}")
        appendLine("Phone: ${buyerPhone.trim()}")
        if (buyerEmail.isNotBlank()) {
            appendLine("Email: ${buyerEmail.trim()}")
        }
        appendLine("Deliver To: ${deliveryAddress.trim()}, ${deliveryCity.trim()}")
        if (buyerNote.isNotBlank()) {
            appendLine("Note for Seller: ${buyerNote.trim()}")
        }
        appendLine()
        append("Please confirm stock & share dispatch updates.")
    }
}

fun buildOrderWhatsAppInquiry(order: SareeOrder): String {
    val shop = order.sellerShopName.ifBlank { "Seller" }
    return "Namaste $shop! Following up on my Saree Bazaar order ${order.orderNumber} for \"${order.sareeTitle}\" (${order.quantity} pc, status: ${order.resolvedStatus().displayLabel})."
}

fun buildSellerOrderUpdateWhatsAppMessage(
    order: SareeOrder,
    status: OrderStatus = order.resolvedStatus(),
    customNote: String = order.sellerNote
): String {
    val shop = order.sellerShopName.ifBlank { "Our Saree Boutique" }
    val buyer = order.buyerName.trim().ifBlank { "Valued Patron" }
    val cleanNote = customNote.trim()

    return buildString {
        when (status) {
            OrderStatus.PENDING -> appendLine("Namaste $buyer! Thank you for your Saree Bazaar order ${order.orderNumber} with $shop.")
            OrderStatus.CONFIRMED -> appendLine("Namaste $buyer! Great news — your Saree Bazaar order ${order.orderNumber} with $shop is CONFIRMED and reserved for packing.")
            OrderStatus.DISPATCHED -> appendLine("Namaste $buyer! Your Saree Bazaar order ${order.orderNumber} from $shop has been DISPATCHED toward ${order.deliveryCity}.")
            OrderStatus.DELIVERED -> appendLine("Namaste $buyer! Your Saree Bazaar order ${order.orderNumber} from $shop is marked DELIVERED. Thank you for draping heritage with us!")
            OrderStatus.CANCELLED -> appendLine("Namaste $buyer, update regarding your Saree Bazaar order ${order.orderNumber} with $shop: this order has been cancelled.")
        }
        appendLine()
        appendLine("Saree: ${order.sareeTitle}")
        appendLine("Qty & Total: ${order.quantity} pc${if (order.quantity > 1L) "s" else ""} • ${formatWhatsAppInr(order.totalAmount)}")
        if (cleanNote.isNotBlank()) {
            appendLine("Boutique Note: $cleanNote")
        }
        append("Reply here anytime for tailoring, courier tracking, or drape care assistance.")
    }
}

fun openWhatsAppChat(
    context: Context,
    rawPhone: String,
    message: String
): Result<Unit> {
    val digits = normalizeWhatsAppNumber(rawPhone)
        ?: return Result.failure(
            IllegalStateException("Valid WhatsApp phone number is not linked yet.")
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
            IllegalStateException("Install WhatsApp or a web browser to send the WhatsApp message.")
        )
    }
}
