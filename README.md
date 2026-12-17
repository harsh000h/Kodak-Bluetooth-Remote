# Universal TV Remote (Android)

A robust, secure, and modern 3-mode Universal TV Remote Android application supporting **Bluetooth HID**, **Wi-Fi / Hotspot Universal Mode** (Android TV, Samsung Tizen, LG WebOS, Roku ECP, Philips JointSpace, Sony Bravia, Panasonic Viera, Hisense Vidaa, ADB over Wi-Fi), and **IR Blaster**.

---

## Features & Supported Protocols

1. **Bluetooth HID Mode**:
   - Acts as a Bluetooth Human Interface Device (HID keyboard & consumer remote control).
   - Compatible with Smart TVs accepting Bluetooth keyboards and controllers.
   - Intelligent audio device filtering (blocks connecting HID control to TWS earbuds/speakers).
   - Strict 9-second connection timeout preventing infinite "Connecting..." hangs.

2. **Wi-Fi / Hotspot Universal Remote Mode**:
   - Automated local subnet and phone hotspot scanning (supports `192.168.43.x`, `192.168.137.x`, `192.168.0.x`, `192.168.1.x`, `172.20.10.x`, mDNS/SSDP best-effort discovery).
   - **Supported TV Brands & Protocols**:
     - **Android TV / Google TV** (Remote v2 / TLS pairing / PIN prompt / ADB Wi-Fi port 5555)
     - **Samsung Tizen** (Port 8001 WebSocket control with token persistence)
     - **LG WebOS** (Port 3000 WebSocket control with client-key persistence)
     - **Roku ECP** (Port 8060 HTTP External Control Protocol)
     - **Philips JointSpace** (Port 1925/1926 HTTP control)
     - **Sony Bravia** (IRCC-IP SOAP XML control over port 80 / 50001)
     - **Panasonic Viera** & **Hisense Vidaa** (Best-effort local control endpoints)
   - Built-in **Network Diagnostics** testing ports `6467`, `6466`, `8060`, `8001`, `3000`, `1925`, `1926`, `5555` with Open/Refused diagnostics.

3. **IR Blaster Mode**:
   - Direct infrared transmission using phone's built-in `ConsumerIrManager`.
   - Supports NEC, SIRC (Sony), and RC5 protocols.
   - Comprehensive brand database (Kodak, Samsung, LG, TCL, Hisense, Sony, Panasonic, Philips, Vizio, Toshiba, Sharp, Xiaomi / Mi TV).
   - "Test Power" button and hold-to-repeat (~120ms) support.
   - Hardware detection safeguard ("No IR Emitter" state when hardware is absent).

4. **UX & Polish**:
   - D-Pad and **Trackpad Gesture Mode** overlay (swipe for D-pad navigation, tap for OK, double-tap for Home, long-press for Back).
   - App Shortcuts / Macros (YouTube, Netflix, Prime Video, Play Store, Settings).
   - Setup & Troubleshooting Wizard accessible via help button or error banner.
   - Full TalkBack accessibility content descriptions.

---

## Permissions & Rationale

- `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN`, `BLUETOOTH_ADVERTISE`: Required on API 31+ to discover and connect to Bluetooth TVs and act as an HID device.
- `NEARBY_WIFI_DEVICES`: Required on API 33+ for local Wi-Fi TV scanning without requiring coarse/fine location.
- `ACCESS_FINE_LOCATION`: Required on API <= 32 for Wi-Fi SSID / local network discovery.
- `TRANSMIT_IR`: Required to transmit infrared signals via built-in IR blaster.
- `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE`: Required for Wi-Fi socket communication and multicast scanning across local subnets and phone hotspots.

---

## Troubleshooting Table

| Issue / Symptom | Possible Cause | Solution |
| :--- | :--- | :--- |
| **Wi-Fi scan finds 0 TVs** | AP Isolation / Client Isolation enabled on router or phone hotspot | Disable AP Isolation in phone hotspot settings or Wi-Fi router configuration. |
| **Connection refused on port 6467** | Android TV Remote Service disabled or blocked | Check TV Settings → Apps, restart TV, or enable Network Debugging on port 5555. |
| **Bluetooth stuck on "Connecting..."** | TV not paired in system settings or device is audio headphones | Pair TV first in Android Bluetooth settings. Do not connect HID to TWS earbuds/speakers. |
| **"No IR Emitter" warning** | Phone lacks built-in IR blaster hardware | Use Wi-Fi or Bluetooth mode instead. |

---

## Security Summary

- **Network Validation**: `NetworkValidator` strictly enforces private/local IP ranges (`10.x`, `172.16-31.x`, `192.168.x`, link-local `169.254.x`), rejecting public IPs, loopback (`127.x`), hostnames, and URLs.
- **TLS Hardening**: OkHttp clients enforce `followRedirects(false)` and `followSslRedirects(false)`. Trust-all TLS contexts are strictly isolated to private local IP sockets with short timeouts.
- **Component Export Safety**: Broadcast receivers explicitly declare `RECEIVER_NOT_EXPORTED` on API 33+. `allowBackup=false` prevents manifest backup exposure.
- **Minification**: R8 code shrinking and resource optimization (`isMinifyEnabled = true`, `isShrinkResources = true`) enabled for release builds.

---

## Build & Install

```bash
# Clean and build Debug APK
./gradlew clean assembleDebug

# Run Unit Tests and Lint
./gradlew testDebugUnitTest lintDebug

# Build Release APK and App Bundle
./gradlew assembleRelease bundleRelease
```

Generated APKs land in `app/build/outputs/apk/debug/` and `app/build/outputs/apk/release/`.
