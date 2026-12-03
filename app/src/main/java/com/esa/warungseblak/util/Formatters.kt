package com.esa.warungseblak.util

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
}
