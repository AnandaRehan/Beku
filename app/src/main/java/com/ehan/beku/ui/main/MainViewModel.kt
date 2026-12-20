package com.ehan.beku.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ehan.beku.data.AppFilter
import com.ehan.beku.data.AppFreezer
import com.ehan.beku.data.AppItem
import com.ehan.beku.data.AppRepository
import com.ehan.beku.data.AppStatusCounts
import com.ehan.beku.data.ShizukuController
import com.ehan.beku.data.ShizukuState
import com.ehan.beku.data.countAppStatuses
import com.ehan.beku.data.filterAppItems
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingFreeze(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
)

data class MainUiState(
    val shizuku: ShizukuState = ShizukuState(),
    val apps: List<AppItem> = emptyList(),
    val query: String = "",
    val filter: AppFilter = AppFilter.ALL,
    val showSystemApps: Boolean = false,
    val isLoading: Boolean = false,
    val busyPackages: Set<String> = emptySet(),
    val pendingFreeze: PendingFreeze? = null,
    val showInfoDialog: Boolean = false,
) {
    val visibleApps: List<AppItem>
        get() = filterAppItems(apps, query, filter, showSystemApps)

    val counts: AppStatusCounts
        get() = countAppStatuses(apps, showSystemApps)
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val freezer = AppFreezer()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    init {
        ShizukuController.init(application)
        viewModelScope.launch {
            var wasReady = ShizukuController.state.value.isReady
            ShizukuController.state.collect { shizuku ->
                _uiState.update { it.copy(shizuku = shizuku) }
                if (shizuku.isReady && !wasReady) {
                    refreshStates()
                }
                wasReady = shizuku.isReady
            }
        }
        loadApps()
    }

    /** Called every time the screen resumes: Shizuku or app states may have changed. */
    fun onResume() {
        ShizukuController.refresh()
        viewModelScope.launch { refreshStates() }
    }

    fun onRefresh() {
        ShizukuController.refresh()
        loadApps()
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun onFilterChange(filter: AppFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun onShowSystemChange(show: Boolean) {
        _uiState.update { it.copy(showSystemApps = show) }
    }

    fun onShowInfo(show: Boolean) {
        _uiState.update { it.copy(showInfoDialog = show) }
    }

    fun onRequestShizukuPermission() {
        if (_uiState.value.shizuku.binderAlive) {
            ShizukuController.requestPermission()
        } else {
            _messages.trySend("Jalankan layanan Shizuku terlebih dahulu.")
        }
    }

    fun onAppAction(app: AppItem) {
        val state = _uiState.value
        if (!state.shizuku.isReady) {
            _messages.trySend("Aktifkan Shizuku terlebih dahulu untuk membekukan aplikasi.")
            return
        }
        if (app.packageName in state.busyPackages) return

        if (app.isFrozen) {
            performAction(app.packageName, app.label, freeze = false)
        } else {
            _uiState.update {
                it.copy(
                    pendingFreeze = PendingFreeze(
                        packageName = app.packageName,
                        label = app.label,
                        isSystem = app.isSystem,
                    ),
                )
            }
        }
    }

    fun onDismissPendingFreeze() {
        _uiState.update { it.copy(pendingFreeze = null) }
    }

    fun onConfirmFreeze() {
        val pending = _uiState.value.pendingFreeze ?: return
        _uiState.update { it.copy(pendingFreeze = null) }
        performAction(pending.packageName, pending.label, freeze = true)
    }

    private fun loadApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = runCatching { repository.loadApps() }
            result.onFailure { error ->
                _messages.trySend("Gagal memuat daftar aplikasi: ${error.message ?: "kesalahan tidak diketahui"}")
            }
            val apps = result.getOrDefault(_uiState.value.apps)
            _uiState.update { it.copy(apps = apps, isLoading = false) }
        }
    }

    private suspend fun refreshStates() {
        val apps = _uiState.value.apps
        if (apps.isEmpty()) return
        val updated = runCatching { repository.refreshStates(apps) }.getOrDefault(apps)
        _uiState.update { it.copy(apps = updated) }
    }

    private fun performAction(packageName: String, label: String, freeze: Boolean) {
        _uiState.update { it.copy(busyPackages = it.busyPackages + packageName) }
        viewModelScope.launch {
            val result = freezer.setFrozen(packageName, freeze)

            result.onSuccess {
                _uiState.update { state ->
                    state.copy(
                        apps = state.apps.map { app ->
                            if (app.packageName == packageName) app.copy(isFrozen = freeze) else app
                        },
                        busyPackages = state.busyPackages - packageName,
                    )
                }
                _messages.trySend(
                    if (freeze) "$label dibekukan." else "$label diaktifkan kembali.",
                )
            }.onFailure { error ->
                _uiState.update { it.copy(busyPackages = it.busyPackages - packageName) }
                refreshStates()
                _messages.trySend(
                    "Gagal ${if (freeze) "membekukan" else "mengaktifkan"} $label: " +
                        (error.message ?: "kesalahan tidak diketahui"),
                )
            }
        }
    }
}
