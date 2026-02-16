package com.tank2.projector.ui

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

class GeometryFragment : Fragment(), MainActivity.ConnectionListener {

    private var lastSetFlip = 0
    private var lastSetAspect = 0
    private lateinit var seekKeystone: SeekBar
    private lateinit var txtKeystone: TextView
    private lateinit var spinFlip: Spinner
    private lateinit var spinAspectRatio: Spinner

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_geometry, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val main = activity as? MainActivity ?: return
        seekKeystone = view.findViewById(R.id.seekKeystone)
        txtKeystone = view.findViewById(R.id.txtKeystone)
        spinFlip = view.findViewById(R.id.spinFlip)
        spinAspectRatio = view.findViewById(R.id.spinAspectRatio)
        val seekDistTL = view.findViewById<SeekBar>(R.id.seekDistTL)
        val seekDistTR = view.findViewById<SeekBar>(R.id.seekDistTR)
        val seekDistBL = view.findViewById<SeekBar>(R.id.seekDistBL)
        val seekDistBR = view.findViewById<SeekBar>(R.id.seekDistBR)
        val btnApplyDist = view.findViewById<Button>(R.id.btnApplyDistortion)

        // Keystone: seekbar 0-200 maps to -100 to +100
        val currentKeystone = main.settings.getKeystone()
        seekKeystone.progress = currentKeystone + 100
        txtKeystone.text = "$currentKeystone"

        seekKeystone.setOnSeekBarChangeListener(object : OnStopSeekListener() {
            override fun onStopTracking(seekBar: SeekBar, progress: Int) {
                val value = progress - 100
                txtKeystone.text = "$value"
                if (main.isBridgeConnected) {
                    sendCommand(
                        PpcpPacket.command(PpcpCommands.CORRECT_KEYSTONE)
                            .addUint8(1)
                            .addInt32(value)
                            .build(),
                        "Keystone: $value (via serial)"
                    )
                } else {
                    val ok = main.settings.setKeystone(value)
                    main.log(if (ok) "Keystone -> $value (via settings)" else "Keystone: permission denied")
                }
            }
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                txtKeystone.text = "${progress - 100}"
            }
        })

        // Flip
        spinFlip.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item,
            PpcpCommands.FlipState.names
        )
        spinFlip.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos == lastSetFlip) return
                lastSetFlip = pos
                if (!main.isBridgeConnected) {
                    Toast.makeText(context, "Flip requires bridge connection", Toast.LENGTH_SHORT).show()
                    return
                }
                sendCommand(
                    PpcpPacket.command(PpcpCommands.SET_FLIP_STATE)
                        .addUint32(pos)
                        .addUint8(0)
                        .build(),
                    "Flip: ${PpcpCommands.FlipState.names[pos]}"
                )
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Aspect Ratio
        spinAspectRatio.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item,
            PpcpCommands.AspectRatio.names
        )
        spinAspectRatio.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos == lastSetAspect) return
                lastSetAspect = pos
                if (!main.isBridgeConnected) {
                    Toast.makeText(context, "Aspect ratio requires bridge connection", Toast.LENGTH_SHORT).show()
                    return
                }
                sendCommand(
                    PpcpPacket.command(PpcpCommands.SET_ASPECT_RATIO)
                        .addUint8(0)
                        .addUint8(pos)
                        .build(),
                    "Aspect ratio: ${PpcpCommands.AspectRatio.names[pos]}"
                )
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Viewport distortion
        btnApplyDist.setOnClickListener {
            if (!main.isBridgeConnected) {
                Toast.makeText(context, "Viewport distortion requires bridge connection", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val tl = (seekDistTL.progress - 100) / 100f
            val tr = (seekDistTR.progress - 100) / 100f
            val bl = (seekDistBL.progress - 100) / 100f
            val br = (seekDistBR.progress - 100) / 100f
            sendCommand(
                PpcpPacket.command(PpcpCommands.SET_VIEWPORT_DISTORTION)
                    .addUint8(0)
                    .addFloat32(tl)
                    .addFloat32(tr)
                    .addFloat32(bl)
                    .addFloat32(br)
                    .build(),
                "Viewport distortion: TL=$tl TR=$tr BL=$bl BR=$br"
            )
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

        main.sendCommandWithRetry(
            PpcpPacket.command(PpcpCommands.GET_KEYSTONE).addUint8(0).build(),
            "Get keystone", 2
        ) { response ->
            if (response != null && response.isValid) {
                val value = response.getInt32(4)
                activity?.runOnUiThread {
                    seekKeystone.progress = (value + 100).coerceIn(0, 200)
                    txtKeystone.text = "$value"
                }
            }
        }

        main.sendCommandWithRetry(
            PpcpPacket.command(PpcpCommands.GET_FLIP_STATE).addUint8(0).build(),
            "Get flip state", 2
        ) { response ->
            if (response != null && response.isValid) {
                val state = response.getUint32(0).toInt()
                if (state < PpcpCommands.FlipState.names.size) {
                    activity?.runOnUiThread {
                        lastSetFlip = state
                        spinFlip.setSelection(state)
                    }
                }
            }
        }

    }

    private fun sendCommand(packet: ByteArray, description: String) {
        (activity as? MainActivity)?.sendCommand(packet, description)
    }
}
