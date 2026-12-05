package com.esa.warungseblak.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.esa.warungseblak.data.model.ContractConstants
import com.esa.warungseblak.data.model.TransactionItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object Formatters {
    private val indonesiaLocale = Locale.Builder().setLanguage("in").setRegion("ID").build()
    private val wibTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = wibTimeZone
    }
    private val gson = Gson()

    fun formatRupiah(amount: Int): String {
        val formatter = NumberFormat.getNumberInstance(indonesiaLocale)
        return "Rp ${formatter.format(amount)}"
    }

    fun todayIsoDate(): String {
        val cal = Calendar.getInstance(wibTimeZone)
        return isoDateFormat.format(cal.time)
    }

    fun daysAgoIsoDate(days: Int): String {
        val cal = Calendar.getInstance(wibTimeZone)
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return isoDateFormat.format(cal.time)
    }

    fun firstDayOfMonthIsoDate(): String {
        val cal = Calendar.getInstance(wibTimeZone)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return isoDateFormat.format(cal.time)
    }

    fun epochMillisToIsoDate(millis: Long): String {
        val utcFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return utcFormat.format(java.util.Date(millis))
    }

    fun parseItemsJson(itemsJson: String): List<TransactionItem> {
        return try {
            val type = object : TypeToken<List<TransactionItem>>() {}.type
            gson.fromJson<List<TransactionItem>>(itemsJson, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun formatWaNumber62(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62${digits.drop(1)}"
            digits.isNotBlank() -> "62$digits"
            else -> ""
        }
    }

    fun openWhatsAppConfirmation(
        context: Context,
        customerWa: String,
        customerName: String,
        trxId: String,
        total: Int,
        status: String = ContractConstants.STATUS_MENUNGGU,
        orderType: String = "Dine-in"
    ) {
        val wa62 = formatWaNumber62(customerWa)
        if (wa62.isBlank()) return
        val name = customerName.ifBlank { "Kak" }
        val totalText = formatRupiah(total)
        val message = when (status) {
            ContractConstants.STATUS_MENUNGGU ->
                "Halo Kak $name, konfirmasi pesanan Warung Seblak ($trxId) sejumlah $totalText. Apakah pesanan siap diproses?"
            ContractConstants.STATUS_DIPROSES ->
                "Halo Kak $name, pesanan Warung Seblak ($trxId) sejumlah $totalText sedang diproses."
            ContractConstants.STATUS_SELESAI ->
                if (orderType.equals("Delivery", ignoreCase = true)) {
                    "Halo Kak $name, pesanan Warung Seblak ($trxId) sejumlah $totalText sudah selesai dan siap diantarkan."
                } else {
                    "Halo Kak $name, pesanan Warung Seblak ($trxId) sejumlah $totalText sudah siap."
                }
            else ->
                "Halo Kak $name, informasi pesanan Warung Seblak ($trxId) sejumlah $totalText."
        }
        val url = "https://wa.me/$wa62?text=${Uri.encode(message)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}
