# Kodak Remote

A Bluetooth HID Remote Control for a Kodak Android TV.

## Build and Install
1.  Open this project in Android Studio.
2.  Connect your Android device (phone).
3.  Ensure your device supports Bluetooth HID and has the required permissions.
4.  Build and Run (Debug/Release).

## Pairing Instructions
1.  Open the app on your phone.
2.  On your Kodak Android TV, navigate to **Settings** > **Remotes & Accessories** > **Add accessory**.
3.  In the app, start the HID Bluetooth advertisement.
4.  Select the device on your TV to pair.
5.  Once paired, the D-Pad and other buttons should function as a keyboard/remote.

*Note: This app uses Bluetooth Classic HID (`BluetoothProfile.HID_DEVICE`), which may require specific manufacturer implementations on some devices.*

## Known limitations

*   Power (consumer usage 0x0030) can turn the Kodak TV OFF but cannot turn it back ON. Bluetooth HID requires the TV's Bluetooth stack to be up; while the TV is asleep/off it is not. Wake requires CEC, IR, or the stock remote.
*   Back uses Consumer 0x0224 with a keyboard 0x29 (Escape) fallback; behavior may vary by Kodak firmware version.
*   The volume-down + volume-up pairing trick on the Kodak remote pairs the STOCK remote, not a phone-as-HID-peripheral. To pair the phone, use TV Settings -> Remotes & Accessories -> Add accessory.


