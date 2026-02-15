package com.tank2.projector.protocol

import java.nio.ByteBuffer
import java.nio.ByteOrder

class PpcpPacket private constructor(
    private val commandId: Int,
    private val params: ByteArray,
    private val sequenceNumber: Int
) {
    companion object {
        private const val SOM: Byte = 0xC0.toByte()
        private const val DEST_ID: Byte = 0x00
        private const val SRC_ID: Byte = 0x02
        private const val DEST_FID: Byte = 0x1D
        private const val SRC_FID: Byte = 0x1D
        private const val PRIORITY_PROTO_NIBBLE = 0x10 // upper nibble of PRI_LEN_HI

        private var globalSequence = 0

        fun command(cmdId: Int): Builder = Builder(cmdId)

        private fun nextSequence(): Int {
            val seq = globalSequence
            globalSequence = (globalSequence + 1) and 0x3F // 6-bit wrap
            return seq
        }
    }

    fun build(): ByteArray {
        // Payload = DEST_FID + SRC_FID + FLAG_SEQ + CMD + params
        val payloadSize = 4 + params.size // 4 fixed bytes + param bytes
        val priLenHi = (PRIORITY_PROTO_NIBBLE or (payloadSize shr 8)).toByte()
        val priLenLo = (payloadSize and 0xFF).toByte()
        val flagSeq = (sequenceNumber and 0x3F).toByte() // flag=0, seq=6bits

        // Build full packet: SOM + DEST + SRC + PRI_LEN(2) + payload + CHECKSUM
        val packetSize = 3 + 2 + payloadSize + 1
        val packet = ByteArray(packetSize)
        var i = 0
        packet[i++] = SOM
        packet[i++] = DEST_ID
        packet[i++] = SRC_ID
        packet[i++] = priLenHi
        packet[i++] = priLenLo
        packet[i++] = DEST_FID
        packet[i++] = SRC_FID
        packet[i++] = flagSeq
        packet[i++] = commandId.toByte()
        for (b in params) {
            packet[i++] = b
        }

        // Checksum = two's complement of SUM(bytes[2..N-1])
        var sum = 0
        for (j in 2 until packetSize - 1) {
            sum = (sum + (packet[j].toInt() and 0xFF)) and 0xFF
        }
        packet[i] = ((-sum) and 0xFF).toByte()

        return packet
    }

    class Builder(private val commandId: Int) {
        private val buffer = ByteBuffer.allocate(256).order(ByteOrder.LITTLE_ENDIAN)
        private var seq: Int = -1

        fun sequence(s: Int): Builder { seq = s; return this }

        fun addUint8(value: Int): Builder {
            buffer.put((value and 0xFF).toByte())
            return this
        }

        fun addInt16(value: Int): Builder {
            buffer.putShort(value.toShort())
            return this
        }

        fun addUint16(value: Int): Builder {
            buffer.putShort((value and 0xFFFF).toShort())
            return this
        }

        fun addInt32(value: Int): Builder {
            buffer.putInt(value)
            return this
        }

        fun addUint32(value: Int): Builder {
            buffer.putInt(value)
            return this
        }

        fun addFloat32(value: Float): Builder {
            buffer.putFloat(value)
            return this
        }

        fun build(): ByteArray {
            val paramBytes = ByteArray(buffer.position())
            buffer.flip()
            buffer.get(paramBytes)
            val seqNum = if (seq >= 0) seq else nextSequence()
            return PpcpPacket(commandId, paramBytes, seqNum).build()
        }
    }
}
