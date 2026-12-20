package com.ehan.beku

import com.ehan.beku.data.AppFilter
import com.ehan.beku.data.AppItem
import com.ehan.beku.data.countAppStatuses
import com.ehan.beku.data.filterAppItems
import org.junit.Assert.assertEquals
import org.junit.Test

class AppFilterTest {

    private val apps = listOf(
        AppItem("com.whatsapp", "WhatsApp", isSystem = false, isFrozen = false, icon = null),
        AppItem("com.instagram.android", "Instagram", isSystem = false, isFrozen = true, icon = null),
        AppItem("com.spotify.music", "Spotify", isSystem = false, isFrozen = true, icon = null),
        AppItem("com.android.settings", "Pengaturan", isSystem = true, isFrozen = false, icon = null),
    )

    @Test
    fun hidesSystemAppsByDefault() {
        val result = filterAppItems(apps, query = "", filter = AppFilter.ALL, showSystemApps = false)
        assertEquals(listOf("com.whatsapp", "com.instagram.android", "com.spotify.music"), result.map { it.packageName })
    }

    @Test
    fun showsSystemAppsWhenEnabled() {
        val result = filterAppItems(apps, query = "", filter = AppFilter.ALL, showSystemApps = true)
        assertEquals(4, result.size)
    }

    @Test
    fun filtersFrozenApps() {
        val result = filterAppItems(apps, query = "", filter = AppFilter.FROZEN, showSystemApps = false)
        assertEquals(listOf("com.instagram.android", "com.spotify.music"), result.map { it.packageName })
    }

    @Test
    fun filtersActiveApps() {
        val result = filterAppItems(apps, query = "", filter = AppFilter.ACTIVE, showSystemApps = false)
        assertEquals(listOf("com.whatsapp"), result.map { it.packageName })
    }

    @Test
    fun searchMatchesLabelAndPackageIgnoringCase() {
        val byLabel = filterAppItems(apps, query = "  SPOT ", filter = AppFilter.ALL, showSystemApps = false)
        assertEquals(listOf("com.spotify.music"), byLabel.map { it.packageName })

        val byPackage = filterAppItems(apps, query = "instagram", filter = AppFilter.ALL, showSystemApps = false)
        assertEquals(listOf("com.instagram.android"), byPackage.map { it.packageName })
    }

    @Test
    fun countsRespectSystemVisibility() {
        val withoutSystem = countAppStatuses(apps, showSystemApps = false)
        assertEquals(3, withoutSystem.total)
        assertEquals(1, withoutSystem.active)
        assertEquals(2, withoutSystem.frozen)

        val withSystem = countAppStatuses(apps, showSystemApps = true)
        assertEquals(4, withSystem.total)
        assertEquals(2, withSystem.active)
        assertEquals(2, withSystem.frozen)
    }
}
