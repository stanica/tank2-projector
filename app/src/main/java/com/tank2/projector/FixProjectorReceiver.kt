package com.tank2.projector

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import android.os.Handler
import android.os.Looper
import com.tank2.projector.protocol.PpcpCommands
import com.tank2.projector.protocol.PpcpPacket
import com.tank2.projector.serial.SerialConnection

class FixProjectorReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "FixProjector"
        const val ACTION = "com.tank2.projector.FIX"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val projectorOn = Settings.Global.getInt(context.contentResolver, "projector_mode", 0) != 0
        if (!projectorOn) {
            toast(context, "Projector is off")
            return
        }

        val applying = !ProjectorTileService.isCustomActive
        toast(context, if (applying) "Fixing projector..." else "Reverting projector...")

        val pending = goAsync()
        Thread {
            val serial = SerialConnection(context)
            try {
                if (!serial.open()) {
                    toast(context, "Root denied")
                    return@Thread
                }

                val preset = if (applying) FixPreset.load(context) else FixPreset.REVERT
                applyPreset(serial, preset)

                if (applying) {
                    Log.i(TAG, "Applied: ${preset.summaryLabel()}")
                    ProjectorTileService.isCustomActive = true
                    toast(context, "Projector fixed!")
                } else {
                    Log.i(TAG, "Reverted: ${preset.summaryLabel()}")
                    ProjectorTileService.isCustomActive = false
                    toast(context, "Projector reverted")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error", e)
                toast(context, "Error: ${e.message}")
            } finally {
                serial.close()
                pending.finish()
            }
        }.start()
    }

    private fun applyPreset(serial: SerialConnection, preset: FixPreset) {
        serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_COLOR_MODE)
            .addUint8(0).addUint8(preset.colorMode).build())
        Thread.sleep(200)
        serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_GAMMA)
            .addUint8(0).addUint8(PpcpCommands.Color.RED).addFloat32(preset.gammaR).build())
        Thread.sleep(200)
        serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_GAMMA)
            .addUint8(0).addUint8(PpcpCommands.Color.GREEN).addFloat32(preset.gammaG).build())
        Thread.sleep(200)
        serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_GAMMA)
            .addUint8(0).addUint8(PpcpCommands.Color.BLUE).addFloat32(preset.gammaB).build())
    }

    private fun toast(context: Context, msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }
}
