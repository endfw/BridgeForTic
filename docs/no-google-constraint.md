# BLE transport without Google services

BridgeForTic sends notifications and call events between Gadgetbridge on the phone and the watch
app over Bluetooth LE. The phone uses Android notification access and the existing Gadgetbridge
Bangle.js driver. The watch app provides the Nordic UART service and renders the events locally.

This path works independently of the Wearable Data Layer and Google Play Services. The watch's
operating system may offer its own companion and account setup. See the [README](../README.md) for
the tested watch and phone configuration.

## Related projects and protocols

- [Gadgetbridge](https://gadgetbridge.org/) provides notification forwarding and the Bangle.js driver.
- [AsteroidOS BLE profiles](https://wiki.asteroidos.org/index.php/BLE_profiles) are a reference for hosting a BLE GATT server on a watch.
- [Bangle.js integration](https://www.espruino.com/Gadgetbridge) describes the JSON messages used by the phone and watch.
- [Android Wearable Data Layer](https://developer.android.com/training/wearables/data/overview) documents Android's separate Wear OS communication API.
