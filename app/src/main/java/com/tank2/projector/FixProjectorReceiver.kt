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

                if (applying) {
                    serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_COLOR_MODE)
                        .addUint8(0).addUint8(PpcpCommands.ColorMode.STANDARD).build())
                    Thread.sleep(200)
                    serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_GAMMA)
                        .addUint8(0).addUint8(PpcpCommands.Color.GREEN).addFloat32(2.0f).build())
                    Log.i(TAG, "Applied: Standard + Gamma G=2.0")
                    ProjectorTileService.isCustomActive = true
                    toast(context, "Projector fixed!")
                } else {
                    serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_COLOR_MODE)
                        .addUint8(0).addUint8(PpcpCommands.ColorMode.BRILLIANT).build())
                    Thread.sleep(200)
                    serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_GAMMA)
                        .addUint8(0).addUint8(PpcpCommands.Color.GREEN).addFloat32(1.8f).build())
                    Log.i(TAG, "Reverted: Brilliant + Gamma G=1.8")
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

    private fun toast(context: Context, msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }
}
