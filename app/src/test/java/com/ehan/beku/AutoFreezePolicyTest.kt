package com.ehan.beku

import com.ehan.beku.data.AppItem
import com.ehan.beku.data.shouldAutoFreeze
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoFreezePolicyTest {

    private val cutoff = 1_000_000L
    private val managed = setOf("com.example.old")

    private fun app(
        packageName: String = "com.example.old",
        isSystem: Boolean = false,
        isFrozen: Boolean = false,
    ) = AppItem(
        packageName = packageName,
        label = "Example",
        isSystem = isSystem,
        isFrozen = isFrozen,
        icon = null,
    )

    @Test
    fun unusedManagedAppIsFrozen() {
        assertTrue(
            shouldAutoFreeze(
                app = app(),
                managedPackages = managed,
                excludedPackages = emptySet(),
                lastUsed = cutoff - 1,
                cutoff = cutoff,
                isRunning = false,
            ),
        )
    }

    @Test
    fun recentlyUsedAppIsKept() {
        assertFalse(
            shouldAutoFreeze(
                app = app(),
                managedPackages = managed,
                excludedPackages = emptySet(),
                lastUsed = cutoff,
                cutoff = cutoff,
                isRunning = false,
            ),
        )
    }

    @Test
    fun unknownUsageIsSkipped() {
        assertFalse(
            shouldAutoFreeze(
                app = app(),
                managedPackages = managed,
                excludedPackages = emptySet(),
                lastUsed = null,
                cutoff = cutoff,
                isRunning = false,
            ),
        )
        assertFalse(
            shouldAutoFreeze(
                app = app(),
                managedPackages = managed,
                excludedPackages = emptySet(),
                lastUsed = 0L,
                cutoff = cutoff,
                isRunning = false,
            ),
        )
    }

    @Test
    fun excludedRunningSystemFrozenAndUnmanagedAppsAreNeverFrozen() {
        val base = { item: AppItem, excluded: Set<String>, running: Boolean ->
            shouldAutoFreeze(
                app = item,
                managedPackages = managed,
                excludedPackages = excluded,
                lastUsed = cutoff - 1,
                cutoff = cutoff,
                isRunning = running,
            )
        }
        assertFalse(base(app(), setOf("com.example.old"), false))
        assertFalse(base(app(), emptySet(), true))
        assertFalse(base(app(isSystem = true), emptySet(), false))
        assertFalse(base(app(isFrozen = true), emptySet(), false))
        assertFalse(base(app(packageName = "com.example.other"), emptySet(), false))
    }
}
