package com.esa.warungseblak

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.esa.warungseblak.data.local.PrefsManager
import com.esa.warungseblak.data.model.ContractConstants
import com.esa.warungseblak.data.remote.AppsScriptClient
import com.esa.warungseblak.fcm.StoreMonitorService
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class WarungApp : Application() {

    lateinit var prefsManager: PrefsManager
        private set

    lateinit var apiClient: AppsScriptClient
        private set

    private val _newOrderEvents = MutableSharedFlow<String>(
        replay = 0,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val newOrderEvents: SharedFlow<String> = _newOrderEvents.asSharedFlow()

    private val _fcmStatus = MutableStateFlow("Menghubungkan FCM...")
    val fcmStatus: StateFlow<String> = _fcmStatus.asStateFlow()

    private val announcedOrderIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun markOrderAnnouncedIfNew(trxId: String): Boolean {
        if (trxId.isBlank()) return true
        return announcedOrderIds.add(trxId)
    }

    override fun onCreate() {
        super.onCreate()
        prefsManager = PrefsManager(this)
        apiClient = AppsScriptClient()
        createOrdersNotificationChannel()
        createMonitorNotificationChannel()
    }

    fun emitNewOrder(trxId: String) {
        val emitted = _newOrderEvents.tryEmit(trxId)
        Log.i(TAG, "emitNewOrder($trxId) -> $emitted")
    }

    fun subscribeOrdersTopic() {
        try {
            Firebase.messaging.subscribeToTopic(ContractConstants.FCM_TOPIC_ORDERS)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        _fcmStatus.value = "Aktif (Topic: ${ContractConstants.FCM_TOPIC_ORDERS})"
                        Log.i(TAG, "Subscribed to FCM topic: ${ContractConstants.FCM_TOPIC_ORDERS}")
                    } else {
                        val msg = task.exception?.message ?: "Unknown error"
                        _fcmStatus.value = "Gagal subscribe: $msg"
                        Log.e(
                            TAG,
                            "Failed to subscribe FCM topic: ${ContractConstants.FCM_TOPIC_ORDERS}",
                            task.exception
                        )
                    }
                }
        } catch (e: Exception) {
            _fcmStatus.value = "Error FCM: ${e.message}"
            Log.e(TAG, "subscribeOrdersTopic exception", e)
        }
    }

    fun unsubscribeOrdersTopic() {
        try {
            Firebase.messaging.unsubscribeFromTopic(ContractConstants.FCM_TOPIC_ORDERS)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Log.i(TAG, "Unsubscribed from FCM topic: ${ContractConstants.FCM_TOPIC_ORDERS}")
                    } else {
                        Log.e(
                            TAG,
                            "Failed to unsubscribe FCM topic: ${ContractConstants.FCM_TOPIC_ORDERS}",
                            task.exception
                        )
                    }
                }
        } catch (e: Exception) {
            Log.e(TAG, "unsubscribeOrdersTopic exception", e)
        }
    }

    fun startStoreMonitorService() {
        try {
            val intent = Intent(this, StoreMonitorService::class.java)
            ContextCompat.startForegroundService(this, intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start StoreMonitorService", e)
        }
    }

    fun stopStoreMonitorService() {
        try {
            stopService(Intent(this, StoreMonitorService::class.java))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop StoreMonitorService", e)
        }
    }

    fun createMonitorNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_MONITOR_ID,
                "Pemantau Toko Buka",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menjaga pemantauan pesanan tetap aktif saat toko buka"
                setSound(null, null)
                enableVibration(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun createOrdersNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ORDERS_ID,
                "Pesanan Masuk",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi instan saat ada pesanan baru dari pelanggan"
                enableVibration(true)
                setSound(soundUri, audioAttributes)
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val TAG = "FCM"
        const val CHANNEL_ORDERS_ID = "orders_channel_v2"
        const val CHANNEL_MONITOR_ID = "monitor_channel"
    }
}
