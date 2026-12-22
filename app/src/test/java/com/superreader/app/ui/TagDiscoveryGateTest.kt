package com.superreader.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TagDiscoveryGateTest {
    @Test
    fun suppressesSameTagRightAfterResultButAllowsSecondPassAndRetap() {
        var now = 1_000L
        val gate = TagDiscoveryGate { now }

        assertTrue(gate.shouldAccept("uid-A|IsoDep"))
        assertTrue(gate.shouldAccept("idm-F|NfcF", allowDuringSuppression = true))
        gate.onReportReady()

        assertFalse(gate.shouldAccept("uid-A|IsoDep"))
        assertFalse(gate.shouldAccept("idm-F|NfcF"))
        assertTrue(gate.shouldAccept("uid-B|IsoDep"))

        now += 601L
        assertTrue(gate.shouldAccept("uid-A|IsoDep"))
    }
}
