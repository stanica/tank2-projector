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
import com.tank2.projector.MainActivity
import com.tank2.projector.R
import com.tank2.projector.protocol.PpcpCommands
import com.tank2.projector.protocol.PpcpPacket

class DisplayFragment : Fragment() {

    companion object {
        private const val GAMMA_SEEKBAR_MAX = 30
        private const val GAMMA_DEFAULT = 18
        private fun gammaSeekToFloat(progress: Int): Float = progress / 10f
    }

    private var colorModeInitDone = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_display, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val main = activity as? MainActivity ?: return
        val seekBrightness = view.findViewById<SeekBar>(R.id.seekBrightness)
        val txtBrightness = view.findViewById<TextView>(R.id.txtBrightness)
        val seekGammaR = view.findViewById<SeekBar>(R.id.seekGammaR)
        val txtGammaR = view.findViewById<TextView>(R.id.txtGammaR)
        val seekGammaG = view.findViewById<SeekBar>(R.id.seekGammaG)
        val txtGammaG = view.findViewById<TextView>(R.id.txtGammaG)
        val seekGammaB = view.findViewById<SeekBar>(R.id.seekGammaB)
        val txtGammaB = view.findViewById<TextView>(R.id.txtGammaB)
        val spinColorMode = view.findViewById<Spinner>(R.id.spinColorMode)
        val seekPhase = view.findViewById<SeekBar>(R.id.seekPhase)
        val txtPhase = view.findViewById<TextView>(R.id.txtPhase)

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
                if (!colorModeInitDone) { colorModeInitDone = true; return }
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
    }

    private fun sendCommand(packet: ByteArray, description: String) {
        (activity as? MainActivity)?.sendCommand(packet, description)
    }
}
