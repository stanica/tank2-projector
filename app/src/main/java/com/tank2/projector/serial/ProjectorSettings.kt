package com.tank2.projector.serial

import android.content.Context
import android.provider.Settings
import android.util.Log

/**
 * Controls the projector via Settings.Global writes.
 * The framework's ProjectorController monitors these settings and sends
 * the corresponding serial commands to /dev/ttyS2.
 *
 * Requires android.permission.WRITE_SECURE_SETTINGS (grantable via ADB):
 *   adb shell pm grant com.tank2.projector android.permission.WRITE_SECURE_SETTINGS
 */
class ProjectorSettings(private val context: Context) {

    companion object {
        private const val TAG = "ProjectorSettings"

        // Settings.Global keys monitored by framework's ProjectorController
        const val KEY_BRIGHTNESS = "projector_brightness_values"    // 0-20
        const val KEY_KEYSTONE = "projector_keystone_values"        // int
        const val KEY_MODE = "projector_mode"                       // 0=off, 1=on
        const val KEY_STYLE = "projector_style_values"              // color mode
        const val KEY_ASPECT_RATIO = "projector_prefer_aspect_ratio"
        const val KEY_AUTO_KEYSTONE = "projector_auto_keystone"
        const val KEY_TEMPERATURE = "agui_projector_temperature"    // read-only, written by framework
    }

    /**
     * Set projector brightness level.
     * @param level 0-20 (framework lookup table maps to float values)
     */
    fun setBrightness(level: Int): Boolean {
        val clamped = level.coerceIn(0, 20)
        return putGlobalInt(KEY_BRIGHTNESS, clamped)
    }

    fun getBrightness(): Int {
        return getGlobalInt(KEY_BRIGHTNESS, 20)
    }

    /**
     * Set keystone correction.
     * @param value keystone value (typically -40 to +40, device dependent)
     */
    fun setKeystone(value: Int): Boolean {
        return putGlobalInt(KEY_KEYSTONE, value)
    }

    fun getKeystone(): Int {
        return getGlobalInt(KEY_KEYSTONE, 0)
    }

    /**
     * Set projector mode.
     * @param mode 0=off, 1=on
     */
    fun setMode(mode: Int): Boolean {
        return putGlobalInt(KEY_MODE, mode)
    }

    fun getMode(): Int {
        return getGlobalInt(KEY_MODE, 0)
    }

    /**
     * Set color style/mode.
     */
    fun setStyle(value: Int): Boolean {
        return putGlobalInt(KEY_STYLE, value)
    }

    fun getStyle(): Int {
        return getGlobalInt(KEY_STYLE, 0)
    }

    /**
     * Get projector temperature (read from framework's periodic polling).
     */
    fun getTemperature(): Float {
        return try {
            val temp = Settings.Global.getFloat(context.contentResolver, KEY_TEMPERATURE, -1f)
            temp
        } catch (e: Exception) {
            -1f
        }
    }

    private fun putGlobalInt(key: String, value: Int): Boolean {
        return try {
            Settings.Global.putInt(context.contentResolver, key, value)
            Log.d(TAG, "Set $key = $value")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "Permission denied writing $key. Grant WRITE_SECURE_SETTINGS via: adb shell pm grant com.tank2.projector android.permission.WRITE_SECURE_SETTINGS", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write $key", e)
            false
        }
    }

    private fun getGlobalInt(key: String, default: Int): Int {
        return try {
            Settings.Global.getInt(context.contentResolver, key, default)
        } catch (e: Exception) {
            default
        }
    }
}
