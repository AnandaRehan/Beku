package com.ehan.beku.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.ehan.beku.widget.FreezeWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Re-enables the last auto-freeze batch when the user taps "Batalkan". */
class AutoFreezeUndoReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val store = SettingsStore(appContext)
                val settings = store.load()
                val packages = settings.autoFreezeLastBatch
                AutoFreezeNotifier.cancel(appContext)

                if (packages.isEmpty()) return@launch

                ShizukuController.init(appContext)
                ShizukuController.refresh()
                if (!ShizukuController.state.value.isReady) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            appContext,
                            "Aktifkan Shizuku untuk membatalkan auto-freeze.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    return@launch
                }

                val freezer = AppFreezer()
                val failed = packages.filter { packageName ->
                    freezer.setFrozen(packageName, frozen = false).isFailure
                }.toSet()

                store.update { current ->
                    current.copy(
                        autoFreezeLastBatch = failed,
                    )
                }
                FreezeWidgetProvider.updateAll(appContext)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        appContext,
                        if (failed.isEmpty()) {
                            "Aplikasi diaktifkan kembali."
                        } else {
                            "${failed.size} aplikasi gagal diaktifkan kembali."
                        },
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
