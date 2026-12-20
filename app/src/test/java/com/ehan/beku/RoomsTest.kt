package com.ehan.beku

import com.ehan.beku.data.AppItem
import com.ehan.beku.data.buildAppRooms
import com.ehan.beku.data.filterAppRooms
import com.ehan.beku.data.filterPickerApps
import com.ehan.beku.data.partitionSelection
import com.ehan.beku.data.toggleRoomSelection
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

    @Test
    fun selectionCanMixActiveAndFrozenAppsAndIgnoresUnknownPackages() {
        val rooms = buildAppRooms(
            apps,
            setOf("com.whatsapp", "com.instagram.android", "com.gojek.app", "com.spotify.music"),
        )
        val selected = partitionSelection(
            setOf("com.whatsapp", "com.instagram.android", "com.not.installed"),
            rooms,
        )

        assertEquals(listOf("com.whatsapp"), selected.active.map { it.packageName })
        assertEquals(listOf("com.instagram.android"), selected.frozen.map { it.packageName })
        assertEquals(
            listOf("com.whatsapp", "com.instagram.android"),
            selected.all.map { it.packageName },
        )
        assertEquals(2, selected.size)
    }

    @Test
    fun roomSelectAllTogglesOnlyThatRoom() {
        val rooms = buildAppRooms(
            apps,
            setOf("com.whatsapp", "com.gojek.app", "com.instagram.android", "com.spotify.music"),
        )

        val activeSelected = toggleRoomSelection(emptySet(), rooms.active)
        assertEquals(setOf("com.whatsapp", "com.gojek.app"), activeSelected)

        val bothRooms = toggleRoomSelection(activeSelected, rooms.frozen)
        assertEquals(
            setOf("com.whatsapp", "com.gojek.app", "com.instagram.android", "com.spotify.music"),
            bothRooms,
        )

        val activeCleared = toggleRoomSelection(bothRooms, rooms.active)
        assertEquals(setOf("com.instagram.android", "com.spotify.music"), activeCleared)
    }

    @Test
    fun selectingAnEmptyRoomDoesNotChangeSelection() {
        val selection = setOf("com.whatsapp")
        assertEquals(selection, toggleRoomSelection(selection, emptyList()))
    }

    @Test
    fun homeSearchFiltersBothRoomsByLabelOrPackage() {
        val rooms = buildAppRooms(
            apps,
            setOf("com.whatsapp", "com.gojek.app", "com.instagram.android", "com.spotify.music"),
        )

        val byLabel = filterAppRooms(rooms, "  GO ")
        assertEquals(listOf("com.gojek.app"), byLabel.active.map { it.packageName })
        assertTrue(byLabel.frozen.isEmpty())

        val byPackage = filterAppRooms(rooms, "instagram")
        assertTrue(byPackage.active.isEmpty())
        assertEquals(listOf("com.instagram.android"), byPackage.frozen.map { it.packageName })
    }

    @Test
    fun blankHomeSearchKeepsAllRooms() {
        val rooms = buildAppRooms(
            apps,
            setOf("com.whatsapp", "com.instagram.android"),
        )

        assertEquals(rooms, filterAppRooms(rooms, "   "))
    }
}
