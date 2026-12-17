package com.example.kodakremote.ir

import com.example.kodakremote.network.universal.TvCommand

object IrCodeDatabase {
    private val codes = mapOf(
        IrBrand.SAMSUNG to mapOf(
            TvCommand.POWER to 0xE0E040BFL,
            TvCommand.VOLUME_UP to 0xE0E0E01FL,
            TvCommand.VOLUME_DOWN to 0xE0E0D02FL,
            TvCommand.MUTE to 0xE0E0F00FL,
            TvCommand.UP to 0xE0E006F9L,
            TvCommand.DOWN to 0xE0E08679L,
            TvCommand.LEFT to 0xE0E0A659L,
            TvCommand.RIGHT to 0xE0E046B9L,
            TvCommand.OK to 0xE0E016E9L,
            TvCommand.BACK to 0xE0E01AE5L,
            TvCommand.HOME to 0xE0E09E61L,
            TvCommand.MENU to 0xE0E058A7L,
            TvCommand.PLAY_PAUSE to 0xE0E0E21DL,
            TvCommand.KEY_0 to 0xE0E08877L,
            TvCommand.KEY_1 to 0xE0E020DFL,
            TvCommand.KEY_2 to 0xE0E0A05FL,
            TvCommand.KEY_3 to 0xE0E0609FL,
            TvCommand.KEY_4 to 0xE0E010EFL,
            TvCommand.KEY_5 to 0xE0E0906FL,
            TvCommand.KEY_6 to 0xE0E050AFL,
            TvCommand.KEY_7 to 0xE0E030CFL,
            TvCommand.KEY_8 to 0xE0E0B04FL,
            TvCommand.KEY_9 to 0xE0E0708FL
        ),
        IrBrand.LG to mapOf(
            TvCommand.POWER to 0x20DF10EFL,
            TvCommand.VOLUME_UP to 0x20DF40BFL,
            TvCommand.VOLUME_DOWN to 0x20DFC03FL,
            TvCommand.MUTE to 0x20DF906FL,
            TvCommand.UP to 0x20DF02FDL,
            TvCommand.DOWN to 0x20DF827DL,
            TvCommand.LEFT to 0x20DFE01FL,
            TvCommand.RIGHT to 0x20DF609FL,
            TvCommand.OK to 0x20DF22DDL,
            TvCommand.BACK to 0x20DF14EBL,
            TvCommand.HOME to 0x20DF3EC1L,
            TvCommand.MENU to 0x20DFC23DL,
            TvCommand.PLAY_PAUSE to 0x20DF0CF3L,
            TvCommand.KEY_0 to 0x20DF08F7L,
            TvCommand.KEY_1 to 0x20DF8877L,
            TvCommand.KEY_2 to 0x20DF48B7L,
            TvCommand.KEY_3 to 0x20DFC837L,
            TvCommand.KEY_4 to 0x20DF28D7L,
            TvCommand.KEY_5 to 0x20DFA857L,
            TvCommand.KEY_6 to 0x20DF6897L,
            TvCommand.KEY_7 to 0x20DFE817L,
            TvCommand.KEY_8 to 0x20DF18E7L,
            TvCommand.KEY_9 to 0x20DF9867L
        ),
        IrBrand.SONY to mapOf(
            TvCommand.POWER to 0x15L,
            TvCommand.VOLUME_UP to 0x12L,
            TvCommand.VOLUME_DOWN to 0x13L,
            TvCommand.MUTE to 0x14L,
            TvCommand.UP to 0x74L,
            TvCommand.DOWN to 0x75L,
            TvCommand.LEFT to 0x34L,
            TvCommand.RIGHT to 0x33L,
            TvCommand.OK to 0x65L,
            TvCommand.BACK to 0x0AL,
            TvCommand.HOME to 0x60L,
            TvCommand.MENU to 0x61L,
            TvCommand.PLAY_PAUSE to 0x3CL
        ),
        IrBrand.PHILIPS to mapOf(
            TvCommand.POWER to 0x0CL,
            TvCommand.VOLUME_UP to 0x10L,
            TvCommand.VOLUME_DOWN to 0x11L,
            TvCommand.MUTE to 0x0DL,
            TvCommand.UP to 0x20L,
            TvCommand.DOWN to 0x21L,
            TvCommand.LEFT to 0x15L,
            TvCommand.RIGHT to 0x16L,
            TvCommand.OK to 0x0CL,
            TvCommand.BACK to 0x0AL,
            TvCommand.HOME to 0x0CL,
            TvCommand.MENU to 0x0FL,
            TvCommand.PLAY_PAUSE to 0x38L
        ),
        IrBrand.TCL to mapOf(
            TvCommand.POWER to 0x00FF00FFL,
            TvCommand.VOLUME_UP to 0x00FF40BFL,
            TvCommand.VOLUME_DOWN to 0x00FFC03FL,
            TvCommand.MUTE to 0x00FF20DFL,
            TvCommand.UP to 0x00FF1AE5L,
            TvCommand.DOWN to 0x00FF9A65L,
            TvCommand.OK to 0x00FFE01FL,
            TvCommand.BACK to 0x00FFBA45L
        ),
        IrBrand.HISENSE to mapOf(
            TvCommand.POWER to 0x4FB340BFL,
            TvCommand.VOLUME_UP to 0x4FB39867L,
            TvCommand.VOLUME_DOWN to 0x4FB318E7L,
            TvCommand.MUTE to 0x4FB358A7L,
            TvCommand.UP to 0x4FB320DFL,
            TvCommand.DOWN to 0x4FB3A05FL,
            TvCommand.OK to 0x4FB3609FL,
            TvCommand.BACK to 0x4FB3D02FL
        ),
        IrBrand.PANASONIC to mapOf(
            TvCommand.POWER to 0x40040101L,
            TvCommand.VOLUME_UP to 0x4004807FL,
            TvCommand.VOLUME_DOWN to 0x400440BFL,
            TvCommand.MUTE to 0x4004C03FL,
            TvCommand.OK to 0x400430CFL
        ),
        IrBrand.VIZIO to mapOf(
            TvCommand.POWER to 0x20EE8877L,
            TvCommand.VOLUME_UP to 0x20EE40BFL,
            TvCommand.VOLUME_DOWN to 0x20EEC03FL,
            TvCommand.MUTE to 0x20EE9867L,
            TvCommand.OK to 0x20EE22DDL
        ),
        IrBrand.TOSHIBA to mapOf(
            TvCommand.POWER to 0x02FD40BFL,
            TvCommand.VOLUME_UP to 0x02FD807FL,
            TvCommand.VOLUME_DOWN to 0x02FD48B7L,
            TvCommand.MUTE to 0x02FDC03FL,
            TvCommand.OK to 0x02FD1EE1L
        ),
        IrBrand.SHARP to mapOf(
            TvCommand.POWER to 0xAAAA50AFL,
            TvCommand.VOLUME_UP to 0xAAAA807FL,
            TvCommand.VOLUME_DOWN to 0xAAAA40BFL,
            TvCommand.MUTE to 0xAAAA609FL,
            TvCommand.OK to 0xAAAA22DDL
        ),
        IrBrand.XIAOMI to mapOf(
            TvCommand.POWER to 0x815A50AFL,
            TvCommand.VOLUME_UP to 0x815A40BFL,
            TvCommand.VOLUME_DOWN to 0x815AC03FL,
            TvCommand.MUTE to 0x815A906FL,
            TvCommand.OK to 0x815A22DDL
        )
    )

    private val genericNecCodes = mapOf(
        TvCommand.POWER to 0x00FF827DL,
        TvCommand.VOLUME_UP to 0x00FF00FFL,
        TvCommand.VOLUME_DOWN to 0x00FF807FL,
        TvCommand.MUTE to 0x00FF40BFL,
        TvCommand.UP to 0x00FF1AE5L,
        TvCommand.DOWN to 0x00FF9A65L,
        TvCommand.LEFT to 0x00FF11EEL,
        TvCommand.RIGHT to 0x00FF916EL,
        TvCommand.OK to 0x00FFE01FL,
        TvCommand.BACK to 0x00FFBA45L,
        TvCommand.HOME to 0x00FF3ACFL,
        TvCommand.MENU to 0x00FFBA45L,
        TvCommand.PLAY_PAUSE to 0x00FF32CDL,
        TvCommand.KEY_0 to 0x00FF9867L,
        TvCommand.KEY_1 to 0x00FF30CFL,
        TvCommand.KEY_2 to 0x00FFB04FL,
        TvCommand.KEY_3 to 0x00FF708FL,
        TvCommand.KEY_4 to 0x00FF10EFL,
        TvCommand.KEY_5 to 0x00FF906FL,
        TvCommand.KEY_6 to 0x00FF50AFL,
        TvCommand.KEY_7 to 0x00FF38C7L,
        TvCommand.KEY_8 to 0x00FFB847L,
        TvCommand.KEY_9 to 0x00FF7887L
    )

    fun getCode(brand: IrBrand, cmd: TvCommand, variant: Int = 0): Long? {
        val brandMap = codes[brand]
        return brandMap?.get(cmd) ?: genericNecCodes[cmd]
    }
}
