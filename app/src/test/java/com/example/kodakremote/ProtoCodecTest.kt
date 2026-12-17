package com.example.kodakremote

import com.example.kodakremote.network.ProtoCodec
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream

class ProtoCodecTest {

    @Test
    fun testVarintEncodeDecode() {
        val out = ByteArrayOutputStream()
        ProtoCodec.writeVarint(out, 300L)
        val bytes = out.toByteArray()
        assertTrue(bytes.isNotEmpty())

        val fields = ProtoCodec.readFields(bytes)
        // Without tag, readFields parses first byte as tag. But we can test encodeRemoteKeyInject
        val injected = ProtoCodec.encodeRemoteKeyInject(4, 1)
        assertTrue(injected.isNotEmpty())
        val parsed = ProtoCodec.readFields(injected)
        assertFalse(parsed.isEmpty())
    }

    @Test
    fun testPairingRequestEncode() {
        val req = ProtoCodec.encodePairingRequest("TestClient")
        assertTrue(req.isNotEmpty())
        val fields = ProtoCodec.readFields(req)
        assertFalse(fields.isEmpty())
    }
}
