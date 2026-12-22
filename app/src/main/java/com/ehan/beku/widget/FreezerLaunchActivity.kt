package com.ehan.beku.widget

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.ehan.beku.MainActivity
import com.ehan.beku.data.AppFreezer
import com.ehan.beku.data.Refreeze
import com.ehan.beku.data.SettingsStore
import com.ehan.beku.data.ShizukuController
import kotlinx.coroutines.launch

/**
 * Tiny invisible activity behind each widget icon. A widget PendingIntent can
 * open an activity reliably; the activity unfreezes the app (when needed),
 * launches it, and starts the auto-refreeze watch.
 */
class FreezerLaunchActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val packageName = intent.getStringExtra(EXTRA_PACKAGE)
        if (packageName.isNullOrBlank()) {
            finish()
            return
        }

        val info = runCatching {
            packageManager.getApplicationInfo(
                packageName,
                PackageManager.MATCH_DISABLED_COMPONENTS,
            )
        }.getOrNull()
        if (info == null) {
            toast("Aplikasi tidak ditemukan.")
            openBeku()
            finish()
            return
        }

        if (info.enabled) {
            if (!launchApp(packageName)) toast("Tidak bisa membuka aplikasi tersebut.")
            finish()
            return
        }

        ShizukuController.init(applicationContext)
        ShizukuController.refresh()
        if (!ShizukuController.state.value.isReady) {
            toast("Aktifkan Shizuku terlebih dahulu untuk membuka aplikasi beku.")
            openBeku()
            finish()
            return
        }

        val label = runCatching {
            packageManager.getApplicationLabel(info).toString().ifBlank { packageName }
        }.getOrDefault(packageName)

        lifecycleScope.launch {
            val result = AppFreezer().setFrozen(packageName, frozen = false)
            if (result.isSuccess) {
                val settings = SettingsStore(applicationContext).load()
                if (settings.autoRefreezeEnabled) {
                    Refreeze.watch(applicationContext, packageName, label)
                }
                if (!launchApp(packageName)) {
                    toast("Tidak bisa membuka aplikasi tersebut.")
                }
                FreezeWidgetProvider.updateAll(applicationContext)
            } else {
                toast(
                    "Gagal mengaktifkan $label: " +
                        (result.exceptionOrNull()?.message ?: "kesalahan tidak diketahui"),
                )
                openBeku()
            }
            finish()
        }
    }

    private fun launchApp(packageName: String): Boolean {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
        return runCatching {
            startActivity(launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }

    private fun openBeku() {
        runCatching {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            )
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    companion object {
        const val EXTRA_PACKAGE = "package"
    }
}
