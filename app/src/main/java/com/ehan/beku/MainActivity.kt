package com.ehan.beku

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ehan.beku.data.ShizukuController
import com.ehan.beku.data.UsageAccess
import com.ehan.beku.ui.main.MainScreen
import com.ehan.beku.ui.main.MainViewModel
import com.ehan.beku.ui.theme.BekuTheme
import com.ehan.beku.widget.FreezeWidgetProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

private const val SHIZUKU_DOWNLOAD_URL = "https://shizuku.rikka.app/download/"

class MainActivity : ComponentActivity() {

    /** Emits when the widget header or an empty widget slot is tapped. */
    private val openSettingsRequests = MutableSharedFlow<Unit>(
        replay = 1,
        extraBufferCapacity = 1,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)
        enableEdgeToEdge()
        setContent {
            BekuTheme {
                MainRoute(openSettingsRequests = openSettingsRequests)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true) {
            intent.removeExtra(EXTRA_OPEN_SETTINGS)
            openSettingsRequests.tryEmit(Unit)
        }
    }

    companion object {
        const val EXTRA_OPEN_SETTINGS = "com.ehan.beku.extra.OPEN_SETTINGS"
    }
}

@Composable
fun MainRoute(
    openSettingsRequests: Flow<Unit>? = null,
    viewModel: MainViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onResume()
    }

    LaunchedEffect(openSettingsRequests) {
        openSettingsRequests?.collect { viewModel.onOpenSettings() }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.launchRequests.collect { packageName ->
            if (!openApp(context, packageName)) {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("Tidak bisa membuka aplikasi tersebut.")
            }
        }
    }

    val openShizuku: () -> Unit = {
        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(ShizukuController.SHIZUKU_PACKAGE)
        if (launchIntent != null) {
            runCatching { context.startActivity(launchIntent) }
        } else {
            openUrl(context, SHIZUKU_DOWNLOAD_URL)
        }
    }

    MainScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::onRefresh,
        onRequestShizukuPermission = viewModel::onRequestShizukuPermission,
        onOpenShizuku = openShizuku,
        onInstallShizuku = { openUrl(context, SHIZUKU_DOWNLOAD_URL) },
        onOpenPicker = viewModel::onOpenPicker,
        onClosePicker = viewModel::onClosePicker,
        onHomeQueryChange = viewModel::onHomeQueryChange,
        onPickerQueryChange = viewModel::onPickerQueryChange,
        onPickerShowSystemChange = viewModel::onPickerShowSystemChange,
        onPickerToggleApp = viewModel::onPickerToggleApp,
        onConfirmPicker = viewModel::onConfirmPicker,
        onAppClick = viewModel::onAppClick,
        onDismissAppSheet = viewModel::onDismissAppSheet,
        onAppAction = viewModel::onAppAction,
        onRemoveApp = viewModel::onRemoveApp,
        onOpenApp = viewModel::onOpenApp,
        onOpenAppInfo = { app ->
            viewModel.onDismissAppSheet()
            openAppInfo(context, app.packageName)
        },
        onSelectApp = viewModel::onStartSelection,
        onToggleSelection = viewModel::onToggleSelection,
        onCancelSelection = viewModel::onCancelSelection,
        onToggleSelectRoom = viewModel::onToggleSelectRoom,
        onRequestBatchFreeze = viewModel::onRequestBatchFreeze,
        onBatchUnfreeze = viewModel::onBatchUnfreeze,
        onBatchRemove = viewModel::onBatchRemove,
        onConfirmBatchFreeze = {
            requestNotificationPermissionIfNeeded(context, notificationPermissionLauncher)
            viewModel.onConfirmBatchFreeze()
        },
        onDismissBatchFreeze = viewModel::onDismissBatchFreeze,
        onConfirmFreeze = {
            requestNotificationPermissionIfNeeded(context, notificationPermissionLauncher)
            viewModel.onConfirmFreeze()
        },
        onDismissFreeze = viewModel::onDismissPendingFreeze,
        onShowInfo = viewModel::onShowInfo,
        onToggleRoom = viewModel::onToggleRoom,
        onOpenSettings = viewModel::onOpenSettings,
        onCloseSettings = viewModel::onCloseSettings,
        onOpenUsageAccess = { UsageAccess.openSettings(context) },
        onOpenNotificationSettings = { openNotificationSettings(context) },
        onToggleAutoRefreeze = viewModel::onToggleAutoRefreeze,
        onToggleAutoFreeze = { enabled ->
            if (enabled) requestNotificationPermissionIfNeeded(context, notificationPermissionLauncher)
            viewModel.onToggleAutoFreeze(enabled)
        },
        onSetAutoFreezeDays = viewModel::onSetAutoFreezeDays,
        onSaveAutoFreezeExcluded = viewModel::onSaveAutoFreezeExcluded,
        onSaveWidgetFavorites = viewModel::onSaveWidgetFavorites,
        onRunAutoFreezeNow = viewModel::onRunAutoFreezeNow,
        onToggleAutoFreezeNotify = viewModel::onToggleAutoFreezeNotify,
        onAddWidgetToHome = { addWidgetToHome(context) },
    )
}

/** Opens the per-app notification settings page. */
private fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

/** Asks the launcher to pin the favorites widget to the home screen. */
private fun addWidgetToHome(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = AppWidgetManager.getInstance(context)
        if (manager.isRequestPinAppWidgetSupported) {
            val provider = ComponentName(context, FreezeWidgetProvider::class.java)
            if (manager.requestPinAppWidget(provider, null, null)) return
        }
    }
    Toast.makeText(
        context,
        "Tambahkan widget Beku dari daftar widget di beranda.",
        Toast.LENGTH_LONG,
    ).show()
}

/**
 * Asks for notification permission the first time an app is frozen, because
 * the auto-refreeze watcher needs a (quiet) foreground notification.
 */
private fun requestNotificationPermissionIfNeeded(
    context: Context,
    launcher: ActivityResultLauncher<String>,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val prefs = context.getSharedPreferences("beku_refreeze", Context.MODE_PRIVATE)
        if (prefs.getBoolean("asked_notifications", false)) return
        prefs.edit().putBoolean("asked_notifications", true).apply()
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

private fun openApp(context: Context, packageName: String): Boolean {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
    return runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
}

private fun openAppInfo(context: Context, packageName: String) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
