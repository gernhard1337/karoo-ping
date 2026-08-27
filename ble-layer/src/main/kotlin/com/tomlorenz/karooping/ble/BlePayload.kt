package com.tomlorenz.karooping.ble

import com.tomlorenz.karooping.protocol.PingCodec
import com.tomlorenz.karooping.protocol.ProtocolMessage

/**
 * Fits a [ProtocolMessage] into the payload budget of a legacy (non-extended) BLE
 * advertisement.
 *
 * A legacy advertisement is capped at 31 bytes total. After the flags AD structure
 * the platform always adds (3 bytes) and the manufacturer-data AD structure header
 * (length + type + 2-byte company id = 4 bytes), [MAX_PROTOCOL_PAYLOAD_BYTES] bytes
 * remain for our TLV payload. A long nickname is truncated to fit rather than
 * silently failing to advertise at all.
 *
 * Pure Kotlin, no Android dependency - unit-testable on the JVM without a device.
 */
object BlePayload {
    const val MAX_PROTOCOL_PAYLOAD_BYTES = 24

    private const val PROTOCOL_HEADER_BYTES = 9 // magic + version + type + sequenceId(2) + senderHash(4)
    private const val TLV_FIELD_OVERHEAD_BYTES = 2 // fieldType byte + length byte
    private const val MAX_NICKNAME_BYTES =
        MAX_PROTOCOL_PAYLOAD_BYTES - PROTOCOL_HEADER_BYTES - TLV_FIELD_OVERHEAD_BYTES

    fun buildManufacturerPayload(message: ProtocolMessage): ByteArray {
        val fitted = message.copy(nickname = message.nickname?.let(::truncateUtf8ToNicknameBudget))
        val payload = PingCodec.encode(fitted)
        check(payload.size <= MAX_PROTOCOL_PAYLOAD_BYTES) {
            "Encoded ping (${payload.size}B) exceeds the BLE legacy advertisement budget " +
                "($MAX_PROTOCOL_PAYLOAD_BYTES B)"
        }
        return payload
    }

    private fun truncateUtf8ToNicknameBudget(nickname: String): String {
        val bytes = nickname.toByteArray(Charsets.UTF_8)
        if (bytes.size <= MAX_NICKNAME_BYTES) return nickname

        var end = MAX_NICKNAME_BYTES
        // A UTF-8 continuation byte matches the bit pattern 10xxxxxx. If the byte right
        // after our cut point is one, we sliced through the middle of a multi-byte
        // character (e.g. "ü"); back off until the cut lands on a character boundary.
        while (end > 0 && (bytes[end].toInt() and 0xC0) == 0x80) end--

        return String(bytes, 0, end, Charsets.UTF_8)
    }
}
