package com.tank2.projector.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.tank2.projector.MainActivity
import com.tank2.projector.R
import com.tank2.projector.protocol.PpcpCommands
import com.tank2.projector.protocol.PpcpPacket

class TestPatternFragment : Fragment() {

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_test_pattern, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val spinPattern = view.findViewById<Spinner>(R.id.spinPattern)
        val btnDraw = view.findViewById<Button>(R.id.btnDrawPattern)
        val btnOsdOn = view.findViewById<Button>(R.id.btnOsdOn)
        val btnOsdOff = view.findViewById<Button>(R.id.btnOsdOff)
        val btnVideoOn = view.findViewById<Button>(R.id.btnVideoOn)
        val btnVideoOff = view.findViewById<Button>(R.id.btnVideoOff)
        val btnClear = view.findViewById<Button>(R.id.btnClear)
        val btnRender = view.findViewById<Button>(R.id.btnRender)

        val patternNames = PpcpCommands.TestPattern.entries.map { it.first }
        spinPattern.adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item, patternNames
        )

        btnDraw.setOnClickListener {
            if (!requireBridge()) return@setOnClickListener
            val idx = spinPattern.selectedItemPosition
            val patternId = PpcpCommands.TestPattern.entries[idx].second
            sendCommand(
                PpcpPacket.command(PpcpCommands.DRAW_TEST_PATTERN)
                    .addUint8(PpcpCommands.RenderTarget.FRAME_BUFFER_0) // target
                    .addUint16(0)    // x
                    .addUint16(0)    // y
                    .addUint16(1280) // width
                    .addUint16(720)  // height
                    .addUint8(0xFF)  // fg R
                    .addUint8(0xFF)  // fg G
                    .addUint8(0xFF)  // fg B
                    .addUint8(0xFF)  // fg A
                    .addUint8(0x00)  // bg R
                    .addUint8(0x00)  // bg G
                    .addUint8(0x00)  // bg B
                    .addUint8(0xFF)  // bg A
                    .addUint8(patternId) // pattern enum
                    .build(),
                "Test pattern: ${patternNames[idx]}"
            )
        }

        btnOsdOn.setOnClickListener {
            if (!requireBridge()) return@setOnClickListener
            sendCommand(
                PpcpPacket.command(PpcpCommands.SET_OSD_STATE)
                    .addUint16(1) // enabled
                    .build(),
                "OSD: Enabled"
            )
        }

        btnOsdOff.setOnClickListener {
            if (!requireBridge()) return@setOnClickListener
            sendCommand(
                PpcpPacket.command(PpcpCommands.SET_OSD_STATE)
                    .addUint16(0) // disabled
                    .build(),
                "OSD: Disabled"
            )
        }

        btnVideoOn.setOnClickListener {
            if (!requireBridge()) return@setOnClickListener
            sendCommand(
                PpcpPacket.command(PpcpCommands.SET_OUTPUT_VIDEO_STATE)
                    .addUint8(1) // enabled
                    .build(),
                "Output video: Enabled"
            )
        }

        btnVideoOff.setOnClickListener {
            if (!requireBridge()) return@setOnClickListener
            sendCommand(
                PpcpPacket.command(PpcpCommands.SET_OUTPUT_VIDEO_STATE)
                    .addUint8(0) // disabled
                    .build(),
                "Output video: Disabled"
            )
        }

        btnClear.setOnClickListener {
            if (!requireBridge()) return@setOnClickListener
            sendCommand(
                PpcpPacket.command(PpcpCommands.CLEAR_TARGET)
                    .addUint8(PpcpCommands.RenderTarget.FRAME_BUFFER_0)
                    .build(),
                "Clear framebuffer"
            )
        }

        btnRender.setOnClickListener {
            if (!requireBridge()) return@setOnClickListener
            sendCommand(
                PpcpPacket.command(PpcpCommands.RENDER).build(),
                "Render"
            )
        }
    }

    private fun requireBridge(): Boolean {
        val main = activity as? MainActivity ?: return false
        if (!main.isBridgeConnected) {
            Toast.makeText(context, "Requires bridge connection", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun sendCommand(packet: ByteArray, description: String) {
        (activity as? MainActivity)?.sendCommand(packet, description)
    }
}
