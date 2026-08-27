package com.tomlorenz.karooping.protocol

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PingCodecTest {

    @Test
    fun encodeThenDecodeRoundTripsAllFields() {
        val message = ProtocolMessage(
            type = MessageType.PING,
            senderHash = 0x1A2B3C4D,
            sequenceId = 42,
            nickname = "Tom",
        )

        val decoded = PingCodec.decode(PingCodec.encode(message))

        assertEquals(message, decoded)
    }

    @Test
    fun encodeThenDecodeRoundTripsWithoutOptionalNickname() {
        val message = ProtocolMessage(
            type = MessageType.PING,
            senderHash = 7,
            sequenceId = 0,
        )

        val decoded = PingCodec.decode(PingCodec.encode(message))

        assertEquals(message, decoded)
    }

    @Test
    fun sequenceIdAtMaxValueRoundTrips() {
        val message = ProtocolMessage(type = MessageType.PING, senderHash = 1, sequenceId = 0xFFFF)

        val decoded = PingCodec.decode(PingCodec.encode(message))

        assertEquals(0xFFFF, decoded?.sequenceId)
    }

    @Test
    fun decodeReturnsNullForPayloadWithoutMagicByte() {
        val garbage = byteArrayOf(0x00, 0x01, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)

        assertNull(PingCodec.decode(garbage))
    }

    @Test
    fun decodeReturnsNullForPayloadShorterThanTheHeader() {
        val tooShort = byteArrayOf(0x4B, 0x01, 0x01)

        assertNull(PingCodec.decode(tooShort))
    }

    @Test
    fun decodeFallsBackToUnknownMessageTypeInsteadOfDiscardingTheMessage() {
        val message = ProtocolMessage(type = MessageType.PING, senderHash = 9, sequenceId = 1, nickname = "Ana")
        val bytes = PingCodec.encode(message)
        // Overwrite the message-type byte (offset 2) with a value no current enum entry uses.
        bytes[2] = 0x77

        val decoded = PingCodec.decode(bytes)

        assertEquals(MessageType.UNKNOWN, decoded?.type)
        assertEquals("Ana", decoded?.nickname) // fields after the header still parse fine
    }

    @Test
    fun decodeSkipsAnUnknownTrailingFieldInsteadOfCrashing() {
        val message = ProtocolMessage(type = MessageType.PING, senderHash = 3, sequenceId = 5, nickname = "Bo")
        val withUnknownField = PingCodec.encode(message) +
            byteArrayOf(0x50 /* unregistered field type */, 0x02, 0xAA.toByte(), 0xBB.toByte())

        val decoded = PingCodec.decode(withUnknownField)

        assertEquals("Bo", decoded?.nickname)
    }

    @Test
    fun oldSenderToNewReceiverPayloadWithoutReservedRoomIdFieldStillDecodes() {
        // v1 never emits ROOM_ID, so a plain encode() already represents an "old" sender.
        val oldStylePayload = PingCodec.encode(
            ProtocolMessage(type = MessageType.PING, senderHash = 11, sequenceId = 2, nickname = "Mo"),
        )

        val decoded = PingCodec.decode(oldStylePayload)

        assertEquals("Mo", decoded?.nickname)
        assertEquals(MessageType.PING, decoded?.type)
    }

    @Test
    fun newSenderToOldStyleDecodingUnrecognizedRoomIdFieldIsIgnoredKnownFieldsStillParse() {
        val base = ProtocolMessage(type = MessageType.PING, senderHash = 22, sequenceId = 8, nickname = "Eve")
        val roomIdValue = "room-42".toByteArray()
        val newStylePayload = PingCodec.encode(base) +
            byteArrayOf(FieldType.ROOM_ID.wireValue.toByte(), roomIdValue.size.toByte()) + roomIdValue

        val decoded = PingCodec.decode(newStylePayload)

        // v1 has no filtering logic for ROOM_ID - it is simply skipped, ping still surfaces.
        assertEquals("Eve", decoded?.nickname)
        assertEquals(22, decoded?.senderHash)
    }

    @Test
    fun negativeSenderHashRoundTripsViaUnsignedBytePacking() {
        val message = ProtocolMessage(type = MessageType.PING, senderHash = -1, sequenceId = 3)

        val decoded = PingCodec.decode(PingCodec.encode(message))

        assertEquals(-1, decoded?.senderHash)
        assertTrue(decoded?.type == MessageType.PING)
    }
}
