// SPDX-License-Identifier: Apache-2.0

package io.github.endfw.bridgefortic.protocol

import android.content.Context
import io.github.endfw.bridgefortic.calls.CallController
import io.github.endfw.bridgefortic.finder.FindAlertController
import io.github.endfw.bridgefortic.media.MusicStore
import io.github.endfw.bridgefortic.notifications.CannedResponsesStore
import io.github.endfw.bridgefortic.notifications.NotificationStore
import io.github.endfw.bridgefortic.notifications.WatchNotification
import io.github.endfw.bridgefortic.notifications.WatchNotifier

/**
 * Applies one inbound `GB({...})` line to the [NotificationStore] + system notifications. Shared by
 * the BLE controller (real notifications from Gadgetbridge) and the debug inject receiver (simulated
 * ones), so both drive the exact same pipeline. Returns the parsed message so callers can log.
 */
class IncomingMessageRouter(private val context: Context, private val notifier: WatchNotifier) {

    fun handle(line: String): BangleMessage? {
        val msg = BangleProtocol.parseLine(line)
        when (msg) {
            is BangleMessage.Notify -> {
                val wn = WatchNotification(
                    id = msg.id,
                    app = msg.src,
                    title = msg.title ?: msg.sender,
                    body = msg.body ?: msg.subject,
                    sender = msg.sender,
                    receivedAt = System.currentTimeMillis(),
                    replyable = msg.replyable,
                )
                NotificationStore.upsert(wn)
                notifier.show(wn)
            }
            is BangleMessage.NotifyDelete -> {
                NotificationStore.remove(msg.id)
                notifier.cancel(msg.id)
            }
            is BangleMessage.Find -> if (msg.active) FindAlertController.start(context) else FindAlertController.stop(context)
            is BangleMessage.Vibrate -> FindAlertController.buzzOnce(context)
            is BangleMessage.Call -> CallController.onCall(context, msg.cmd, msg.name, msg.number)
            is BangleMessage.MusicInfo -> MusicStore.onInfo(msg.artist, msg.album, msg.track, msg.durMs)
            is BangleMessage.MusicState -> MusicStore.onState(msg.state, msg.position)
            is BangleMessage.CannedResponses -> CannedResponsesStore.set(msg.list)
            else -> {}
        }
        return msg
    }
}
