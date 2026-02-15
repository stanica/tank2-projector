package com.tank2.projector

import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import com.tank2.projector.protocol.PpcpCommands
import com.tank2.projector.protocol.PpcpPacket
import com.tank2.projector.serial.SerialConnection
import java.util.concurrent.Executors

class ProjectorTileService : TileService() {
    companion object {
        private const val TAG = "ProjectorTile"
        var isCustomActive = false
    }

    private val executor = Executors.newSingleThreadExecutor()

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.let { tile ->
            if (isCustomActive) {
                tile.state = Tile.STATE_ACTIVE
                tile.label = "Fix projector"
                tile.subtitle = "Standard + G2.0"
            } else {
                tile.state = Tile.STATE_INACTIVE
                tile.label = "Fix projector"
                tile.subtitle = "Tap to apply"
            }
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val tile = qsTile ?: return
        val applying = !isCustomActive

        tile.subtitle = if (applying) "Applying..." else "Reverting..."
        tile.updateTile()

        executor.execute {
            // Check if projector is on
            val projectorOn = Settings.Global.getInt(contentResolver, "projector_mode", 0) != 0
            if (!projectorOn) {
                updateTile(if (isCustomActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE, "Projector is off")
                Thread.sleep(2000)
                updateTile(if (isCustomActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE,
                    if (isCustomActive) "Standard + G2.0" else "Tap to apply")
                return@execute
            }

            val serial = SerialConnection(this)
            try {
                if (!serial.open()) {
                    updateTile(Tile.STATE_INACTIVE, "Root denied")
                    Thread.sleep(2000)
                    updateTile(if (isCustomActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE, "Tap to toggle")
                    return@execute
                }

                if (applying) {
                    // Apply: Standard color mode + Gamma G=2.0
                    serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_COLOR_MODE)
                        .addUint8(0).addUint8(PpcpCommands.ColorMode.STANDARD).build())
                    Thread.sleep(200)
                    serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_GAMMA)
                        .addUint8(0).addUint8(PpcpCommands.Color.GREEN).addFloat32(2.0f).build())
                    Log.i(TAG, "Applied: Standard + Gamma G=2.0")
                    isCustomActive = true
                    updateTile(Tile.STATE_ACTIVE, "Standard + G2.0")
                } else {
                    // Revert: Brilliant color mode + Gamma G=1.8 (factory default)
                    serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_COLOR_MODE)
                        .addUint8(0).addUint8(PpcpCommands.ColorMode.BRILLIANT).build())
                    Thread.sleep(200)
                    serial.sendCommand(PpcpPacket.command(PpcpCommands.SET_GAMMA)
                        .addUint8(0).addUint8(PpcpCommands.Color.GREEN).addFloat32(1.8f).build())
                    Log.i(TAG, "Reverted: Brilliant + Gamma G=1.8")
                    isCustomActive = false
                    updateTile(Tile.STATE_INACTIVE, "Tap to apply")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error", e)
                updateTile(Tile.STATE_INACTIVE, "Error")
                Thread.sleep(2000)
                updateTile(if (isCustomActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE, "Tap to toggle")
            } finally {
                serial.close()
            }
        }
    }

    private fun updateTile(state: Int, subtitle: String) {
        try {
            qsTile?.let { tile ->
                tile.state = state
                tile.subtitle = subtitle
                tile.updateTile()
            }
        } catch (_: Exception) {}
    }
}
