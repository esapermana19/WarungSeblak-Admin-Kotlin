package com.esa.warungseblak.data.remote

import com.esa.warungseblak.data.model.ApiResponse
import com.esa.warungseblak.data.model.CreateOrderRequest
import com.esa.warungseblak.data.model.CreateOrderResult
import com.esa.warungseblak.data.model.MenuItem
import com.esa.warungseblak.data.model.OrderStatusData
import com.esa.warungseblak.data.model.ReportData
import com.esa.warungseblak.data.model.SaveMenuItemPayload
import com.esa.warungseblak.data.model.StoreSettings
import com.esa.warungseblak.data.model.Transaction
import com.esa.warungseblak.data.model.VerifyPinData
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.lang.reflect.Type
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class AppsScriptClient {

    private val gson = Gson()
    private val textPlainMediaType = "text/plain; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun verifyPin(baseUrl: String, pin: String): Result<Boolean> {
        val type = object : TypeToken<ApiResponse<VerifyPinData>>() {}.type
        return executeGet<VerifyPinData>(
            baseUrl = baseUrl,
            params = mapOf("action" to "verifyPin", "pin" to pin),
            responseType = type
        ).map { it.valid }
    }

    suspend fun getMenu(baseUrl: String, pin: String): Result<List<MenuItem>> {
        val type = object : TypeToken<ApiResponse<List<MenuItem>>>() {}.type
        return executeGet(
            baseUrl = baseUrl,
            params = mapOf("action" to "getMenu", "pin" to pin),
            responseType = type
        )
    }

    suspend fun getTransactions(
        baseUrl: String,
        pin: String,
        startDate: String,
        endDate: String
    ): Result<List<Transaction>> {
        val type = object : TypeToken<ApiResponse<List<Transaction>>>() {}.type
        return executeGet(
            baseUrl = baseUrl,
            params = mapOf(
                "action" to "getTransactions",
                "pin" to pin,
                "start_date" to startDate,
                "end_date" to endDate
            ),
            responseType = type
        )
    }

    suspend fun getReport(
        baseUrl: String,
        pin: String,
        startDate: String,
        endDate: String
    ): Result<ReportData> {
        val type = object : TypeToken<ApiResponse<ReportData>>() {}.type
        return executeGet(
            baseUrl = baseUrl,
            params = mapOf(
                "action" to "getReport",
                "pin" to pin,
                "start_date" to startDate,
                "end_date" to endDate
            ),
            responseType = type
        )
    }

    suspend fun getAdminSettings(baseUrl: String, pin: String): Result<StoreSettings> {
        val type = object : TypeToken<ApiResponse<StoreSettings>>() {}.type
        return executeGet(
            baseUrl = baseUrl,
            params = mapOf("action" to "getAdminSettings", "pin" to pin),
            responseType = type
        )
    }

    suspend fun getOrderStatus(baseUrl: String, trxId: String): Result<OrderStatusData> {
        val type = object : TypeToken<ApiResponse<OrderStatusData>>() {}.type
        return executeGet(
            baseUrl = baseUrl,
            params = mapOf("action" to "getOrderStatus", "trx_id" to trxId),
            responseType = type
        )
    }

    suspend fun createOrder(
        baseUrl: String,
        orderRequest: CreateOrderRequest
    ): Result<CreateOrderResult> {
        val type = object : TypeToken<ApiResponse<CreateOrderResult>>() {}.type
        return executePost(baseUrl, orderRequest, type)
    }

    suspend fun updateOrderStatus(
        baseUrl: String,
        pin: String,
        trxId: String,
        status: String
    ): Result<Unit> {
        val payload = mapOf(
            "action" to "updateOrderStatus",
            "pin" to pin,
            "trx_id" to trxId,
            "status" to status
        )
        val type = object : TypeToken<ApiResponse<Any>>() {}.type
        return executePost<Any>(baseUrl, payload, type).map { }
    }

    suspend fun saveMenu(
        baseUrl: String,
        pin: String,
        item: SaveMenuItemPayload
    ): Result<MenuItem> {
        val payload = mapOf(
            "action" to "saveMenu",
            "pin" to pin,
            "item" to item
        )
        val type = object : TypeToken<ApiResponse<MenuItem>>() {}.type
        return executePost(baseUrl, payload, type)
    }

    suspend fun toggleMenuStatus(
        baseUrl: String,
        pin: String,
        id: String,
        status: String
    ): Result<Unit> {
        val payload = mapOf(
            "action" to "toggleMenuStatus",
            "pin" to pin,
            "id" to id,
            "status" to status
        )
        val type = object : TypeToken<ApiResponse<Any>>() {}.type
        return executePost<Any>(baseUrl, payload, type).map { }
    }

    suspend fun deleteMenu(
        baseUrl: String,
        pin: String,
        id: String
    ): Result<Unit> {
        val payload = mapOf(
            "action" to "deleteMenu",
            "pin" to pin,
            "id" to id
        )
        val type = object : TypeToken<ApiResponse<Any>>() {}.type
        return executePost<Any>(baseUrl, payload, type).map { }
    }

    suspend fun updateSettings(
        baseUrl: String,
        pin: String,
        storeName: String,
        waNumber: String,
        deliveryNote: String,
        isOpen: String = "true",
        openHours: String = "10:00 - 21:00",
        newPin: String? = null
    ): Result<Unit> {
        val payload = mutableMapOf<String, Any>(
            "action" to "updateSettings",
            "pin" to pin,
            "store_name" to storeName,
            "wa_number" to waNumber,
            "delivery_note" to deliveryNote,
            "is_open" to isOpen,
            "open_hours" to openHours
        )
        if (!newPin.isNullOrBlank()) {
            payload["new_pin"] = newPin
        }
        val type = object : TypeToken<ApiResponse<Any>>() {}.type
        return executePost<Any>(baseUrl, payload, type).map { }
    }

    private suspend fun <T> executeGet(
        baseUrl: String,
        params: Map<String, String>,
        responseType: Type
    ): Result<T> = withContext(Dispatchers.IO) {
        try {
            val parsedUrl = baseUrl.trim().toHttpUrlOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("URL Apps Script tidak valid"))

            val urlBuilder = parsedUrl.newBuilder()
            params.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }

            val request = Request.Builder()
                .url(urlBuilder.build())
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("HTTP ${response.code}: Gagal terhubung ke server")
                    )
                }
                parseApiResponse(body, responseType)
            }
        } catch (e: Exception) {
            Result.failure(mapNetworkException(e))
        }
    }

    private suspend fun <T> executePost(
        baseUrl: String,
        payload: Any,
        responseType: Type
    ): Result<T> = withContext(Dispatchers.IO) {
        try {
            val parsedUrl = baseUrl.trim().toHttpUrlOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("URL Apps Script tidak valid"))

            val jsonBody = gson.toJson(payload)
            val request = Request.Builder()
                .url(parsedUrl)
                .post(jsonBody.toRequestBody(textPlainMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("HTTP ${response.code}: Gagal mengirim data")
                    )
                }
                parseApiResponse(body, responseType)
            }
        } catch (e: Exception) {
            Result.failure(mapNetworkException(e))
        }
    }

    private fun mapNetworkException(e: Exception): Exception {
        val message = when (e) {
            is UnknownHostException ->
                "Tidak ada koneksi internet. Periksa Wi-Fi atau data seluler Anda."
            is SocketTimeoutException ->
                "Koneksi ke server terlalu lama. Silakan coba lagi."
            is ConnectException ->
                "Gagal terhubung ke server. Pastikan koneksi internet Anda stabil."
            is IOException ->
                "Koneksi internet terganggu. Silakan coba lagi."
            else -> e.message ?: "Terjadi kesalahan jaringan."
        }
        return IllegalStateException(message, e)
    }

    private fun <T> parseApiResponse(rawBody: String, responseType: Type): Result<T> {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalStateException("Respon server kosong"))
        }
        if (trimmed.startsWith("<")) {
            return Result.failure(
                IllegalStateException("Respon bukan JSON. Pastikan akses Web App Apps Script disetel ke Anyone.")
            )
        }
        val parsed: ApiResponse<T> = gson.fromJson(trimmed, responseType)
        return if (parsed.ok) {
            if (parsed.data != null) {
                Result.success(parsed.data)
            } else {
                @Suppress("UNCHECKED_CAST")
                Result.success(Unit as T)
            }
        } else {
            Result.failure(IllegalStateException(parsed.error ?: "Terjadi kesalahan pada server"))
        }
    }
}
