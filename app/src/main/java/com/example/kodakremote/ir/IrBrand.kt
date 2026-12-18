package com.example.kodakremote.ir

enum class IrProtocolType {
    NEC,
    SIRC,
    RC5
}

enum class IrBrand(val displayName: String, val protocol: IrProtocolType) {
    GENERIC_NEC("Generic NEC", IrProtocolType.NEC),
    SAMSUNG("Samsung", IrProtocolType.NEC),
    LG("LG", IrProtocolType.NEC),
    TCL("TCL", IrProtocolType.NEC),
    HISENSE("Hisense", IrProtocolType.NEC),
    SONY("Sony", IrProtocolType.SIRC),
    PANASONIC("Panasonic", IrProtocolType.NEC),
    PHILIPS("Philips", IrProtocolType.RC5),
    VIZIO("Vizio", IrProtocolType.NEC),
    TOSHIBA("Toshiba", IrProtocolType.NEC),
    SHARP("Sharp", IrProtocolType.NEC),
    XIAOMI("Xiaomi / Mi TV", IrProtocolType.NEC)
}
