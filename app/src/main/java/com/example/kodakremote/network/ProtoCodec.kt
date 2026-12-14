package com.example.kodakremote.network

import java.io.ByteArrayOutputStream

data class ProtoField(
    val field: Int,
    val wireType: Int,
    val varint: Long,
    val bytes: ByteArray?
)

object ProtoCodec {
    const val WIRE_TYPE_VARINT = 0
    const val WIRE_TYPE_LENGTH_DELIMITED = 2

    fun writeVarint(out: ByteArrayOutputStream, value: Long) {
        var v = value
        while ((v and 0x7FL.inv()) != 0L) {
            out.write(((v and 0x7F) or 0x80).toInt())
            v = v ushr 7
        }
        out.write((v and 0x7F).toInt())
    }

    fun writeVarint(out: ByteArrayOutputStream, value: Int) {
        writeVarint(out, value.toLong())
    }

    fun writeTag(out: ByteArrayOutputStream, fieldNumber: Int, wireType: Int) {
        writeVarint(out, (fieldNumber shl 3) or wireType)
    }

    fun writeString(out: ByteArrayOutputStream, field: Int, value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        writeBytes(out, field, bytes)
    }

    fun writeBytes(out: ByteArrayOutputStream, field: Int, value: ByteArray) {
        writeTag(out, field, WIRE_TYPE_LENGTH_DELIMITED)
        writeVarint(out, value.size)
        out.write(value)
    }

    fun writeMessage(out: ByteArrayOutputStream, field: Int, body: ByteArray) {
        writeBytes(out, field, body)
    }

    fun readFields(input: ByteArray): List<ProtoField> {
        val fields = mutableListOf<ProtoField>()
        var idx = 0
        while (idx < input.size) {
            if (idx >= input.size) break
            var tag = 0
            var shift = 0
            while (idx < input.size) {
                val b = input[idx++].toInt()
                tag = tag or ((b and 0x7F) shl shift)
                if ((b and 0x80) == 0) break
                shift += 7
            }
            val fieldNumber = tag ushr 3
            val wireType = tag and 0x07

            if (wireType == WIRE_TYPE_VARINT) {
                var v = 0L
                var s = 0
                while (idx < input.size) {
                    val b = input[idx++].toLong()
                    v = v or ((b and 0x7F) shl s)
                    if ((b and 0x80) == 0L) break
                    s += 7
                }
                fields.add(ProtoField(fieldNumber, wireType, v, null))
            } else if (wireType == WIRE_TYPE_LENGTH_DELIMITED) {
                var len = 0
                var s = 0
                while (idx < input.size) {
                    val b = input[idx++].toInt()
                    len = len or ((b and 0x7F) shl s)
                    if ((b and 0x80) == 0) break
                    s += 7
                }
                if (len < 0 || idx + len > input.size) break
                val bytes = input.copyOfRange(idx, idx + len)
                idx += len
                fields.add(ProtoField(fieldNumber, wireType, 0L, bytes))
            } else {
                break
            }
        }
        return fields
    }

    fun encodeRemoteKeyInject(keyCode: Int, direction: Int): ByteArray {
        val body = ByteArrayOutputStream()
        writeTag(body, 1, WIRE_TYPE_VARINT)
        writeVarint(body, keyCode)
        writeTag(body, 2, WIRE_TYPE_VARINT)
        writeVarint(body, direction)

        val msg = ByteArrayOutputStream()
        writeMessage(msg, 1, body.toByteArray())
        return msg.toByteArray()
    }

    fun encodePairingRequest(clientName: String): ByteArray {
        val req = ByteArrayOutputStream()
        writeString(req, 1, clientName)
        writeString(req, 2, "androidtvremote")

        val msg = ByteArrayOutputStream()
        writeMessage(msg, 10, req.toByteArray())
        return msg.toByteArray()
    }

    fun encodePairingMessage(status: String, payload: ByteArray?): ByteArray {
        val pm = ByteArrayOutputStream()
        writeString(pm, 1, status)
        if (payload != null) {
            val fieldNum = if (status == "pairing_request") 2 else 3
            writeBytes(pm, fieldNum, payload)
        }

        val msg = ByteArrayOutputStream()
        writeMessage(msg, 11, pm.toByteArray())
        return msg.toByteArray()
    }

    fun encodeRemoteImeKeyInject(text: String): ByteArray {
        val editInfo = ByteArrayOutputStream()
        writeVarint(editInfo, 0)
        writeVarint(editInfo, 0)
        writeString(editInfo, 3, text)

        val batch = ByteArrayOutputStream()
        writeVarint(batch, 1)
        writeVarint(batch, 1)
        writeMessage(batch, 3, editInfo.toByteArray())

        val msg = ByteArrayOutputStream()
        writeMessage(msg, 21, batch.toByteArray())
        return msg.toByteArray()
    }

    fun encodeSetActive(): ByteArray {
        val sa = ByteArrayOutputStream()
        writeTag(sa, 1, WIRE_TYPE_VARINT)
        writeVarint(sa, 1)

        val msg = ByteArrayOutputStream()
        writeMessage(msg, 5, sa.toByteArray())
        return msg.toByteArray()
    }
}
