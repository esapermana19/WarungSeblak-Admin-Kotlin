package com.esa.warungseblak.data.model

data class ApiResponse<T>(
    val ok: Boolean = false,
    val data: T? = null,
    val error: String? = null
)

data class VerifyPinData(
    val valid: Boolean = false
)

data class MenuItem(
    val id: String = "",
    val category: String = "seblak",
    val name: String = "",
    val price: Int = 0,
    val img: String = "",
    val status: String = "tersedia",
    val updated_at: String = ""
)

data class TransactionItem(
    val id: String = "",
    val name: String = "",
    val qty: Int = 0,
    val price: Int = 0,
    val subtotal: Int = 0
)

data class Transaction(
    val trx_id: String = "",
    val created_at: String = "",
    val customer_name: String = "",
    val order_type: String = "Dine-in",
    val level: String = "-",
    val kuah: String = "-",
    val items_json: String = "[]",
    val items_summary: String = "",
    val total: Int = 0,
    val notes: String = "",
    val status: String = "Menunggu",
    val source: String = "Web",
    val updated_at: String = "",
    val customer_wa: String = ""
)

data class CreateOrderItem(
    val id: String,
    val qty: Int
)

data class CreateOrderRequest(
    val action: String = "createOrder",
    val customer_name: String,
    val order_type: String,
    val level: String,
    val kuah: String,
    val items: List<CreateOrderItem>,
    val notes: String,
    val source: String = "Kasir",
    val customer_wa: String = ""
)

data class CreateOrderResult(
    val trx_id: String = "",
    val total: Int = 0,
    val status: String = "Menunggu"
)

data class OrderStatusData(
    val trx_id: String = "",
    val status: String = "",
    val updated_at: String = ""
)

data class TopItem(
    val name: String = "",
    val qty: Int = 0,
    val revenue: Int = 0
)

data class DailyBreakdown(
    val date: String = "",
    val count: Int = 0,
    val revenue: Int = 0
)

data class ReportData(
    val total_revenue: Int = 0,
    val completed_count: Int = 0,
    val pending_count: Int = 0,
    val cancelled_count: Int = 0,
    val avg_order: Int = 0,
    val top_items: List<TopItem> = emptyList(),
    val daily_breakdown: List<DailyBreakdown> = emptyList()
)

data class StoreSettings(
    val store_name: String = "Warung Seblak",
    val wa_number: String = "",
    val delivery_note: String = "",
    val drive_folder_id: String = "",
    val is_open: String = "true",
    val open_hours: String = "10:00 - 21:00"
)

data class SaveMenuItemPayload(
    val id: String,
    val category: String,
    val name: String,
    val price: Int,
    val status: String,
    val img: String,
    val image_base64: String? = null
)

object ContractConstants {
    const val CATEGORY_SEBLAK = "seblak"
    const val CATEGORY_MINUMAN = "minuman"

    const val STOCK_TERSEDIA = "tersedia"
    const val STOCK_HABIS = "habis"

    const val STATUS_MENUNGGU = "Menunggu"
    const val STATUS_DIPROSES = "Diproses"
    const val STATUS_SELESAI = "Selesai"
    const val STATUS_DIBATALKAN = "Dibatalkan"

    val ORDER_STATUSES = listOf(
        STATUS_MENUNGGU,
        STATUS_DIPROSES,
        STATUS_SELESAI,
        STATUS_DIBATALKAN
    )

    val ORDER_TYPES = listOf("Dine-in", "Takeaway", "Delivery")
    val SPICY_LEVELS = listOf("0", "1/2", "1", "2", "3", "4", "5")
    val KUAH_OPTIONS = listOf("Asin Gurih", "Manis Gurih")

    const val SOURCE_KASIR = "Kasir"
    const val FCM_TOPIC_ORDERS = "warung_orders"
}
