package com.esa.warungseblak.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.esa.warungseblak.WarungApp
import com.esa.warungseblak.data.model.StoreSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: StoreSettings = StoreSettings(),
    val apiUrl: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WarungApp
    private val _uiState = MutableStateFlow(
        SettingsUiState(apiUrl = app.prefsManager.getApiUrl())
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    fun clearMessages() {
        _uiState.update { it.copy(successMessage = null, errorMessage = null) }
    }

    fun loadSettings() {
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, apiUrl = url) }
            val result = app.apiClient.getAdminSettings(url, pin)
            result.fold(
                onSuccess = { data ->
                    app.prefsManager.saveStoreName(data.store_name)
                    val isOpenBool = data.is_open != "false"
                    app.prefsManager.setStoreOpen(isOpenBool)
                    if (!isOpenBool) {
                        WorkManager.getInstance(app).cancelAllWork()
                        app.unsubscribeOrdersTopic()
                        app.stopStoreMonitorService()
                    } else {
                        app.subscribeOrdersTopic()
                        app.startStoreMonitorService()
                    }
                    _uiState.update { it.copy(settings = data, isLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Gagal memuat pengaturan"
                        )
                    }
                }
            )
        }
    }

    fun toggleStoreOpen(isOpen: Boolean) {
        app.prefsManager.setStoreOpen(isOpen)
        if (isOpen) {
            app.subscribeOrdersTopic()
            app.startStoreMonitorService()
        } else {
            WorkManager.getInstance(app).cancelAllWork()
            app.unsubscribeOrdersTopic()
            app.stopStoreMonitorService()
        }
        val current = _uiState.value.settings
        saveSettings(
            storeName = current.store_name,
            waNumber = current.wa_number,
            deliveryNote = current.delivery_note,
            isOpen = isOpen,
            openHours = current.open_hours,
            newPin = "",
            newApiUrl = _uiState.value.apiUrl
        )
    }

    fun saveSettings(
        storeName: String,
        waNumber: String,
        deliveryNote: String,
        isOpen: Boolean,
        openHours: String,
        newPin: String,
        newApiUrl: String
    ) {
        val currentPin = app.prefsManager.getPin()
        val targetUrl = newApiUrl.trim().ifBlank { app.prefsManager.getApiUrl() }
        if (!targetUrl.startsWith("https://")) {
            _uiState.update { it.copy(errorMessage = "URL Web App harus diawali https://") }
            return
        }

        app.prefsManager.setStoreOpen(isOpen)
        if (isOpen) {
            app.subscribeOrdersTopic()
            app.startStoreMonitorService()
        } else {
            WorkManager.getInstance(app).cancelAllWork()
            app.unsubscribeOrdersTopic()
            app.stopStoreMonitorService()
        }

        val isOpenStr = if (isOpen) "true" else "false"
        val cleanHours = openHours.trim().ifBlank { "10:00 - 21:00" }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            val pinToSend = newPin.trim().takeIf { it.isNotEmpty() }
            val result = app.apiClient.updateSettings(
                baseUrl = targetUrl,
                pin = currentPin,
                storeName = storeName.trim(),
                waNumber = waNumber.trim(),
                deliveryNote = deliveryNote.trim(),
                isOpen = isOpenStr,
                openHours = cleanHours,
                newPin = pinToSend
            )
            result.fold(
                onSuccess = {
                    app.prefsManager.saveStoreName(storeName)
                    app.prefsManager.setApiUrl(targetUrl)
                    if (pinToSend != null) {
                        app.prefsManager.setPin(pinToSend)
                    }
                    _uiState.update {
                        it.copy(
                            settings = it.settings.copy(
                                store_name = storeName.trim(),
                                wa_number = waNumber.trim(),
                                delivery_note = deliveryNote.trim(),
                                is_open = isOpenStr,
                                open_hours = cleanHours
                            ),
                            apiUrl = targetUrl,
                            isSaving = false,
                            successMessage = "Pengaturan berhasil disimpan"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = err.message ?: "Gagal menyimpan pengaturan"
                        )
                    }
                }
            )
        }
    }
}
