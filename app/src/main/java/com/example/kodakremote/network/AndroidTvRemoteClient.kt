package com.example.kodakremote.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.net.InetSocketAddress
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.Date
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class AndroidTvRemoteClient(private val host: String) {
    private var clientKeyPair: KeyPair? = null
    private var clientCert: X509Certificate? = null
    private var controlSocket: SSLSocket? = null
    private var isPaired = false

    init {
        generateKeyAndCert()
    }

    private fun generateKeyAndCert() {
        try {
            val keyGen = KeyPairGenerator.getInstance("RSA")
            keyGen.initialize(2048, SecureRandom())
            val pair = keyGen.generateKeyPair()
            clientKeyPair = pair

            val dnName = X500Name("CN=KodakRemoteClient")
            val certBuilder = JcaX509v3CertificateBuilder(
                dnName,
                java.math.BigInteger.valueOf(System.currentTimeMillis()),
                Date(System.currentTimeMillis() - 10000L),
                Date(System.currentTimeMillis() + 31536000000L),
                dnName,
                pair.public
            )
            val signer = JcaContentSignerBuilder("SHA256WithRSAEncryption").build(pair.private)
            val cert = JcaX509CertificateConverter().getCertificate(certBuilder.build(signer))
            clientCert = cert
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createTrustAllContext(): SSLContext {
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
        })
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, trustAllCerts, SecureRandom())
        return sslContext
    }

    suspend fun startPairing(onCodeRequested: (String) -> Unit): Boolean = withContext(Dispatchers.IO) {
        try {
            val sslContext = createTrustAllContext()
            val socket = sslContext.socketFactory.createSocket() as SSLSocket
            socket.soTimeout = 2000
            socket.connect(InetSocketAddress(host, 6467), 2000)
            socket.startHandshake()

            val out = socket.outputStream
            val input = socket.inputStream

            val reqBytes = ProtoCodec.encodePairingRequest("KodakRemote")
            out.write(reqBytes)
            out.flush()

            val buf = ByteArray(4096)
            val readLen = input.read(buf)
            if (readLen > 0) {
                val fields = ProtoCodec.readFields(buf.copyOfRange(0, readLen))
                for (f in fields) {
                    if (f.field == 11 && f.bytes != null) {
                        val certBytes = clientCert?.encoded ?: byteArrayOf()
                        val respBytes = ProtoCodec.encodePairingMessage("pairing_response", certBytes)
                        out.write(respBytes)
                        out.flush()

                        val readLen2 = input.read(buf)
                        if (readLen2 > 0) {
                            onCodeRequested("Enter PIN shown on TV")
                            socket.close()
                            return@withContext true
                        }
                    }
                }
            }
            socket.close()
            false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun submitPairingCode(code: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val sslContext = createTrustAllContext()
            val socket = sslContext.socketFactory.createSocket() as SSLSocket
            socket.soTimeout = 2000
            socket.connect(InetSocketAddress(host, 6467), 2000)
            socket.startHandshake()

            val out = socket.outputStream
            val input = socket.inputStream

            val reqBytes = ProtoCodec.encodePairingRequest("KodakRemote")
            out.write(reqBytes)
            out.flush()

            val buf = ByteArray(4096)
            input.read(buf)

            val pinBytes = code.toByteArray(Charsets.UTF_8)
            val respBytes = ProtoCodec.encodePairingMessage("pairing_response", pinBytes)
            out.write(respBytes)
            out.flush()

            val readLen = input.read(buf)
            socket.close()
            if (readLen > 0) {
                isPaired = true
                return@withContext true
            }
            false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun connectControl(): Boolean = withContext(Dispatchers.IO) {
        try {
            val sslContext = createTrustAllContext()
            val socket = sslContext.socketFactory.createSocket() as SSLSocket
            socket.soTimeout = 2000
            socket.connect(InetSocketAddress(host, 6466), 2000)
            socket.startHandshake()
            controlSocket = socket

            val activeBytes = ProtoCodec.encodeSetActive()
            socket.outputStream.write(activeBytes)
            socket.outputStream.flush()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun sendKey(androidKeyCode: Int, longPress: Boolean = false) {
        val sock = controlSocket ?: return
        try {
            val out = sock.outputStream
            val dir = if (longPress) 1 else 3
            val packet = ProtoCodec.encodeRemoteKeyInject(androidKeyCode, dir)
            out.write(packet)
            out.flush()
            if (longPress) {
                val endPacket = ProtoCodec.encodeRemoteKeyInject(androidKeyCode, 2)
                out.write(endPacket)
                out.flush()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun sendText(text: String) {
        val sock = controlSocket ?: return
        try {
            val out = sock.outputStream
            val packet = ProtoCodec.encodeRemoteImeKeyInject(text)
            out.write(packet)
            out.flush()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun sendVolume(delta: Int) {
        val code = if (delta > 0) 24 else 25
        sendKey(code)
    }

    fun close() {
        try {
            controlSocket?.close()
        } catch (e: Exception) {}
        controlSocket = null
    }
}
