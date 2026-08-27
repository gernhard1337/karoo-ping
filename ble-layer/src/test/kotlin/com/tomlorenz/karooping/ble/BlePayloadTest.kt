package com.tomlorenz.karooping.ble

import com.tomlorenz.karooping.protocol.MessageType
import com.tomlorenz.karooping.protocol.PingCodec
import com.tomlorenz.karooping.protocol.ProtocolMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class BlePayloadTest {

    @Test
    fun shortNicknamePassesThroughUnchanged() {
        val message = ProtocolMessage(type = MessageType.PING, senderHash = 1, sequenceId = 1, nickname = "Tom")

        val payload = BlePayload.buildManufacturerPayload(message)
        val decoded = PingCodec.decode(payload)

        assertEquals("Tom", decoded?.nickname)
    }

    @Test
    fun payloadNeverExceedsTheLegacyAdvertisementBudget() {
        val message = ProtocolMessage(
            type = MessageType.PING,
            senderHash = 1,
            sequenceId = 1,
            nickname = "A very long nickname nobody actually needs",
        )

        val payload = BlePayload.buildManufacturerPayload(message)

        assertTrue(payload.size <= BlePayload.MAX_PROTOCOL_PAYLOAD_BYTES)
    }

    @Test
    fun longAsciiNicknameIsTruncatedButStillDecodes() {
        val message = ProtocolMessage(
            type = MessageType.PING,
            senderHash = 1,
            sequenceId = 1,
            nickname = "ThisNicknameIsDefinitelyTooLongForOnePacket",
        )

        val payload = BlePayload.buildManufacturerPayload(message)
        val decoded = PingCodec.decode(payload)

        assertNotNull(decoded?.nickname)
        assertTrue(decoded!!.nickname!!.length < message.nickname!!.length)
        assertTrue(message.nickname!!.startsWith(decoded.nickname!!))
    }

    @Test
    fun longNicknameWithMultiByteCharactersTruncatesOnACharacterBoundary() {
        // Every character here is a 2-byte UTF-8 sequence, so a naive byte-cut would
        // easily land mid-character and either throw or produce a mangled string.
        val message = ProtocolMessage(
            type = MessageType.PING,
            senderHash = 1,
            sequenceId = 1,
            nickname = "ü".repeat(20),
        )

        val payload = BlePayload.buildManufacturerPayload(message)
        val decoded = PingCodec.decode(payload)

        assertNotNull(decoded?.nickname)
        assertTrue(decoded!!.nickname!!.all { it == 'ü' })
    }

    @Test
    fun messageWithoutNicknameIsUnaffected() {
        val message = ProtocolMessage(type = MessageType.PING, senderHash = 1, sequenceId = 1)

        val payload = BlePayload.buildManufacturerPayload(message)
        val decoded = PingCodec.decode(payload)

        assertEquals(null, decoded?.nickname)
    }
}
