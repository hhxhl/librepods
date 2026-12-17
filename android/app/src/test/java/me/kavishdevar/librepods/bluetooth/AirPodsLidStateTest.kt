package me.kavishdevar.librepods.bluetooth

import org.junit.Assert.*
import org.junit.Test

class AirPodsLidStateTest {
    private fun advertisement(status: Int, lid: Int) = ByteArray(11).apply {
        this[5] = status.toByte()
        this[8] = lid.toByte()
    }

    @Test fun knownLidStatesRequireAnInCaseBud() {
        val open = AirPodsLidState.parse(advertisement(0x40, 0x01))
        assertEquals(AirPodsLidState.State.OPEN, open.state)
        assertTrue(open.isKnown)
        assertTrue(open.allowsAutoConnect)

        val closed = AirPodsLidState.parse(advertisement(0x40, 0x08))
        assertEquals(AirPodsLidState.State.CLOSED, closed.state)
        assertTrue(closed.isKnown)
        assertFalse(closed.allowsAutoConnect)
    }

    @Test fun zeroLidIsUnknownButStillAllowsReconnect() {
        for (status in listOf(0x00, 0x40)) {
            val lid = AirPodsLidState.parse(advertisement(status, 0))
            assertEquals(AirPodsLidState.State.UNKNOWN, lid.state)
            assertFalse(lid.isKnown)
            assertTrue(lid.allowsAutoConnect)
        }
    }

    @Test fun outsideCaseIsUnknownAndStillHonorsClosedFlag() {
        val openFlag = AirPodsLidState.parse(advertisement(0, 0x01))
        val closedFlag = AirPodsLidState.parse(advertisement(0, 0x08))
        assertEquals(AirPodsLidState.State.UNKNOWN, openFlag.state)
        assertEquals(AirPodsLidState.State.UNKNOWN, closedFlag.state)
        assertTrue(openFlag.allowsAutoConnect)
        assertFalse(closedFlag.allowsAutoConnect)
    }

    @Test fun preservesBothLegacyPoliciesForEveryStatusAndLidByte() {
        for (status in 0..255) for (lidByte in 0..255) {
            val lid = AirPodsLidState.parse(advertisement(status, lidByte))
            val wasKnown = lidByte != 0 && ((status shr 6) and 1) == 1
            val wasOpenFlag = ((lidByte shr 3) and 1) == 0
            assertEquals(wasKnown, lid.isKnown)
            assertEquals(wasOpenFlag, !lid.closedFlagSet)
            assertEquals(wasOpenFlag, lid.allowsAutoConnect)
            assertEquals(wasKnown && wasOpenFlag, lid.state == AirPodsLidState.State.OPEN)
            assertEquals(wasKnown && !wasOpenFlag, lid.state == AirPodsLidState.State.CLOSED)
            // The offloaded lid mask must agree with the receiver for every value.
            assertEquals(
                (lidByte and AirPodsLidState.CLOSED_FLAG_MASK) == 0,
                lid.allowsAutoConnect
            )
        }
    }

    @Test fun rejectsTruncatedLidFields() {
        for (size in 0..8) {
            assertThrows(IllegalArgumentException::class.java) {
                AirPodsLidState.parse(ByteArray(size))
            }
        }
    }
}
