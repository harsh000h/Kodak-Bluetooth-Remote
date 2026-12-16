package com.example.kodakremote.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.util.Log
import com.example.kodakremote.BuildConfig
import com.example.kodakremote.network.universal.TvCommand

class IrBlasterClient(private val context: Context) {
    private val irManager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    val available: Boolean = irManager?.hasIrEmitter() == true

    var brand: IrBrand = IrBrand.KODAK_GENERIC
        private set

    fun setBrand(newBrand: IrBrand) {
        brand = newBrand
    }

    fun sendCommand(cmd: TvCommand, repeat: Boolean = false): Boolean {
        if (!available || irManager == null) return false
        val code = IrCodeDatabase.getCode(brand, cmd) ?: return false
        val pattern = IrProtocolEncoder.encode(brand.protocol, code)

        val freqHz = when (brand.protocol) {
            IrProtocolType.NEC -> 38000
            IrProtocolType.SIRC -> 40000
            IrProtocolType.RC5 -> 36000
        }

        if (!IrHardware.validatePattern(freqHz, pattern)) {
            if (BuildConfig.DEBUG) {
                Log.w("UniRemote", "Invalid IR pattern for command ${cmd.name}")
            }
            return false
        }

        return try {
            irManager.transmit(freqHz, pattern)
            true
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e("UniRemote", "IR transmission failed: ${e.message}", e)
            }
            false
        }
    }

    fun sendText(text: String): Boolean {
        var success = false
        for (char in text) {
            val cmd = when (char) {
                '0' -> TvCommand.KEY_0
                '1' -> TvCommand.KEY_1
                '2' -> TvCommand.KEY_2
                '3' -> TvCommand.KEY_3
                '4' -> TvCommand.KEY_4
                '5' -> TvCommand.KEY_5
                '6' -> TvCommand.KEY_6
                '7' -> TvCommand.KEY_7
                '8' -> TvCommand.KEY_8
                '9' -> TvCommand.KEY_9
                else -> null
            }
            if (cmd != null) {
                if (sendCommand(cmd)) success = true
            }
        }
        return success
    }

    fun disconnect() {
        // No-op for IR
    }
}
