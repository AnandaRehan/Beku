package com.ehan.beku.ui.main

import android.app.Application
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ehan.beku.data.AppFreezer
import com.ehan.beku.data.AppItem
import com.ehan.beku.data.AppRepository
import com.ehan.beku.data.AppRooms
import com.ehan.beku.data.AppSelection
import com.ehan.beku.data.AutoFreezeNotifier
import com.ehan.beku.data.AutoFreezeRunner
import com.ehan.beku.data.AutoFreezeScheduler
import com.ehan.beku.data.BekuSettings
import com.ehan.beku.data.ManagedAppsStore
import com.ehan.beku.data.Refreeze
import com.ehan.beku.data.SettingsStore
import com.ehan.beku.data.ShizukuController
import com.ehan.beku.data.ShizukuState
import com.ehan.beku.data.UsageAccess
import com.ehan.beku.data.buildAppRooms
import com.ehan.beku.data.filterAppRooms
import com.ehan.beku.data.filterPickerApps
import com.ehan.beku.data.partitionSelection
import com.ehan.beku.data.toggleRoomSelection
import com.ehan.beku.widget.FreezeWidgetProvider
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

data class PendingBatchFreeze(
    val count: Int,
    val systemCount: Int,
)

data class MainUiState(
    val shizuku: ShizukuState = ShizukuState(),
    val apps: List<AppItem> = emptyList(),
    /** Packages the user added to the home rooms (persisted). */
    val managedPackages: Set<String> = emptySet(),
    val homeQuery: String = "",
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
    /** Selection mode is global: active and frozen apps can be selected together. */
    val selectionMode: Boolean = false,
    val selection: Set<String> = emptySet(),
    val isBatchRunning: Boolean = false,
    val pendingBatchFreeze: PendingBatchFreeze? = null,
    val showSettings: Boolean = false,
    val settings: BekuSettings = BekuSettings(),
    val usageAccessGranted: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val autoFreezeRunning: Boolean = false,
) {
    /** Every managed app, before applying the home search query. */
    val allRooms: AppRooms
        get() = buildAppRooms(apps, managedPackages)

    /** Rooms currently visible on the home screen (filtered by [homeQuery]). */
    val rooms: AppRooms
        get() = filterAppRooms(allRooms, homeQuery)

    val pickerApps: List<AppItem>
        get() = filterPickerApps(apps, managedPackages, pickerQuery, pickerShowSystemApps)

    val selectedApp: AppItem?
        get() = selectedPackage?.let { pkg -> apps.firstOrNull { it.packageName == pkg } }

    // Selection and batch actions stay global even while a search hides some apps.
    val selected: AppSelection
        get() = partitionSelection(selection, allRooms)

    val selectedActiveApps: List<AppItem>
        get() = selected.active

    val selectedFrozenApps: List<AppItem>
        get() = selected.frozen

    /** Favorites that still exist in the managed app list. */
    val widgetFavoriteApps: List<AppItem>
        get() = settings.widgetFavorites.mapNotNull { packageName ->
            apps.firstOrNull { it.packageName == packageName }
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val freezer = AppFreezer()
    private val managedStore = ManagedAppsStore(application)
    private val settingsStore = SettingsStore(application)
    private val initialSettings = settingsStore.load()

    private val _uiState = MutableStateFlow(
        MainUiState(
            managedPackages = managedStore.load(),
            settings = initialSettings,
            usageAccessGranted = UsageAccess.isGranted(application),
            notificationsEnabled = NotificationManagerCompat.from(application)
                .areNotificationsEnabled(),
        ),
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    /** Package launches are requested after a frozen app has been re-enabled. */
    private val _launchRequests = Channel<String>(Channel.BUFFERED)
    val launchRequests: Flow<String> = _launchRequests.receiveAsFlow()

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
        refreshSettingsStatus()
        viewModelScope.launch { refreshStates() }
    }

    fun onRefresh() {
        ShizukuController.refresh()
        refreshSettingsStatus()
        loadApps()
    }

    private fun refreshSettingsStatus() {
        _uiState.update {
            it.copy(
                settings = settingsStore.load(),
                usageAccessGranted = UsageAccess.isGranted(getApplication()),
                notificationsEnabled = NotificationManagerCompat.from(getApplication())
                    .areNotificationsEnabled(),
            )
        }
    }

    // --- Settings ---

    fun onOpenSettings() {
        refreshSettingsStatus()
        _uiState.update { it.copy(showSettings = true) }
    }

    fun onCloseSettings() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun onToggleAutoRefreeze(enabled: Boolean) {
        val settings = settingsStore.update { it.copy(autoRefreezeEnabled = enabled) }
        _uiState.update { it.copy(settings = settings) }
        if (!enabled) {
            Refreeze.cancelAll(getApplication())
            _messages.trySend("Pemantauan otomatis dimatikan.")
        }
    }

    fun onToggleAutoFreeze(enabled: Boolean) {
        val settings = settingsStore.update { it.copy(autoFreezeEnabled = enabled) }
        _uiState.update { it.copy(settings = settings) }
        AutoFreezeScheduler.sync(getApplication(), enabled)
        if (enabled && !_uiState.value.usageAccessGranted) {
            _messages.trySend("Beri akses penggunaan agar auto-freeze bisa berjalan.")
        }
    }

    fun onSetAutoFreezeDays(days: Int) {
        if (days !in BekuSettings.AUTO_FREEZE_DAY_OPTIONS) return
        val settings = settingsStore.update { it.copy(autoFreezeDays = days) }
        _uiState.update { it.copy(settings = settings) }
    }

    fun onSaveAutoFreezeExcluded(packages: Set<String>) {
        val available = _uiState.value.apps.map { it.packageName }.toSet()
        val settings = settingsStore.update {
            it.copy(autoFreezeExcluded = packages.intersect(available))
        }
        _uiState.update { it.copy(settings = settings) }
        _messages.trySend("Daftar pengecualian disimpan.")
    }

    fun onSaveWidgetFavorites(packages: List<String>) {
        val available = _uiState.value.managedPackages
        val favorites = packages
            .filter { it in available }
            .distinct()
            .take(BekuSettings.MAX_WIDGET_FAVORITES)
        val settings = settingsStore.update { it.copy(widgetFavorites = favorites) }
        _uiState.update { it.copy(settings = settings) }
        FreezeWidgetProvider.updateAll(getApplication())
        _messages.trySend("Favorit widget disimpan.")
    }

    fun onToggleAutoFreezeNotify(enabled: Boolean) {
        val settings = settingsStore.update { it.copy(autoFreezeNotify = enabled) }
        _uiState.update { it.copy(settings = settings) }
        if (!enabled) AutoFreezeNotifier.cancel(getApplication())
    }

    fun onRunAutoFreezeNow() {
        ShizukuController.refresh()
        refreshSettingsStatus()
        val state = _uiState.value
        if (state.autoFreezeRunning) return
        if (!state.usageAccessGranted) {
            _messages.trySend("Beri akses penggunaan terlebih dahulu.")
            return
        }
        if (!state.shizuku.isReady) {
            _messages.trySend("Aktifkan Shizuku terlebih dahulu untuk auto-freeze.")
            return
        }

        _uiState.update { it.copy(autoFreezeRunning = true) }
        viewModelScope.launch {
            val outcome = runCatching {
                AutoFreezeRunner(getApplication()).run(_uiState.value.settings)
            }.getOrElse { error ->
                _uiState.update { it.copy(autoFreezeRunning = false) }
                _messages.trySend(
                    "Gagal memeriksa aplikasi: " +
                        (error.message ?: "kesalahan tidak diketahui"),
                )
                return@launch
            }
            val updated = settingsStore.update {
                if (outcome.reason != null) {
                    it
                } else {
                    it.copy(
                        autoFreezeLastRun = System.currentTimeMillis(),
                        autoFreezeLastBatch = outcome.frozen
                            .map { item -> item.packageName }
                            .toSet(),
                    )
                }
            }
            _uiState.update { it.copy(settings = updated, autoFreezeRunning = false) }

            when {
                outcome.reason != null -> _messages.trySend(outcome.reason)
                outcome.frozen.isEmpty() && outcome.failed.isEmpty() ->
                    _messages.trySend("Tidak ada aplikasi yang perlu dibekukan.")

                outcome.failed.isEmpty() ->
                    _messages.trySend("${outcome.frozen.size} aplikasi dibekukan otomatis.")

                else -> _messages.trySend(
                    "${outcome.frozen.size} aplikasi dibekukan, " +
                        "${outcome.failed.size} gagal: ${outcome.failed.first().label}.",
                )
            }
            if (outcome.frozen.isNotEmpty()) {
                if (updated.autoFreezeNotify) {
                    AutoFreezeNotifier.notify(getApplication(), outcome.frozen)
                }
                refreshStates()
                FreezeWidgetProvider.updateAll(getApplication())
            } else if (outcome.reason == null && updated.autoFreezeNotify) {
                AutoFreezeNotifier.cancel(getApplication())
            }
        }
    }

    // --- Settings end ---

    fun onShowInfo(show: Boolean) {
        _uiState.update { it.copy(showInfoDialog = show) }
    }

    /** Filters the home rooms by app label or package name. */
    fun onHomeQueryChange(query: String) {
        _uiState.update { it.copy(homeQuery = query) }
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

    // --- Global selection ---

    /** Enters selection mode with [app] already checked (from the action sheet). */
    fun onStartSelection(app: AppItem) {
        _uiState.update {
            it.copy(
                selectionMode = true,
                selection = setOf(app.packageName),
                selectedPackage = null,
            )
        }
    }

    fun onToggleSelection(packageName: String) {
        _uiState.update { state ->
            if (!state.selectionMode) return@update state
            val selection = if (packageName in state.selection) {
                state.selection - packageName
            } else {
                state.selection + packageName
            }
            state.copy(selection = selection)
        }
    }

    fun onCancelSelection() {
        _uiState.update {
            it.copy(
                selectionMode = false,
                selection = emptySet(),
            )
        }
    }

    /** Selects every app in one room; pressing the same room again clears it. */
    fun onToggleSelectRoom(frozen: Boolean) {
        _uiState.update { state ->
            val room = if (frozen) state.rooms.frozen else state.rooms.active
            state.copy(selection = toggleRoomSelection(state.selection, room))
        }
    }

    // --- Single-app actions ---

    fun onRemoveApp(app: AppItem) {
        val state = _uiState.value
        if (app.packageName in state.busyPackages) return

        if (!app.isFrozen) {
            removeManaged(app.packageName, "${app.label} dikeluarkan dari beranda.")
            return
        }

        if (!state.shizuku.isReady) {
            _uiState.update { it.copy(selectedPackage = null) }
            _messages.trySend("Aktifkan Shizuku terlebih dahulu untuk mengeluarkan ${app.label}.")
            return
        }

        _uiState.update { it.copy(busyPackages = it.busyPackages + app.packageName) }
        viewModelScope.launch {
            val result = freezer.setFrozen(app.packageName, frozen = false)
            if (result.isSuccess) {
                removeManaged(
                    app.packageName,
                    "${app.label} diaktifkan dan dikeluarkan dari beranda.",
                )
            } else {
                _uiState.update {
                    it.copy(
                        busyPackages = it.busyPackages - app.packageName,
                        selectedPackage = null,
                    )
                }
                refreshStates()
                _messages.trySend(
                    "Gagal mengaktifkan ${app.label}: ${result.errorMessage()}",
                )
            }
        }
    }

    /**
     * Opens an app. Frozen apps are re-enabled first, because a disabled
     * package cannot be launched.
     */
    fun onOpenApp(app: AppItem) {
        val state = _uiState.value
        if (app.packageName in state.busyPackages) return

        if (!app.isFrozen) {
            _uiState.update { it.copy(selectedPackage = null) }
            _launchRequests.trySend(app.packageName)
            return
        }

        if (!state.shizuku.isReady) {
            _uiState.update { it.copy(selectedPackage = null) }
            _messages.trySend("Aktifkan Shizuku terlebih dahulu untuk membuka ${app.label}.")
            return
        }

        _uiState.update { it.copy(busyPackages = it.busyPackages + app.packageName) }
        viewModelScope.launch {
            val result = freezer.setFrozen(app.packageName, frozen = false)
            if (result.isSuccess) {
                _uiState.update { current ->
                    current.copy(
                        apps = current.apps.map { item ->
                            if (item.packageName == app.packageName) {
                                item.copy(isFrozen = false)
                            } else {
                                item
                            }
                        },
                        selectedPackage = null,
                        busyPackages = current.busyPackages - app.packageName,
                    )
                }
                // Freeze it again automatically once it stops being used.
                Refreeze.watch(getApplication(), app.packageName, app.label)
                FreezeWidgetProvider.updateAll(getApplication())
                _launchRequests.trySend(app.packageName)
            } else {
                _uiState.update {
                    it.copy(
                        busyPackages = it.busyPackages - app.packageName,
                        selectedPackage = null,
                    )
                }
                refreshStates()
                _messages.trySend(
                    "Gagal mengaktifkan ${app.label}: ${result.errorMessage()}",
                )
            }
        }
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
        // Home icons are loaded eagerly only for managed apps. The picker needs
        // icons for the rest, so load them lazily when it is actually opened.
        loadPickerIcons()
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
        clearUnmanagedIcons()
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
        clearUnmanagedIcons()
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
            _uiState.update { it.copy(selectedPackage = null) }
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

    // --- Batch actions ---

    fun onRequestBatchFreeze() {
        val state = _uiState.value
        if (state.isBatchRunning) return
        val targets = state.selectedActiveApps
        if (targets.isEmpty()) {
            _messages.trySend("Pilih aplikasi aktif yang ingin dibekukan.")
            return
        }
        if (!state.shizuku.isReady) {
            _messages.trySend("Aktifkan Shizuku terlebih dahulu untuk membekukan aplikasi.")
            return
        }
        _uiState.update {
            it.copy(
                pendingBatchFreeze = PendingBatchFreeze(
                    count = targets.size,
                    systemCount = targets.count { app -> app.isSystem },
                ),
            )
        }
    }

    fun onConfirmBatchFreeze() {
        _uiState.update { it.copy(pendingBatchFreeze = null) }
        val targets = _uiState.value.selectedActiveApps
        if (targets.isEmpty()) return
        performBatchFreeze(targets)
    }

    fun onDismissBatchFreeze() {
        _uiState.update { it.copy(pendingBatchFreeze = null) }
    }

    fun onBatchUnfreeze() {
        val state = _uiState.value
        if (state.isBatchRunning) return
        val targets = state.selectedFrozenApps
        if (targets.isEmpty()) {
            _messages.trySend("Pilih aplikasi beku yang ingin diaktifkan.")
            return
        }
        if (!state.shizuku.isReady) {
            _messages.trySend("Aktifkan Shizuku terlebih dahulu untuk mengaktifkan aplikasi.")
            return
        }
        performBatchUnfreeze(targets)
    }

    fun onBatchRemove() {
        val state = _uiState.value
        if (state.isBatchRunning) return
        val targets = state.selected.all
        if (targets.isEmpty()) {
            _messages.trySend("Pilih aplikasi yang ingin dikeluarkan.")
            return
        }
        if (targets.any { it.isFrozen } && !state.shizuku.isReady) {
            _messages.trySend(
                "Aktifkan Shizuku terlebih dahulu untuk mengeluarkan aplikasi yang dibekukan.",
            )
            return
        }
        performBatchRemove(targets)
    }

    // --- Internals ---

    private fun loadApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = runCatching {
                // Loading 128px icons for every installed app is unnecessary and
                // makes startup heavier. Only home apps need icons right away.
                repository.loadApps(iconPackages = _uiState.value.managedPackages)
            }
            result.onFailure { error ->
                _messages.trySend("Gagal memuat daftar aplikasi: ${error.message ?: "kesalahan tidak diketahui"}")
            }
            val apps = result.getOrDefault(_uiState.value.apps)
            val available = apps.map { it.packageName }.toSet()
            _uiState.update {
                it.copy(
                    apps = apps,
                    isLoading = false,
                    selection = it.selection.intersect(available),
                )
            }
        }
    }

    /** Loads icons for picker rows without keeping the rest of the app heavy. */
    private fun loadPickerIcons() {
        val missing = _uiState.value.apps
            .asSequence()
            .filter { it.icon == null }
            .map { it.packageName }
            .toSet()
        if (missing.isEmpty()) return

        viewModelScope.launch {
            val icons = repository.loadIcons(missing)
            if (icons.isEmpty()) return@launch
            _uiState.update { state ->
                // The picker may have been closed while icons were loading.
                if (!state.showPicker) return@update state
                state.copy(
                    apps = state.apps.map { app ->
                        icons[app.packageName]?.let { icon -> app.copy(icon = icon) } ?: app
                    },
                )
            }
        }
    }

    /** Frees icon bitmaps that are only useful inside the add-app picker. */
    private fun clearUnmanagedIcons() {
        _uiState.update { state ->
            state.copy(
                apps = state.apps.map { app ->
                    if (app.packageName !in state.managedPackages && app.icon != null) {
                        app.copy(icon = null)
                    } else {
                        app
                    }
                },
            )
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
                if (freeze) Refreeze.cancel(getApplication(), packageName)
                _uiState.update { state ->
                    state.copy(
                        apps = state.apps.map { app ->
                            if (app.packageName == packageName) app.copy(isFrozen = freeze) else app
                        },
                        busyPackages = state.busyPackages - packageName,
                    )
                }
                FreezeWidgetProvider.updateAll(getApplication())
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

    private fun performBatchFreeze(targets: List<AppItem>) {
        startBatch(targets)
        viewModelScope.launch {
            var succeeded = 0
            val failures = mutableListOf<String>()
            for (app in targets) {
                if (applyFrozen(app, freeze = true).isSuccess) {
                    succeeded++
                } else {
                    failures += app.label
                }
                clearBusy(app.packageName)
            }
            finishBatch()
            _messages.trySend(batchMessage("dibekukan", succeeded, failures))
        }
    }

    private fun performBatchUnfreeze(targets: List<AppItem>) {
        startBatch(targets)
        viewModelScope.launch {
            var succeeded = 0
            val failures = mutableListOf<String>()
            for (app in targets) {
                if (applyFrozen(app, freeze = false).isSuccess) {
                    succeeded++
                } else {
                    failures += app.label
                }
                clearBusy(app.packageName)
            }
            finishBatch()
            _messages.trySend(batchMessage("diaktifkan kembali", succeeded, failures))
        }
    }

    private fun performBatchRemove(targets: List<AppItem>) {
        startBatch(targets)
        viewModelScope.launch {
            val removed = mutableSetOf<String>()
            val failures = mutableListOf<String>()
            for (app in targets) {
                val ready = !app.isFrozen || applyFrozen(app, freeze = false).isSuccess
                if (ready) {
                    removed += app.packageName
                    Refreeze.cancel(getApplication(), app.packageName)
                } else {
                    failures += app.label
                }
                clearBusy(app.packageName)
            }

            if (removed.isNotEmpty()) {
                val updated = _uiState.value.managedPackages - removed
                managedStore.save(updated)
                _uiState.update {
                    it.copy(
                        managedPackages = updated,
                        apps = it.apps.map { app ->
                            if (app.packageName in removed) app.copy(isFrozen = false) else app
                        },
                    )
                }
                removeFromWidgetFavorites(removed)
            }
            finishBatch()
            _messages.trySend(batchMessage("dikeluarkan dari beranda", removed.size, failures))
        }
    }

    private fun startBatch(targets: List<AppItem>) {
        _uiState.update {
            it.copy(
                isBatchRunning = true,
                busyPackages = it.busyPackages + targets.map { app -> app.packageName },
            )
        }
    }

    private fun clearBusy(packageName: String) {
        _uiState.update { it.copy(busyPackages = it.busyPackages - packageName) }
    }

    private fun finishBatch() {
        _uiState.update {
            it.copy(
                isBatchRunning = false,
                selectionMode = false,
                selection = emptySet(),
                pendingBatchFreeze = null,
            )
        }
    }

    private suspend fun applyFrozen(app: AppItem, freeze: Boolean): Result<Unit> {
        val result = freezer.setFrozen(app.packageName, freeze)
        if (result.isSuccess) {
            if (freeze) Refreeze.cancel(getApplication(), app.packageName)
            _uiState.update { state ->
                state.copy(
                    apps = state.apps.map { item ->
                        if (item.packageName == app.packageName) {
                            item.copy(isFrozen = freeze)
                        } else {
                            item
                        }
                    },
                )
            }
            FreezeWidgetProvider.updateAll(getApplication())
        }
        return result
    }

    private fun removeFromWidgetFavorites(packages: Set<String>) {
        val current = settingsStore.load()
        if (current.widgetFavorites.none { it in packages }) return
        val updated = current.copy(
            widgetFavorites = current.widgetFavorites.filterNot { it in packages },
        )
        settingsStore.save(updated)
        _uiState.update { it.copy(settings = updated) }
        FreezeWidgetProvider.updateAll(getApplication())
    }

    private fun removeManaged(packageName: String, message: String) {
        Refreeze.cancel(getApplication(), packageName)
        removeFromWidgetFavorites(setOf(packageName))
        val updated = _uiState.value.managedPackages - packageName
        managedStore.save(updated)
        _uiState.update {
            it.copy(
                managedPackages = updated,
                apps = it.apps.map { app ->
                    // Removed frozen apps were re-enabled first, so keep the cached
                    // state accurate in case the app is added again immediately.
                    if (app.packageName == packageName) app.copy(isFrozen = false) else app
                },
                selection = it.selection - packageName,
                selectedPackage = null,
                busyPackages = it.busyPackages - packageName,
            )
        }
        _messages.trySend(message)
    }

    private fun batchMessage(verb: String, succeeded: Int, failures: List<String>): String =
        when {
            failures.isEmpty() -> "$succeeded aplikasi $verb."
            succeeded == 0 -> "Gagal: ${failures.size} aplikasi tidak $verb: ${failures.first()}."
            else -> "$succeeded aplikasi $verb, ${failures.size} gagal: ${failures.first()}."
        }

    private fun Result<Unit>.errorMessage(): String =
        exceptionOrNull()?.message ?: "kesalahan tidak diketahui"
}
