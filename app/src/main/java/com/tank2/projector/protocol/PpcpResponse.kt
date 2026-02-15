package com.tank2.projector.protocol

import java.nio.ByteBuffer
import java.nio.ByteOrder

class PpcpResponse(private val data: ByteArray) {

    val isValid: Boolean
        get() {
            if (data.size < 6) return false
            if (data[0] != 0xC0.toByte()) return false
            // Verify checksum: sum bytes[1..N-1] (includes DEST byte)
            var sum = 0
            for (i in 1 until data.size - 1) {
                sum = (sum + (data[i].toInt() and 0xFF)) and 0xFF
            }
            val expected = ((-sum) and 0xFF).toByte()
            return data[data.size - 1] == expected
        }

    // Payload starts after SOM(1) + DEST(1) + SRC(1) + PRI_LEN(2) + DEST_FID(1) + SRC_FID(1) + SEQ(1) = index 8
    // Responses do NOT include a CMD byte (verified via GET_GAMMA response)
    private val payloadOffset = 8

    private fun payloadBuffer(): ByteBuffer {
        val len = data.size - payloadOffset - 1 // exclude checksum
        if (len <= 0) return ByteBuffer.allocate(0).order(ByteOrder.LITTLE_ENDIAN)
        return ByteBuffer.wrap(data, payloadOffset, len).order(ByteOrder.LITTLE_ENDIAN)
    }

    fun getUint8(offset: Int): Int {
        val idx = payloadOffset + offset
        return if (idx < data.size - 1) data[idx].toInt() and 0xFF else 0
    }

    fun getInt16(offset: Int): Int {
        val idx = payloadOffset + offset
        if (idx + 1 >= data.size - 1) return 0
        val buf = ByteBuffer.wrap(data, idx, 2).order(ByteOrder.LITTLE_ENDIAN)
        return buf.short.toInt()
    }

    fun getUint32(offset: Int): Long {
        val idx = payloadOffset + offset
        if (idx + 3 >= data.size - 1) return 0
        val buf = ByteBuffer.wrap(data, idx, 4).order(ByteOrder.LITTLE_ENDIAN)
        return buf.int.toLong() and 0xFFFFFFFFL
    }

    fun getInt32(offset: Int): Int {
        val idx = payloadOffset + offset
        if (idx + 3 >= data.size - 1) return 0
        val buf = ByteBuffer.wrap(data, idx, 4).order(ByteOrder.LITTLE_ENDIAN)
        return buf.int
    }

    fun getFloat32(offset: Int): Float {
        val idx = payloadOffset + offset
        if (idx + 3 >= data.size - 1) return 0f
        val buf = ByteBuffer.wrap(data, idx, 4).order(ByteOrder.LITTLE_ENDIAN)
        return buf.float
    }

    fun getString(offset: Int, length: Int): String {
        val idx = payloadOffset + offset
        val end = minOf(idx + length, data.size - 1)
        if (idx >= end) return ""
        return String(data, idx, end - idx).trimEnd('\u0000')
    }

    fun toHexString(): String = data.joinToString(" ") { "%02X".format(it) }
}

data class SystemStatus(
    val status: Long,
    val state: Long,
    val temperature: Float,
    val data0: Long,
    val data1: Long,
    val data2: Long,
    val data3: Long,
    val data4: Long
)

data class SystemInfo(
    val serialNumber: String,
    val softwareVersion: Long,
    val fpgaVersion: Long
)
