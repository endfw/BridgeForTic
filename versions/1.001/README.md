# BridgeForTic 1.001

| Item | Value |
|---|---|
| Starting point | `d2a248a` on BridgeForTic `main` |
| Behaviour reference | Earlier, watch-tested BLE discovery change |
| App ID and Kotlin namespace | `io.github.endfw.bridgefortic` |
| Android version | `versionName = "1.001"`, `versionCode = 1001` |
| Release tag and APK | `v1.001`, `bridgefortic-1.001.apk` |

## What changes

The original v001 name formatter and advertising startup were carried over to the BridgeForTic packages. The formatter reads the current Bluetooth adapter name, removes any leading `Bangle.js ` and ASCII spaces, uses `Smartwatch` when the result is empty, and retains the first 15 Unicode code points. It then adds `Bangle.js ` and trims whole code points if necessary to fit 29 UTF-8 bytes. The two-byte field header brings the full scan response up to at most 31 bytes. If the adapter name needs changing, the advertiser checks it every 50 ms for up to 3 seconds. The NUS service UUID stays in the primary advertisement and the name goes in the scan response.

| Current Bluetooth adapter name | Expected Local Name in the scan response |
|---|---|
| `TicWatch Pro 3 Ultra GPS` | `Bangle.js TicWatchPro3Ult` |
| `Bangle.js TicWatch Pro 3 Ultra GPS` | `Bangle.js TicWatchPro3Ult` |
| `TicWatch` | `Bangle.js TicWatch` |
| Missing or empty | `Bangle.js Smartwatch` |

The watch app sets the system Bluetooth adapter name. The resulting name depends on what the adapter reports before launch. The app ID was assigned in the preceding source refactor. The app now reports `1.001` to Gadgetbridge through the existing `BuildConfig.VERSION_NAME` path.

The release workflow verifies the tag against the app version, then builds, signs and verifies the APK using Android Build Tools. The signed file is available in Actions and attached to a draft pre-release for watch testing. The PR workflow uses the debug build and does not use signing secrets.

## Verification before release

The 53 JUnit tests passed locally, including the five new tests for the BLE name. The earlier v001 fixture passed 12 name-formatting cases and five advertising scenarios with a simulated adapter. The release signing step signed and verified a test package with a disposable key. The complete Gradle build and the physical watch checklist still need to run against this version.

## Watch checklist

1. Install the signed APK and open BridgeForTic on the watch. Grant the Bluetooth permission. If the old bridge is installed, stop its service before scanning so only one bridge advertises.
2. With the phone not yet connected, scan in nRF Connect and check **Local Name** against the table. On the TicWatch, start with the full Bluetooth name to test the 15-character limit.
3. Restart BridgeForTic once and check that the name is unchanged. Check the advertised name in `adb logcat -d -s NusAdvertiser` if discovery fails.
4. Discover and connect from Gadgetbridge. If Bluetooth pairing succeeds but the connection remains idle, tap the paired watch once in Android's Bluetooth settings, then reconnect from Gadgetbridge.
5. Check that Android app info and Gadgetbridge report `1.001`, where Gadgetbridge displays the reported version.

[Release notes](RELEASE_NOTES.md) · [Signing and draft release](SIGNING.md)
