package com.esa.warungseblak.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.esa.warungseblak.WarungApp
import com.esa.warungseblak.data.model.ContractConstants
import com.esa.warungseblak.data.model.CreateOrderItem
import com.esa.warungseblak.data.model.CreateOrderRequest
import com.esa.warungseblak.data.model.MenuItem
import com.esa.warungseblak.data.model.Transaction
import com.esa.warungseblak.fcm.OrderMessagingService
import com.esa.warungseblak.util.Formatters
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KasirDraft(
    val id: Long = System.currentTimeMillis(),
    val customerName: String = "",
    val customerWa: String = "",
    val orderType: String = ContractConstants.ORDER_TYPES.first(),
    val level: String = "1",
    val kuah: String = ContractConstants.KUAH_OPTIONS.first(),
    val notes: String = "",
    val quantities: Map<String, Int> = emptyMap()
)

data class OrdersUiState(
    val orders: List<Transaction> = emptyList(),
    val menuItems: List<MenuItem> = emptyList(),
    val kasirDrafts: List<KasirDraft> = emptyList(),
    val statusFilter: String = "Semua",
    val startDate: String = Formatters.todayIsoDate(),
    val endDate: String = Formatters.todayIsoDate(),
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val selectedOrder: Transaction? = null,
    val bannerMessage: String? = null
)

class OrdersViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WarungApp
    private val _uiState = MutableStateFlow(OrdersUiState())
    val uiState: StateFlow<OrdersUiState> = _uiState.asStateFlow()

    init {
        refreshOrders()
        viewModelScope.launch {
            app.newOrderEvents.collect { trxId ->
                _uiState.update {
                    it.copy(
                        bannerMessage = if (trxId.isNotBlank()) {
                            "Pesanan baru masuk ($trxId)"
                        } else {
                            "Pesanan baru masuk"
                        }
                    )
                }
                refreshOrders()
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                refreshOrdersInternal(highlightTrxId = null, silent = true)
            }
        }
    }

    fun setStatusFilter(filter: String) {
        _uiState.update { it.copy(statusFilter = filter) }
    }

    fun selectOrder(order: Transaction?) {
        _uiState.update { it.copy(selectedOrder = order) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun saveKasirDraft(draft: KasirDraft) {
        _uiState.update { state ->
            val exists = state.kasirDrafts.any { it.id == draft.id }
            val updated = if (exists) {
                state.kasirDrafts.map { if (it.id == draft.id) draft else it }
            } else {
                state.kasirDrafts + draft
            }
            state.copy(kasirDrafts = updated)
        }
    }

    fun removeKasirDraft(draftId: Long) {
        _uiState.update { state ->
            state.copy(kasirDrafts = state.kasirDrafts.filterNot { it.id == draftId })
        }
    }

    fun openOrderByTrxId(trxId: String) {
        if (trxId.isBlank()) return
        viewModelScope.launch {
            refreshOrdersInternal(highlightTrxId = trxId)
        }
    }

    fun refreshOrders() {
        viewModelScope.launch {
            refreshOrdersInternal(highlightTrxId = null)
        }
    }

    fun refreshOnResume() {
        viewModelScope.launch {
            refreshOrdersInternal(highlightTrxId = null, silent = true)
        }
    }

    private suspend fun refreshOrdersInternal(
        highlightTrxId: String?,
        silent: Boolean = false
    ) {
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        if (!silent) {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        }
        val start = Formatters.todayIsoDate()
        val end = Formatters.todayIsoDate()

        val result = app.apiClient.getTransactions(url, pin, start, end)
        result.fold(
            onSuccess = { list ->
                val previousIds = _uiState.value.orders.map { it.trx_id }.toSet()
                val newIncoming = if (previousIds.isNotEmpty()) {
                    list.filter { it.trx_id !in previousIds && it.status == ContractConstants.STATUS_MENUNGGU }
                } else {
                    emptyList()
                }
                if (newIncoming.isNotEmpty()) {
                    val newest = newIncoming.first()
                    OrderMessagingService.notifyOrder(
                        context = app,
                        app = app,
                        trxId = newest.trx_id,
                        customerName = newest.customer_name.ifBlank { "Pelanggan" },
                        orderType = newest.order_type,
                        total = newest.total,
                        itemsSummary = newest.items_summary
                    )
                }

                val matched = if (highlightTrxId != null) {
                    list.find { it.trx_id == highlightTrxId }
                } else {
                    val currentSelected = _uiState.value.selectedOrder
                    if (currentSelected != null) list.find { it.trx_id == currentSelected.trx_id } else null
                }
                _uiState.update {
                    it.copy(
                        orders = list,
                        startDate = start,
                        endDate = end,
                        isLoading = false,
                        selectedOrder = matched ?: it.selectedOrder,
                        bannerMessage = if (newIncoming.isNotEmpty()) {
                            "Pesanan baru masuk (${newIncoming.first().trx_id})"
                        } else {
                            it.bannerMessage
                        }
                    )
                }
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = if (silent) {
                            it.errorMessage
                        } else {
                            err.message ?: "Gagal memuat daftar pesanan"
                        }
                    )
                }
            }
        )
    }

    fun updateOrderStatus(trxId: String, newStatus: String) {
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = app.apiClient.updateOrderStatus(url, pin, trxId, newStatus)
            result.fold(
                onSuccess = {
                    WorkManager.getInstance(app).cancelUniqueWork("reminder_$trxId")
                    _uiState.update { state ->
                        val updatedList = state.orders.map {
                            if (it.trx_id == trxId) it.copy(status = newStatus) else it
                        }
                        val updatedSelected = state.selectedOrder?.let {
                            if (it.trx_id == trxId) it.copy(status = newStatus) else it
                        }
                        state.copy(
                            orders = updatedList,
                            selectedOrder = updatedSelected,
                            isSubmitting = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Gagal memperbarui status pesanan"
                        )
                    }
                }
            )
        }
    }

    fun markOrdersCompleted(trxIds: Set<String>, onDone: () -> Unit) {
        if (trxIds.isEmpty()) return
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            var firstError: String? = null
            trxIds.forEach { trxId ->
                val res = app.apiClient.updateOrderStatus(
                    url,
                    pin,
                    trxId,
                    ContractConstants.STATUS_SELESAI
                )
                if (res.isSuccess) {
                    WorkManager.getInstance(app).cancelUniqueWork("reminder_$trxId")
                } else if (firstError == null) {
                    firstError = res.exceptionOrNull()?.message
                }
            }
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    errorMessage = firstError
                )
            }
            refreshOrders()
            onDone()
        }
    }

    fun loadMenuForKasir() {
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        viewModelScope.launch {
            val result = app.apiClient.getMenu(url, pin)
            result.onSuccess { items ->
                _uiState.update {
                    it.copy(menuItems = items.filter { m -> m.status == ContractConstants.STOCK_TERSEDIA })
                }
            }
        }
    }

    fun createManualOrder(
        customerName: String,
        orderType: String,
        level: String,
        kuah: String,
        items: List<CreateOrderItem>,
        notes: String,
        customerWa: String = "",
        onSuccess: (String) -> Unit
    ) {
        val url = app.prefsManager.getApiUrl()
        if (url.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val request = CreateOrderRequest(
                customer_name = customerName.trim(),
                order_type = orderType,
                level = level,
                kuah = kuah,
                items = items,
                notes = notes.trim(),
                source = ContractConstants.SOURCE_KASIR,
                customer_wa = customerWa.trim()
            )
            val result = app.apiClient.createOrder(url, request)
            result.fold(
                onSuccess = { created ->
                    _uiState.update { it.copy(isSubmitting = false) }
                    refreshOrders()
                    onSuccess(created.trx_id)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.message ?: "Gagal menyimpan pesanan kasir"
                        )
                    }
                }
            )
        }
    }
}
