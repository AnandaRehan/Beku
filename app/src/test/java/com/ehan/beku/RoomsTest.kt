package com.ehan.beku

import com.ehan.beku.data.AppItem
import com.ehan.beku.data.buildAppRooms
import com.ehan.beku.data.filterPickerApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomsTest {

    private val apps = listOf(
        AppItem("com.whatsapp", "WhatsApp", isSystem = false, isFrozen = false, icon = null),
        AppItem("com.instagram.android", "Instagram", isSystem = false, isFrozen = true, icon = null),
        AppItem("com.gojek.app", "Gojek", isSystem = false, isFrozen = false, icon = null),
        AppItem("com.spotify.music", "Spotify", isSystem = false, isFrozen = true, icon = null),
        AppItem("com.android.settings", "Pengaturan", isSystem = true, isFrozen = false, icon = null),
        AppItem("com.android.nfc", "NFC", isSystem = true, isFrozen = true, icon = null),
    )

    @Test
    fun onlyManagedAppsAppearInRooms() {
        val rooms = buildAppRooms(apps, setOf("com.whatsapp", "com.instagram.android", "com.gojek.app"))

        assertEquals(
            listOf("com.whatsapp", "com.gojek.app"),
            rooms.active.map { it.packageName },
        )
        assertEquals(
            listOf("com.instagram.android"),
            rooms.frozen.map { it.packageName },
        )
    }

    @Test
    fun frozenStateDecidesTheRoom() {
        val rooms = buildAppRooms(apps, setOf("com.spotify.music", "com.android.nfc"))

        assertTrue(rooms.active.isEmpty())
        assertEquals(
            listOf("com.spotify.music", "com.android.nfc"),
            rooms.frozen.map { it.packageName },
        )
    }

    @Test
    fun noManagedPackagesMeansEmptyRooms() {
        val rooms = buildAppRooms(apps, emptySet())

        assertTrue(rooms.isEmpty)
        assertTrue(rooms.active.isEmpty())
        assertTrue(rooms.frozen.isEmpty())
    }

    @Test
    fun unknownManagedPackagesAreIgnored() {
        val rooms = buildAppRooms(apps, setOf("com.not.installed", "com.whatsapp"))

        assertEquals(listOf("com.whatsapp"), rooms.active.map { it.packageName })
        assertTrue(rooms.frozen.isEmpty())
    }

    @Test
    fun pickerOnlyOffersAppsNotYetAdded() {
        val managed = setOf("com.whatsapp", "com.instagram.android")
        val picker = filterPickerApps(apps, managed, query = "", showSystemApps = false)

        assertEquals(
            listOf("com.gojek.app", "com.spotify.music"),
            picker.map { it.packageName },
        )
    }

    @Test
    fun pickerHidesSystemAppsUnlessEnabled() {
        val hidden = filterPickerApps(apps, emptySet(), query = "", showSystemApps = false)
        assertEquals(4, hidden.size)
        assertTrue(hidden.none { it.isSystem })

        val shown = filterPickerApps(apps, emptySet(), query = "", showSystemApps = true)
        assertEquals(6, shown.size)
    }

    @Test
    fun pickerSearchMatchesLabelAndPackageIgnoringCase() {
        val byLabel = filterPickerApps(apps, emptySet(), query = "  SPOT ", showSystemApps = false)
        assertEquals(listOf("com.spotify.music"), byLabel.map { it.packageName })

        val byPackage = filterPickerApps(apps, emptySet(), query = "instagram", showSystemApps = false)
        assertEquals(listOf("com.instagram.android"), byPackage.map { it.packageName })
    }

    @Test
    fun pickerNeverSuggestsAlreadyManagedApps() {
        val managed = setOf("com.gojek.app", "com.android.settings")
        val result = filterPickerApps(apps, managed, query = "gojek", showSystemApps = true)

        assertTrue(result.isEmpty())
    }
}
