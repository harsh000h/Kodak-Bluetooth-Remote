package com.example.kodakremote

import com.example.kodakremote.network.universal.NetworkValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkValidatorTest {

    @Test
    fun testPrivateIpAllowed() {
        assertTrue(NetworkValidator.isAllowedTvAddress("192.168.1.50"))
        assertTrue(NetworkValidator.isAllowedTvAddress("10.0.0.1"))
        assertTrue(NetworkValidator.isAllowedTvAddress("172.16.0.5"))
        assertTrue(NetworkValidator.isAllowedTvAddress("172.31.255.255"))
        assertTrue(NetworkValidator.isAllowedTvAddress("169.254.1.1"))
    }

    @Test
    fun testPublicAndLoopbackRejected() {
        assertFalse(NetworkValidator.isAllowedTvAddress("127.0.0.1"))
        assertFalse(NetworkValidator.isAllowedTvAddress("8.8.8.8"))
        assertFalse(NetworkValidator.isAllowedTvAddress("0.0.0.0"))
        assertFalse(NetworkValidator.isAllowedTvAddress("255.255.255.255"))
        assertFalse(NetworkValidator.isAllowedTvAddress("google.com"))
        assertFalse(NetworkValidator.isAllowedTvAddress("http://192.168.1.1"))
        assertFalse(NetworkValidator.isAllowedTvAddress(""))
    }
}
