package com.ehan.beku.ui.main

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ehan.beku.R
import com.ehan.beku.data.AppItem
import com.ehan.beku.data.ShizukuState
import com.ehan.beku.ui.theme.BekuTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: MainUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onRefresh: () -> Unit = {},
    onRequestShizukuPermission: () -> Unit = {},
    onOpenShizuku: () -> Unit = {},
    onInstallShizuku: () -> Unit = {},
    onOpenPicker: () -> Unit = {},
    onClosePicker: () -> Unit = {},
    onHomeQueryChange: (String) -> Unit = {},
    onPickerQueryChange: (String) -> Unit = {},
    onPickerShowSystemChange: (Boolean) -> Unit = {},
    onPickerToggleApp: (String) -> Unit = {},
    onConfirmPicker: () -> Unit = {},
    onAppClick: (AppItem) -> Unit = {},
    onDismissAppSheet: () -> Unit = {},
    onAppAction: (AppItem) -> Unit = {},
    onRemoveApp: (AppItem) -> Unit = {},
    onOpenApp: (AppItem) -> Unit = {},
    onOpenAppInfo: (AppItem) -> Unit = {},
    onSelectApp: (AppItem) -> Unit = {},
    onToggleSelection: (String) -> Unit = {},
    onCancelSelection: () -> Unit = {},
    onToggleSelectRoom: (Boolean) -> Unit = {},
    onRequestBatchFreeze: () -> Unit = {},
    onBatchUnfreeze: () -> Unit = {},
    onBatchRemove: () -> Unit = {},
    onConfirmBatchFreeze: () -> Unit = {},
    onDismissBatchFreeze: () -> Unit = {},
    onConfirmFreeze: () -> Unit = {},
    onDismissFreeze: () -> Unit = {},
    onShowInfo: (Boolean) -> Unit = {},
    onToggleRoom: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onCloseSettings: () -> Unit = {},
    onOpenUsageAccess: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onToggleAutoRefreeze: (Boolean) -> Unit = {},
    onToggleAutoFreeze: (Boolean) -> Unit = {},
    onSetAutoFreezeDays: (Int) -> Unit = {},
    onSaveAutoFreezeExcluded: (Set<String>) -> Unit = {},
    onSaveWidgetFavorites: (List<String>) -> Unit = {},
    onRunAutoFreezeNow: () -> Unit = {},
    onToggleAutoFreezeNotify: (Boolean) -> Unit = {},
    onAddWidgetToHome: () -> Unit = {},
) {
    if (uiState.showSettings) {
        SettingsScreen(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            onBack = onCloseSettings,
            onOpenShizuku = onOpenShizuku,
            onInstallShizuku = onInstallShizuku,
            onRequestShizukuPermission = onRequestShizukuPermission,
            onOpenUsageAccess = onOpenUsageAccess,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onToggleAutoRefreeze = onToggleAutoRefreeze,
            onToggleAutoFreeze = onToggleAutoFreeze,
            onSetAutoFreezeDays = onSetAutoFreezeDays,
            onSaveAutoFreezeExcluded = onSaveAutoFreezeExcluded,
            onSaveWidgetFavorites = onSaveWidgetFavorites,
            onRunAutoFreezeNow = onRunAutoFreezeNow,
            onToggleAutoFreezeNotify = onToggleAutoFreezeNotify,
            onAddWidgetToHome = onAddWidgetToHome,
            onShowAbout = { onShowInfo(true) },
        )
        if (uiState.showInfoDialog) {
            InfoDialog(onDismiss = { onShowInfo(false) })
        }
        return
    }

    if (uiState.showPicker) {
        AddAppsScreen(
            apps = uiState.pickerApps,
            hasAnyApps = uiState.apps.isNotEmpty(),
            query = uiState.pickerQuery,
            showSystemApps = uiState.pickerShowSystemApps,
            selection = uiState.pickerSelection,
            isLoading = uiState.isLoading,
            onQueryChange = onPickerQueryChange,
            onShowSystemChange = onPickerShowSystemChange,
            onToggleApp = onPickerToggleApp,
            onConfirm = onConfirmPicker,
            onBack = onClosePicker,
        )
        return
    }

    val gridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    var topBarSearchActive by remember { mutableStateOf(false) }
    val hasHomeSearch = uiState.managedPackages.isNotEmpty() && !uiState.selectionMode
    val searchScrolledAway by remember(gridState, hasHomeSearch) {
        derivedStateOf {
            if (!hasHomeSearch) return@derivedStateOf false
            val visibleItems = gridState.layoutInfo.visibleItemsInfo
            visibleItems.isNotEmpty() && visibleItems.none { it.key == "home-search" }
        }
    }
    var previousHomeQuery by remember { mutableStateOf(uiState.homeQuery) }

    LaunchedEffect(hasHomeSearch) {
        if (!hasHomeSearch) {
            topBarSearchActive = false
        }
    }

    LaunchedEffect(topBarSearchActive) {
        if (topBarSearchActive) {
            searchFocusRequester.requestFocus()
        }
    }

    LaunchedEffect(uiState.homeQuery) {
        if (topBarSearchActive && previousHomeQuery != uiState.homeQuery) {
            gridState.scrollToItem(0)
        }
        previousHomeQuery = uiState.homeQuery
    }

    BackHandler(enabled = topBarSearchActive) {
        topBarSearchActive = false
        focusManager.clearFocus()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    when {
                        uiState.selectionMode -> {
                            IconButton(onClick = onCancelSelection) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = "Batalkan pilihan",
                                )
                            }
                        }

                        topBarSearchActive -> {
                            IconButton(
                                onClick = {
                                    topBarSearchActive = false
                                    focusManager.clearFocus()
                                },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_arrow_back),
                                    contentDescription = "Tutup pencarian",
                                )
                            }
                        }
                    }
                },
                title = {
                    when {
                        uiState.selectionMode -> {
                            Text(text = "Pilih aplikasi")
                        }

                        topBarSearchActive -> {
                            AppSearchField(
                                query = uiState.homeQuery,
                                onQueryChange = onHomeQueryChange,
                                placeholder = "Cari di beranda…",
                                modifier = Modifier.focusRequester(searchFocusRequester),
                            )
                        }

                        searchScrolledAway -> {
                            TopBarSearchPill(
                                query = uiState.homeQuery,
                                onClick = { topBarSearchActive = true },
                            )
                        }

                        else -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_snowflake),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Text(text = "Beku", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                },
                actions = {
                    if (!uiState.selectionMode && !topBarSearchActive) {
                        FilledTonalIconButton(onClick = onOpenPicker) {
                            Icon(
                                painter = painterResource(R.drawable.ic_add),
                                contentDescription = "Tambah aplikasi",
                            )
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(
                                painter = painterResource(R.drawable.ic_refresh),
                                contentDescription = "Muat ulang",
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                painter = painterResource(R.drawable.ic_settings),
                                contentDescription = "Pengaturan",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
        bottomBar = {
            if (uiState.selectionMode) {
                SelectionActionBar(
                    selectedCount = uiState.selected.size,
                    activeCount = uiState.selectedActiveApps.size,
                    frozenCount = uiState.selectedFrozenApps.size,
                    busy = uiState.isBatchRunning,
                    onFreeze = onRequestBatchFreeze,
                    onUnfreeze = onBatchUnfreeze,
                    onRemove = onBatchRemove,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val rooms = uiState.rooms
        val selectionMode = uiState.selectionMode
        val activeAllSelected = selectionMode && rooms.active.isNotEmpty() &&
            rooms.active.all { it.packageName in uiState.selection }
        val frozenAllSelected = selectionMode && rooms.frozen.isNotEmpty() &&
            rooms.frozen.all { it.packageName in uiState.selection }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (uiState.managedPackages.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "home-search") {
                    AppSearchField(
                        query = uiState.homeQuery,
                        onQueryChange = onHomeQueryChange,
                        placeholder = "Cari di beranda…",
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "status") {
                ShizukuStatusSection(
                    state = uiState.shizuku,
                    onRequestPermission = onRequestShizukuPermission,
                    onOpenShizuku = onOpenShizuku,
                    onInstallShizuku = onInstallShizuku,
                )
            }

            if (uiState.isLoading && uiState.apps.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "loading") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            when {
                uiState.isLoading && uiState.apps.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "loading-empty") {
                        LoadingBox()
                    }
                }

                uiState.managedPackages.isEmpty() -> {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "no-apps") {
                        EmptyState(
                            title = "Belum ada aplikasi",
                            description = "Tambahkan aplikasi yang ingin kamu bekukan atau kelola ke beranda.",
                            actionLabel = "Tambah aplikasi",
                            onAction = onOpenPicker,
                        )
                    }
                }

                rooms.isEmpty -> {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "no-results") {
                        if (uiState.homeQuery.isNotBlank()) {
                            EmptyState(
                                title = "Tidak ada aplikasi yang cocok",
                                description = "Coba kata kunci lain atau hapus pencarian.",
                                actionLabel = "Hapus pencarian",
                                onAction = { onHomeQueryChange("") },
                                actionIconRes = R.drawable.ic_close,
                            )
                        } else {
                            EmptyState(
                                title = "Aplikasi tidak ditemukan",
                                description = "Aplikasi yang kamu tambahkan tidak lagi terpasang di perangkat.",
                            )
                        }
                    }
                }

                else -> {
                    if (rooms.active.isNotEmpty()) {
                        roomSection(
                            roomKey = "active",
                            header = {
                                RoomHeader(
                                    title = "Ruangan Aktif",
                                    count = rooms.active.size,
                                    iconRes = R.drawable.ic_check_circle,
                                    iconContainer = MaterialTheme.colorScheme.primaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    collapsed = "active" in uiState.collapsedRooms,
                                    onToggle = { onToggleRoom("active") },
                                    selectAllLabel = if (selectionMode) {
                                        if (activeAllSelected) "Batalkan" else "Pilih semua"
                                    } else {
                                        null
                                    },
                                    onSelectAll = if (selectionMode) {
                                        { onToggleSelectRoom(false) }
                                    } else {
                                        null
                                    },
                                )
                            },
                            collapsed = "active" in uiState.collapsedRooms,
                            apps = rooms.active,
                            inFrozenRoom = false,
                            selectionMode = selectionMode,
                            selection = uiState.selection,
                            busyPackages = uiState.busyPackages,
                            onAppClick = onAppClick,
                            onToggleSelection = onToggleSelection,
                        )
                    }

                    if (rooms.frozen.isNotEmpty()) {
                        roomSection(
                            roomKey = "frozen",
                            header = {
                                RoomHeader(
                                    title = "Ruangan Beku",
                                    count = rooms.frozen.size,
                                    iconRes = R.drawable.ic_lock,
                                    iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    collapsed = "frozen" in uiState.collapsedRooms,
                                    onToggle = { onToggleRoom("frozen") },
                                    selectAllLabel = if (selectionMode) {
                                        if (frozenAllSelected) "Batalkan" else "Pilih semua"
                                    } else {
                                        null
                                    },
                                    onSelectAll = if (selectionMode) {
                                        { onToggleSelectRoom(true) }
                                    } else {
                                        null
                                    },
                                )
                            },
                            collapsed = "frozen" in uiState.collapsedRooms,
                            apps = rooms.frozen,
                            inFrozenRoom = true,
                            selectionMode = selectionMode,
                            selection = uiState.selection,
                            busyPackages = uiState.busyPackages,
                            onAppClick = onAppClick,
                            onToggleSelection = onToggleSelection,
                        )
                    }
                }
            }
        }
    }

    uiState.selectedApp?.let { app ->
        AppActionResultSheet(
            app = app,
            shizukuReady = uiState.shizuku.isReady,
            busy = app.packageName in uiState.busyPackages,
            onDismiss = onDismissAppSheet,
            onToggleFreeze = { onAppAction(app) },
            onRemove = { onRemoveApp(app) },
            onOpenApp = { onOpenApp(app) },
            onOpenAppInfo = { onOpenAppInfo(app) },
            onSelect = { onSelectApp(app) },
        )
    }

    uiState.pendingFreeze?.let { pending ->
        ConfirmFreezeDialog(
            pending = pending,
            onConfirm = onConfirmFreeze,
            onDismiss = onDismissFreeze,
        )
    }

    uiState.pendingBatchFreeze?.let { pending ->
        ConfirmBatchFreezeDialog(
            pending = pending,
            onConfirm = onConfirmBatchFreeze,
            onDismiss = onDismissBatchFreeze,
        )
    }

    if (uiState.showInfoDialog) {
        InfoDialog(onDismiss = { onShowInfo(false) })
    }
}

@Composable
private fun TopBarSearchPill(
    query: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = "Cari di beranda",
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = query.ifBlank { "Cari di beranda…" },
                style = MaterialTheme.typography.bodyMedium,
                color = if (query.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun LazyGridScope.roomSection(
    roomKey: String,
    header: @Composable () -> Unit,
    collapsed: Boolean,
    apps: List<AppItem>,
    inFrozenRoom: Boolean,
    selectionMode: Boolean,
    selection: Set<String>,
    busyPackages: Set<String>,
    onAppClick: (AppItem) -> Unit,
    onToggleSelection: (String) -> Unit,
) {
    item(span = { GridItemSpan(maxLineSpan) }, key = "$roomKey-header") {
        header()
    }
    if (collapsed) return
    items(
        items = apps,
        key = { app -> "$roomKey-${app.packageName}" },
        contentType = { "app-tile" },
    ) { app ->
        AppTile(
            app = app,
            inFrozenRoom = inFrozenRoom,
            busy = app.packageName in busyPackages,
            selected = app.packageName in selection,
            selectionMode = selectionMode,
            onClick = {
                if (selectionMode) {
                    onToggleSelection(app.packageName)
                } else {
                    onAppClick(app)
                }
            },
            modifier = Modifier.animateItem(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAppsScreen(
    apps: List<AppItem>,
    hasAnyApps: Boolean,
    query: String,
    showSystemApps: Boolean,
    selection: Set<String>,
    isLoading: Boolean,
    onQueryChange: (String) -> Unit,
    onShowSystemChange: (Boolean) -> Unit,
    onToggleApp: (String) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = "Kembali",
                        )
                    }
                },
                title = { Text(text = "Tambah Aplikasi") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = onConfirm,
                    enabled = selection.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = if (selection.isEmpty()) {
                            "Pilih aplikasi untuk ditambahkan"
                        } else {
                            "Tambahkan ke beranda (${selection.size})"
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AppSearchField(
                query = query,
                onQueryChange = onQueryChange,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "system-chip") {
                    SystemFilterChip(
                        selected = showSystemApps,
                        onSelectedChange = onShowSystemChange,
                    )
                }
                if (showSystemApps) {
                    item(key = "system-warning") {
                        SystemAppsWarning()
                    }
                }

                when {
                    isLoading && !hasAnyApps -> {
                        item(key = "loading") {
                            LoadingBox()
                        }
                    }

                    !hasAnyApps -> {
                        item(key = "no-apps") {
                            EmptyState(
                                title = "Belum ada aplikasi",
                                description = "Daftar aplikasi akan muncul di sini.",
                            )
                        }
                    }

                    apps.isEmpty() -> {
                        item(key = "empty") {
                            val title: String
                            val description: String
                            when {
                                query.isNotBlank() -> {
                                    title = "Tidak ada aplikasi yang cocok"
                                    description = "Coba ubah kata kunci atau tampilkan aplikasi sistem."
                                }

                                showSystemApps -> {
                                    title = "Semua aplikasi sudah ada di beranda"
                                    description = "Semua aplikasi yang terpasang sudah ditambahkan."
                                }

                                else -> {
                                    title = "Tidak ada aplikasi baru"
                                    description = "Tekan \"Tampilkan aplikasi sistem\" untuk melihat " +
                                        "aplikasi bawaan lainnya."
                                }
                            }
                            EmptyState(title = title, description = description)
                        }
                    }

                    else -> {
                        items(
                            items = apps,
                            key = { it.packageName },
                            contentType = { "picker-row" },
                        ) { app ->
                            PickerAppRow(
                                app = app,
                                checked = app.packageName in selection,
                                onToggle = { onToggleApp(app.packageName) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingBox(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator()
            Text(
                text = "Memuat aplikasi…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

val sampleMainUiState = MainUiState(
    shizuku = ShizukuState(
        isInstalled = true,
        binderAlive = true,
        permissionGranted = true,
    ),
    apps = listOf(
        AppItem(
            packageName = "com.whatsapp",
            label = "WhatsApp",
            isSystem = false,
            isFrozen = false,
            icon = null,
        ),
        AppItem(
            packageName = "com.instagram.android",
            label = "Instagram",
            isSystem = false,
            isFrozen = true,
            icon = null,
        ),
        AppItem(
            packageName = "com.gojek.app",
            label = "Gojek",
            isSystem = false,
            isFrozen = false,
            icon = null,
        ),
        AppItem(
            packageName = "com.spotify.music",
            label = "Spotify",
            isSystem = false,
            isFrozen = true,
            icon = null,
        ),
        AppItem(
            packageName = "com.google.android.apps.maps",
            label = "Google Maps",
            isSystem = false,
            isFrozen = false,
            icon = null,
        ),
        AppItem(
            packageName = "com.google.android.youtube",
            label = "YouTube",
            isSystem = false,
            isFrozen = true,
            icon = null,
        ),
        AppItem(
            packageName = "com.android.settings",
            label = "Pengaturan",
            isSystem = true,
            isFrozen = false,
            icon = null,
        ),
    ),
    managedPackages = setOf(
        "com.whatsapp",
        "com.gojek.app",
        "com.google.android.apps.maps",
        "com.instagram.android",
        "com.spotify.music",
        "com.google.android.youtube",
    ),
)

val sampleSelectionUiState = sampleMainUiState.copy(
    selectionMode = true,
    selection = setOf(
        "com.whatsapp",
        "com.gojek.app",
        "com.instagram.android",
    ),
)

val sampleSearchUiState = sampleMainUiState.copy(homeQuery = "go")

@Preview(name = "Light", showBackground = true, heightDp = 820)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, heightDp = 820)
@Composable
private fun MainScreenPreview() {
    BekuTheme(dynamicColor = false) {
        MainScreen(uiState = sampleMainUiState)
    }
}

@Preview(name = "Selection", showBackground = true, heightDp = 820)
@Composable
private fun MainScreenSelectionPreview() {
    BekuTheme(dynamicColor = false) {
        MainScreen(uiState = sampleSelectionUiState)
    }
}

@Preview(name = "Search", showBackground = true, heightDp = 820)
@Composable
private fun MainScreenSearchPreview() {
    BekuTheme(dynamicColor = false) {
        MainScreen(uiState = sampleSearchUiState)
    }
}
