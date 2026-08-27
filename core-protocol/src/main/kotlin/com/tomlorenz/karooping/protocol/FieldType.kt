package com.tomlorenz.karooping.protocol

/**
 * TLV field type registry. Wire values are fixed once assigned - never renumber,
 * only append, so unknown fields can be skipped instead of breaking decoding.
 */
enum class FieldType(val wireValue: Int) {
    NICKNAME(0x01),

    /**
     * Reserved for a future room/channel filter so only devices that were told the
     * same room id react to each other's pings. Not implemented in v1: senders never
     * write this field, and receivers only skip over it via the generic unknown-field
     * path below - there is no filtering logic yet.
     */
    ROOM_ID(0x0A),
    ;

    companion object {
        fun fromWireValue(value: Int): FieldType? = entries.firstOrNull { it.wireValue == value }
    }
}
