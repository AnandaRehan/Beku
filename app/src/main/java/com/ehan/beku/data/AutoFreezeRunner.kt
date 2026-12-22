package com.ehan.beku.data

import android.app.usage.UsageStatsManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AutoFreezeItem(
    val packageName: String,
    val label: String,
)

data class AutoFreezeOutcome(
    val frozen: List<AutoFreezeItem> = emptyList(),
    val failed: List<AutoFreezeItem> = emptyList(),
    val skipped: Int = 0,
    val reason: String? = null,
)

/**
 * Finds managed apps whose last usage is older than the configured threshold
 * and freezes them. Safety rules: never freeze system apps, excluded apps,
 * apps that are already frozen, apps that are still running, or apps whose
 * usage data is unavailable.
 */
class AutoFreezeRunner(private val context: Context) {

    suspend fun run(settings: BekuSettings): AutoFreezeOutcome = withContext(Dispatchers.IO) {
        if (!settings.autoFreezeEnabled) {
            return@withContext AutoFreezeOutcome(reason = "Auto-freeze sedang dimatikan.")
        }
        if (!UsageAccess.isGranted(context)) {
            return@withContext AutoFreezeOutcome(
                reason = "Beri akses penggunaan agar Beku bisa memeriksa aplikasi yang lama tidak dipakai.",
            )
        }

        ShizukuController.refresh()
        if (!ShizukuController.state.value.isReady) {
            return@withContext AutoFreezeOutcome(
                reason = "Shizuku belum aktif. Auto-freeze akan dicoba lagi nanti.",
            )
        }

        val managed = ManagedAppsStore(context).load()
        if (managed.isEmpty()) {
            return@withContext AutoFreezeOutcome()
        }

        val apps = runCatching { AppRepository(context).loadApps() }
            .getOrElse { return@withContext AutoFreezeOutcome(reason = "Gagal membaca daftar aplikasi.") }
        val lastUsed = runCatching { lastUsedTimes() }
            .getOrElse {
                return@withContext AutoFreezeOutcome(reason = "Akses penggunaan belum bisa dibaca.")
            }

        val now = System.currentTimeMillis()
        val cutoff = now - settings.autoFreezeDays.coerceAtLeast(1) * DAY_MS
        val candidates = apps.filter { app ->
            app.packageName in managed &&
                !app.isFrozen &&
                !app.isSystem &&
                app.packageName !in settings.autoFreezeExcluded
        }

        val frozen = mutableListOf<AutoFreezeItem>()
        val failed = mutableListOf<AutoFreezeItem>()
        var skipped = 0
        val freezer = AppFreezer()

        for (app in candidates) {
            val usedAt = lastUsed[app.packageName]
            if (usedAt == null || usedAt <= 0L || usedAt >= cutoff) {
                // No usage data is treated as "unknown" and left alone.
                skipped++
                continue
            }
            val running = isRunning(app.packageName)
            if (!shouldAutoFreeze(
                    app = app,
                    managedPackages = managed,
                    excludedPackages = settings.autoFreezeExcluded,
                    lastUsed = usedAt,
                    cutoff = cutoff,
                    isRunning = running,
                )
            ) {
                skipped++
                continue
            }

            val result = freezer.setFrozen(app.packageName, frozen = true)
            if (result.isSuccess) {
                frozen += AutoFreezeItem(app.packageName, app.label)
                Refreeze.cancel(context, app.packageName)
            } else {
                failed += AutoFreezeItem(app.packageName, app.label)
            }
        }

        AutoFreezeOutcome(frozen = frozen, failed = failed, skipped = skipped)
    }

    private fun lastUsedTimes(): Map<String, Long> {
        val manager = context.getSystemService(UsageStatsManager::class.java)
            ?: return emptyMap()
        val end = System.currentTimeMillis()
        val start = end - USAGE_LOOKBACK_DAYS * DAY_MS
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            .orEmpty()
        return stats.groupBy { it.packageName }
            .mapValues { (_, entries) -> entries.maxOf { it.lastTimeUsed } }
    }

    private fun isRunning(packageName: String): Boolean = runCatching {
        val quoted = "'" + packageName.replace("'", "'\\''") + "'"
        val (_, output) = execShell("pidof $quoted 2>/dev/null")
        output.trim().isNotEmpty()
    }.getOrDefault(true)

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
        const val USAGE_LOOKBACK_DAYS = 365L
    }
}
