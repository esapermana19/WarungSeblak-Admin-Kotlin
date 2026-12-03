package com.esa.warungseblak.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.esa.warungseblak.WarungApp
import com.esa.warungseblak.data.model.ContractConstants
import com.esa.warungseblak.data.model.MenuItem
import com.esa.warungseblak.data.model.SaveMenuItemPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MenuUiState(
    val items: List<MenuItem> = emptyList(),
    val searchQuery: String = "",
    val categoryFilter: String = "Semua",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

class MenuViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as WarungApp
    private val _uiState = MutableStateFlow(MenuUiState())
    val uiState: StateFlow<MenuUiState> = _uiState.asStateFlow()

    init {
        loadMenu()
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setCategoryFilter(category: String) {
        _uiState.update { it.copy(categoryFilter = category) }
    }

    fun loadMenu() {
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = app.apiClient.getMenu(url, pin)
            result.fold(
                onSuccess = { list ->
                    _uiState.update { it.copy(items = list, isLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Gagal memuat daftar menu"
                        )
                    }
                }
            )
        }
    }

    fun toggleStock(item: MenuItem) {
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        val newStatus = if (item.status == ContractConstants.STOCK_TERSEDIA) {
            ContractConstants.STOCK_HABIS
        } else {
            ContractConstants.STOCK_TERSEDIA
        }

        viewModelScope.launch {
            // Optimistic update
            _uiState.update { state ->
                state.copy(
                    items = state.items.map {
                        if (it.id == item.id) it.copy(status = newStatus) else it
                    },
                    errorMessage = null
                )
            }
            val result = app.apiClient.toggleMenuStatus(url, pin, item.id, newStatus)
            result.onFailure { err ->
                // Revert on failure
                _uiState.update { state ->
                    state.copy(
                        items = state.items.map {
                            if (it.id == item.id) it.copy(status = item.status) else it
                        },
                        errorMessage = err.message ?: "Gagal mengubah stok menu"
                    )
                }
            }
        }
    }

    fun saveMenu(
        payload: SaveMenuItemPayload,
        onSuccess: () -> Unit
    ) {
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val result = app.apiClient.saveMenu(url, pin, payload)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isSaving = false) }
                    loadMenu()
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = err.message ?: "Gagal menyimpan menu"
                        )
                    }
                }
            )
        }
    }

    fun deleteMenu(
        id: String,
        onSuccess: () -> Unit
    ) {
        val url = app.prefsManager.getApiUrl()
        val pin = app.prefsManager.getPin()
        if (url.isBlank() || pin.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val result = app.apiClient.deleteMenu(url, pin, id)
            result.fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            items = state.items.filterNot { it.id == id },
                            isSaving = false
                        )
                    }
                    onSuccess()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = err.message ?: "Gagal menghapus menu"
                        )
                    }
                }
            )
        }
    }
}
