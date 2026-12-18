# Universal-TV-Remote (Android)

A robust, secure, and modern 2-mode Universal TV Remote Android application supporting **Bluetooth HID mode** (works with Android/Google TV and any smart TV accepting Bluetooth HID keyboards) and **IR Blaster mode** (for phones with Consumer IR hardware).

---

## Features & Supported Protocols

1. **Bluetooth HID Mode**:
   - Acts as a Bluetooth Human Interface Device (HID keyboard & consumer remote control).
   - Compatible with Smart TVs accepting Bluetooth keyboards and controllers (compatible with Android TV / Google TV and Bluetooth-HID-capable smart TVs).
   - Intelligent audio device filtering (blocks connecting HID control to TWS earbuds/speakers).
   - Strict 9-second connection timeout preventing infinite "Connecting..." hangs.

2. **IR Blaster Mode**:
   - Direct infrared transmission using phone's built-in `ConsumerIrManager`.
   - Supports NEC, SIRC (Sony), and RC5 protocols.
   - Comprehensive brand database (Generic NEC, Samsung, LG, TCL, Hisense, Sony, Panasonic, Philips, Vizio, Toshiba, Sharp, Xiaomi / Mi TV).
   - "Test Power" button and hold-to-repeat (~120ms) support.
   - Hardware detection safeguard ("No IR Emitter" state when hardware is absent).

3. **UX & Polish**:
   - Filled teal remote logo and clean 2-tab pill navigation ("Bluetooth" | "IR Blaster").
   - D-Pad and **Trackpad Gesture Mode** overlay (swipe for D-pad navigation, tap for OK, double-tap for Home, long-press for Back).
   - App Shortcuts / Macros (YouTube, Netflix, Prime Video, Play Store, Settings).
   - Setup & Troubleshooting Wizard accessible via help button or error banner.
   - Quick Settings TileService for fast access.
   - Full TalkBack accessibility content descriptions.

---

## Permissions & Rationale

- `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN`, `BLUETOOTH_ADVERTISE`: Required on API 31+ to discover and connect to Bluetooth TVs and act as an HID device.
- `TRANSMIT_IR`: Required to transmit infrared signals via built-in IR blaster.

---

## Troubleshooting Table

| Issue / Symptom | Possible Cause | Solution |
| :--- | :--- | :--- |
| **Bluetooth stuck on "Connecting..."** | TV not paired in system settings or device is audio headphones | Pair TV first in Android Bluetooth settings. Do not connect HID to TWS earbuds/speakers. |
| **"No IR Emitter" warning** | Phone lacks built-in IR blaster hardware | Use Bluetooth mode instead. |

---

## Security Summary

- **Component Export Safety**: `allowBackup=false` prevents manifest backup exposure.
- **Minification**: R8 code shrinking and resource optimization (`isMinifyEnabled = true`, `isShrinkResources = true`) enabled for release builds.

---

## Build & Install

```bash
# Clean and build Debug APK
./gradlew clean assembleDebug

# Run Unit Tests and Lint
./gradlew testDebugUnitTest lintDebug

# Build Release App Bundle
./gradlew bundleRelease
```

Generated APKs and bundles land in `app/build/outputs/apk/debug/` and `app/build/outputs/bundle/release/`.
