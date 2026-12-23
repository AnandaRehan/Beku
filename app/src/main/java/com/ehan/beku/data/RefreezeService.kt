package com.ehan.beku.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ehan.beku.MainActivity
import com.ehan.beku.R
import com.ehan.beku.widget.FreezeWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Public entry point for the auto-refreeze watcher.
 *
 * Call [watch] right after an app has been unfrozen and launched from the
 * frozen room. The service freezes it again once it stops being used.
 */
object Refreeze {
    fun watch(context: Context, packageName: String, label: String) {
        if (!SettingsStore(context).load().autoRefreezeEnabled) return
        val intent = Intent(context.applicationContext, RefreezeService::class.java)
            .setAction(RefreezeService.ACTION_WATCH)
            .putExtra(RefreezeService.EXTRA_PACKAGE, packageName)
            .putExtra(RefreezeService.EXTRA_LABEL, label)
        runCatching { ContextCompat.startForegroundService(context.applicationContext, intent) }
    }

    fun cancel(context: Context, packageName: String) {
        val service = RefreezeService.instance
        if (service != null) {
            service.removeWatch(packageName)
        } else {
            // The service is not running; make sure a persisted watch is gone too.
            val store = RefreezeStore(context.applicationContext)
            store.save(store.load() - packageName)
        }
    }

    fun cancelAll(context: Context) {
        val service = RefreezeService.instance
        if (service != null) {
            service.removeAllWatches()
        } else {
            RefreezeStore(context.applicationContext).save(emptySet())
        }
    }
}

/** Persists watched packages so a restarted watcher can resume. */
internal class RefreezeStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): Set<String> = prefs.getStringSet(KEY_PACKAGES, emptySet()).orEmpty().toSet()

    fun save(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_PACKAGES, packages).apply()
    }

    private companion object {
        const val PREFS_NAME = "beku_refreeze"
        const val KEY_PACKAGES = "watched_packages"
    }
}

/**
 * Watches apps that were opened from the frozen room and freezes them again
 * when their process dies or their card is removed from recent apps.
 *
 * Android has no callback for "removed from recents", so while a watch is
 * active this foreground service polls through Shizuku and shows a quiet
 * notification that also lets the user cancel the watch.
 */
class RefreezeService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val watches = LinkedHashMap<String, Watch>()
    private lateinit var store: RefreezeStore
    private var loopJob: Job? = null
    private var inForeground = false
    private var failedProbes = 0

    private data class Watch(
        val label: String,
        val tracker: RefreezeTracker,
        var failures: Int = 0,
    )

    override fun onCreate() {
        super.onCreate()
        instance = this
        store = RefreezeStore(this)
        if (!SettingsStore(this).load().autoRefreezeEnabled) {
            store.save(emptySet())
            return
        }
        store.load().forEach { packageName ->
            // Restored watches resume polling from the start; the tracker's
            // launch grace also covers the moment the service was restarted.
            watches[packageName] = Watch(
                label = labelFor(packageName),
                tracker = RefreezeTracker(),
            )
        }
        if (hasWatches()) {
            ensureForeground()
            startLoop()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!SettingsStore(this).load().autoRefreezeEnabled) {
            removeAllWatches()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_WATCH -> {
                val packageName = intent.getStringExtra(EXTRA_PACKAGE)
                if (!packageName.isNullOrBlank()) {
                    val label = intent.getStringExtra(EXTRA_LABEL)
                        ?.takeIf { it.isNotBlank() }
                        ?: labelFor(packageName)
                    synchronized(watches) {
                        if (packageName !in watches) {
                            watches[packageName] = Watch(label, RefreezeTracker())
                        }
                    }
                    persist()
                }
            }

            ACTION_CANCEL -> {
                intent.getStringExtra(EXTRA_PACKAGE)?.let(::removeWatch)
            }

            ACTION_CANCEL_ALL -> {
                removeAllWatches()
            }
        }

        if (!hasWatches()) {
            stopWatching()
            return START_NOT_STICKY
        }
        ensureForeground()
        updateNotification()
        startLoop()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        loopJob?.cancel()
        scope.cancel()
        if (instance === this) instance = null
        super.onDestroy()
    }

    internal fun removeWatch(packageName: String) {
        val removed = synchronized(watches) { watches.remove(packageName) } != null
        if (!removed) {
            // Remove a persisted entry even if this instance did not have it.
            store.save(store.load() - packageName)
            return
        }
        persist()
        if (!hasWatches()) {
            stopWatching()
        } else {
            updateNotification()
        }
    }

    internal fun removeAllWatches() {
        synchronized(watches) { watches.clear() }
        persist()
        stopWatching()
    }

    private fun hasWatches(): Boolean = synchronized(watches) { watches.isNotEmpty() }

    private fun startLoop() {
        if (loopJob?.isActive == true) return
        loopJob = scope.launch {
            while (isActive && hasWatches()) {
                delay(POLL_INTERVAL_MS)
                val snapshot = synchronized(watches) { watches.keys.toList() }
                for (packageName in snapshot) {
                    val watch = synchronized(watches) { watches[packageName] } ?: continue
                    if (watch.tracker.isExpired()) {
                        removeWatch(packageName)
                        continue
                    }

                    val presence = probe(packageName)
                    if (presence == null) {
                        // Shizuku can be briefly unavailable (for example right
                        // after the process restarts), so retry a few times.
                        failedProbes += 1
                        if (failedProbes >= MAX_PROBE_FAILURES) {
                            synchronized(watches) { watches.clear() }
                            persist()
                            stopWatching()
                            break
                        }
                        continue
                    }
                    failedProbes = 0

                    if (watch.tracker.observe(presence) == RefreezeDecision.FREEZE) {
                        val result = AppFreezer().setFrozen(packageName, true)
                        if (result.isSuccess) {
                            removeWatch(packageName)
                            FreezeWidgetProvider.updateAll(this@RefreezeService)
                        } else {
                            watch.failures += 1
                            if (watch.failures >= MAX_FREEZE_ATTEMPTS) removeWatch(packageName)
                        }
                    }
                }
            }
        }
    }

    private fun probe(packageName: String): AppPresence? {
        if (!runCatching { rikka.shizuku.Shizuku.pingBinder() }.getOrDefault(false)) {
            return null
        }
        val (exitCode, output) = runCatching { execShell(probeCommand(packageName)) }
            .getOrNull() ?: return null
        if (exitCode != 0) return null

        val values = output.trim()
            .split(Regex("\\s+"))
            .mapNotNull { token ->
                val key = token.substringBefore('=', missingDelimiterValue = "")
                val value = token.substringAfter('=', missingDelimiterValue = "")
                if (key in setOf("P", "R") && value.isNotEmpty()) key to value else null
            }
            .toMap()
        return AppPresence(
            processAlive = values["P"] == "1",
            inRecents = values["R"] == "1",
        )
    }

    private fun probeCommand(packageName: String): String {
        val quoted = "'" + packageName.replace("'", "'\\''") + "'"
        val regex = packageName.replace(".", "\\.")
        return buildString {
            append("pkg=").append(quoted).append('\n')
            // Apps like Google run in `pkg:process` children, which `pidof pkg`
            // does not report, so inspect process names as well.
            append("procs=\$(ps -A -o NAME 2>/dev/null)\n")
            append("if [ -z \"\$procs\" ]; then procs=\$(ps -A 2>/dev/null); fi\n")
            append("if printf '%s\\n' \"\$procs\" | grep -Eq '")
            append("(^|[[:space:]])")
            append(regex)
            append("(:[^[:space:]]*)?[[:space:]]*\$")
            append("'; then P=1; else P=0; fi\n")
            append("d=\$(dumpsys activity recents 2>/dev/null)\n")
            // Task affinity can be `package:Activity` or `package.suffix`, so
            // match a package boundary instead of requiring a trailing space.
            append("if printf '%s\\n' \"\$d\" | grep -Eq ':")
            append(regex)
            append("([^A-Za-z0-9_.]|\$)")
            append("'; then R=1; else R=0; fi\n")
            append("printf 'P=%s R=%s\\n' \"\$P\" \"\$R\"")
        }
    }

    private fun persist() {
        val packages = synchronized(watches) { watches.keys.toSet() }
        store.save(packages)
    }

    private fun ensureForeground() {
        if (!inForeground) {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            inForeground = true
        }
    }

    private fun updateNotification() {
        if (!inForeground) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        runCatching { manager.notify(NOTIFICATION_ID, buildNotification()) }
    }

    private fun stopWatching() {
        if (inForeground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            inForeground = false
        }
        stopSelf()
    }

    private fun buildNotification(): Notification {
        ensureChannel()
        val labels = synchronized(watches) { watches.values.map { it.label } }
        val text = when (labels.size) {
            0 -> "Tidak ada aplikasi yang dipantau"
            1 -> "Menunggu ${labels.first()} ditutup"
            else -> "Menunggu ${labels.size} aplikasi ditutup"
        }

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cancelIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, RefreezeService::class.java).setAction(ACTION_CANCEL_ALL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_snowflake)
            .setContentTitle("Beku memantau aplikasi")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Batalkan", cancelIntent)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Bekukan lagi otomatis",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Menunggu aplikasi yang dibuka dari ruangan beku untuk ditutup"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun labelFor(packageName: String): String = runCatching {
        val info = packageManager.getApplicationInfo(packageName, 0)
        packageManager.getApplicationLabel(info).toString()
    }.getOrDefault(packageName)

    companion object {
        const val ACTION_WATCH = "com.ehan.beku.action.WATCH_FOR_REFREEZE"
        const val ACTION_CANCEL = "com.ehan.beku.action.CANCEL_REFREEZE"
        const val ACTION_CANCEL_ALL = "com.ehan.beku.action.CANCEL_ALL_REFREEZE"
        const val EXTRA_PACKAGE = "package"
        const val EXTRA_LABEL = "label"

        private const val CHANNEL_ID = "refreeze"
        private const val NOTIFICATION_ID = 1001
        private const val POLL_INTERVAL_MS = 10_000L
        private const val MAX_FREEZE_ATTEMPTS = 3
        private const val MAX_PROBE_FAILURES = 15

        @Volatile
        internal var instance: RefreezeService? = null
    }
}
