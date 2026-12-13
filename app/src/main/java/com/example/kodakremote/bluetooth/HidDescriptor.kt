package com.example.kodakremote.bluetooth

object HidDescriptor {
    const val REPORT_ID_KEYBOARD: Byte = 1
    const val REPORT_ID_CONSUMER: Byte = 2

    val HID_REPORT_DESCRIPTOR: ByteArray = byteArrayOf(
        // ===== Report ID 1: Standard Keyboard =====
        0x05.toByte(), 0x01.toByte(),        // Usage Page (Generic Desktop)
        0x09.toByte(), 0x06.toByte(),        // Usage (Keyboard)
        0xA1.toByte(), 0x01.toByte(),        // Collection (Application)
        0x85.toByte(), 0x01.toByte(),        //   Report ID (1)

        // Modifier keys (1 byte, 8 bits)
        0x05.toByte(), 0x07.toByte(),        //   Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0xE0.toByte(),        //   Usage Minimum (Left Control)
        0x29.toByte(), 0xE7.toByte(),        //   Usage Maximum (Right GUI)
        0x15.toByte(), 0x00.toByte(),        //   Logical Minimum (0)
        0x25.toByte(), 0x01.toByte(),        //   Logical Maximum (1)
        0x75.toByte(), 0x01.toByte(),        //   Report Size (1)
        0x95.toByte(), 0x08.toByte(),        //   Report Count (8)
        0x81.toByte(), 0x02.toByte(),        //   Input (Data, Variable, Absolute)

        // Reserved byte
        0x95.toByte(), 0x01.toByte(),        //   Report Count (1)
        0x75.toByte(), 0x08.toByte(),        //   Report Size (8)
        0x81.toByte(), 0x01.toByte(),        //   Input (Constant)

        // LED output report (5 bits + 3-bit padding)
        0x95.toByte(), 0x05.toByte(),        //   Report Count (5)
        0x75.toByte(), 0x01.toByte(),        //   Report Size (1)
        0x05.toByte(), 0x08.toByte(),        //   Usage Page (LEDs)
        0x19.toByte(), 0x01.toByte(),        //   Usage Minimum (Num Lock)
        0x29.toByte(), 0x05.toByte(),        //   Usage Maximum (Kana)
        0x91.toByte(), 0x02.toByte(),        //   Output (Data, Variable, Absolute)
        0x95.toByte(), 0x01.toByte(),        //   Report Count (1)
        0x75.toByte(), 0x03.toByte(),        //   Report Size (3)
        0x91.toByte(), 0x03.toByte(),        //   Output (Constant)

        // Keycodes (6 bytes) — MUST switch back to Keyboard page 0x07
        0x05.toByte(), 0x07.toByte(),        //   Usage Page (Keyboard/Keypad)
        0x19.toByte(), 0x00.toByte(),        //   Usage Minimum (0)
        0x29.toByte(), 0x65.toByte(),        //   Usage Maximum (101)
        0x15.toByte(), 0x00.toByte(),        //   Logical Minimum (0)
        0x25.toByte(), 0x65.toByte(),        //   Logical Maximum (101)
        0x75.toByte(), 0x08.toByte(),        //   Report Size (8)
        0x95.toByte(), 0x06.toByte(),        //   Report Count (6)
        0x81.toByte(), 0x00.toByte(),        //   Input (Data, Array)

        0xC0.toByte(),                       // End Collection (Keyboard)

        // ===== Report ID 2: Consumer Control =====
        0x05.toByte(), 0x0C.toByte(),        // Usage Page (Consumer)
        0x09.toByte(), 0x01.toByte(),        // Usage (Consumer Control)
        0xA1.toByte(), 0x01.toByte(),        // Collection (Application)
        0x85.toByte(), 0x02.toByte(),        //   Report ID (2)
        0x15.toByte(), 0x00.toByte(),        //   Logical Minimum (0)
        0x26.toByte(), 0xFF.toByte(), 0x03.toByte(), // Logical Maximum (0x3FF) — covers all TV usages up to 0x03FF
        0x19.toByte(), 0x00.toByte(),        //   Usage Minimum (0)
        0x2A.toByte(), 0xFF.toByte(), 0x03.toByte(), // Usage Maximum (0x3FF)
        0x75.toByte(), 0x10.toByte(),        //   Report Size (16)
        0x95.toByte(), 0x01.toByte(),        //   Report Count (1)
        0x81.toByte(), 0x00.toByte(),        //   Input (Data, Array)

        0xC0.toByte()                        // End Collection (Consumer)
    )
}
