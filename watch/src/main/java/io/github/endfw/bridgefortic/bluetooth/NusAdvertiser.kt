// SPDX-License-Identifier: Apache-2.0

package io.github.endfw.bridgefortic.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.ParcelUuid
import android.util.Log

/**
 * Advertises the Nordic UART service UUID and includes the adapter name in the scan response.
 * The adapter name receives a Bangle.js prefix so Gadgetbridge can discover the watch.
 */
@SuppressLint("MissingPermission")
class NusAdvertiser(private val context: Context) {
    private val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private var advertiser: BluetoothLeAdvertiser? = null
    private var callback: AdvertiseCallback? = null

    fun start(onResult: (success: Boolean, error: String?) -> Unit) {
        val adapter = manager.adapter ?: run { onResult(false, "no adapter"); return }
        runCatching {
            val currentName = adapter.name ?: "Smartwatch"
            // Prevent duplicate prefixes if the service restarts
            if (!currentName.startsWith("Bangle.js")) {
                val newName = "Bangle.js $currentName"
                adapter.name = newName
                Log.i(TAG, "Renamed Bluetooth adapter from '$currentName' to '$newName'")
            }
        }
        val adv = adapter.bluetoothLeAdvertiser ?: run {
            onResult(false, "getBluetoothLeAdvertiser() == null — peripheral role NOT supported")
            return
        }
        advertiser = adv

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setConnectable(true)
            .setTimeout(0)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .build()

        val advertiseData = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(ParcelUuid(NusUuids.NUS_SERVICE))
            .build()

        val scanResponse = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .build()

        val cb = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                Log.i(TAG, "advertising started")
                onResult(true, null)
            }

            override fun onStartFailure(errorCode: Int) {
                Log.w(TAG, "advertising failed: $errorCode")
                onResult(false, "AdvertiseCallback error $errorCode")
            }
        }
        callback = cb
        adv.startAdvertising(settings, advertiseData, scanResponse, cb)
    }

    fun stop() {
        callback?.let { advertiser?.stopAdvertising(it) }
        callback = null
    }

    private companion object {
        const val TAG = "NusAdvertiser"
    }
}
