package com.ehan.beku.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ehan.beku.R
import com.ehan.beku.data.AppFilter
import com.ehan.beku.data.AppItem
import com.ehan.beku.data.AppStatusCounts
import com.ehan.beku.data.ShizukuState

private data class ShizukuCardUi(
    val title: String,
    val description: String,
    val iconRes: Int,
    val container: Color,
    val content: Color,
    val iconContainer: Color,
    val iconTint: Color,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

@Composable
fun ShizukuStatusCard(
    state: ShizukuState,
    onRequestPermission: () -> Unit,
    onOpenShizuku: () -> Unit,
    onInstallShizuku: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val card = when {
        state.isReady -> ShizukuCardUi(
            title = "Shizuku terhubung",
            description = "Mode ${if (state.isRoot) "ROOT" else "ADB (shell)"} · siap membekukan aplikasi.",
            iconRes = R.drawable.ic_check_circle,
            container = colors.primaryContainer,
            content = colors.onPrimaryContainer,
            iconContainer = colors.primary,
            iconTint = colors.onPrimary,
        )

        state.binderAlive && state.isPreV11 -> ShizukuCardUi(
            title = "Versi Shizuku terlalu lama",
            description = "Perbarui aplikasi Shizuku ke versi terbaru, lalu coba lagi.",
            iconRes = R.drawable.ic_warning,
            container = colors.secondaryContainer,
            content = colors.onSecondaryContainer,
            iconContainer = colors.error,
            iconTint = colors.onError,
            actionLabel = "Buka Shizuku",
            onAction = onOpenShizuku,
        )

        state.binderAlive -> ShizukuCardUi(
            title = "Izin Shizuku diperlukan",
            description = "Beri Beku izin untuk mengelola aplikasi lewat Shizuku.",
            iconRes = R.drawable.ic_lock,
            container = colors.tertiaryContainer,
            content = colors.onTertiaryContainer,
            iconContainer = colors.tertiary,
            iconTint = colors.onTertiary,
            actionLabel = "Beri Izin",
            onAction = onRequestPermission,
        )

        state.isInstalled -> ShizukuCardUi(
            title = "Shizuku belum berjalan",
            description = "Mulai layanan Shizuku lewat wireless debugging atau ADB, lalu kembali ke Beku. Lihat ikon info untuk panduan.",
            iconRes = R.drawable.ic_power,
            container = colors.secondaryContainer,
            content = colors.onSecondaryContainer,
            iconContainer = colors.secondary,
            iconTint = colors.onSecondary,
            actionLabel = "Buka Shizuku",
            onAction = onOpenShizuku,
        )

        else -> ShizukuCardUi(
            title = "Shizuku belum terpasang",
            description = "Pasang Shizuku (atau Sui untuk pengguna root) agar Beku bisa membekukan aplikasi tanpa root.",
            iconRes = R.drawable.ic_download,
            container = colors.surfaceVariant,
            content = colors.onSurfaceVariant,
            iconContainer = colors.surface,
            iconTint = colors.primary,
            actionLabel = "Pasang Shizuku",
            onAction = onInstallShizuku,
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = card.container,
            contentColor = card.content,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = card.iconContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(card.iconRes),
                            contentDescription = null,
                            tint = card.iconTint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = card.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = card.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = card.content.copy(alpha = 0.85f),
                    )
                }
            }
            if (card.actionLabel != null && card.onAction != null) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = card.onAction,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(card.actionLabel)
                }
            }
        }
    }
}

@Composable
fun AppSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        leadingIcon = {
            Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null)
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Hapus pencarian",
                    )
                }
            }
        } else {
            null
        },
        placeholder = { Text("Cari aplikasi atau paket…") },
    )
}

@Composable
fun AppFilterRow(
    counts: AppStatusCounts,
    filter: AppFilter,
    showSystemApps: Boolean,
    onFilterChange: (AppFilter) -> Unit,
    onShowSystemChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = filter == AppFilter.ALL,
            onClick = { onFilterChange(AppFilter.ALL) },
            label = { Text("Semua (${counts.total})") },
        )
        FilterChip(
            selected = filter == AppFilter.ACTIVE,
            onClick = { onFilterChange(AppFilter.ACTIVE) },
            label = { Text("Aktif (${counts.active})") },
        )
        FilterChip(
            selected = filter == AppFilter.FROZEN,
            onClick = { onFilterChange(AppFilter.FROZEN) },
            label = { Text("Dibekukan (${counts.frozen})") },
        )
        FilterChip(
            selected = showSystemApps,
            onClick = { onShowSystemChange(!showSystemApps) },
            label = { Text("Sistem") },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_apps),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
    }
}

@Composable
fun AppListItem(
    app: AppItem,
    actionEnabled: Boolean,
    busy: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFrozen = app.isFrozen
    val containerColor = if (isFrozen) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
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
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatusBadge(frozen = isFrozen)
                    if (app.isSystem) {
                        Text(
                            text = "Sistem",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))

            val buttonContentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            if (isFrozen) {
                FilledTonalButton(
                    onClick = onAction,
                    enabled = actionEnabled && !busy,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = buttonContentPadding,
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_lock_open),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Aktifkan", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onAction,
                    enabled = actionEnabled && !busy,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = buttonContentPadding,
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_snowflake),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Bekukan", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIcon(app: AppItem) {
    val shape = RoundedCornerShape(14.dp)
    val icon = app.icon
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            modifier = Modifier
                .size(48.dp)
                .clip(shape),
            contentScale = ContentScale.Fit,
        )
    } else {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = app.label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(frozen: Boolean) {
    val container = if (frozen) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val content = if (frozen) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = RoundedCornerShape(50), color = container) {
        Text(
            text = if (frozen) "Dibekukan" else "Aktif",
            style = MaterialTheme.typography.labelSmall,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun EmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_snowflake),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ConfirmFreezeDialog(
    pending: PendingFreeze,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(painter = painterResource(R.drawable.ic_snowflake), contentDescription = null)
        },
        title = { Text("Bekukan ${pending.label}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Aplikasi akan dinonaktifkan dan dihentikan paksa. Ikonnya hilang dari launcher " +
                        "sampai kamu mengaktifkannya kembali di Beku.",
                )
                if (pending.isSystem) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_warning),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Ini aplikasi sistem. Membekukannya bisa mengganggu fungsi perangkat.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (pending.isSystem) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text("Bekukan")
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
fun InfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(painter = painterResource(R.drawable.ic_snowflake), contentDescription = null)
        },
        title = { Text("Tentang Beku") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Beku membekukan aplikasi dengan menonaktifkannya lewat Shizuku (ADB atau ROOT). " +
                        "Aplikasi yang dibekukan berhenti berjalan dan ikonnya hilang dari launcher, " +
                        "tetapi bisa diaktifkan kembali kapan saja.",
                )
                Text(
                    text = "Cara mengaktifkan Shizuku",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "1. Pasang Shizuku dari Play Store atau shizuku.rikka.app.\n" +
                        "2. Aktifkan Opsi Pengembang dan Wireless debugging (Android 11+), " +
                        "lalu mulai layanan Shizuku dari aplikasinya.\n" +
                        "3. Alternatif lewat komputer: jalankan perintah ADB di bawah, lalu buka Shizuku.",
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "adb shell sh /storage/emulated/0/Android/data/" +
                            "moe.shizuku.privileged.api/start.sh",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Text("4. Kembali ke Beku dan tekan \"Beri Izin\".")
                Text(
                    text = "Catatan: SystemUI, Shizuku, launcher default, dan keyboard default " +
                        "dilindungi dan tidak ditampilkan untuk dibekukan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        },
    )
}
