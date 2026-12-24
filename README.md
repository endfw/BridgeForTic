# BridgeForTic

**Version 1.001** · Android app ID `io.github.endfw.bridgefortic`

BridgeForTic connects Gadgetbridge on an Android phone to a Wear OS watch over Bluetooth Low Energy (BLE) and forwards notifications and call events. Development builds were tested on a **TicWatch Pro 3 Ultra GPS with Wear OS 3** paired with a OnePlus 7T. Other Wear OS watches may work if they support the BLE peripheral role and run Android 9 (API 28) or later.

## Features

- **Notifications** — See SMS, chat, email and other app notifications as Wear OS cards and in the watch app. Scroll with the crown, dismiss a notification or clear all. Reply by voice, keyboard or a preset reply when the source app supports replies.
- **Phone calls** — See the caller's name or number, answer or decline an incoming call, silence the alert with **Ignore**, or end an active call. The phone handles the call audio. The watch app also supports displaying outgoing calls placed on the phone and showing optional missed-call alerts from Gadgetbridge.
- **Music** — View the current track and control the phone's playback, track selection and volume.
- **Find either device** — Ring the phone from the watch, or use **Find device** in Gadgetbridge to make the watch ring and vibrate.
- **Watch status and tiles** — See the watch’s battery level and charging status. The watch also reports the bridge version to Gadgetbridge. Add the notifications or music tile from the watch face.

TicWatch tests with development builds confirmed notification delivery, wake from monochrome standby, accented text and emoji, the incoming call screen, and Find phone. Outgoing calls, reply and dismissal actions, music controls, Find device, and tiles still need testing on this setup.

The phone and watch communicate directly over BLE using Gadgetbridge's Bangle.js protocol. No noticeable extra battery drain was reported on either device in normal use. Battery impact has yet to be measured in a controlled test.

## Requirements

| Component | Requirements and tested versions |
| --- | --- |
| Android phone | [Gadgetbridge 2026.11.1](https://f-droid.org/en/packages/nodomain.freeyourgadget.gadgetbridge/) (build 257). Install the standard app from F-Droid. |
| Wear OS watch | Get the latest fork APK from [BridgeForTic Releases](https://github.com/endfw/BridgeForTic/releases) when available. |
| Computer | [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) for `adb`. Tested on **Windows 7 SP1** with **34.0.4-10411341** (Android Debug Bridge **1.0.41**). |
| Windows USB driver | The tested setup used Wi-Fi ADB, so a USB driver was unnecessary. For a USB setup, use the [device manufacturer's USB driver](https://developer.android.com/studio/run/oem-usb) if Windows does not already recognise the device. |

## Setup

### 1. Install Gadgetbridge on the phone

1. Open [F-Droid](https://f-droid.org/en/packages/nodomain.freeyourgadget.gadgetbridge/) on the phone and install **Gadgetbridge**. If using the F-Droid app, search for Gadgetbridge there.
2. Open Gadgetbridge. In Android settings, grant **Nearby devices** and **Notification access**. For background reconnection, set Gadgetbridge's battery usage to **Unrestricted** and allow automatic startup if your Android build offers it. If your phone requires Location for background BLE scanning, select **Allow all the time** where available. [Gadgetbridge permissions](https://gadgetbridge.org/basics/topics/permissions/)

### 2. Gadgetbridge setup

#### Before pairing

These are the settings reviewed for **Gadgetbridge 2026.11.1** and the TicWatch.

| In Gadgetbridge | Setting | Recommended value |
| --- | --- | --- |
| Settings → General settings | **Start automatically** | On |
| Settings → General settings | **Connect to Gadgetbridge device(s) when Bluetooth is turned on** | On |
| Settings → General settings | **Reconnect only to connected devices** | On to reconnect previously connected devices. Turn it off to try all saved devices. |
| Settings → Discovery and Pairing options | **Reconnect by BLE scan** | On. Restart Gadgetbridge after changing it. |
| Settings → Notifications | **Generic notification support** | Open it and grant Android **Notification access**. |
| Settings → Notifications | **…also when screen is on** | On |
| Settings → Notifications | **Ignore low priority notifications** | Off to include low-priority notifications. |
| Settings → Notifications | **Minimum time between notifications** | **No limit** to forward notifications in quick succession. |
| Settings → Notifications | **Do Not Disturb** and **Notification times** | Off if you want forwarding during the phone's Do Not Disturb mode and at all hours. |
| Settings → Notifications | **Cache while out of range** | On to queue up to 10 eligible notifications per device while reconnecting. Live call alerts require an active connection. |
| Settings → Notifications | **Message privacy mode** | **Display all content** if you want the full message on the watch. |
| Settings → Notifications | **Phone Calls** and **Call notification delay** | **Always** and **0 s**. |
| Settings → Notifications | **Call privacy mode** | **Display name and number** to let Gadgetbridge send both. The watch shows the name when available and uses the number otherwise. |
| Settings → Notifications | **Enable VoIP app calls** | On if you want app calls forwarded. Test each calling app separately. |
| Settings → Deprecated functionalities | **Deprecated SMS receiver** | Off. Make sure notifications from your SMS app are enabled in Android. |

- In **Notifications → Applications list**, set **Default action** to **Send** to forward app notifications by default. Check that SMS, chat and mail apps are set to **Always** or **Default (Send)**. Check **Overrides** for exceptions to the global settings. To forward every notification from a specific app, select **Do not filter** in both **All apps** and that app's settings. Enable **Forward local-only notifications** for apps whose important notifications use that flag. [Gadgetbridge notification settings](https://gadgetbridge.org/basics/features/notifications/)
- For calls, open **Settings → General settings → Show permission status**. Check **Read phone state** and **Read call log** for regular calls, **Contacts** for caller names and **Answer phone calls** for call controls.
- Keep Gadgetbridge's **Connection Status** notification visible while testing reconnects. If you manually disconnected the watch in Gadgetbridge, connect it once from its device card.

#### After pairing

On the watch's Gadgetbridge card, tap the gear icon and check the per-device settings.

| Menu | Setting | Recommended value |
| --- | --- | --- |
| Connection | **Auto reconnect to device** and **Connect on connection from device** | On |
| Connection | **Request low power** | Off on the tested TicWatch setup. |
| Connection | **Allow high MTU** | On (default). |
| Notifications | **Send notifications** | On |
| Notifications | **Notify for missed call** | On for a separate missed-call notification. Keep the watch connected during the call. |

Keep the Android companion-device association. If Gadgetbridge asks you to pair an already connected watch as a companion, use **Debug → Companion device → Pair current device as companion**. [Companion device pairing](https://gadgetbridge.org/basics/pairing/companion-device/)

### 3. Set up ADB on the computer

1. Download Platform-Tools for your operating system and extract the ZIP to a folder you can find again. On Windows, open `platform-tools` in File Explorer, type `cmd` into the address bar, and press Enter.
2. Run `adb version` to check that ADB starts. On macOS or Linux, open a terminal in the extracted folder and use `./adb` if ADB is outside your `PATH`.
3. For **USB ADB on Windows**, if needed, download and extract the manufacturer’s driver. Connect the device with a data-capable cable, then use **Device Manager → Update driver → Browse my computer for drivers** and select the extracted driver folder. For the TicWatch Wi-Fi steps below, skip this step.

### 4. Install the watch APK over Wi-Fi

1. Download the watch APK from **Releases** when available. To build it yourself, install JDK 21 and Android SDK 36, then run `gradlew.bat :watch:assembleDebug` from the repository folder on Windows. The build creates `watch/build/outputs/apk/debug/watch-debug.apk`. Copy the APK to your `platform-tools` folder. [Build instructions](docs/dev-environment.md)
2. Connect the computer and watch to the same Wi-Fi network. On the watch, open **Settings → System → About**, find **Build number**, and tap it seven times to enable developer options.
3. In **Developer options**, turn on **ADB debugging** and **Wireless debugging**. Open **Pair new device** and note the IP address, pairing port and six-digit code.
4. Run `adb pair WATCH_IP:PAIRING_PORT`, replacing the placeholders with the values on the watch. Enter the code when prompted.
5. Return to the main **Wireless debugging** screen and use the connection port shown there. Run `adb connect WATCH_IP:CONNECTION_PORT`, then `adb devices`. Continue when the watch is listed as `device`. The pairing and connection ports are usually different. [Wear OS Wi-Fi debugging guide](https://developer.android.com/training/wearables/get-started/debug-wifi)
6. Install the APK, replacing `WATCH_IP`, `CONNECTION_PORT` and `watch.apk` with the actual address, port and filename.

   ```sh
   adb -s WATCH_IP:CONNECTION_PORT install -r "watch.apk"
   ```

7. When ADB reports `Success`, open the bridge from the watch's app list. If the update returns `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, check whether the APK uses the same signing key as the installed copy. Switching to a differently signed APK requires uninstalling the old copy, which clears its app data.

For older watches with **Debug over Wi-Fi**, use the IP address and port displayed by the watch with `adb connect`, typically port `5555`, and accept the authorisation prompt. For a USB connection, use the device serial from `adb devices` in place of `WATCH_IP:CONNECTION_PORT`.

### 5. Watch setup

1. Turn on Bluetooth and launch the bridge. Grant **Nearby devices** and **Notifications** where prompted. Older Wear OS builds may request **Location** for Bluetooth.
2. Allow the bridge to run in the background if it shows **Battery not exempt**. If the watch has no prompt for this, run the following against the watch while ADB is connected.

   ```sh
   adb -s WATCH_IP:CONNECTION_PORT shell dumpsys deviceidle whitelist +io.github.endfw.bridgefortic
   ```

3. For development builds that declare `SYSTEM_ALERT_WINDOW` and open incoming calls from the background, grant **Display over other apps** in Settings or use the command below. The source baseline presents a call notification.

   ```sh
   adb -s WATCH_IP:CONNECTION_PORT shell appops set io.github.endfw.bridgefortic SYSTEM_ALERT_WINDOW allow
   ```

4. **Optional on the TicWatch Pro 3 Ultra GPS.** If the watch disappears from Bluetooth scans after roughly 30 minutes disconnected in monochrome standby, use the commands below. This can happen when the watch is out of range or Bluetooth is off on the phone. Save the original value first. Setting it to `0` disables the Wear OS power-saving rule that shut off Bluetooth on the tested watch.

   ```sh
   adb -s WATCH_IP:CONNECTION_PORT shell settings get global user_absent_radios_off_for_small_battery_enabled
   adb -s WATCH_IP:CONNECTION_PORT shell settings put global user_absent_radios_off_for_small_battery_enabled 0
   ```

   To undo this change, restore the original value with `settings put`. If the original value was `null`, run `adb -s WATCH_IP:CONNECTION_PORT shell settings delete global user_absent_radios_off_for_small_battery_enabled`. The effect of this setting on battery life has yet to be measured.

The app ID is `io.github.endfw.bridgefortic`. Android treats builds with a different app ID as separate apps. Grant permissions on the new installation.

### 6. Phone and Bluetooth pairing

1. Keep the bridge open on the watch. In Gadgetbridge, tap **+** and select the entry beginning with **`Bangle.js`**, followed by the watch’s current Bluetooth name with spaces removed and shortened to fit. For example, `TicWatch Pro 3 Ultra GPS` appears as `Bangle.js TicWatchPro3Ult`. Confirm the Bluetooth code on both devices if prompted and accept the companion-device prompt. [Companion device pairing](https://gadgetbridge.org/basics/pairing/companion-device/)
2. When Gadgetbridge shows the device as connected, the watch app should show the phone's name. If the watch is paired but remains disconnected, tap the paired **Bangle.js** watch in the phone's Bluetooth settings once, then reconnect from its Gadgetbridge card if needed.
3. Check the [per-device settings](#after-pairing) before testing.
4. Send a test message with the phone screen on, then try an incoming call with the watch asleep. Test reconnect by turning the phone's Bluetooth off and back on. Once setup is complete, you can turn off Wireless debugging on the watch.

If the TicWatch stops appearing in Bluetooth scans after a long period disconnected in monochrome standby, wake it with the side button and retry the connection.

## Version history

- **1.001** — Shortens the BLE name so Gadgetbridge can find watches with long Bluetooth names. [Release notes and verification](versions/1.001/README.md)
- **0.999** — Symbolic starting point for the fork, based on the upstream DieselBridge **1.0.4**.

BridgeForTic is licensed under [Apache-2.0](LICENSE). It is based on [DieselBridge](https://github.com/A-Australian/dieselbridge), a Wear OS backport of PixelBridge. See the [third-party notices](THIRD-PARTY-NOTICES.md).
