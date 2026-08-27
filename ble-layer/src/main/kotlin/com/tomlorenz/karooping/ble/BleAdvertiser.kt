package com.tomlorenz.karooping.ble

import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import androidx.annotation.RequiresPermission
import com.tomlorenz.karooping.protocol.ProtocolMessage
import kotlinx.coroutines.delay
import kotlin.time.Duration

/**
 * Broadcasts a ping as a non-connectable BLE advertisement for a short, fixed
 * duration. Independent of karoo-ext: on real Karoo hardware, the caller (karoo-app)
 * is responsible for dispatching `RequestBluetooth`/`ReleaseBluetooth` around this
 * class's usage so the host grants BLE access in the first place.
 */
class BleAdvertiser(private val bluetoothAdapter: BluetoothAdapter) {

    /**
     * Suspends for [duration] while advertising [message]. Cancelling the calling
     * coroutine stops advertising immediately (via the `finally` block).
     */
    @RequiresPermission(android.Manifest.permission.BLUETOOTH_ADVERTISE)
    suspend fun sendPing(
        message: ProtocolMessage,
        duration: Duration = BleConstants.DEFAULT_ADVERTISE_DURATION,
    ) {
        val advertiser: BluetoothLeAdvertiser = bluetoothAdapter.bluetoothLeAdvertiser
            ?: error("Device does not support BLE advertising")

        val payload = BlePayload.buildManufacturerPayload(message)
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(false)
            .build()
        val data = AdvertiseData.Builder()
            .addManufacturerData(BleConstants.MANUFACTURER_ID, payload)
            .setIncludeDeviceName(false)
            .setIncludeTxPowerLevel(false)
            .build()
        val callback = object : AdvertiseCallback() {}

        try {
            advertiser.startAdvertising(settings, data, callback)
            delay(duration)
        } finally {
            advertiser.stopAdvertising(callback)
        }
    }
}
