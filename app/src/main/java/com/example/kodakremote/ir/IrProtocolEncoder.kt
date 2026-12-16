package com.example.kodakremote.ir

object IrProtocolEncoder {
    fun encode(protocol: IrProtocolType, code: Long): IntArray {
        return when (protocol) {
            IrProtocolType.NEC -> encodeNec(code)
            IrProtocolType.SIRC -> encodeSirc(code)
            IrProtocolType.RC5 -> encodeRc5(code)
        }
    }

    private fun encodeNec(code: Long): IntArray {
        val pulses = mutableListOf<Int>()
        // NEC Header: 9000 mark, 4500 space
        pulses.add(9000)
        pulses.add(4500)

        for (i in 31 downTo 0) {
            val bit = (code ushr i) and 1L
            pulses.add(560) // mark
            if (bit == 1L) {
                pulses.add(1690) // space for '1'
            } else {
                pulses.add(560)  // space for '0'
            }
        }
        pulses.add(560) // trailing mark
        return pulses.toIntArray()
    }

    private fun encodeSirc(code: Long): IntArray {
        val pulses = mutableListOf<Int>()
        // Sony SIRC Header: 2400 mark, 600 space
        pulses.add(2400)
        pulses.add(600)

        for (i in 0 until 12) {
            val bit = (code ushr i) and 1L
            pulses.add(600) // mark
            if (bit == 1L) {
                pulses.add(1200) // space for '1'
            } else {
                pulses.add(600)  // space for '0'
            }
        }
        return pulses.toIntArray()
    }

    private fun encodeRc5(code: Long): IntArray {
        val pulses = mutableListOf<Int>()
        for (i in 13 downTo 0) {
            val bit = (code ushr i) and 1L
            if (bit == 1L) {
                pulses.add(889)
                pulses.add(889)
            } else {
                pulses.add(889)
                pulses.add(889)
            }
        }
        return pulses.toIntArray()
    }
}
