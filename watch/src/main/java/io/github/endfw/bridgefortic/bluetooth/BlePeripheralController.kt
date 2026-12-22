// SPDX-License-Identifier: Apache-2.0

package io.github.endfw.bridgefortic.bluetooth

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import io.github.endfw.bridgefortic.BuildConfig
import io.github.endfw.bridgefortic.notifications.NotificationStore
import io.github.endfw.bridgefortic.notifications.WatchNotifier
import io.github.endfw.bridgefortic.power.BatteryReader
import io.github.endfw.bridgefortic.power.BatteryStatus
import io.github.endfw.bridgefortic.protocol.BangleMessage
import io.github.endfw.bridgefortic.protocol.BangleProtocol
import io.github.endfw.bridgefortic.protocol.IncomingMessageRouter
import io.github.endfw.bridgefortic.protocol.PhoneActions

/**
 * Owns the BLE peripheral stack: capability probe -> open GATT server -> advertise, and routes
 * inbound `GB({...})` lines into [NotificationStore].
 *
 * Idempotent and Bluetooth-aware: [start] is a no-op while Bluetooth is off, and the service's
 * Bluetooth-state receiver calls [onBluetoothStateOn]/[onBluetoothStateOff] so advertising begins
 * automatically once BT is enabled (handles the "BT off at startup" case).
 *
 * BLUETOOTH_CONNECT is requested at runtime in WatchHomeActivity, hence @SuppressLint (matches NusGattServer).
 */
@SuppressLint("MissingPermission")
class BlePeripheralController(private val context: Context) {
    private var advertiser: NusAdvertiser? = null
    private var gattServer: NusGattServer? = null
    private var running = false
    private val notifier = WatchNotifier(context)
    private val router = IncomingMessageRouter(context, notifier)

    // Last battery snapshot pushed to the phone; used to suppress duplicate `status` lines.
    @Volatile
    private var lastSentPct = -1

    @Volatile
    private var lastSentChg = -1

    fun start() {
        if (running) return
        val caps = CapabilityProbe.run(context)
        ProbeStateHolder.update {
            it.copy(
                bluetoothOn = caps.bluetoothOn,
                advertiserAvailable = caps.advertiserAvailable,
                multipleAdvSupported = caps.multipleAdvSupported,
            )
        }
        if (!caps.bluetoothOn) {
            ProbeStateHolder.log("Bluetooth OFF — advertising will start automatically when it turns on")
            return
        }
        if (!caps.advertiserAvailable) {
            ProbeStateHolder.log("FAIL: no BLE advertiser — this watch cannot be a peripheral")
            return
        }

        val server = NusGattServer(
            context,
            onLine = ::onRxLine,
            onStateChange = ::publishServerState,
            onSubscribed = ::onSubscribed,
        )
        val opened = server.open()
        gattServer = server
        ProbeStateHolder.update { it.copy(gattServerOpen = opened) }

        val adv = NusAdvertiser(context)
        advertiser = adv
        adv.start { success, error ->
            ProbeStateHolder.update { it.copy(advertising = success, advertiseError = error) }
            ProbeStateHolder.log(
                if (success) "watch is advertising the Nordic UART service" else "advertise FAIL: $error",
            )
        }
        running = true
    }

    fun stop() {
        advertiser?.stop()
        gattServer?.close()
        advertiser = null
        gattServer = null
        running = false
    }

    /**
     * Watch -> phone action (dismiss / reply / open). Sent as raw newline-terminated JSON over the
     * NUS TX characteristic; Gadgetbridge maps DISMISS -> cancelNotification and REPLY -> RemoteInput.
     * On DISMISS we also clear it locally (optimistic; the phone's `notify-` round-trip is idempotent).
     */
    fun sendAction(id: Long, action: String, reply: String?): Boolean {
        val line = BangleProtocol.encodeAction(id, action, reply)
        val sent = gattServer?.sendLine(line) ?: false
        Log.i(TAG, "action TX: $line (sent=$sent)")
        ProbeStateHolder.log("action $action #$id (sent=$sent)")
        if (action == PhoneActions.ACTION_DISMISS) {
            NotificationStore.remove(id)
            notifier.cancel(id)
        }
        if (action == PhoneActions.ACTION_DISMISS_ALL) {
            // Cancel only the cards we posted (never NotificationManagerCompat.cancelAll()).
            NotificationStore.items.value.forEach { notifier.cancel(it.id) }
            NotificationStore.clear()
        }
        return sent
    }

    // NOTE: these watch->phone sends do NOT gate on isNotifyEnabled. That flag goes stale across
    // Gadgetbridge reconnects (it holds the link but our tracked subscription resets), which
    // silently swallowed Answer/Decline/music taps. sendLine() already no-ops when no central is
    // connected, and the stack harmlessly drops a notify if the central isn't subscribed — exactly
    // how the dismiss/reply path (sendAction) has always worked reliably.

    /** Watch -> phone: ask Gadgetbridge to ring the phone (findPhone). */
    fun sendFindPhone(active: Boolean): Boolean {
        val sent = gattServer?.sendLine(BangleProtocol.encodeFindPhone(active)) ?: false
        Log.i(TAG, "findPhone TX: active=$active (sent=$sent)")
        return sent
    }

    /** Watch -> phone: telephony action (accept / reject / ignore / end). */
    fun sendCall(action: String): Boolean {
        val line = BangleProtocol.encodeCall(action)
        val sent = gattServer?.sendLine(line) ?: false
        Log.i(TAG, "call TX: $line (sent=$sent)")
        ProbeStateHolder.log("call $action (sent=$sent)")
        return sent
    }

    /** Watch -> phone: music control (play / pause / next / previous / volumeup / volumedown). */
    fun sendMusic(cmd: String): Boolean {
        val line = BangleProtocol.encodeMusic(cmd)
        val sent = gattServer?.sendLine(line) ?: false
        Log.i(TAG, "music TX: $cmd (sent=$sent)")
        ProbeStateHolder.log("music $cmd (sent=$sent)")
        return sent
    }

    /**
     * Battery broadcast callback from the service. Mirrors the level/charging into [ProbeStateHolder]
     * and pushes a `status` line when the value changed (dedup against [lastSentPct]/[lastSentChg]);
     * the BLE send no-ops if no central is connected.
     */
    fun onBatteryUpdate(s: BatteryStatus) {
        ProbeStateHolder.update { it.copy(batteryPct = s.percent, charging = s.charging == 1) }
        if (s.percent == lastSentPct && s.charging == lastSentChg) return
        lastSentPct = s.percent
        lastSentChg = s.charging
        sendStatus(s.percent, s.volts, s.charging)
    }

    fun onBluetoothStateOn() {
        ProbeStateHolder.update { it.copy(bluetoothOn = true) }
        ProbeStateHolder.log("Bluetooth ON")
        start()
    }

    fun onBluetoothStateOff() {
        stop()
        ProbeStateHolder.update {
            it.copy(
                bluetoothOn = false,
                advertising = false,
                gattServerOpen = false,
                centralConnected = false,
                notifySubscribed = false,
            )
        }
        ProbeStateHolder.log("Bluetooth OFF — advertising stopped")
    }

    private fun onRxLine(line: String) {
        Log.i(TAG, "RX: $line")
        ProbeStateHolder.update { it.copy(bytesReceived = it.bytesReceived + line.length, lastLine = line) }
        when (val msg = router.handle(line)) {
            is BangleMessage.Notify -> ProbeStateHolder.log("notify #${msg.id}: ${msg.title ?: msg.body ?: ""}")
            is BangleMessage.NotifyDelete -> ProbeStateHolder.log("dismiss #${msg.id}")
            is BangleMessage.Find -> ProbeStateHolder.log("find " + (if (msg.active) "start" else "stop"))
            is BangleMessage.Vibrate -> ProbeStateHolder.log("vibrate n=" + msg.n)
            is BangleMessage.Call -> ProbeStateHolder.log("call " + msg.cmd + " " + (msg.name ?: msg.number ?: ""))
            is BangleMessage.MusicInfo -> ProbeStateHolder.log("musicinfo " + (msg.track ?: ""))
            is BangleMessage.MusicState -> ProbeStateHolder.log("musicstate " + msg.state)
            is BangleMessage.CannedResponses -> ProbeStateHolder.log("canned x" + msg.list.size)
            is BangleMessage.Other -> ProbeStateHolder.log("msg t=${msg.type}")
            null -> ProbeStateHolder.log("unparsed: ${line.take(40)}")
        }
    }

    /** CCCD rising-edge callback: greet the freshly-subscribed central with version + battery. */
    private fun onSubscribed() {
        sendVer()
        pushBatteryStatus()
    }

    private fun sendVer(): Boolean =
        gattServer?.sendLine(BangleProtocol.encodeVer(BuildConfig.VERSION_NAME, Build.MODEL ?: Build.PRODUCT)) ?: false

    private fun sendStatus(bat: Int, volt: Double, chg: Int): Boolean =
        gattServer?.sendLine(BangleProtocol.encodeStatus(bat, volt, chg)) ?: false

    /** Reads the sticky battery intent and pushes it as a `status` line. */
    private fun pushBatteryStatus(): Boolean {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return false
        val s = BatteryReader.read(intent)
        ProbeStateHolder.update { it.copy(batteryPct = s.percent, charging = s.charging == 1) }
        lastSentPct = s.percent
        lastSentChg = s.charging
        return sendStatus(s.percent, s.volts, s.charging)
    }

    private fun publishServerState() {
        val server = gattServer ?: return
        val device = server.connectedDevice
        ProbeStateHolder.update {
            it.copy(
                centralConnected = device != null,
                connectedDeviceName = device?.let { d -> runCatching { d.name }.getOrNull() ?: d.address },
                notifySubscribed = server.isNotifyEnabled,
            )
        }
    }

    private companion object {
        const val TAG = "BleController"
    }
}
