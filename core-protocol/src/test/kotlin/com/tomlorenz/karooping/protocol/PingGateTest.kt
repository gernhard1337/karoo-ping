package com.tomlorenz.karooping.protocol

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PingGateTest {

    @Test
    fun firstPingFromASenderIsAccepted() {
        val gate = PingGate(cooldownMillis = 10_000, clock = { 0L })

        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 1))
    }

    @Test
    fun repeatedAdvertisementOfTheSameSequenceIdIsDeduped() {
        val gate = PingGate(cooldownMillis = 10_000, clock = { 0L })

        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 1))
        assertFalse(gate.shouldAccept(senderHash = 1, sequenceId = 1))
        assertFalse(gate.shouldAccept(senderHash = 1, sequenceId = 1))
    }

    @Test
    fun newSequenceIdFromSameSenderWithinCooldownIsRejected() {
        var now = 0L
        val gate = PingGate(cooldownMillis = 10_000, clock = { now })

        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 1))
        now = 5_000
        assertFalse(gate.shouldAccept(senderHash = 1, sequenceId = 2))
    }

    @Test
    fun newSequenceIdFromSameSenderAfterCooldownElapsesIsAccepted() {
        var now = 0L
        val gate = PingGate(cooldownMillis = 10_000, clock = { now })

        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 1))
        now = 10_001
        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 2))
    }

    @Test
    fun cooldownIsTrackedIndependentlyPerSender() {
        val gate = PingGate(cooldownMillis = 10_000, clock = { 0L })

        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 1))
        assertTrue(gate.shouldAccept(senderHash = 2, sequenceId = 1))
    }
}
