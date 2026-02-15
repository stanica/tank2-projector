package com.tank2.projector.serial

import android.content.Context
import android.util.Log
import com.tank2.projector.protocol.PpcpResponse
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.io.PrintWriter
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Opens /dev/ttyS2 via Magisk root (su).
 * Spawns a root child process running serial_handler.sh which reads hex commands
 * from stdin, writes binary to the serial port, and returns hex responses on stdout.
 * No external bridge script or TCP connection needed.
 */
class SerialConnection(private val context: Context) {
    companion object {
        private const val TAG = "SerialConnection"
        private const val HANDLER_FILENAME = "serial_handler.sh"
        private const val CONNECT_TIMEOUT_MS = 10000L // generous for Magisk root dialog
    }

    private var process: Process? = null
    private var reader: BufferedReader? = null
    private var writer: PrintWriter? = null
    private val writeLock = ReentrantLock()

    val isConnected: Boolean get() = process?.isAlive == true

    fun open(): Boolean {
        return try {
            // Copy handler script from APK assets to app cache directory
            val handlerFile = File(context.cacheDir, HANDLER_FILENAME)
            context.assets.open(HANDLER_FILENAME).use { input ->
                handlerFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            // Launch handler via su (Magisk root)
            val p = ProcessBuilder("su", "-c", "sh ${handlerFile.absolutePath}")
                .redirectErrorStream(true)
                .start()
            process = p
            writer = PrintWriter(p.outputStream, true)
            reader = BufferedReader(InputStreamReader(p.inputStream))

            // Verify connection with PING (may take a few seconds if Magisk shows root dialog)
            writer?.println("PING")
            val pong = readLineWithTimeout(CONNECT_TIMEOUT_MS)
            if (pong == "PONG") {
                Log.i(TAG, "Connected to serial port via root")
                true
            } else {
                Log.e(TAG, "Handler handshake failed: got '$pong'")
                close()
                false
            }
        } catch (e: IOException) {
            Log.e(TAG, "Failed to start root handler: ${e.message}")
            close()
            false
        }
    }

    fun close() {
        try {
            writer?.println("QUIT")
        } catch (_: Exception) {}
        try {
            process?.destroy()
        } catch (_: Exception) {}
        process = null
        reader = null
        writer = null
        Log.i(TAG, "Serial connection closed")
    }

    fun sendCommand(packet: ByteArray): PpcpResponse? {
        writeLock.withLock {
            val w = writer ?: return null
            val r = reader ?: return null
            if (process?.isAlive != true) return null
            return try {
                val hexStr = packet.joinToString("") { "%02x".format(it) }
                Log.d(TAG, "TX: $hexStr")

                w.println(hexStr)

                val responseLine = r.readLine()
                if (responseLine == null || responseLine == "NORESP") {
                    Log.w(TAG, "No response")
                    return null
                }

                Log.d(TAG, "RX: $responseLine")

                val responseBytes = hexStringToBytes(responseLine)
                if (responseBytes != null && responseBytes.isNotEmpty()) {
                    PpcpResponse(responseBytes)
                } else {
                    Log.w(TAG, "Failed to decode response hex")
                    null
                }
            } catch (e: IOException) {
                Log.e(TAG, "I/O error", e)
                null
            }
        }
    }

    fun sendCommandNoResponse(packet: ByteArray): Boolean {
        writeLock.withLock {
            val w = writer ?: return false
            if (process?.isAlive != true) return false
            return try {
                val hexStr = packet.joinToString("") { "%02x".format(it) }
                Log.d(TAG, "TX (no-wait): $hexStr")
                w.println(hexStr)
                // Still consume the response line to keep protocol in sync
                reader?.readLine()
                true
            } catch (e: IOException) {
                Log.e(TAG, "Write error", e)
                false
            }
        }
    }

    private fun readLineWithTimeout(timeoutMs: Long): String? {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (reader?.ready() == true) {
                return reader?.readLine()
            }
            Thread.sleep(100)
        }
        return null
    }

    private fun hexStringToBytes(hex: String): ByteArray? {
        val clean = hex.replace(" ", "").replace(":", "")
        if (clean.length % 2 != 0) return null
        return try {
            ByteArray(clean.length / 2) { i ->
                clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }
}
