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
 * A global selection that can span both rooms. Stale package names (apps that
 * were removed or uninstalled) are ignored by [partitionSelection].
 */
data class AppSelection(
    val active: List<AppItem> = emptyList(),
    val frozen: List<AppItem> = emptyList(),
) {
    val all: List<AppItem> get() = active + frozen
    val size: Int get() = active.size + frozen.size
    val isEmpty: Boolean get() = size == 0
}

/** Splits [selection] into the apps currently present in each room. */
fun partitionSelection(selection: Set<String>, rooms: AppRooms): AppSelection = AppSelection(
    active = rooms.active.filter { it.packageName in selection },
    frozen = rooms.frozen.filter { it.packageName in selection },
)

/**
 * Toggles a whole room in the selection. Used by the per-room "Pilih semua"
 * button: the first press selects every app in that room, the next clears it.
 */
fun toggleRoomSelection(selection: Set<String>, room: List<AppItem>): Set<String> {
    val packages = room.map { it.packageName }.toSet()
    if (packages.isEmpty()) return selection
    return if (packages.all { it in selection }) {
        selection - packages
    } else {
        selection + packages
    }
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

/** True when [app] matches a label or package-name search query. */
fun appMatchesQuery(app: AppItem, query: String): Boolean {
    val normalizedQuery = query.trim().lowercase()
    return normalizedQuery.isEmpty() ||
        app.label.lowercase().contains(normalizedQuery) ||
        app.packageName.lowercase().contains(normalizedQuery)
}

/** Narrows both home rooms to apps matching the home search query. */
fun filterAppRooms(rooms: AppRooms, query: String): AppRooms {
    if (query.isBlank()) return rooms
    return AppRooms(
        active = rooms.active.filter { appMatchesQuery(it, query) },
        frozen = rooms.frozen.filter { appMatchesQuery(it, query) },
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
    return apps.filter { app ->
        app.packageName !in managedPackages &&
            (showSystemApps || !app.isSystem) &&
            appMatchesQuery(app, query)
    }
}
