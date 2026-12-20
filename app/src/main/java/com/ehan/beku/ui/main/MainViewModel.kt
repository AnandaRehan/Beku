package com.ehan.beku.ui.main

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ehan.beku.data.AppFreezer
import com.ehan.beku.data.AppItem
import com.ehan.beku.data.AppRepository
import com.ehan.beku.data.AppRooms
import com.ehan.beku.data.ManagedAppsStore
import com.ehan.beku.data.ShizukuController
import com.ehan.beku.data.ShizukuState
import com.ehan.beku.data.buildAppRooms
import com.ehan.beku.data.filterPickerApps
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
    /** Packages the user added to the home rooms (persisted). */
    val managedPackages: Set<String> = emptySet(),
    val pickerQuery: String = "",
    val pickerShowSystemApps: Boolean = false,
    val pickerSelection: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val busyPackages: Set<String> = emptySet(),
    val pendingFreeze: PendingFreeze? = null,
    val selectedPackage: String? = null,
    val collapsedRooms: Set<String> = emptySet(),
    val showPicker: Boolean = false,
    val showInfoDialog: Boolean = false,
) {
    val rooms: AppRooms
        get() = buildAppRooms(apps, managedPackages)

    val pickerApps: List<AppItem>
        get() = filterPickerApps(apps, managedPackages, pickerQuery, pickerShowSystemApps)

    val selectedApp: AppItem?
        get() = selectedPackage?.let { pkg -> apps.firstOrNull { it.packageName == pkg } }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val freezer = AppFreezer()
    private val managedStore = ManagedAppsStore(application)

    private val _uiState = MutableStateFlow(
        MainUiState(managedPackages = managedStore.load()),
    )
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

    fun onShowInfo(show: Boolean) {
        _uiState.update { it.copy(showInfoDialog = show) }
    }

    /** Collapses or expands one of the two home rooms. */
    fun onToggleRoom(roomKey: String) {
        _uiState.update { state ->
            val collapsed = if (roomKey in state.collapsedRooms) {
                state.collapsedRooms - roomKey
            } else {
                state.collapsedRooms + roomKey
            }
            state.copy(collapsedRooms = collapsed)
        }
    }

    fun onRequestShizukuPermission() {
        if (_uiState.value.shizuku.binderAlive) {
            ShizukuController.requestPermission()
        } else {
            _messages.trySend("Jalankan layanan Shizuku terlebih dahulu.")
        }
    }

    // --- Home tiles ---

    fun onAppClick(app: AppItem) {
        _uiState.update { it.copy(selectedPackage = app.packageName) }
    }

    fun onDismissAppSheet() {
        _uiState.update { it.copy(selectedPackage = null) }
    }

    fun onRemoveApp(app: AppItem) {
        if (app.isFrozen) {
            _messages.trySend("Aktifkan dulu ${app.label} untuk mengeluarkan dari beranda.")
            return
        }
        if (app.packageName in _uiState.value.busyPackages) return
        val updated = _uiState.value.managedPackages - app.packageName
        managedStore.save(updated)
        _uiState.update {
            it.copy(
                managedPackages = updated,
                selectedPackage = null,
            )
        }
        _messages.trySend("${app.label} dikeluarkan dari beranda.")
    }

    // --- Add-app picker ---

    fun onOpenPicker() {
        _uiState.update {
            it.copy(
                showPicker = true,
                pickerQuery = "",
                pickerShowSystemApps = false,
                pickerSelection = emptySet(),
            )
        }
    }

    fun onClosePicker() {
        _uiState.update {
            it.copy(
                showPicker = false,
                pickerQuery = "",
                pickerShowSystemApps = false,
                pickerSelection = emptySet(),
            )
        }
    }

    fun onPickerQueryChange(value: String) {
        _uiState.update { it.copy(pickerQuery = value) }
    }

    fun onPickerShowSystemChange(show: Boolean) {
        _uiState.update { it.copy(pickerShowSystemApps = show) }
    }

    fun onPickerToggleApp(packageName: String) {
        _uiState.update { state ->
            if (packageName in state.managedPackages) return@update state
            val selection = if (packageName in state.pickerSelection) {
                state.pickerSelection - packageName
            } else {
                state.pickerSelection + packageName
            }
            state.copy(pickerSelection = selection)
        }
    }

    fun onConfirmPicker() {
        val state = _uiState.value
        val available = state.apps.map { it.packageName }.toSet()
        val selected = state.pickerSelection.intersect(available) - state.managedPackages
        if (selected.isEmpty()) return

        val updated = state.managedPackages + selected
        managedStore.save(updated)
        _uiState.update {
            it.copy(
                managedPackages = updated,
                showPicker = false,
                pickerQuery = "",
                pickerShowSystemApps = false,
                pickerSelection = emptySet(),
            )
        }
        val message = when (selected.size) {
            1 -> "${state.apps.first { it.packageName == selected.first() }.label} ditambahkan ke beranda."
            else -> "${selected.size} aplikasi ditambahkan ke beranda."
        }
        _messages.trySend(message)
    }

    // --- Freeze / unfreeze ---

    fun onAppAction(app: AppItem) {
        val state = _uiState.value
        if (!state.shizuku.isReady) {
            _messages.trySend("Aktifkan Shizuku terlebih dahulu untuk membekukan aplikasi.")
            return
        }
        if (app.packageName in state.busyPackages) return

        if (app.isFrozen) {
            _uiState.update { it.copy(selectedPackage = null) }
            performAction(app.packageName, app.label, freeze = false)
        } else {
            _uiState.update {
                it.copy(
                    selectedPackage = null,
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
