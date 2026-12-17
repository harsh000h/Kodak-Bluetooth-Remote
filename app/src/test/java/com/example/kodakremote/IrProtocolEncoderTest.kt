package com.example.kodakremote

import com.example.kodakremote.ir.IrProtocolEncoder
import com.example.kodakremote.ir.IrProtocolType
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IrProtocolEncoderTest {

    @Test
    fun testEncodeNec() {
        val pattern = IrProtocolEncoder.encode(IrProtocolType.NEC, 0xE0E040BFL)
        assertNotNull(pattern)
        assertTrue(pattern.size > 2)
        // Check NEC header (9000, 4500)
        assertTrue(pattern[0] == 9000)
        assertTrue(pattern[1] == 4500)
    }

    @Test
    fun testEncodeSirc() {
        val pattern = IrProtocolEncoder.encode(IrProtocolType.SIRC, 0x15L)
        assertNotNull(pattern)
        assertTrue(pattern.size > 2)
        // Check SIRC header (2400, 600)
        assertTrue(pattern[0] == 2400)
        assertTrue(pattern[1] == 600)
    }

    @Test
    fun testEncodeRc5() {
        val pattern = IrProtocolEncoder.encode(IrProtocolType.RC5, 0x0CL)
        assertNotNull(pattern)
        assertTrue(pattern.isNotEmpty())
    }
}
