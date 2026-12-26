// SPDX-License-Identifier: Apache-2.0

package io.github.endfw.bridgefortic.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.os.SystemClock
import android.util.Log

/**
 * Advertises the NUS service UUID (primary packet) + a Bangle.js-matching device name
 * (scan-response packet).
 *
 * The scan response carries the local adapter name. Derive a short name from the current
 * adapter name so it fits the legacy response and matches Gadgetbridge's Bangle.js filter.
 */
@SuppressLint("MissingPermission")
class NusAdvertiser(private val context: Context) {
    private val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val handler = Handler(Looper.getMainLooper())
    private var pendingNameCheck: Runnable? = null
    private var advertiser: BluetoothLeAdvertiser? = null
    private var callback: AdvertiseCallback? = null

    fun start(onResult: (success: Boolean, error: String?) -> Unit) {
        val adapter = manager.adapter ?: run { onResult(false, "no adapter"); return }
        val currentName = runCatching { adapter.name }.getOrElse {
            onResult(false, "Cannot read Bluetooth adapter name: ${it.message}")
            return
        }
        val newName = BleAdvertisedName.format(currentName)
        if (currentName == newName) {
            startAdvertising(adapter, newName, onResult)
            return
        }
        val renamed = runCatching { adapter.setName(newName) }.getOrElse {
            onResult(false, "Cannot set Bluetooth adapter name: ${it.message}")
            return
        }
        if (!renamed) {
            onResult(false, "Bluetooth adapter rejected name '$newName'")
            return
        }

        // The adapter publishes its new name asynchronously. Starting too early can use the
        // previous name, which may exceed the scan-response size limit.
        val deadline = SystemClock.elapsedRealtime() + NAME_CHANGE_TIMEOUT_MS
        val checkName = object : Runnable {
            override fun run() {
                val confirmed = runCatching { adapter.name == newName }.getOrDefault(false)
                when {
                    confirmed -> {
                        pendingNameCheck = null
                        Log.i(TAG, "Renamed Bluetooth adapter from '$currentName' to '$newName'")
                        startAdvertising(adapter, newName, onResult)
                    }
                    SystemClock.elapsedRealtime() >= deadline -> {
                        pendingNameCheck = null
                        onResult(false, "Bluetooth name change to '$newName' was not confirmed")
                    }
                    else -> handler.postDelayed(this, NAME_CHECK_INTERVAL_MS)
                }
            }
        }
        pendingNameCheck = checkName
        handler.post(checkName)
    }

    private fun startAdvertising(
        adapter: BluetoothAdapter,
        name: String,
        onResult: (success: Boolean, error: String?) -> Unit,
    ) {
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
                Log.i(TAG, "advertising as '$name'")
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
        pendingNameCheck?.let(handler::removeCallbacks)
        pendingNameCheck = null
        callback?.let { advertiser?.stopAdvertising(it) }
        callback = null
    }

    private companion object {
        const val TAG = "NusAdvertiser"
        const val NAME_CHANGE_TIMEOUT_MS = 3_000L
        const val NAME_CHECK_INTERVAL_MS = 50L
    }
}
