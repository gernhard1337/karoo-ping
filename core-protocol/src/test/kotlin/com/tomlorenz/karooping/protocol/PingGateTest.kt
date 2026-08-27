package com.tomlorenz.karooping.protocol

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PingGateTest {

    @Test
    fun `first ping from a sender is accepted`() {
        val gate = PingGate(cooldownMillis = 10_000, clock = { 0L })

        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 1))
    }

    @Test
    fun `repeated advertisement of the same sequenceId is deduped`() {
        val gate = PingGate(cooldownMillis = 10_000, clock = { 0L })

        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 1))
        assertFalse(gate.shouldAccept(senderHash = 1, sequenceId = 1))
        assertFalse(gate.shouldAccept(senderHash = 1, sequenceId = 1))
    }

    @Test
    fun `new sequenceId from same sender within cooldown is rejected`() {
        var now = 0L
        val gate = PingGate(cooldownMillis = 10_000, clock = { now })

        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 1))
        now = 5_000
        assertFalse(gate.shouldAccept(senderHash = 1, sequenceId = 2))
    }

    @Test
    fun `new sequenceId from same sender after cooldown elapses is accepted`() {
        var now = 0L
        val gate = PingGate(cooldownMillis = 10_000, clock = { now })

        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 1))
        now = 10_001
        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 2))
    }

    @Test
    fun `cooldown is tracked independently per sender`() {
        val gate = PingGate(cooldownMillis = 10_000, clock = { 0L })

        assertTrue(gate.shouldAccept(senderHash = 1, sequenceId = 1))
        assertTrue(gate.shouldAccept(senderHash = 2, sequenceId = 1))
    }
}
