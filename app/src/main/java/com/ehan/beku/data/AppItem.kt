package com.ehan.beku.data

import androidx.compose.ui.graphics.ImageBitmap

data class AppItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isFrozen: Boolean,
    val icon: ImageBitmap?,
)

enum class AppFilter {
    ALL,
    ACTIVE,
    FROZEN,
}

data class AppStatusCounts(
    val total: Int = 0,
    val active: Int = 0,
    val frozen: Int = 0,
)

/** Pure filter used by the UI and covered by unit tests. */
fun filterAppItems(
    apps: List<AppItem>,
    query: String,
    filter: AppFilter,
    showSystemApps: Boolean,
): List<AppItem> {
    val normalizedQuery = query.trim().lowercase()
    return apps.filter { app ->
        val matchesVisibility = showSystemApps || !app.isSystem
        val matchesFilter = when (filter) {
            AppFilter.ALL -> true
            AppFilter.ACTIVE -> !app.isFrozen
            AppFilter.FROZEN -> app.isFrozen
        }
        val matchesQuery = normalizedQuery.isEmpty() ||
            app.label.lowercase().contains(normalizedQuery) ||
            app.packageName.lowercase().contains(normalizedQuery)
        matchesVisibility && matchesFilter && matchesQuery
    }
}

fun countAppStatuses(apps: List<AppItem>, showSystemApps: Boolean): AppStatusCounts {
    val pool = if (showSystemApps) apps else apps.filter { !it.isSystem }
    val frozen = pool.count { it.isFrozen }
    return AppStatusCounts(
        total = pool.size,
        active = pool.size - frozen,
        frozen = frozen,
    )
}
