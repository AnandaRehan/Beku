package com.ehan.beku.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ehan.beku.widget.FreezeWidgetProvider
import java.util.concurrent.TimeUnit

/** Daily background check for apps that have not been used for a while. */
class AutoFreezeWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val store = SettingsStore(applicationContext)
        val settings = store.load()
        if (!settings.autoFreezeEnabled) return Result.success()

        val outcome = runCatching {
            AutoFreezeRunner(applicationContext).run(settings)
        }.getOrElse { return Result.success() }

        if (outcome.reason != null) {
            // Shizuku or usage access is not available right now. Keep the
            // periodic work in place and try again next time.
            return Result.success()
        }

        val frozenPackages = outcome.frozen.map { it.packageName }.toSet()
        store.update { current ->
            current.copy(
                autoFreezeLastRun = System.currentTimeMillis(),
                autoFreezeLastBatch = frozenPackages,
            )
        }
        if (outcome.frozen.isNotEmpty()) {
            if (settings.autoFreezeNotify) {
                AutoFreezeNotifier.notify(applicationContext, outcome.frozen)
            }
            FreezeWidgetProvider.updateAll(applicationContext)
        } else if (settings.autoFreezeNotify) {
            // The previous batch is no longer the last batch, so its undo
            // notification no longer applies.
            AutoFreezeNotifier.cancel(applicationContext)
        }
        return Result.success()
    }
}

object AutoFreezeScheduler {
    private const val WORK_NAME = "auto_freeze_daily"

    fun sync(context: Context, enabled: Boolean) {
        val workManager = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<AutoFreezeWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .build(),
            )
            .build()
        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
