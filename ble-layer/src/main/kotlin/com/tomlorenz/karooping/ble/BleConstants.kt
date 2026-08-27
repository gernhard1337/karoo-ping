package com.tomlorenz.karooping.ble

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

object BleConstants {
    /**
     * 0xFFFF is reserved by the Bluetooth SIG for internal/interoperability testing
     * before a real Company ID has been assigned - appropriate here since this is a
     * private, non-commercial protocol, not a product shipping under our own ID.
     */
    const val MANUFACTURER_ID: Int = 0xFFFF

    val DEFAULT_ADVERTISE_DURATION: Duration = 4.seconds
}
