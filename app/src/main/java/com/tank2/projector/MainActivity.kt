package com.tank2.projector

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.tank2.projector.protocol.PpcpResponse
import com.tank2.projector.serial.ProjectorSettings
import com.tank2.projector.serial.SerialConnection
import com.tank2.projector.ui.DisplayFragment
import com.tank2.projector.ui.GeometryFragment
import com.tank2.projector.ui.SystemFragment
import com.tank2.projector.ui.TestPatternFragment
import androidx.appcompat.app.AppCompatDelegate
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    interface ConnectionListener {
        fun onConnectionChanged(connected: Boolean)
    }

    lateinit var settings: ProjectorSettings
    lateinit var serial: SerialConnection
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var btnConnect: Button
    private val connectionListeners = mutableListOf<ConnectionListener>()

    val isBridgeConnected: Boolean get() = serial.isConnected

    fun addConnectionListener(listener: ConnectionListener) { connectionListeners.add(listener) }
    fun removeConnectionListener(listener: ConnectionListener) { connectionListeners.remove(listener) }

    private val tabTitles = arrayOf("Display", "Geometry", "Patterns", "System")

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        settings = ProjectorSettings(this)
        serial = SerialConnection(this)

        statusDot = findViewById(R.id.statusDot)
        statusText = findViewById(R.id.statusText)
        btnConnect = findViewById(R.id.btnConnect)

        val viewPager = findViewById<ViewPager2>(R.id.viewPager)
        val tabLayout = findViewById<TabLayout>(R.id.tabLayout)

        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = 4
            override fun createFragment(position: Int): Fragment = when (position) {
                0 -> DisplayFragment()
                1 -> GeometryFragment()
                2 -> TestPatternFragment()
                3 -> SystemFragment()
                else -> DisplayFragment()
            }
        }

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()

        btnConnect.setOnClickListener {
            if (serial.isConnected) {
                serial.close()
                updateConnectionStatus(false)
            } else {
                executor.execute {
                    val ok = serial.open()
                    runOnUiThread { updateConnectionStatus(ok) }
                }
            }
        }

        // Make the status dot round
        val dot = GradientDrawable()
        dot.shape = GradientDrawable.OVAL
        dot.setColor(Color.parseColor("#FF9800")) // Orange = settings mode
        statusDot.background = dot

        // Check if WRITE_SECURE_SETTINGS is granted
        val hasPermission = try {
            settings.getBrightness()
            true
        } catch (e: Exception) {
            false
        }

        if (hasPermission) {
            statusText.text = "Settings mode (brightness + keystone)"
            btnConnect.text = "Connect Serial"
        } else {
            statusText.text = "Grant permission: adb shell pm grant com.tank2.projector android.permission.WRITE_SECURE_SETTINGS"
            btnConnect.text = "Connect Serial"
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serial.close()
        executor.shutdown()
    }

    private fun updateConnectionStatus(connected: Boolean) {
        val dot = statusDot.background as GradientDrawable
        if (connected) {
            dot.setColor(Color.GREEN)
            statusText.text = "Serial connected (full access via root)"
            btnConnect.text = "Disconnect"
        } else {
            dot.setColor(Color.parseColor("#FF9800"))
            statusText.text = "Settings mode (brightness + keystone)"
            btnConnect.text = "Connect Serial"
        }
        connectionListeners.forEach { it.onConnectionChanged(connected) }
    }

    fun sendCommand(packet: ByteArray, description: String) {
        executor.execute {
            if (!serial.isConnected) {
                log("Bridge not connected")
                return@execute
            }
            log("TX: $description")
            val response = serial.sendCommand(packet)
            if (response != null) {
                log("RX: ${response.toHexString()}")
            } else {
                log("RX: (no response)")
            }
        }
    }

    fun sendCommandWithCallback(packet: ByteArray, description: String, callback: (PpcpResponse?) -> Unit) {
        executor.execute {
            if (!serial.isConnected) {
                log("Bridge not connected")
                callback(null)
                return@execute
            }
            log("TX: $description")
            val response = serial.sendCommand(packet)
            if (response != null) {
                log("RX: ${response.toHexString()}")
            } else {
                log("RX: (no response)")
            }
            callback(response)
        }
    }

    fun sendCommandWithRetry(packet: ByteArray, description: String, maxRetries: Int = 3, callback: (PpcpResponse?) -> Unit) {
        executor.execute {
            if (!serial.isConnected) {
                log("Bridge not connected")
                callback(null)
                return@execute
            }
            var lastResponse: PpcpResponse? = null
            for (attempt in 0..maxRetries) {
                val label = if (attempt > 0) "$description (retry $attempt)" else description
                log("TX: $label")
                val response = serial.sendCommand(packet)
                if (response != null && response.isValid) {
                    log("RX: ${response.toHexString()}")
                    lastResponse = response
                    break
                }
                if (attempt < maxRetries) {
                    log("RX: (no valid response, retrying...)")
                    Thread.sleep(500)
                } else {
                    log("RX: (failed after ${maxRetries + 1} attempts)")
                }
            }
            callback(lastResponse)
        }
    }

    fun log(msg: String) {
        runOnUiThread {
            supportFragmentManager.fragments.filterIsInstance<SystemFragment>().firstOrNull()?.appendLog(msg)
        }
    }
}
