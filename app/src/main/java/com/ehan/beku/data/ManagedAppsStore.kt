package com.ehan.beku.data

import android.content.Context

/** Persists which packages were added to Beku's home rooms. */
class ManagedAppsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): Set<String> =
        prefs.getStringSet(KEY_PACKAGES, emptySet()).orEmpty().toSet()

    fun save(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_PACKAGES, packages).apply()
    }

    private companion object {
        const val PREFS_NAME = "beku_rooms"
        const val KEY_PACKAGES = "managed_packages"
    }
}
