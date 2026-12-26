## Shorter Bluetooth name for Gadgetbridge discovery

- The watch advertises as `Bangle.js ` followed by its current Bluetooth name with spaces removed and shortened to fit. A TicWatch named `TicWatch Pro 3 Ultra GPS` appears as `Bangle.js TicWatchPro3Ult`.
- Advertising waits for the watch to confirm the new Bluetooth name. The name is limited to 15 Unicode code points after the prefix and 29 UTF-8 bytes overall.
- The Wear OS app is BridgeForTic `1.001`, with app ID `io.github.endfw.bridgefortic`. Android installs it separately from earlier DieselBridge builds that use a different app ID.

This pre-release is for testing device discovery and pairing on Wear OS. See the [version notes and watch checklist](https://github.com/endfw/BridgeForTic/tree/v1.001/versions/1.001).
