package com.esa.warungseblak.fcm

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.esa.warungseblak.R
import com.esa.warungseblak.WarungApp
import com.esa.warungseblak.data.model.ContractConstants
import com.esa.warungseblak.util.Formatters
import com.esa.warungseblak.util.OrderSpeaker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class StoreMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    private val announcedNewIds = mutableSetOf<String>()
    private val lastReminderMillis = mutableMapOf<String, Long>()
    private var hasSeededInitialOrders = false

    private val wibDateTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("Asia/Jakarta")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as? WarungApp
        if (app == null || !app.prefsManager.isLoggedIn() || !app.prefsManager.isStoreOpen()) {
            stopSelf()
            return START_NOT_STICKY
        }

        app.createMonitorNotificationChannel()
        val notification = NotificationCompat.Builder(this, WarungApp.CHANNEL_MONITOR_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Warung Seblak")
            .setContentText("Toko Buka - Memantau pesanan masuk")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                MONITOR_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(MONITOR_NOTIFICATION_ID, notification)
        }

        if (monitorJob?.isActive != true) {
            startMonitoringLoop(app)
        }
        return START_STICKY
    }

    private fun startMonitoringLoop(app: WarungApp) {
        monitorJob = serviceScope.launch {
            var pollCount = 0
            while (isActive) {
                if (!app.prefsManager.isLoggedIn() || !app.prefsManager.isStoreOpen()) {
                    stopSelf()
                    break
                }

                try {
                    val url = app.prefsManager.getApiUrl()
                    val pin = app.prefsManager.getPin()
                    if (url.isNotBlank() && pin.isNotBlank()) {
                        if (pollCount % 10 == 0) {
                            val settingsRes = app.apiClient.getAdminSettings(url, pin)
                            val serverOpen = settingsRes.getOrNull()?.is_open
                            if (serverOpen == "false") {
                                Log.i(TAG, "Server is_open=false; stopping StoreMonitorService")
                                app.prefsManager.setStoreOpen(false)
                                app.unsubscribeOrdersTopic()
                                androidx.work.WorkManager.getInstance(applicationContext).cancelAllWork()
                                stopSelf()
                                break
                            }
                        }
                        pollCount++

                        val today = Formatters.todayIsoDate()
                        val result = app.apiClient.getTransactions(url, pin, today, today)
                        result.onSuccess { list ->
                            val orderedList = list.sortedBy { it.created_at }
                            val nowMillis = System.currentTimeMillis()
                            val intervalMillis = app.prefsManager.getReminderIntervalMinutes() * 60_000L

                            if (!hasSeededInitialOrders) {
                                orderedList.forEach {
                                    announcedNewIds.add(it.trx_id)
                                    app.markOrderAnnouncedIfNew(it.trx_id)
                                }
                                hasSeededInitialOrders = true
                            } else {
                                orderedList.filter {
                                    it.trx_id !in announcedNewIds &&
                                        it.status.equals(ContractConstants.STATUS_MENUNGGU, ignoreCase = true)
                                }.forEach { tx ->
                                    announcedNewIds.add(tx.trx_id)
                                    lastReminderMillis[tx.trx_id] = nowMillis
                                    if (app.markOrderAnnouncedIfNew(tx.trx_id)) {
                                        val customer = tx.customer_name.ifBlank { "Pelanggan" }
                                        app.emitNewOrder(tx.trx_id)
                                        OrderMessagingService.notifyOrder(
                                            context = applicationContext,
                                            app = app,
                                            trxId = tx.trx_id,
                                            customerName = customer,
                                            orderType = tx.order_type,
                                            total = tx.total,
                                            itemsSummary = tx.items_summary
                                        )
                                        OrderSpeaker.speak(
                                            applicationContext,
                                            "Pesanan baru atas nama $customer"
                                        )
                                    }
                                }
                            }

                            // Check pending orders for reminder interval (FIFO: oldest first)
                            orderedList.filter {
                                it.status.equals(ContractConstants.STATUS_MENUNGGU, ignoreCase = true)
                            }.forEach { tx ->
                                val createdMillis = parseCreatedAtMillis(tx.created_at) ?: nowMillis
                                val refMillis = lastReminderMillis[tx.trx_id] ?: createdMillis
                                if (nowMillis - refMillis >= intervalMillis) {
                                    lastReminderMillis[tx.trx_id] = nowMillis
                                    val customer = tx.customer_name.ifBlank { "Pelanggan" }
                                    OrderSpeaker.speak(
                                        applicationContext,
                                        "Pesanan atas nama $customer belum diproses"
                                    )
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Monitor poll error: ${e.message}")
                }

                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun parseCreatedAtMillis(createdAt: String): Long? {
        return try {
            wibDateTimeFormat.parse(createdAt.trim())?.time
        } catch (_: Exception) {
            null
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "StoreMonitorService"
        private const val MONITOR_NOTIFICATION_ID = 9001
        private const val POLL_INTERVAL_MS = 30_000L
    }
}
