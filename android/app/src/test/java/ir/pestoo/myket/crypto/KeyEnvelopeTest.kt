package ir.pestoo.myket.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Passcode changes must not lock the user out and must not invalidate the
 * recovery code they wrote down. These tests encode both promises.
 */
class KeyEnvelopeTest {

    private val passcode = "123456"
    private val recovery = "ABCD2345EFGH6789JKLM"

    @Test
    fun `new passcode unlocks while the recovery code still works`() {
        val (envelope, dataKey) = KeyEnvelope.create(passcode, recovery)

        val rotated = KeyEnvelope.withNewPasscode(envelope, dataKey, "newpass")

        assertArrayEquals(dataKey, KeyEnvelope.unwrap(rotated, "newpass"))
        // The old passcode must stop working.
        var oldFailed = false
        try {
            KeyEnvelope.unwrap(rotated, passcode)
        } catch (_: Exception) {
            oldFailed = true
        }
        assertTrue("old passcode must be rejected", oldFailed)
        // The recovery code is the escape hatch and must survive the change.
        assertArrayEquals(dataKey, KeyEnvelope.unwrapWithRecovery(rotated, recovery))
    }

    @Test
    fun `new recovery code keeps the passcode working`() {
        val (envelope, dataKey) = KeyEnvelope.create(passcode, recovery)
        val newCode = "ZZZZ1111YYYY2222XXXX"

        val rotated = KeyEnvelope.withNewRecoveryCode(envelope, dataKey, passcode, newCode)

        assertArrayEquals(dataKey, KeyEnvelope.unwrap(rotated, passcode))
        assertArrayEquals(dataKey, KeyEnvelope.unwrapWithRecovery(rotated, newCode))

        var oldCodeFailed = false
        try {
            KeyEnvelope.unwrapWithRecovery(rotated, recovery)
        } catch (_: Exception) {
            oldCodeFailed = true
        }
        assertTrue("old recovery code must stop working", oldCodeFailed)
    }

    @Test
    fun `recovery code tolerates spaces, dashes and lower case`() {
        val (envelope, dataKey) = KeyEnvelope.create(passcode, recovery)
        val typed = recovery.lowercase().chunked(4).joinToString(" - ")
        assertArrayEquals(dataKey, KeyEnvelope.unwrapWithRecovery(envelope, typed))
    }

    @Test
    fun `wrong passcode cannot unwrap`() {
        val (envelope, _) = KeyEnvelope.create(passcode, recovery)
        assertNull(runCatching { KeyEnvelope.unwrap(envelope, "999999") }.getOrNull())
    }

    @Test
    fun `envelope survives a json round trip`() {
        val (envelope, dataKey) = KeyEnvelope.create(passcode, recovery)
        val restored = KeyEnvelope.fromJson(envelope.toJson())
        assertNotNull(restored)
        assertArrayEquals(dataKey, KeyEnvelope.unwrap(restored, passcode))
    }

    @Test
    fun `a pattern-length passcode can replace a pin`() {
        // Patterns are stored as dot strings such as "0124"; changing a six-digit
        // PIN to a four-dot pattern used to throw PASSCODE_TOO_SHORT.
        val (envelope, dataKey) = KeyEnvelope.create("123456", recovery)
        val rotated = KeyEnvelope.withNewPasscode(envelope, dataKey, "0124")
        assertArrayEquals(dataKey, KeyEnvelope.unwrap(rotated, "0124"))
    }

    @Test
    fun `changing the passcode does not change the salt`() {
        val (envelope, dataKey) = KeyEnvelope.create(passcode, recovery)
        val rotated = KeyEnvelope.withNewPasscode(envelope, dataKey, "another1")
        assertArrayEquals(envelope.salt, rotated.salt)
        assertFalse(envelope.wrappedDataKey.contentEquals(rotated.wrappedDataKey))
    }
}
