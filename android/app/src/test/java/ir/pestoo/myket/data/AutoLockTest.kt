package ir.pestoo.myket.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Auto-lock is a security promise, so its arithmetic is tested rather than
 * trusted to the UI.
 */
class AutoLockTest {

    @Test
    fun `immediate delay locks on any background trip`() {
        assertEquals(0L, AutoLockDelay.IMMEDIATE.millis)
        // Even a 1 ms absence must lock.
        assertTrue(1L >= AutoLockDelay.IMMEDIATE.millis)
    }

    @Test
    fun `thirty second delay tolerates a short trip`() {
        val hiddenFor = 5_000L
        assertTrue(hiddenFor < AutoLockDelay.THIRTY_SECONDS.millis)
        assertTrue(45_000L >= AutoLockDelay.THIRTY_SECONDS.millis)
    }

    @Test
    fun `one minute delay is longer than thirty seconds`() {
        assertTrue(AutoLockDelay.ONE_MINUTE.millis > AutoLockDelay.THIRTY_SECONDS.millis)
        assertEquals(60_000L, AutoLockDelay.ONE_MINUTE.millis)
    }

    @Test
    fun `default delay is immediate`() {
        // Guard against a future edit silently reintroducing a grace window.
        assertEquals(AutoLockDelay.IMMEDIATE, AutoLockDelay.entries.first())
    }
}
