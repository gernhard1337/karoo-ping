package com.tomlorenz.karooping.ble

import com.tomlorenz.karooping.protocol.ProtocolMessage

/**
 * Receives decoded pings from [BleScanner]. Kept as a separate interface (instead of
 * a plain lambda baked into the scanner) so layer 3 (karoo-app) can depend on this
 * abstraction and be tested without real Bluetooth hardware.
 */
fun interface PingReceiver {
    fun onPingReceived(message: ProtocolMessage)
}
