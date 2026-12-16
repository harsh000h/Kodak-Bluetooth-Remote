package com.example.kodakremote.ir

enum class IrProtocolType {
    NEC,
    SIRC,
    RC5
}

enum class IrBrand(val displayName: String, val protocol: IrProtocolType) {
    KODAK_GENERIC("Kodak / Generic NEC", IrProtocolType.NEC),
    SAMSUNG("Samsung", IrProtocolType.NEC),
    LG("LG", IrProtocolType.NEC),
    TCL_HISENSE("TCL / Hisense / Generic", IrProtocolType.NEC),
    SONY("Sony", IrProtocolType.SIRC),
    PANASONIC("Panasonic", IrProtocolType.NEC),
    PHILIPS("Philips", IrProtocolType.RC5)
}
