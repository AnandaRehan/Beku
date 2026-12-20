package com.ehan.beku.data

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

/** Snapshot of the Shizuku connection. */
data class ShizukuState(
    val isInstalled: Boolean = false,
    val binderAlive: Boolean = false,
    val permissionGranted: Boolean = false,
    val isRoot: Boolean = false,
    val isPreV11: Boolean = false,
) {
    val isReady: Boolean
        get() = binderAlive && permissionGranted && !isPreV11
}

/**
 * Keeps the Shizuku binder state in one place for the whole process.
 *
 * The Shizuku server pushes its binder to [rikka.shizuku.ShizukuProvider] when
 * the app process starts. Listeners are registered once in [BekuApp] so the
 * state also updates while the activity is in the background.
 */
object ShizukuController {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    private const val REQUEST_CODE_PERMISSION = 1001

    private val _state = MutableStateFlow(ShizukuState())
    val state: StateFlow<ShizukuState> = _state.asStateFlow()

    private var appContext: Context? = null
    private var initialized = false

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener { refresh() }
    private val binderDeadListener = Shizuku.OnBinderDeadListener { refresh() }
    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
            if (requestCode == REQUEST_CODE_PERMISSION) refresh()
        }

    fun init(context: Context) {
        appContext = context.applicationContext
        if (initialized) {
            refresh()
            return
        }
        initialized = true
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
        refresh()
    }

    fun refresh() {
        val context = appContext ?: return

        val installed = runCatching {
            context.packageManager.getApplicationInfo(SHIZUKU_PACKAGE, 0)
            true
        }.getOrDefault(false)

        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = if (alive) {
            runCatching {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        } else {
            false
        }
        val preV11 = if (alive) {
            runCatching { Shizuku.isPreV11() }.getOrDefault(false)
        } else {
            false
        }
        val isRoot = if (alive) {
            runCatching { Shizuku.getUid() == 0 }.getOrDefault(false)
        } else {
            false
        }

        _state.value = ShizukuState(
            isInstalled = installed,
            binderAlive = alive,
            permissionGranted = granted,
            isRoot = isRoot,
            isPreV11 = preV11,
        )
    }

    fun requestPermission() {
        if (!_state.value.binderAlive) return
        runCatching { Shizuku.requestPermission(REQUEST_CODE_PERMISSION) }
    }
}
