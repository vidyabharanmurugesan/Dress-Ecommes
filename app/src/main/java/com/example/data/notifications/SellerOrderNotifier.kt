package com.example.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.SareeOrder
import java.text.NumberFormat
import java.util.Locale

object SellerOrderNotifier {
    const val CHANNEL_ID = "seller_incoming_orders"
    const val EXTRA_OPEN_SELLER_ORDERS = "extra_open_seller_orders"

    private const val TAG = "SellerOrderNotifier"
    private const val SUMMARY_NOTIFICATION_ID = 4100

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Incoming Saree Orders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Real-time alerts when Buyers place new saree orders in your boutique."
                    enableVibration(true)
                    setShowBadge(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun notifyNewOrders(context: Context, newOrders: List<SareeOrder>): Boolean {
        if (newOrders.isEmpty()) return false
        ensureChannel(context)
        if (!hasNotificationPermission(context)) {
            return false
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_SELLER_ORDERS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            SUMMARY_NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))
        val title: String
        val body: String
        if (newOrders.size == 1) {
            val order = newOrders.first()
            val formattedTotal = "₹${formatter.format(order.totalAmount)}"
            title = "New Order ${order.orderNumber} Received!"
            body = "${order.buyerName} ordered ${order.sareeTitle} (${order.quantity} pcs) • $formattedTotal"
        } else {
            val totalPieces = newOrders.sumOf { it.quantity }
            val totalAmount = "₹${formatter.format(newOrders.sumOf { it.totalAmount })}"
            title = "${newOrders.size} New Saree Orders Received!"
            body = "$totalPieces pieces totaling $totalAmount. Tap to review and confirm stock."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_order)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setNumber(newOrders.size)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            val notificationId = if (newOrders.size == 1) {
                SUMMARY_NOTIFICATION_ID + (newOrders.first().id.hashCode() and 0x0FFF)
            } else {
                SUMMARY_NOTIFICATION_ID
            }
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "Unable to post local order notification without permission", e)
            false
        }
    }
}
