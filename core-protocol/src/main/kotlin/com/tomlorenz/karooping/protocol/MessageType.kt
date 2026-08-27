package com.tomlorenz.karooping.protocol

/**
 * Wire values are fixed once assigned - never renumber existing entries,
 * only append new ones, so old and new devices decode each other's messages.
 */
enum class MessageType(val wireValue: Int) {
    PING(0x01),

    // Reserved for future use - not implemented in v1.
    // PAUSE_NEEDED(0x02),
    // PROBLEM(0x03),
    // REGROUP(0x04),
    // LOCATION_SHARE(0x05),

    UNKNOWN(0xFF),
    ;

    companion object {
        fun fromWireValue(value: Int): MessageType = entries.firstOrNull { it.wireValue == value } ?: UNKNOWN
    }
}
