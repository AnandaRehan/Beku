package com.ehan.beku.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ehan.beku.R
import com.ehan.beku.data.AppItem
import com.ehan.beku.data.BekuSettings
import com.ehan.beku.data.ShizukuState
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenShizuku: () -> Unit,
    onInstallShizuku: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onToggleAutoRefreeze: (Boolean) -> Unit,
    onToggleAutoFreeze: (Boolean) -> Unit,
    onSetAutoFreezeDays: (Int) -> Unit,
    onSaveAutoFreezeExcluded: (Set<String>) -> Unit,
    onSaveWidgetFavorites: (List<String>) -> Unit,
    onRunAutoFreezeNow: () -> Unit,
    onToggleAutoFreezeNotify: (Boolean) -> Unit,
    onAddWidgetToHome: () -> Unit,
    onShowAbout: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val settings = uiState.settings
    val managedApps = remember(uiState.apps, uiState.managedPackages) {
        uiState.apps.filter { it.packageName in uiState.managedPackages }
    }
    val favoriteApps = uiState.widgetFavoriteApps
    var showDaysDialog by remember { mutableStateOf(false) }
    var showFavoritesDialog by remember { mutableStateOf(false) }
    var showExclusionsDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.0" }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                title = { Text("Pengaturan") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "status-title") { SettingsSection("Status") }
            item(key = "status-card") {
                SettingsCard {
                    val shizuku = uiState.shizuku
                    SettingsStatusRow(
                        iconRes = R.drawable.ic_lock,
                        title = "Shizuku",
                        status = shizukuStatus(shizuku),
                        statusOk = shizuku.isReady,
                        actionLabel = when {
                            shizuku.isReady -> null
                            shizuku.binderAlive -> "Beri izin"
                            shizuku.isInstalled -> "Buka"
                            else -> "Pasang"
                        },
                        onAction = when {
                            shizuku.isReady -> null
                            shizuku.binderAlive -> onRequestShizukuPermission
                            shizuku.isInstalled -> onOpenShizuku
                            else -> onInstallShizuku
                        },
                    )
                    SettingsDivider()
                    SettingsStatusRow(
                        iconRes = R.drawable.ic_notifications,
                        title = "Izin notifikasi",
                        status = if (uiState.notificationsEnabled) "Diizinkan" else "Diblokir",
                        statusOk = uiState.notificationsEnabled,
                        actionLabel = "Atur",
                        onAction = onOpenNotificationSettings,
                    )
                    SettingsDivider()
                    SettingsStatusRow(
                        iconRes = R.drawable.ic_usage,
                        title = "Akses penggunaan",
                        status = if (uiState.usageAccessGranted) "Diizinkan" else "Belum diatur",
                        statusOk = uiState.usageAccessGranted,
                        actionLabel = if (uiState.usageAccessGranted) null else "Atur",
                        onAction = if (uiState.usageAccessGranted) null else onOpenUsageAccess,
                    )
                }
            }

            item(key = "watch-title") { SettingsSection("Pemantauan") }
            item(key = "watch-card") {
                SettingsCard {
                    SettingsSwitchRow(
                        iconRes = R.drawable.ic_snowflake,
                        title = "Bekukan lagi saat ditutup",
                        subtitle = "Aplikasi yang dibuka dari Ruangan Beku akan dibekukan lagi setelah " +
                            "prosesnya berhenti atau kartunya dihapus dari recent apps.",
                        checked = settings.autoRefreezeEnabled,
                        onCheckedChange = onToggleAutoRefreeze,
                    )
                }
            }

            item(key = "auto-freeze-title") { SettingsSection("Auto-freeze aplikasi lama") }
            item(key = "auto-freeze-card") {
                SettingsCard {
                    SettingsSwitchRow(
                        iconRes = R.drawable.ic_schedule,
                        title = "Bekukan aplikasi yang tidak dipakai",
                        subtitle = "Dijalankan otomatis sekali sehari saat Shizuku aktif.",
                        checked = settings.autoFreezeEnabled,
                        onCheckedChange = onToggleAutoFreeze,
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        iconRes = R.drawable.ic_schedule,
                        title = "Setelah tidak dipakai",
                        subtitle = "Aplikasi yang tidak dibuka selama periode ini.",
                        trailingText = "${settings.autoFreezeDays} hari",
                        onClick = { showDaysDialog = true },
                    )
                    SettingsDivider()
                    SettingsActionRow(
                        iconRes = R.drawable.ic_block,
                        title = "Jangan bekukan",
                        subtitle = if (settings.autoFreezeExcluded.isEmpty()) {
                            "Belum ada aplikasi yang dikecualikan."
                        } else {
                            "${settings.autoFreezeExcluded.size} aplikasi dikecualikan."
                        },
                        trailingText = if (settings.autoFreezeExcluded.isEmpty()) "Atur" else "Ubah",
                        onClick = { showExclusionsDialog = true },
                    )
                    if (!uiState.usageAccessGranted) {
                        SettingsDivider()
                        SettingsActionRow(
                            iconRes = R.drawable.ic_warning,
                            title = "Akses penggunaan diperlukan",
                            subtitle = "Beku perlu tahu kapan aplikasi terakhir kali dibuka.",
                            trailingText = "Beri akses",
                            onClick = onOpenUsageAccess,
                        )
                    }
                    SettingsDivider()
                    SettingsInfoRow(
                        iconRes = R.drawable.ic_refresh,
                        title = "Terakhir diperiksa",
                        subtitle = formatLastRun(settings.autoFreezeLastRun),
                    )
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Button(
                            onClick = onRunAutoFreezeNow,
                            enabled = settings.autoFreezeEnabled && !uiState.autoFreezeRunning,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            if (uiState.autoFreezeRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Text("Periksa sekarang")
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Aplikasi sistem dan aplikasi yang masih berjalan tidak ikut dibekukan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "widget-title") { SettingsSection("Widget favorit") }
            item(key = "widget-card") {
                SettingsCard {
                    SettingsActionRow(
                        iconRes = R.drawable.ic_widgets,
                        title = "Favorit widget",
                        subtitle = "Tampil di widget 4x2 di beranda.",
                        trailingText = "${favoriteApps.size}/${BekuSettings.MAX_WIDGET_FAVORITES}",
                        onClick = { showFavoritesDialog = true },
                    )
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        if (favoriteApps.isEmpty()) {
                            Text(
                                text = "Belum ada favorit. Pilih aplikasi yang ingin tampil di widget.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                favoriteApps.take(BekuSettings.MAX_WIDGET_FAVORITES).forEach { app ->
                                    AppIcon(app = app, size = 34.dp)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onAddWidgetToHome,
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_widgets),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Tambahkan widget ke beranda")
                        }
                    }
                }
            }

            item(key = "notif-title") { SettingsSection("Notifikasi") }
            item(key = "notif-card") {
                SettingsCard {
                    SettingsSwitchRow(
                        iconRes = R.drawable.ic_notifications,
                        title = "Ringkasan auto-freeze",
                        subtitle = if (uiState.notificationsEnabled) {
                            "Tampilkan ringkasan aplikasi yang dibekukan otomatis."
                        } else {
                            "Izin notifikasi belum diberikan, jadi ringkasan tidak akan muncul."
                        },
                        checked = settings.autoFreezeNotify,
                        onCheckedChange = onToggleAutoFreezeNotify,
                    )
                    SettingsDivider()
                    SettingsInfoRow(
                        iconRes = R.drawable.ic_info,
                        title = "Notifikasi pemantauan",
                        subtitle = "Notifikasi ini wajib tampil selama ada aplikasi yang dipantau.",
                    )
                }
            }

            item(key = "about-title") { SettingsSection("Tentang") }
            item(key = "about-card") {
                SettingsCard {
                    SettingsActionRow(
                        iconRes = R.drawable.ic_info,
                        title = "Tentang Beku",
                        subtitle = "Fitur, panduan Shizuku, dan catatan penting.",
                        trailingText = null,
                        onClick = onShowAbout,
                    )
                    SettingsDivider()
                    SettingsInfoRow(
                        iconRes = R.drawable.ic_settings,
                        title = "Versi $versionName",
                        subtitle = "Beku menggunakan Shizuku untuk membekukan aplikasi tanpa root.",
                    )
                }
            }
        }
    }

    if (showDaysDialog) {
        DaysDialog(
            current = settings.autoFreezeDays,
            onDismiss = { showDaysDialog = false },
            onSelect = { days ->
                onSetAutoFreezeDays(days)
                showDaysDialog = false
            },
        )
    }

    if (showFavoritesDialog) {
        AppSelectionDialog(
            title = "Favorit widget",
            subtitle = "Pilih maksimal ${BekuSettings.MAX_WIDGET_FAVORITES} aplikasi. " +
                "Ketuk ikon di widget untuk langsung membuka aplikasinya.",
            apps = managedApps,
            selected = favoriteApps.map { it.packageName }.toSet(),
            maxSelection = BekuSettings.MAX_WIDGET_FAVORITES,
            onDismiss = { showFavoritesDialog = false },
            onConfirm = { selection ->
                onSaveWidgetFavorites(selection.toList())
                showFavoritesDialog = false
            },
        )
    }

    if (showExclusionsDialog) {
        AppSelectionDialog(
            title = "Jangan bekukan",
            subtitle = "Aplikasi ini tidak akan dibekukan otomatis, meskipun lama tidak dipakai.",
            apps = managedApps,
            selected = settings.autoFreezeExcluded.intersect(managedApps.map { it.packageName }.toSet()),
            maxSelection = null,
            onDismiss = { showExclusionsDialog = false },
            onConfirm = { selection ->
                onSaveAutoFreezeExcluded(selection)
                showExclusionsDialog = false
            },
        )
    }
}

@Composable
private fun SettingsSection(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 64.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun SettingsRow(
    iconRes: Int,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)?,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun SettingsStatusRow(
    iconRes: Int,
    title: String,
    status: String,
    statusOk: Boolean,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    SettingsRow(
        iconRes = iconRes,
        title = title,
        subtitle = null,
        onClick = null,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (statusOk) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.width(2.dp))
                    TextButton(onClick = onAction) {
                        Text(actionLabel)
                    }
                }
            }
        },
    )
}

@Composable
private fun SettingsActionRow(
    iconRes: Int,
    title: String,
    subtitle: String?,
    trailingText: String?,
    onClick: () -> Unit,
) {
    SettingsRow(
        iconRes = iconRes,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (trailingText != null) {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        },
    )
}

@Composable
private fun SettingsInfoRow(
    iconRes: Int,
    title: String,
    subtitle: String,
) {
    SettingsRow(
        iconRes = iconRes,
        title = title,
        subtitle = subtitle,
        onClick = null,
    )
}

@Composable
private fun SettingsSwitchRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SettingsRow(
        iconRes = iconRes,
        title = title,
        subtitle = subtitle,
        onClick = { onCheckedChange(!checked) },
        trailing = {
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        },
    )
}

@Composable
private fun DaysDialog(
    current: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    var selected by remember(current) { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bekukan setelah") },
        text = {
            Column {
                BekuSettings.AUTO_FREEZE_DAY_OPTIONS.forEach { days ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = days }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected == days,
                            onClick = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("$days hari")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSelect(selected) }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
private fun AppSelectionDialog(
    title: String,
    subtitle: String,
    apps: List<AppItem>,
    selected: Set<String>,
    maxSelection: Int?,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
) {
    var selection by remember(selected) { mutableStateOf(selected) }
    val limitReached = maxSelection != null && selection.size >= maxSelection

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(text = title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (maxSelection != null) {
                            "${selection.size}/$maxSelection dipilih"
                        } else {
                            "${selection.size} dipilih"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider()
                if (apps.isEmpty()) {
                    Text(
                        text = "Belum ada aplikasi yang dikelola di Beku.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 430.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(apps, key = { it.packageName }) { app ->
                            val isSelected = app.packageName in selection
                            val enabled = isSelected || !limitReached
                            SelectableAppRow(
                                app = app,
                                checked = isSelected,
                                enabled = enabled,
                                onToggle = {
                                    selection = if (isSelected) {
                                        selection - app.packageName
                                    } else {
                                        selection + app.packageName
                                    }
                                },
                            )
                        }
                    }
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onConfirm(selection) }) {
                        Text("Simpan")
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableAppRow(
    app: AppItem,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Card(
        onClick = { if (enabled) onToggle() },
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (checked) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app = app, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StatusBadge(frozen = app.isFrozen)
            Spacer(Modifier.width(4.dp))
            Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        }
    }
}

private fun shizukuStatus(state: ShizukuState): String = when {
    state.isReady -> "Terhubung"
    state.isPreV11 -> "Versi lama"
    state.binderAlive -> "Izin belum diberikan"
    state.isInstalled -> "Belum aktif"
    else -> "Belum terpasang"
}

private fun formatLastRun(timestamp: Long): String {
    if (timestamp <= 0L) return "Belum pernah"
    return runCatching {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(timestamp))
    }.getOrDefault("Baru saja")
}
