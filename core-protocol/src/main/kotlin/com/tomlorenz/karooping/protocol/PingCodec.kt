package com.tomlorenz.karooping.protocol

import java.nio.charset.StandardCharsets

/**
 * Encodes/decodes [ProtocolMessage] to/from the wire format:
 *
 * `[Magic:1][Version:1][MessageType:1][SequenceId:2][SenderHash:4][TLV...]`
 *
 * where each TLV block is `[FieldType:1][Length:1][Value:Length]`.
 *
 * Decoding is deliberately lenient so old and new devices stay interoperable: an
 * unrecognized field type is skipped using its length byte (not treated as an error),
 * and an unrecognized message type falls back to [MessageType.UNKNOWN] instead of the
 * whole message being discarded.
 */
object PingCodec {
    private const val MAGIC: Int = 0x4B
    private const val PROTOCOL_VERSION: Int = 1
    private const val HEADER_SIZE = 9 // magic + version + type + 2 seq + 4 sender

    fun encode(message: ProtocolMessage): ByteArray {
        val fields: ByteArray = message.nickname
            ?.let { nickname -> encodeField(FieldType.NICKNAME.wireValue, nickname.toByteArray(StandardCharsets.UTF_8)) }
            ?: ByteArray(0)

        val header = ByteArray(HEADER_SIZE)
        header[0] = MAGIC.toByte()
        header[1] = PROTOCOL_VERSION.toByte()
        header[2] = message.type.wireValue.toByte()
        header[3] = (message.sequenceId ushr 8).toByte()
        header[4] = message.sequenceId.toByte()
        header[5] = (message.senderHash ushr 24).toByte()
        header[6] = (message.senderHash ushr 16).toByte()
        header[7] = (message.senderHash ushr 8).toByte()
        header[8] = message.senderHash.toByte()

        return header + fields
    }

    fun decode(bytes: ByteArray): ProtocolMessage? {
        if (bytes.size < HEADER_SIZE) return null
        if ((bytes[0].toInt() and 0xFF) != MAGIC) return null

        val type = MessageType.fromWireValue(bytes[2].toInt() and 0xFF)
        val sequenceId = ((bytes[3].toInt() and 0xFF) shl 8) or (bytes[4].toInt() and 0xFF)
        val senderHash = ((bytes[5].toInt() and 0xFF) shl 24) or
            ((bytes[6].toInt() and 0xFF) shl 16) or
            ((bytes[7].toInt() and 0xFF) shl 8) or
            (bytes[8].toInt() and 0xFF)

        var nickname: String? = null
        var offset = HEADER_SIZE
        while (offset + 2 <= bytes.size) {
            val fieldTypeValue = bytes[offset].toInt() and 0xFF
            val length = bytes[offset + 1].toInt() and 0xFF
            val valueStart = offset + 2
            val valueEnd = valueStart + length
            if (valueEnd > bytes.size) break // truncated trailing field, stop parsing

            if (fieldTypeValue == FieldType.NICKNAME.wireValue) {
                nickname = String(bytes, valueStart, length, StandardCharsets.UTF_8)
            }
            // Any other field type - including the reserved ROOM_ID - is unknown to
            // v1 and simply skipped by advancing past its declared length.

            offset = valueEnd
        }

        return ProtocolMessage(
            type = type,
            senderHash = senderHash,
            sequenceId = sequenceId,
            nickname = nickname,
        )
    }

    private fun encodeField(fieldType: Int, value: ByteArray): ByteArray {
        require(value.size <= 0xFF) { "Field value too long: ${value.size} bytes" }
        return byteArrayOf(fieldType.toByte(), value.size.toByte()) + value
    }
}
