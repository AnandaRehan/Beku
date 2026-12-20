package com.ehan.beku.ui.main

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ehan.beku.R
import com.ehan.beku.data.AppFilter
import com.ehan.beku.data.AppItem
import com.ehan.beku.data.ShizukuState
import com.ehan.beku.ui.theme.BekuTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: MainUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onQueryChange: (String) -> Unit = {},
    onFilterChange: (AppFilter) -> Unit = {},
    onShowSystemChange: (Boolean) -> Unit = {},
    onRefresh: () -> Unit = {},
    onRequestShizukuPermission: () -> Unit = {},
    onOpenShizuku: () -> Unit = {},
    onInstallShizuku: () -> Unit = {},
    onAppAction: (AppItem) -> Unit = {},
    onConfirmFreeze: () -> Unit = {},
    onDismissFreeze: () -> Unit = {},
    onShowInfo: (Boolean) -> Unit = {},
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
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
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            painter = painterResource(R.drawable.ic_refresh),
                            contentDescription = "Muat ulang",
                        )
                    }
                    IconButton(onClick = { onShowInfo(true) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_info),
                            contentDescription = "Tentang Beku",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val visibleApps = uiState.visibleApps
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "status") {
                ShizukuStatusCard(
                    state = uiState.shizuku,
                    onRequestPermission = onRequestShizukuPermission,
                    onOpenShizuku = onOpenShizuku,
                    onInstallShizuku = onInstallShizuku,
                )
            }
            item(key = "search") {
                AppSearchField(query = uiState.query, onQueryChange = onQueryChange)
            }
            item(key = "filters") {
                AppFilterRow(
                    counts = uiState.counts,
                    filter = uiState.filter,
                    showSystemApps = uiState.showSystemApps,
                    onFilterChange = onFilterChange,
                    onShowSystemChange = onShowSystemChange,
                )
            }
            if (uiState.showSystemApps) {
                item(key = "system-warning") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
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
            }
            if (uiState.isLoading && uiState.apps.isNotEmpty()) {
                item(key = "loading") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
            when {
                uiState.isLoading && uiState.apps.isEmpty() -> {
                    item(key = "loading-empty") {
                        Box(
                            modifier = Modifier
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
                }

                visibleApps.isEmpty() -> {
                    item(key = "empty") {
                        EmptyState(
                            title = if (uiState.apps.isEmpty()) {
                                "Belum ada aplikasi"
                            } else {
                                "Tidak ada aplikasi yang cocok"
                            },
                            description = if (uiState.apps.isEmpty()) {
                                "Daftar aplikasi akan muncul di sini."
                            } else {
                                "Coba ubah kata kunci atau filter."
                            },
                        )
                    }
                }

                else -> {
                    items(visibleApps, key = { it.packageName }) { app ->
                        AppListItem(
                            app = app,
                            actionEnabled = uiState.shizuku.isReady,
                            busy = app.packageName in uiState.busyPackages,
                            onAction = { onAppAction(app) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }

    uiState.pendingFreeze?.let { pending ->
        ConfirmFreezeDialog(
            pending = pending,
            onConfirm = onConfirmFreeze,
            onDismiss = onDismissFreeze,
        )
    }
    if (uiState.showInfoDialog) {
        InfoDialog(onDismiss = { onShowInfo(false) })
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
            packageName = "com.android.settings",
            label = "Pengaturan",
            isSystem = true,
            isFrozen = false,
            icon = null,
        ),
    ),
)

@Preview(name = "Light", showBackground = true, heightDp = 760)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, heightDp = 760)
@Composable
private fun MainScreenPreview() {
    BekuTheme(dynamicColor = false) {
        MainScreen(uiState = sampleMainUiState)
    }
}
