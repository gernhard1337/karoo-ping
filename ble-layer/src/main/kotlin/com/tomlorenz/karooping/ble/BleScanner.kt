package com.tomlorenz.karooping.ble

import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import androidx.annotation.RequiresPermission
import com.tomlorenz.karooping.protocol.PingCodec

/**
 * Foreground-service-friendly, low duty-cycle scanner for incoming pings.
 *
 * Per the v1 group model, every ping from every device running this extension is
 * accepted - there is no sender filtering, no pairing, no membership list. The
 * `Room-ID` field reserved in [com.tomlorenz.karooping.protocol.FieldType] is where a
 * future filter would hook in; none exists here.
 */
class BleScanner(private val bluetoothAdapter: BluetoothAdapter) {

    private var activeCallback: ScanCallback? = null

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_SCAN)
    fun start(receiver: PingReceiver) {
        val scanner: BluetoothLeScanner = bluetoothAdapter.bluetoothLeScanner ?: return
        stop(scanner)

        val filters = listOf(
            ScanFilter.Builder()
                .setManufacturerData(BleConstants.MANUFACTURER_ID, null)
                .build(),
        )
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_POWER)
            .build()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val bytes = result.scanRecord
                    ?.getManufacturerSpecificData(BleConstants.MANUFACTURER_ID)
                    ?: return
                val message = PingCodec.decode(bytes) ?: return
                receiver.onPingReceived(message)
            }
        }

        activeCallback = callback
        scanner.startScan(filters, settings, callback)
    }

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_SCAN)
    fun stop() {
        stop(bluetoothAdapter.bluetoothLeScanner ?: return)
    }

    @RequiresPermission(android.Manifest.permission.BLUETOOTH_SCAN)
    private fun stop(scanner: BluetoothLeScanner) {
        activeCallback?.let { scanner.stopScan(it) }
        activeCallback = null
    }
}
