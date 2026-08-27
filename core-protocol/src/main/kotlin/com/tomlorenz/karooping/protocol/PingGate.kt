package com.tomlorenz.karooping.protocol

/**
 * Decides whether an incoming ping should be surfaced to the user, based on:
 *  - dedupe: a BLE advertisement is broadcast repeatedly for a few seconds, so the
 *    same (sender, sequenceId) is seen many times and must only be accepted once.
 *  - cooldown: rate-limits how often a single sender can trigger a new alert.
 *
 * Not thread-safe; callers are expected to serialize access (e.g. from a single
 * scanner callback dispatcher).
 */
class PingGate(
    private val cooldownMillis: Long = DEFAULT_COOLDOWN_MILLIS,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private data class SenderState(val lastSequenceId: Int, val lastAcceptedAtMillis: Long)

    private val stateBySender = mutableMapOf<Int, SenderState>()

    fun shouldAccept(senderHash: Int, sequenceId: Int): Boolean {
        val now = clock()
        val previous = stateBySender[senderHash]

        if (previous != null && previous.lastSequenceId == sequenceId) {
            return false // repeat of an already-processed advertisement
        }
        if (previous != null && now - previous.lastAcceptedAtMillis < cooldownMillis) {
            return false // sender is still on cooldown
        }

        stateBySender[senderHash] = SenderState(sequenceId, now)
        return true
    }

    companion object {
        const val DEFAULT_COOLDOWN_MILLIS: Long = 10_000L
    }
}
