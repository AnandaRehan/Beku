package com.ehan.beku

import com.ehan.beku.data.AppPresence
import com.ehan.beku.data.RefreezeDecision
import com.ehan.beku.data.RefreezeTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RefreezeTrackerTest {

    private var now = 0L

    private fun tracker() = RefreezeTracker(clock = { now })

    @Test
    fun waitsDuringLaunchGracePeriod() {
        val tracker = tracker()
        now = 5_000

        assertEquals(RefreezeDecision.WAIT, tracker.observe(AppPresence(processAlive = true, inRecents = true)))
        assertEquals(RefreezeDecision.WAIT, tracker.observe(AppPresence(processAlive = false, inRecents = false)))
    }

    @Test
    fun waitsWhileAppIsAliveInRecents() {
        val tracker = tracker()
        now = 20_000

        assertEquals(RefreezeDecision.WAIT, tracker.observe(AppPresence(processAlive = true, inRecents = true)))
    }

    @Test
    fun freezesWhenProcessDies() {
        val tracker = tracker()
        now = 20_000
        tracker.observe(AppPresence(processAlive = true, inRecents = true))

        now = 40_000
        assertEquals(
            RefreezeDecision.FREEZE,
            tracker.observe(AppPresence(processAlive = false, inRecents = true)),
        )
    }

    @Test
    fun freezesWhenRemovedFromRecentsWhileProcessLingers() {
        val tracker = tracker()
        now = 20_000
        tracker.observe(AppPresence(processAlive = true, inRecents = true))

        now = 40_000
        assertEquals(
            RefreezeDecision.FREEZE,
            tracker.observe(AppPresence(processAlive = true, inRecents = false)),
        )
    }

    @Test
    fun freezesWhenBothSignalsDisappear() {
        val tracker = tracker()
        now = 20_000
        tracker.observe(AppPresence(processAlive = true, inRecents = true))

        now = 40_000
        assertEquals(
            RefreezeDecision.FREEZE,
            tracker.observe(AppPresence(processAlive = false, inRecents = false)),
        )
    }

    @Test
    fun restoresFrozenStateIfAppNeverShowsUp() {
        val tracker = tracker()
        now = 30_000
        assertEquals(RefreezeDecision.WAIT, tracker.observe(AppPresence(processAlive = false, inRecents = false)))

        now = 60_000
        assertEquals(RefreezeDecision.FREEZE, tracker.observe(AppPresence(processAlive = false, inRecents = false)))
    }

    @Test
    fun watchExpiresAfterMaxWait() {
        val tracker = tracker()
        now = 20_000
        tracker.observe(AppPresence(processAlive = true, inRecents = true))

        assertFalse(tracker.isExpired())
        now = RefreezeTracker.MAX_WAIT_MS + 1
        assertTrue(tracker.isExpired())
    }
}
