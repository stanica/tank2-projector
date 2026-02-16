package com.tank2.projector

import android.content.Context
import com.tank2.projector.protocol.PpcpCommands

data class FixPreset(
    val colorMode: Int,
    val gammaR: Float,
    val gammaG: Float,
    val gammaB: Float
) {
    fun summaryLabel(): String {
        val modeName = if (colorMode < PpcpCommands.ColorMode.names.size)
            PpcpCommands.ColorMode.names[colorMode] else "Mode$colorMode"
        val parts = mutableListOf(modeName)
        if (gammaR != 1.8f) parts.add("R%.1f".format(gammaR))
        if (gammaG != 1.8f) parts.add("G%.1f".format(gammaG))
        if (gammaB != 1.8f) parts.add("B%.1f".format(gammaB))
        return parts.joinToString(" + ")
    }

    companion object {
        private const val PREFS = "fix_preset"
        private const val KEY_COLOR_MODE = "color_mode"
        private const val KEY_GAMMA_R = "gamma_r"
        private const val KEY_GAMMA_G = "gamma_g"
        private const val KEY_GAMMA_B = "gamma_b"
        private const val KEY_SAVED = "saved"

        val DEFAULT = FixPreset(
            colorMode = PpcpCommands.ColorMode.STANDARD,
            gammaR = 1.8f,
            gammaG = 2.0f,
            gammaB = 1.8f
        )

        val REVERT = FixPreset(
            colorMode = PpcpCommands.ColorMode.BRILLIANT,
            gammaR = 1.8f,
            gammaG = 1.8f,
            gammaB = 1.8f
        )

        fun load(context: Context): FixPreset {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_SAVED, false)) return DEFAULT
            return FixPreset(
                colorMode = prefs.getInt(KEY_COLOR_MODE, DEFAULT.colorMode),
                gammaR = prefs.getFloat(KEY_GAMMA_R, DEFAULT.gammaR),
                gammaG = prefs.getFloat(KEY_GAMMA_G, DEFAULT.gammaG),
                gammaB = prefs.getFloat(KEY_GAMMA_B, DEFAULT.gammaB)
            )
        }

        fun save(context: Context, preset: FixPreset) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_SAVED, true)
                .putInt(KEY_COLOR_MODE, preset.colorMode)
                .putFloat(KEY_GAMMA_R, preset.gammaR)
                .putFloat(KEY_GAMMA_G, preset.gammaG)
                .putFloat(KEY_GAMMA_B, preset.gammaB)
                .apply()
        }

        fun hasSaved(context: Context): Boolean {
            return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_SAVED, false)
        }
    }
}
