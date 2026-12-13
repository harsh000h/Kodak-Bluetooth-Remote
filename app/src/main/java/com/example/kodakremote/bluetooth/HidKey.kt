package com.example.kodakremote.bluetooth

enum class ReportType { KEYBOARD, CONSUMER }

enum class HidKey(val code: Int, val type: ReportType) {
    UP(0x52, ReportType.KEYBOARD),
    DOWN(0x51, ReportType.KEYBOARD),
    LEFT(0x50, ReportType.KEYBOARD),
    RIGHT(0x4F, ReportType.KEYBOARD),
    ENTER(0x28, ReportType.KEYBOARD),
    BACKSPACE(0x2A, ReportType.KEYBOARD),
    HOME(0x0223, ReportType.CONSUMER),
    VOLUME_UP(0x00E9, ReportType.CONSUMER),
    VOLUME_DOWN(0x00EA, ReportType.CONSUMER),
    MUTE(0x00E2, ReportType.CONSUMER),
    CONSUMER_BACK(0x0224, ReportType.CONSUMER),
    KEY_ESCAPE(0x29, ReportType.KEYBOARD),
    POWER(0x0030, ReportType.CONSUMER),
    PLAY_PAUSE(0x00CD, ReportType.CONSUMER),
    MENU(0x0292, ReportType.CONSUMER)
}
