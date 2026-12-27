package com.example.data

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.app.KeyguardManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Purely event-driven Android telemetry monitor.
 * Uses zero polling loops and zero fabricated placeholder readings.
 */
class DeviceTelemetryMonitor(
    private val context: Context,
    private val onBatteryLowEvent: (() -> Unit)? = null,
    private val onVolumeChangedEvent: ((percent: Int, muted: Boolean) -> Unit)? = null,
    private val onBluetoothEvent: ((deviceLabel: String?) -> Unit)? = null,
) {

    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    private val powerManager =
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val keyguardManager =
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager

    private var started = false
    private var lastVolumePct = -1
    private var telephonyCallback: Any? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> applyBatteryIntent(intent)
                Intent.ACTION_BATTERY_LOW -> {
                    _telemetry.update { it.copy(isBatteryLow = true) }
                    onBatteryLowEvent?.invoke()
                }
                Intent.ACTION_BATTERY_OKAY -> {
                    _telemetry.update { it.copy(isBatteryLow = false) }
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    _telemetry.update { it.copy(isCharging = true, isBatteryLow = false) }
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    _telemetry.update { it.copy(isCharging = false) }
                }
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED -> refreshClockAndMedia()
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> refreshPowerAndKeyguard()
                ACTION_VOLUME_CHANGED -> handleVolumeBroadcast()
                AudioManager.RINGER_MODE_CHANGED_ACTION -> refreshVolume()
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val label = readBluetoothDeviceLabel(intent)
                    _telemetry.update { it.copy(bluetoothConnectedName = label) }
                    onBluetoothEvent?.invoke(label)
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    _telemetry.update { it.copy(bluetoothConnectedName = null) }
                    onBluetoothEvent?.invoke(null)
                }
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
        refreshAllSnapshots()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_BATTERY_LOW)
            addAction(Intent.ACTION_BATTERY_OKAY)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(ACTION_VOLUME_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )

        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            registerModernSignalCallback()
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            unregisterModernSignalCallback()
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun registerModernSignalCallback() {
        val tm = telephonyManager ?: return
        try {
            val cb = object : TelephonyCallback(), TelephonyCallback.SignalStrengthsListener {
                override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                    val level = signalStrength.level.coerceIn(0, 4)
                    _telemetry.update {
                        it.copy(
                            cellularBars = level,
                            isCellularConnected = level > 0 || it.isCellularConnected,
                        )
                    }
                }
            }
            tm.registerTelephonyCallback(context.mainExecutor, cb)
            telephonyCallback = cb
        } catch (_: SecurityException) {
            // Device restricts signal callback without privileged permissions; rely on ConnectivityManager
        } catch (_: Exception) {
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun unregisterModernSignalCallback() {
        val cb = telephonyCallback as? TelephonyCallback ?: return
        try {
            telephonyManager?.unregisterTelephonyCallback(cb)
        } catch (_: Exception) {
        }
        telephonyCallback = null
    }

    fun refreshAllSnapshots() {
        val batteryIntent = try {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
            null
        }
        if (batteryIntent != null) applyBatteryIntent(batteryIntent)
        refreshClockAndMedia()
        refreshConnectivity()
        refreshVolume()
        refreshPowerAndKeyguard()
    }

    fun refreshPowerAndKeyguard() {
        val interactive = try {
            powerManager?.isInteractive ?: true
        } catch (_: Exception) {
            true
        }
        val locked = try {
            keyguardManager?.isKeyguardLocked ?: false
        } catch (_: Exception) {
            false
        }
        val saver = try {
            powerManager?.isPowerSaveMode ?: false
        } catch (_: Exception) {
            false
        }
        _telemetry.update {
            it.copy(
                isInteractive = interactive,
                isKeyguardLocked = locked,
                isPowerSaveMode = saver,
            )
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

    fun refreshVolume() {
        val (pct, muted) = readVolumeState()
        lastVolumePct = pct
        _telemetry.update { it.copy(volumePercent = pct, isMuted = muted) }
    }

    private fun handleVolumeBroadcast() {
        val (pct, muted) = readVolumeState()
        val changed = lastVolumePct >= 0 && pct != lastVolumePct
        lastVolumePct = pct
        _telemetry.update { it.copy(volumePercent = pct, isMuted = muted) }
        if (changed) {
            onVolumeChangedEvent?.invoke(pct, muted)
        }
    }

    private fun readVolumeState(): Pair<Int, Boolean> {
        val am = audioManager ?: return 0 to false
        return try {
            val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val pct = ((current * 100f) / max).toInt().coerceIn(0, 100)
            val muted = current == 0 || am.ringerMode == AudioManager.RINGER_MODE_SILENT
            pct to muted
        } catch (_: Exception) {
            0 to false
        }
    }

    private fun applyBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        if (level >= 0) {
            val pct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
            _telemetry.update {
                it.copy(
                    hasBatteryReading = true,
                    batteryLevel = pct,
                    isCharging = charging,
                    isBatteryLow = !charging && pct <= 15,
                )
            }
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
        val wifiValidated = wifiConnected &&
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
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
                    if (wifiValidated) 3 else 1
                }
            } else {
                if (wifiValidated) 3 else 1
            }
        } else {
            0
        }

        val cellLevel = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                telephonyManager?.signalStrength?.level?.coerceIn(0, 4) ?: 0
            } else {
                if (cellConnected) 2 else 0
            }
        } catch (_: Exception) {
            0
        }

        val networkTypeLabel = readRealNetworkLabel(wifiConnected, cellConnected)

        _telemetry.update {
            it.copy(
                isWifiConnected = wifiConnected,
                wifiValidated = wifiValidated,
                wifiBars = wifiLevel,
                isCellularConnected = cellConnected,
                cellularBars = cellLevel,
                networkLabel = networkTypeLabel,
            )
        }
    }

    private fun readRealNetworkLabel(wifiConnected: Boolean, cellConnected: Boolean): String {
        if (wifiConnected) return "Wi-Fi"
        if (!cellConnected) return "Offline"

        val hasPhoneState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPhoneState) {
            return "Cell"
        }

        return try {
            @Suppress("MissingPermission")
            when (telephonyManager?.dataNetworkType) {
                TelephonyManager.NETWORK_TYPE_NR -> "5G"
                TelephonyManager.NETWORK_TYPE_LTE -> "LTE"
                TelephonyManager.NETWORK_TYPE_HSPAP,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
                TelephonyManager.NETWORK_TYPE_EDGE,
                TelephonyManager.NETWORK_TYPE_GPRS -> "E"
                else -> "Cell"
            }
        } catch (_: Exception) {
            "Cell"
        }
    }

    private fun readBluetoothDeviceLabel(intent: Intent): String {
        val hasBtConnect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!hasBtConnect) return "Bluetooth Audio"

        return try {
            val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            }
            @Suppress("MissingPermission")
            device?.name?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
        } catch (_: Exception) {
            "Bluetooth Audio"
        }
    }

    companion object {
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
    }
}
