package com.tomlorenz.karooping.protocol

/**
 * Decoded wire message.
 *
 * @param senderHash 4-byte identifier derived from the sender's device id, used for
 *   dedupe/cooldown - not a security mechanism, just a way to tell devices apart.
 * @param sequenceId 0-65535, incremented by the sender on every ping it broadcasts.
 * @param nickname optional human-readable sender name (NICKNAME field), absent if the
 *   sender didn't include it or if decoding that field failed.
 */
data class ProtocolMessage(
    val type: MessageType,
    val senderHash: Int,
    val sequenceId: Int,
    val nickname: String? = null,
)
