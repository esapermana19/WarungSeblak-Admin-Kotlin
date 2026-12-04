package com.esa.warungseblak.fcm

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.esa.warungseblak.MainActivity
import com.esa.warungseblak.R
import com.esa.warungseblak.WarungApp
import com.esa.warungseblak.util.Formatters
import com.esa.warungseblak.util.OrderSpeaker
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.util.concurrent.TimeUnit

class OrderMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "FCM token refreshed: $token")
        val app = application as? WarungApp
        if (app != null && app.prefsManager.isLoggedIn() && app.prefsManager.isStoreOpen()) {
            app.subscribeOrdersTopic()
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val data = remoteMessage.data
        Log.i(TAG, "onMessageReceived from=${remoteMessage.from} data=$data")

        val type = data["type"]
        if (type != "NEW_ORDER" && type != "ORDER_UPDATED") return

        val trxId = data["trx_id"].orEmpty()
        val customerName = data["customer_name"].orEmpty().ifBlank { "Pelanggan" }
        val orderType = data["order_type"].orEmpty().ifBlank { "Pesanan" }
        val totalInt = data["total"]?.toIntOrNull() ?: 0
        val itemsSummary = data["items_summary"].orEmpty()

        val app = application as? WarungApp
        if (app != null && !app.prefsManager.isStoreOpen()) {
            Log.i(TAG, "Store is closed; ignoring FCM notification and reminder")
            return
        }

        app?.emitNewOrder(trxId)

        if (type == "ORDER_UPDATED") {
            OrderSpeaker.speak(
                applicationContext,
                "Tambahan menu untuk pesanan atas nama $customerName"
            )
            notifyOrder(
                context = this,
                app = app,
                trxId = trxId,
                customerName = customerName,
                orderType = orderType,
                total = totalInt,
                itemsSummary = itemsSummary,
                customTitle = "Tambahan Menu - $customerName"
            )
            return
        }

        val shouldAnnounce = app?.markOrderAnnouncedIfNew(trxId) ?: true
        if (shouldAnnounce) {
            OrderSpeaker.speak(applicationContext, "Pesanan baru atas nama $customerName")
        }
        showOrderNotification(
            app = app,
            trxId = trxId,
            customerName = customerName,
            orderType = orderType,
            total = totalInt,
            itemsSummary = itemsSummary
        )

        if (trxId.isNotBlank()) {
            val reminderRequest = OneTimeWorkRequestBuilder<OrderReminderWorker>()
                .addTag(OrderReminderWorker.TAG_ORDER_REMINDER)
                .setInitialDelay(1, TimeUnit.MINUTES)
                .setInputData(
                    workDataOf(
                        EXTRA_TRX_ID to trxId,
                        "customer_name" to customerName,
                        "order_type" to orderType,
                        "total" to totalInt,
                        "items_summary" to itemsSummary
                    )
                )
                .build()
            WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                "reminder_$trxId",
                ExistingWorkPolicy.REPLACE,
                reminderRequest
            )
        }
    }

    private fun showOrderNotification(
        app: WarungApp?,
        trxId: String,
        customerName: String,
        orderType: String,
        total: Int,
        itemsSummary: String
    ) {
        notifyOrder(
            context = this,
            app = app,
            trxId = trxId,
            customerName = customerName,
            orderType = orderType,
            total = total,
            itemsSummary = itemsSummary
        )
    }

    companion object {
        private const val TAG = "FCM"
        const val EXTRA_TRX_ID = "trx_id"

        fun notifyOrder(
            context: android.content.Context,
            app: WarungApp?,
            trxId: String,
            customerName: String,
            orderType: String,
            total: Int,
            itemsSummary: String,
            customTitle: String? = null
        ) {
            app?.createOrdersNotificationChannel()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    Log.w(TAG, "POST_NOTIFICATIONS permission not granted; skipping notification")
                    return
                }
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TRX_ID, trxId)
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                trxId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val contentText = buildString {
                append(orderType)
                append(" \u2022 ")
                append(Formatters.formatRupiah(total))
                if (itemsSummary.isNotBlank()) {
                    append(" \u2022 ")
                    append(itemsSummary)
                }
            }

            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val notification = NotificationCompat.Builder(context, WarungApp.CHANNEL_ORDERS_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(customTitle ?: "Pesanan Baru - $customerName")
                .setContentText(contentText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSound(soundUri)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            val notificationId = if (trxId.isNotBlank()) trxId.hashCode() else System.currentTimeMillis().toInt()
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            Log.i(TAG, "Notification posted for trx_id=$trxId (id=$notificationId)")
        }
    }
}
