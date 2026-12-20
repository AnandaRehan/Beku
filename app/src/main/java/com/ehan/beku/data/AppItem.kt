package com.ehan.beku.data

import androidx.compose.ui.graphics.ImageBitmap

data class AppItem(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val isFrozen: Boolean,
    val icon: ImageBitmap?,
)

/** The two home rooms: apps that are active and apps that are frozen. */
data class AppRooms(
    val active: List<AppItem> = emptyList(),
    val frozen: List<AppItem> = emptyList(),
) {
    val isEmpty: Boolean get() = active.isEmpty() && frozen.isEmpty()
}

/**
 * Splits the added ([managedPackages]) apps into the two rooms according to
 * their real enabled state. Apps that were not added are not shown.
 */
fun buildAppRooms(apps: List<AppItem>, managedPackages: Set<String>): AppRooms {
    val managed = apps.filter { it.packageName in managedPackages }
    return AppRooms(
        active = managed.filter { !it.isFrozen },
        frozen = managed.filter { it.isFrozen },
    )
}

/**
 * Pure filter for the add-app picker: installed apps that have not been added
 * yet, optionally including system apps, narrowed by the search query.
 */
fun filterPickerApps(
    apps: List<AppItem>,
    managedPackages: Set<String>,
    query: String,
    showSystemApps: Boolean,
): List<AppItem> {
    val normalizedQuery = query.trim().lowercase()
    return apps.filter { app ->
        app.packageName !in managedPackages &&
            (showSystemApps || !app.isSystem) &&
            (normalizedQuery.isEmpty() ||
                app.label.lowercase().contains(normalizedQuery) ||
                app.packageName.lowercase().contains(normalizedQuery))
    }
}
