package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DeviceTelemetryMonitor(private val context: Context) {

    private val _telemetry = MutableStateFlow(readSnapshot())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private var started = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    if (level >= 0) {
                        val pct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                        _telemetry.update { it.copy(batteryLevel = pct, isCharging = charging) }
                    }
                }
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED -> refreshClockAndMedia()
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshConnectivity()
        override fun onLost(network: Network) = refreshConnectivity()
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            refreshConnectivity()
        }
    }

    fun start() {
        if (started) return
        started = true
        _telemetry.value = readSnapshot()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Exception) {
            // Gracefully fall back to snapshot readings
        }
    }

    fun stop() {
        if (!started) return
        started = false
        try {
            context.unregisterReceiver(receiver)
        } catch (_: Exception) {
        }
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    fun refreshClockAndMedia() {
        val now = Date()
        val time12 = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
        val time24 = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        val dateText = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)
        val playing = try {
            audioManager?.isMusicActive ?: false
        } catch (_: Exception) {
            false
        }
        _telemetry.update {
            it.copy(
                clockText = time12,
                clock24Text = time24,
                dateLabel = dateText,
                isAudioPlaying = playing,
            )
        }
    }

    fun refreshConnectivity() {
        val caps = try {
            val active = connectivityManager?.activeNetwork
            if (active != null) connectivityManager.getNetworkCapabilities(active) else null
        } catch (_: Exception) {
            null
        }

        val wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val cellConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

        val wifiLevel = if (wifiConnected) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps != null) {
                val rssi = caps.signalStrength
                if (rssi != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                    when {
                        rssi >= -55 -> 3
                        rssi >= -70 -> 2
                        else -> 1
                    }
                } else {
                    3
                }
            } else {
                3
            }
        } else {
            0
        }

        val cellLevel = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                telephonyManager?.signalStrength?.level?.coerceIn(0, 4)
                    ?: if (cellConnected) 4 else 0
            } else {
                if (cellConnected) 4 else 0
            }
        } catch (_: Exception) {
            if (cellConnected) 4 else 2
        }

        val label = when {
            wifiConnected -> "Wi-Fi"
            cellConnected -> "5G"
            else -> "No Service"
        }

        _telemetry.update {
            it.copy(
                isWifiConnected = wifiConnected,
                wifiBars = wifiLevel,
                isCellularConnected = cellConnected || cellLevel > 0,
                cellularBars = if (cellLevel == 0 && cellConnected) 3 else cellLevel,
                networkLabel = label,
            )
        }
    }

    private fun readSnapshot(): DeviceTelemetry {
        val batteryIntent = try {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
            null
        }
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100)
            .coerceAtLeast(1)
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val batteryPct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 84
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val now = Date()
        val playing = try {
            audioManager?.isMusicActive ?: false
        } catch (_: Exception) {
            false
        }

        val caps = try {
            val active = connectivityManager?.activeNetwork
            if (active != null) connectivityManager.getNetworkCapabilities(active) else null
        } catch (_: Exception) {
            null
        }
        val wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val cellConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val wifiBars = if (wifiConnected) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps != null) {
                val rssi = caps.signalStrength
                if (rssi != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) {
                    when {
                        rssi >= -55 -> 3
                        rssi >= -70 -> 2
                        else -> 1
                    }
                } else 3
            } else 3
        } else 0

        val cellBars = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                telephonyManager?.signalStrength?.level?.coerceIn(0, 4)
                    ?: if (cellConnected) 4 else 3
            } else 4
        } catch (_: Exception) {
            4
        }

        return DeviceTelemetry(
            batteryLevel = batteryPct,
            isCharging = charging,
            isWifiConnected = wifiConnected,
            wifiBars = wifiBars,
            isCellularConnected = cellConnected || cellBars > 0,
            cellularBars = if (cellBars == 0 && cellConnected) 3 else cellBars,
            networkLabel = if (wifiConnected) "Wi-Fi" else if (cellConnected) "5G" else "LTE",
            clockText = SimpleDateFormat("h:mm", Locale.getDefault()).format(now),
            clock24Text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now),
            isAudioPlaying = playing,
            dateLabel = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now),
        )
    }
}
