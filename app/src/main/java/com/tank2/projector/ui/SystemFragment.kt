package com.tank2.projector.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.tank2.projector.MainActivity
import com.tank2.projector.R
import com.tank2.projector.protocol.PpcpCommands
import com.tank2.projector.protocol.PpcpPacket
import com.tank2.projector.protocol.PpcpResponse
import com.tank2.projector.protocol.SystemInfo
import com.tank2.projector.protocol.SystemStatus

class SystemFragment : Fragment(), MainActivity.ConnectionListener {

    private var lastSetAutoBrightness = false
    private lateinit var txtLog: TextView
    private lateinit var switchAutoBrightness: Switch
    private lateinit var seekGammaBoost: SeekBar
    private lateinit var txtGammaBoost: TextView
    private lateinit var txtSplashTimeout: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_system, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val main = activity as? MainActivity ?: return
        val txtStatus = view.findViewById<TextView>(R.id.txtStatus)
        val txtInfo = view.findViewById<TextView>(R.id.txtInfo)
        val txtRawResponse = view.findViewById<TextView>(R.id.txtRawResponse)
        txtLog = view.findViewById(R.id.txtLog)

        // System Status
        view.findViewById<Button>(R.id.btnReadStatus).setOnClickListener {
            if (main.isBridgeConnected) {
                txtStatus.text = "Reading..."
                val packet = PpcpPacket.command(PpcpCommands.GET_SYSTEM_STATUS).build()
                main.sendCommandWithRetry(packet, "Get system status", 2) { response ->
                    if (response != null && response.isValid) {
                        val status = parseSystemStatus(response)
                        activity?.runOnUiThread {
                            txtStatus.text = "Temperature: %.1f C\nStatus: 0x%X\nState: 0x%X\nData: %d %d %d %d %d".format(
                                status.temperature, status.status, status.state,
                                status.data0, status.data1, status.data2, status.data3, status.data4
                            )
                        }
                    } else {
                        activity?.runOnUiThread { txtStatus.text = "No response (framework may be consuming serial data)" }
                    }
                }
            } else {
                val temp = main.settings.getTemperature()
                val brightness = main.settings.getBrightness()
                val keystone = main.settings.getKeystone()
                val mode = main.settings.getMode()
                txtStatus.text = "Temperature: ${if (temp >= 0) "%.1f C".format(temp) else "N/A"}\n" +
                    "Mode: ${if (mode == 1) "ON" else "OFF"}\n" +
                    "Brightness: $brightness / 20\n" +
                    "Keystone: $keystone\n" +
                    "\n(Connect bridge for full system status)"
            }
        }

        // System Info
        view.findViewById<Button>(R.id.btnReadInfo).setOnClickListener {
            if (main.isBridgeConnected) {
                txtInfo.text = "Reading..."
                val packet = PpcpPacket.command(PpcpCommands.GET_SYSTEM_INFO).build()
                main.sendCommandWithRetry(packet, "Get system info", 2) { response ->
                    if (response != null && response.isValid) {
                        val info = parseSystemInfo(response)
                        activity?.runOnUiThread {
                            txtInfo.text = "Serial: %s\nFW Version: 0x%08X\nFPGA Version: 0x%08X".format(
                                info.serialNumber, info.softwareVersion, info.fpgaVersion
                            )
                        }
                    } else {
                        activity?.runOnUiThread { txtInfo.text = "No response (framework may be consuming serial data)" }
                    }
                }
            } else {
                txtInfo.text = "System info requires bridge connection\n\n" +
                    "To enable bridge (requires root):\n" +
                    "  adb shell su -c 'sh /data/local/tmp/serial_bridge.sh &'\n\n" +
                    "Then tap 'Connect Bridge' in the toolbar"
            }
        }

        // Raw Command
        view.findViewById<Button>(R.id.btnSendRaw).setOnClickListener {
            val editRaw = view.findViewById<EditText>(R.id.editRawCmd)
            val hexStr = editRaw.text.toString().trim()
            if (!main.isBridgeConnected) {
                txtRawResponse.text = "Raw commands require bridge connection"
                return@setOnClickListener
            }
            val bytes = parseHexString(hexStr) ?: run {
                txtRawResponse.text = "Invalid hex string"
                return@setOnClickListener
            }
            main.sendCommandWithCallback(bytes, "Raw: $hexStr") { response ->
                activity?.runOnUiThread {
                    txtRawResponse.text = if (response != null) {
                        "RX: ${response.toHexString()}"
                    } else {
                        "No response"
                    }
                }
            }
        }

        // --- Auto Brightness ---
        switchAutoBrightness = view.findViewById(R.id.switchAutoBrightness)
        switchAutoBrightness.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked == lastSetAutoBrightness) return@setOnCheckedChangeListener
            lastSetAutoBrightness = isChecked
            if (!main.isBridgeConnected) {
                Toast.makeText(context, "Auto brightness requires bridge connection", Toast.LENGTH_SHORT).show()
                return@setOnCheckedChangeListener
            }
            val state = if (isChecked) 1 else 0
            sendCommand(
                PpcpPacket.command(PpcpCommands.SET_AUTO_BRIGHTNESS_STATE)
                    .addUint8(state)
                    .addUint8(0)
                    .build(),
                "Auto brightness: ${if (isChecked) "ON" else "OFF"}"
            )
        }

        // --- Gamma Boost ---
        seekGammaBoost = view.findViewById(R.id.seekGammaBoost)
        txtGammaBoost = view.findViewById(R.id.txtGammaBoost)
        seekGammaBoost.max = 30
        seekGammaBoost.progress = 10
        txtGammaBoost.text = "1.0"

        seekGammaBoost.setOnSeekBarChangeListener(object : OnStopSeekListener() {
            override fun onStopTracking(seekBar: SeekBar, progress: Int) {
                val value = progress / 10f
                txtGammaBoost.text = "%.1f".format(value)
                if (!main.isBridgeConnected) {
                    Toast.makeText(context, "Gamma boost requires bridge connection", Toast.LENGTH_SHORT).show()
                    return
                }
                sendCommand(
                    PpcpPacket.command(PpcpCommands.SET_GAMMA_BOOST)
                        .addFloat32(value)
                        .addUint8(0)
                        .build(),
                    "Gamma boost: %.1f".format(value)
                )
            }
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                txtGammaBoost.text = "%.1f".format(progress / 10f)
            }
        })

        // --- Splash Timeout ---
        val editSplashTimeout = view.findViewById<EditText>(R.id.editSplashTimeout)
        txtSplashTimeout = view.findViewById(R.id.txtSplashTimeout)

        view.findViewById<Button>(R.id.btnSetSplashTimeout).setOnClickListener {
            if (!main.isBridgeConnected) {
                Toast.makeText(context, "Splash timeout requires bridge connection", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val ms = editSplashTimeout.text.toString().trim().toIntOrNull()
            if (ms == null) {
                Toast.makeText(context, "Enter a valid number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendCommand(
                PpcpPacket.command(PpcpCommands.SET_SPLASH_TIMEOUT)
                    .addInt32(ms)
                    .addUint8(0)
                    .build(),
                "Splash timeout: ${ms}ms"
            )
            txtSplashTimeout.text = "Current: ${ms}ms"
        }

        // --- Color Alignment ---
        val spinAlignColor = view.findViewById<Spinner>(R.id.spinAlignColor)
        val spinAlignDirection = view.findViewById<Spinner>(R.id.spinAlignDirection)
        val seekAlignOffset = view.findViewById<SeekBar>(R.id.seekAlignOffset)
        val txtAlignOffset = view.findViewById<TextView>(R.id.txtAlignOffset)

        val colorNames = arrayOf("Red", "Green", "Blue")
        val directionNames = arrayOf("Horizontal", "Vertical")
        spinAlignColor.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, colorNames)
        spinAlignDirection.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, directionNames)

        seekAlignOffset.max = 64
        seekAlignOffset.progress = 32
        txtAlignOffset.text = "0"

        seekAlignOffset.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                txtAlignOffset.text = "${progress - 32}"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })

        view.findViewById<Button>(R.id.btnApplyAlignment).setOnClickListener {
            if (!main.isBridgeConnected) {
                Toast.makeText(context, "Color alignment requires bridge connection", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val color = spinAlignColor.selectedItemPosition
            val direction = spinAlignDirection.selectedItemPosition
            val offset = seekAlignOffset.progress - 32
            sendCommand(
                PpcpPacket.command(PpcpCommands.SET_COLOR_ALIGNMENT)
                    .addUint8(0)
                    .addUint8(color)
                    .addUint8(direction)
                    .addInt16(offset)
                    .build(),
                "Color alignment: ${colorNames[color]} ${directionNames[direction]} offset=$offset"
            )
        }

        // --- Factory Restore ---
        view.findViewById<Button>(R.id.btnFactoryRestore).setOnClickListener {
            if (!main.isBridgeConnected) {
                Toast.makeText(context, "Factory restore requires bridge connection", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            AlertDialog.Builder(requireContext())
                .setTitle("Factory Restore")
                .setMessage("This will reset all projector settings to factory defaults. Are you sure?")
                .setPositiveButton("Restore") { _, _ ->
                    sendCommand(
                        PpcpPacket.command(PpcpCommands.RESTORE_FACTORY)
                            .addUint8(1)
                            .build(),
                        "Factory restore"
                    )
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        main.addConnectionListener(this)
        if (main.isBridgeConnected) loadCurrentValues()
    }

    override fun onDestroyView() {
        (activity as? MainActivity)?.removeConnectionListener(this)
        super.onDestroyView()
    }

    override fun onConnectionChanged(connected: Boolean) {
        if (connected) loadCurrentValues()
    }

    private fun loadCurrentValues() {
        val main = activity as? MainActivity ?: return
        if (!main.isBridgeConnected) return

        // GET_GAMMA_BOOST
        main.sendCommandWithRetry(
            PpcpPacket.command(PpcpCommands.GET_GAMMA_BOOST).addUint8(0).build(),
            "Get gamma boost", 2
        ) { response ->
            if (response != null && response.isValid) {
                val value = response.getFloat32(0)
                if (value in 0f..3f) {
                    activity?.runOnUiThread {
                        seekGammaBoost.progress = (value * 10).toInt().coerceIn(0, 30)
                        txtGammaBoost.text = "%.1f".format(value)
                    }
                }
            }
        }

        // GET_SPLASH_TIMEOUT
        main.sendCommandWithRetry(
            PpcpPacket.command(PpcpCommands.GET_SPLASH_TIMEOUT).addUint8(0).build(),
            "Get splash timeout", 2
        ) { response ->
            if (response != null && response.isValid) {
                val ms = response.getInt32(4)
                activity?.runOnUiThread {
                    txtSplashTimeout.text = "Current: ${ms}ms"
                }
            }
        }
    }

    fun appendLog(msg: String) {
        if (!::txtLog.isInitialized) return
        activity?.runOnUiThread {
            val current = txtLog.text.toString()
            val lines = current.split("\n").takeLast(50)
            txtLog.text = (lines + msg).joinToString("\n")
        }
    }

    private fun parseSystemStatus(resp: PpcpResponse): SystemStatus {
        return SystemStatus(
            status = resp.getUint32(3),
            state = resp.getUint32(7),
            temperature = resp.getFloat32(11),
            data0 = resp.getUint32(15),
            data1 = resp.getUint32(19),
            data2 = resp.getUint32(23),
            data3 = resp.getUint32(27),
            data4 = resp.getUint32(31)
        )
    }

    private fun parseSystemInfo(resp: PpcpResponse): SystemInfo {
        return SystemInfo(
            serialNumber = resp.getString(3, 17),
            softwareVersion = resp.getUint32(20),
            fpgaVersion = resp.getUint32(24)
        )
    }

    private fun parseHexString(hex: String): ByteArray? {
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

    private fun sendCommand(packet: ByteArray, description: String) {
        (activity as? MainActivity)?.sendCommand(packet, description)
    }
}
