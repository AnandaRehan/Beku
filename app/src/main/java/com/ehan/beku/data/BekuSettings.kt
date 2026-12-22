package com.ehan.beku.data

import android.content.Context

/**
 * User-facing behavior settings. Kept separate from [ManagedAppsStore] (which
 * apps are on the home screen) and [RefreezeStore] (watches that are active).
 */
data class BekuSettings(
    val autoRefreezeEnabled: Boolean = true,
    val autoFreezeEnabled: Boolean = false,
    val autoFreezeDays: Int = 30,
    val autoFreezeExcluded: Set<String> = emptySet(),
    val autoFreezeLastRun: Long = 0L,
    val autoFreezeLastBatch: Set<String> = emptySet(),
    val autoFreezeNotify: Boolean = true,
    val widgetFavorites: List<String> = emptyList(),
) {
    companion object {
        const val MAX_WIDGET_FAVORITES = 8
        val AUTO_FREEZE_DAY_OPTIONS = listOf(7, 14, 30, 60, 90)
    }
}

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): BekuSettings {
        val favorites = prefs.getString(KEY_WIDGET_FAVORITES, null)
            ?.lineSequence()
            ?.map(String::trim)
            ?.filter(String::isNotBlank)
            ?.distinct()
            ?.take(BekuSettings.MAX_WIDGET_FAVORITES)
            ?.toList()
            .orEmpty()

        return BekuSettings(
            autoRefreezeEnabled = prefs.getBoolean(KEY_AUTO_REFREEZE, true),
            autoFreezeEnabled = prefs.getBoolean(KEY_AUTO_FREEZE, false),
            autoFreezeDays = prefs.getInt(KEY_AUTO_FREEZE_DAYS, 30)
                .takeIf { it in BekuSettings.AUTO_FREEZE_DAY_OPTIONS }
                ?: 30,
            autoFreezeExcluded = prefs.getStringSet(KEY_AUTO_FREEZE_EXCLUDED, emptySet())
                .orEmpty()
                .toSet(),
            autoFreezeLastRun = prefs.getLong(KEY_AUTO_FREEZE_LAST_RUN, 0L),
            autoFreezeLastBatch = prefs.getStringSet(KEY_AUTO_FREEZE_LAST_BATCH, emptySet())
                .orEmpty()
                .toSet(),
            autoFreezeNotify = prefs.getBoolean(KEY_AUTO_FREEZE_NOTIFY, true),
            widgetFavorites = favorites,
        )
    }

    fun save(settings: BekuSettings) {
        prefs.edit()
            .putBoolean(KEY_AUTO_REFREEZE, settings.autoRefreezeEnabled)
            .putBoolean(KEY_AUTO_FREEZE, settings.autoFreezeEnabled)
            .putInt(KEY_AUTO_FREEZE_DAYS, settings.autoFreezeDays)
            .putStringSet(KEY_AUTO_FREEZE_EXCLUDED, settings.autoFreezeExcluded)
            .putLong(KEY_AUTO_FREEZE_LAST_RUN, settings.autoFreezeLastRun)
            .putStringSet(KEY_AUTO_FREEZE_LAST_BATCH, settings.autoFreezeLastBatch)
            .putBoolean(KEY_AUTO_FREEZE_NOTIFY, settings.autoFreezeNotify)
            .putString(
                KEY_WIDGET_FAVORITES,
                settings.widgetFavorites.take(BekuSettings.MAX_WIDGET_FAVORITES)
                    .joinToString("\n"),
            )
            .apply()
    }

    fun update(transform: (BekuSettings) -> BekuSettings): BekuSettings {
        val updated = transform(load())
        save(updated)
        return updated
    }

    private companion object {
        const val PREFS_NAME = "beku_settings"
        const val KEY_AUTO_REFREEZE = "auto_refreeze_enabled"
        const val KEY_AUTO_FREEZE = "auto_freeze_enabled"
        const val KEY_AUTO_FREEZE_DAYS = "auto_freeze_days"
        const val KEY_AUTO_FREEZE_EXCLUDED = "auto_freeze_excluded"
        const val KEY_AUTO_FREEZE_LAST_RUN = "auto_freeze_last_run"
        const val KEY_AUTO_FREEZE_LAST_BATCH = "auto_freeze_last_batch"
        const val KEY_AUTO_FREEZE_NOTIFY = "auto_freeze_notify"
        const val KEY_WIDGET_FAVORITES = "widget_favorites"
    }
}
