package com.ehan.beku.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ehan.beku.R
import com.ehan.beku.data.AppItem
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

/**
 * Stays out of the way when Shizuku is ready; otherwise shows the actionable
 * card so the user can install / start / authorize it.
 */
@Composable
fun ShizukuStatusSection(
    state: ShizukuState,
    onRequestPermission: () -> Unit,
    onOpenShizuku: () -> Unit,
    onInstallShizuku: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isReady) return

    ShizukuStatusCard(
        state = state,
        onRequestPermission = onRequestPermission,
        onOpenShizuku = onOpenShizuku,
        onInstallShizuku = onInstallShizuku,
        modifier = modifier,
    )
}

@Composable
private fun ShizukuStatusCard(
    state: ShizukuState,
    onRequestPermission: () -> Unit,
    onOpenShizuku: () -> Unit,
    onInstallShizuku: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val card = when {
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
fun RoomHeader(
    title: String,
    count: Int,
    iconRes: Int,
    iconContainer: Color,
    iconTint: Color,
    collapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    selectAllLabel: String? = null,
    onSelectAll: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(top = 6.dp, bottom = 4.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = iconContainer,
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        if (selectAllLabel != null && onSelectAll != null) {
            Surface(
                onClick = onSelectAll,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Text(
                    text = selectAllLabel,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
            )
        }
        Icon(
            painter = painterResource(
                if (collapsed) R.drawable.ic_expand_more else R.drawable.ic_expand_less,
            ),
            contentDescription = if (collapsed) "Tampilkan $title" else "Sembunyikan $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * One app in a room, styled like a Mini Run / Multi Run grid tile: rounded
 * square, icon, label, and a small corner initial badge. Frozen icons are
 * desaturated so they read differently from active apps at a glance.
 */
@Composable
fun AppTile(
    app: AppItem,
    inFrozenRoom: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    selectionMode: Boolean = false,
) {
    val badgeContainer = if (inFrozenRoom) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val badgeContent = if (inFrozenRoom) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Card(
        onClick = { if (!busy) onClick() },
        modifier = modifier.fillMaxWidth().height(106.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AppIcon(app = app, size = 36.dp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                shape = RoundedCornerShape(bottomStart = 10.dp),
                color = if (selectionMode) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    badgeContainer
                },
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Box(modifier = Modifier.size(23.dp), contentAlignment = Alignment.Center) {
                    when {
                        selectionMode -> SelectionCheck(selected = selected)
                        busy -> CircularProgressIndicator(
                            modifier = Modifier.size(11.dp),
                            strokeWidth = 2.dp,
                        )
                        else -> Text(
                            text = appInitial(app.label),
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeContent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionCheck(selected: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.outline
        },
        border = BorderStroke(
            1.5.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            },
        ),
        modifier = Modifier.size(16.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = "Dipilih",
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

@Composable
fun AppSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Cari aplikasi atau paket…",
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
        placeholder = { Text(placeholder) },
    )
}

@Composable
fun SystemFilterChip(
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = { onSelectedChange(!selected) },
        modifier = modifier,
        label = { Text("Tampilkan aplikasi sistem") },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_apps),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
    )
}

@Composable
fun SystemAppsWarning(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_warning),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = "Aplikasi sistem ditampilkan. Bekukan hanya jika kamu tahu fungsinya.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
fun PickerAppRow(
    app: AppItem,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onToggle,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (checked) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app = app, size = 44.dp)
            Spacer(Modifier.width(10.dp))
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
                    StatusBadge(frozen = app.isFrozen)
                    if (app.isSystem) {
                        Text(
                            text = "Sistem",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            Checkbox(checked = checked, onCheckedChange = null)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionResultSheet(
    app: AppItem,
    shizukuReady: Boolean,
    busy: Boolean,
    onDismiss: () -> Unit,
    onToggleFreeze: () -> Unit,
    onRemove: () -> Unit,
    onOpenApp: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onSelect: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(app = app, size = 56.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusBadge(frozen = app.isFrozen)
                        if (app.isSystem) {
                            Text(
                                text = "Sistem",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (!shizukuReady) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_warning),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Hubungkan Shizuku dulu untuk membekukan atau mengaktifkan aplikasi ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            val primaryModifier = Modifier.fillMaxWidth().height(48.dp)
            if (app.isFrozen) {
                FilledTonalButton(
                    onClick = onToggleFreeze,
                    enabled = shizukuReady && !busy,
                    modifier = primaryModifier,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_lock_open),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Aktifkan aplikasi")
                    }
                }
            } else {
                Button(
                    onClick = onToggleFreeze,
                    enabled = shizukuReady && !busy,
                    modifier = primaryModifier,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_snowflake),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Bekukan aplikasi")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SheetAction(
                    label = "Buka",
                    iconRes = R.drawable.ic_open_in_new,
                    enabled = !busy,
                    onClick = onOpenApp,
                    modifier = Modifier.weight(1f),
                )
                SheetAction(
                    label = "Info",
                    iconRes = R.drawable.ic_info,
                    enabled = !busy,
                    onClick = onOpenAppInfo,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SheetAction(
                    label = "Keluarkan",
                    iconRes = R.drawable.ic_delete,
                    enabled = !busy,
                    onClick = onRemove,
                    modifier = Modifier.weight(1f),
                    contentColor = MaterialTheme.colorScheme.error,
                )
                SheetAction(
                    label = "Pilih",
                    iconRes = R.drawable.ic_check_circle,
                    enabled = !busy,
                    onClick = onSelect,
                    modifier = Modifier.weight(1f),
                )
            }

            if (app.isFrozen) {
                Text(
                    text = "Aplikasi akan diaktifkan dulu sebelum dibuka atau dikeluarkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SheetAction(
    label: String,
    iconRes: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 6.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun appInitial(label: String): String =
    label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

@Composable
fun AppIcon(
    app: AppItem,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(size * 0.28f)
    val icon = app.icon
    val frozen = app.isFrozen
    if (icon != null) {
        val grayscale = remember {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        }
        Image(
            bitmap = icon,
            contentDescription = null,
            modifier = modifier
                .size(size)
                .clip(shape)
                .alpha(if (frozen) 0.78f else 1f),
            contentScale = ContentScale.Fit,
            colorFilter = if (frozen) grayscale else null,
        )
    } else {
        Surface(
            shape = shape,
            color = if (frozen) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
            modifier = modifier.size(size).alpha(if (frozen) 0.82f else 1f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = appInitial(app.label),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (frozen) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                )
            }
        }
    }
}

@Composable
fun StatusBadge(frozen: Boolean) {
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
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionIconRes: Int = R.drawable.ic_add,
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
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(14.dp)) {
                Icon(
                    painter = painterResource(actionIconRes),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun SelectionActionBar(
    selectedCount: Int,
    activeCount: Int,
    frozenCount: Int,
    busy: Boolean,
    onFreeze: () -> Unit,
    onUnfreeze: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (selectedCount == 0) {
                    "Pilih aplikasi untuk melanjutkan"
                } else {
                    "$selectedCount aplikasi dipilih"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onFreeze,
                    enabled = !busy && activeCount > 0,
                    modifier = Modifier.weight(1f).height(42.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) {
                    Text("Bekukan", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onUnfreeze,
                    enabled = !busy && frozenCount > 0,
                    modifier = Modifier.weight(1f).height(42.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) {
                    Text("Aktifkan", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onRemove,
                    enabled = !busy && selectedCount > 0,
                    modifier = Modifier.weight(1f).height(42.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Text("Keluarkan", maxLines = 1)
                }
            }
        }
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
                    "Aplikasi akan pindah ke Ruangan Beku, dinonaktifkan, dan dihentikan paksa. " +
                        "Ikonnya hilang dari launcher sampai kamu mengaktifkannya kembali di Beku.",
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
fun ConfirmBatchFreezeDialog(
    pending: PendingBatchFreeze,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(painter = painterResource(R.drawable.ic_snowflake), contentDescription = null)
        },
        title = { Text("Bekukan ${pending.count} aplikasi?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Aplikasi yang dipilih akan dinonaktifkan dan dihentikan paksa. " +
                        "Ikonnya hilang dari launcher sampai kamu mengaktifkannya kembali di Beku.",
                )
                if (pending.systemCount > 0) {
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
                            text = "Termasuk ${pending.systemCount} aplikasi sistem. " +
                                "Membekukannya bisa mengganggu fungsi perangkat.",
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
                colors = if (pending.systemCount > 0) {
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
                        "tetapi data dan login-nya tetap aman dan bisa diaktifkan kembali kapan saja.",
                )
                Text(
                    text = "Ruangan di beranda",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "Tambahkan aplikasi lewat tombol \"Tambah aplikasi\". Hanya aplikasi yang kamu " +
                        "tambahkan yang tampil di beranda dan otomatis masuk ke Ruangan Aktif atau " +
                        "Ruangan Beku sesuai statusnya. Ketuk aplikasi untuk membekukan, " +
                        "mengaktifkan kembali, membuka, atau mengeluarkannya dari beranda.",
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
                        "dilindungi dan tidak ditampilkan di daftar tambah aplikasi.",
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
