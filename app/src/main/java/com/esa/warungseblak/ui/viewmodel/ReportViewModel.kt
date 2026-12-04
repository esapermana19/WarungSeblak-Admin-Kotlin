package com.esa.warungseblak.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.esa.warungseblak.WarungApp
import com.esa.warungseblak.data.model.ReportData
import com.esa.warungseblak.data.model.Transaction
import com.esa.warungseblak.util.Formatters
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReportPeriod(val label: String) {
    TODAY("Hari Ini"),
    SEVEN_DAYS("7 Hari"),
    THIS_MONTH("Bulan Ini"),
    CUSTOM("Kustom")
}

data class ReportUiState(
    val period: ReportPeriod = ReportPeriod.TODAY,
    val startDate: String = Formatters.todayIsoDate(),
    val endDate: String = Formatters.todayIsoDate(),
    val report: ReportData? = null,
    val transactions: List<Transaction> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class ReportViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WarungApp
    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    init {
        loadReport(ReportPeriod.TODAY)
    }

    fun loadReport(period: ReportPeriod = _uiState.value.period) {
        if (period == ReportPeriod.CUSTOM) {
            loadRange(
                period = ReportPeriod.CUSTOM,
                startDate = _uiState.value.startDate,
                endDate = _uiState.value.endDate
            )
            return
        }

        val endDate = Formatters.todayIsoDate()
        val startDate = when (period) {
            ReportPeriod.TODAY -> endDate
            ReportPeriod.SEVEN_DAYS -> Formatters.daysAgoIsoDate(6)
            ReportPeriod.THIS_MONTH -> Formatters.firstDayOfMonthIsoDate()
            ReportPeriod.CUSTOM -> _uiState.value.startDate
        }
        loadRange(period, startDate, endDate)
    }

    fun loadSingleDate(date: String) {
        loadRange(ReportPeriod.CUSTOM, date, date)
    }

    fun loadCustomRange(startDate: String, endDate: String) {
        val (orderedStart, orderedEnd) = if (startDate <= endDate) {
            startDate to endDate
        } else {
            endDate to startDate
        }
        loadRange(ReportPeriod.CUSTOM, orderedStart, orderedEnd)
    }

    private fun loadRange(period: ReportPeriod, startDate: String, endDate: String) {
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    period = period,
                    startDate = startDate,
                    endDate = endDate,
                    isLoading = true,
                    errorMessage = null
                )
            }

            val reportDeferred = async { app.apiClient.getReport(url, pin, startDate, endDate) }
            val txDeferred = async { app.apiClient.getTransactions(url, pin, startDate, endDate) }

            val reportResult = reportDeferred.await()
            val txResult = txDeferred.await()

            reportResult.fold(
                onSuccess = { data ->
                    _uiState.update {
                        it.copy(
                            report = data,
                            transactions = txResult.getOrDefault(emptyList()),
                            isLoading = false,
                            errorMessage = txResult.exceptionOrNull()?.message
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Gagal memuat laporan penjualan"
                        )
                    }
                }
            )
        }
    }
}
