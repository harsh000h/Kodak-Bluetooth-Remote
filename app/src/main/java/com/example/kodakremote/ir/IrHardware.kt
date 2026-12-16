package com.example.kodakremote.ir

import android.content.Context
import android.hardware.ConsumerIrManager

object IrHardware {
    fun hasIrEmitter(context: Context): Boolean {
        return try {
            val irManager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
            irManager?.hasIrEmitter() == true
        } catch (e: Exception) {
            false
        }
    }

    fun validatePattern(frequencyHz: Int, pattern: IntArray): Boolean {
        if (frequencyHz !in 30000..60000) return false
        if (pattern.isEmpty() || pattern.size > 2000) return false
        for (duration in pattern) {
            if (duration <= 0 || duration >= 500000) return false
        }
        return true
    }
}
