package com.esa.warungseblak.fcm

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.esa.warungseblak.WarungApp

class OrderReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? WarungApp ?: return Result.success()
        if (!app.prefsManager.isStoreOpen()) {
            return Result.success()
        }

        val trxId = inputData.getString(OrderMessagingService.EXTRA_TRX_ID).orEmpty()
        if (trxId.isBlank()) return Result.success()

        val customerName = inputData.getString("customer_name").orEmpty().ifBlank { "Pelanggan" }
        val orderType = inputData.getString("order_type").orEmpty().ifBlank { "Pesanan" }
        val total = inputData.getInt("total", 0)
        val itemsSummary = inputData.getString("items_summary").orEmpty()

        OrderMessagingService.notifyOrder(
            context = applicationContext,
            app = app,
            trxId = trxId,
            customerName = "$customerName (Pengingat)",
            orderType = orderType,
            total = total,
            itemsSummary = itemsSummary
        )
        return Result.success()
    }

    companion object {
        const val TAG_ORDER_REMINDER = "order_reminder"
    }
}
