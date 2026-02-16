package com.tank2.projector.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.AdapterView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.tank2.projector.FixPreset
import com.tank2.projector.MainActivity
import com.tank2.projector.R
import com.tank2.projector.protocol.PpcpCommands
import com.tank2.projector.protocol.PpcpPacket

class DisplayFragment : Fragment(), MainActivity.ConnectionListener {

    companion object {
        private const val GAMMA_SEEKBAR_MAX = 30
        private const val GAMMA_DEFAULT = 18
        private fun gammaSeekToFloat(progress: Int): Float = progress / 10f
    }

    private var lastSetColorMode = 0
    private lateinit var spinColorMode: Spinner
    private lateinit var seekGammaR: SeekBar
    private lateinit var txtGammaR: TextView
    private lateinit var seekGammaG: SeekBar
    private lateinit var txtGammaG: TextView
    private lateinit var seekGammaB: SeekBar
    private lateinit var txtGammaB: TextView
    private lateinit var seekPhase: SeekBar
    private lateinit var txtPhase: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_display, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val main = activity as? MainActivity ?: return
        val seekBrightness = view.findViewById<SeekBar>(R.id.seekBrightness)
        val txtBrightness = view.findViewById<TextView>(R.id.txtBrightness)
        seekGammaR = view.findViewById(R.id.seekGammaR)
        txtGammaR = view.findViewById(R.id.txtGammaR)
        seekGammaG = view.findViewById(R.id.seekGammaG)
        txtGammaG = view.findViewById(R.id.txtGammaG)
        seekGammaB = view.findViewById(R.id.seekGammaB)
        txtGammaB = view.findViewById(R.id.txtGammaB)
        spinColorMode = view.findViewById(R.id.spinColorMode)
        seekPhase = view.findViewById(R.id.seekPhase)
        txtPhase = view.findViewById(R.id.txtPhase)

        // Brightness: 0-20 levels via Settings.Global
        seekBrightness.max = 20
        val currentBrightness = main.settings.getBrightness()
        seekBrightness.progress = currentBrightness
        txtBrightness.text = "$currentBrightness / 20"

        seekBrightness.setOnSeekBarChangeListener(object : OnStopSeekListener() {
            override fun onStopTracking(seekBar: SeekBar, progress: Int) {
                txtBrightness.text = "$progress / 20"
                val ok = main.settings.setBrightness(progress)
                main.log(if (ok) "Brightness -> $progress/20 (via settings)" else "Brightness: permission denied")
            }
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                txtBrightness.text = "$progress / 20"
            }
        })

        // Color mode spinner
        spinColorMode.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item,
            PpcpCommands.ColorMode.names
        )
        spinColorMode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos == lastSetColorMode) return
                lastSetColorMode = pos
                if (!main.isBridgeConnected) {
                    Toast.makeText(context, "Color mode requires serial connection", Toast.LENGTH_SHORT).show()
                    return
                }
                sendCommand(
                    PpcpPacket.command(PpcpCommands.SET_COLOR_MODE)
                        .addUint8(0)
                        .addUint8(pos)
                        .build(),
                    "Color mode: ${PpcpCommands.ColorMode.names[pos]}"
                )
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Gamma R/G/B
        fun setupGamma(seekBar: SeekBar, txt: TextView, color: Int, label: String) {
            seekBar.max = GAMMA_SEEKBAR_MAX
            seekBar.progress = GAMMA_DEFAULT
            txt.text = "%.1f".format(gammaSeekToFloat(GAMMA_DEFAULT))

            seekBar.setOnSeekBarChangeListener(object : OnStopSeekListener() {
                override fun onStopTracking(seekBar: SeekBar, progress: Int) {
                    val value = gammaSeekToFloat(progress)
                    txt.text = "%.1f".format(value)
                    if (!main.isBridgeConnected) {
                        Toast.makeText(context, "Gamma requires serial connection", Toast.LENGTH_SHORT).show()
                        return
                    }
                    sendCommand(
                        PpcpPacket.command(PpcpCommands.SET_GAMMA)
                            .addUint8(0)
                            .addUint8(color)
                            .addFloat32(value)
                            .build(),
                        "Gamma $label: %.1f".format(value)
                    )
                }
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                    txt.text = "%.1f".format(gammaSeekToFloat(progress))
                }
            })
        }

        setupGamma(seekGammaR, txtGammaR, PpcpCommands.Color.RED, "R")
        setupGamma(seekGammaG, txtGammaG, PpcpCommands.Color.GREEN, "G")
        setupGamma(seekGammaB, txtGammaB, PpcpCommands.Color.BLUE, "B")

        // Save as Fix Preset
        val txtPresetStatus = view.findViewById<TextView>(R.id.txtPresetStatus)
        val currentPreset = FixPreset.load(requireContext())
        txtPresetStatus.text = "Current preset: ${currentPreset.summaryLabel()}"

        view.findViewById<View>(R.id.btnSavePreset).setOnClickListener {
            val preset = FixPreset(
                colorMode = spinColorMode.selectedItemPosition,
                gammaR = gammaSeekToFloat(seekGammaR.progress),
                gammaG = gammaSeekToFloat(seekGammaG.progress),
                gammaB = gammaSeekToFloat(seekGammaB.progress)
            )
            FixPreset.save(requireContext(), preset)
            txtPresetStatus.text = "Current preset: ${preset.summaryLabel()}"
            Toast.makeText(context, "Preset saved: ${preset.summaryLabel()}", Toast.LENGTH_SHORT).show()
        }

        // Phase
        seekPhase.setOnSeekBarChangeListener(object : OnStopSeekListener() {
            override fun onStopTracking(seekBar: SeekBar, progress: Int) {
                val value = progress - 50
                txtPhase.text = "$value"
                if (!main.isBridgeConnected) {
                    Toast.makeText(context, "Phase requires serial connection", Toast.LENGTH_SHORT).show()
                    return
                }
                sendCommand(
                    PpcpPacket.command(PpcpCommands.SET_PHASE)
                        .addUint8(0)
                        .addInt16(value)
                        .build(),
                    "Phase: $value"
                )
            }
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                txtPhase.text = "${progress - 50}"
            }
        })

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

        main.sendCommandWithRetry(
            PpcpPacket.command(PpcpCommands.GET_COLOR_MODE).addUint8(0).build(),
            "Get color mode", 2
        ) { response ->
            if (response != null && response.isValid) {
                val mode = response.getUint8(0)
                if (mode < PpcpCommands.ColorMode.names.size) {
                    activity?.runOnUiThread {
                        lastSetColorMode = mode
                        spinColorMode.setSelection(mode)
                    }
                }
            }
        }

        fun loadGamma(color: Int, seekBar: SeekBar, txt: TextView, label: String) {
            main.sendCommandWithRetry(
                PpcpPacket.command(PpcpCommands.GET_GAMMA).addUint8(0).addUint8(color).build(),
                "Get gamma $label", 2
            ) { response ->
                if (response != null && response.isValid) {
                    val gamma = response.getFloat32(0)
                    if (gamma in 0f..3f) {
                        activity?.runOnUiThread {
                            seekBar.progress = (gamma * 10).toInt().coerceIn(0, GAMMA_SEEKBAR_MAX)
                            txt.text = "%.1f".format(gamma)
                        }
                    }
                }
            }
        }
        loadGamma(PpcpCommands.Color.RED, seekGammaR, txtGammaR, "R")
        loadGamma(PpcpCommands.Color.GREEN, seekGammaG, txtGammaG, "G")
        loadGamma(PpcpCommands.Color.BLUE, seekGammaB, txtGammaB, "B")

    }

    private fun sendCommand(packet: ByteArray, description: String) {
        (activity as? MainActivity)?.sendCommand(packet, description)
    }
}
