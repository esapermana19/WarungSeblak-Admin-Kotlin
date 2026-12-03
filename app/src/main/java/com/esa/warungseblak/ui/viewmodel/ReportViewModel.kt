package com.esa.warungseblak.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.esa.warungseblak.WarungApp
import com.esa.warungseblak.data.model.ReportData
import com.esa.warungseblak.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReportPeriod(val label: String) {
    TODAY("Hari Ini"),
    SEVEN_DAYS("7 Hari"),
    THIS_MONTH("Bulan Ini")
}

data class ReportUiState(
    val period: ReportPeriod = ReportPeriod.TODAY,
    val startDate: String = Formatters.todayIsoDate(),
    val endDate: String = Formatters.todayIsoDate(),
    val report: ReportData? = null,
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
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        val endDate = Formatters.todayIsoDate()
        val startDate = when (period) {
            ReportPeriod.TODAY -> endDate
            ReportPeriod.SEVEN_DAYS -> Formatters.daysAgoIsoDate(6)
            ReportPeriod.THIS_MONTH -> Formatters.firstDayOfMonthIsoDate()
        }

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
            val result = app.apiClient.getReport(url, pin, startDate, endDate)
            result.fold(
                onSuccess = { data ->
                    _uiState.update { it.copy(report = data, isLoading = false) }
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
