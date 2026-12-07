package com.silenthunter.legionpulsehandheld

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object HardwareScanner {

    fun scanDevice(context: Context): DeviceHardwareSnapshot {
        val cfg = context.resources.configuration
        val pm = context.packageManager
        val hasHinge = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE)
        val isTablet = cfg.smallestScreenWidthDp >= 600
        val formFactor = when {
            hasHinge -> "Foldable Phone / Tablet"
            isTablet -> "Tablet"
            else -> "Smartphone"
        }

        val mfg = Build.MANUFACTURER.replaceFirstChar { it.uppercaseChar() }
        val model = Build.MODEL
        val friendlyModel = if (model.startsWith(mfg, ignoreCase = true)) model else "$mfg $model"

        val socChip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val s = Build.SOC_MODEL
            if (s.isNullOrBlank() || s == Build.UNKNOWN) Build.HARDWARE else s
        } else {
            Build.HARDWARE
        }
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val maxMhz = readMaxCpuMhz(cores)

        // Android OS & Security Patch age
        val secPatch = Build.VERSION.SECURITY_PATCH ?: ""
        val secAgeDays = computeDateAgeDays(secPatch)

        // RAM
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
        val availRamGb = memInfo.availMem / (1024.0 * 1024.0 * 1024.0)
        val ramUsedPct = if (memInfo.totalMem > 0) {
            (((memInfo.totalMem - memInfo.availMem).toDouble() / memInfo.totalMem) * 100.0).roundToInt().coerceIn(1, 99)
        } else 50

        // Internal Flash Storage
        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.blockCountLong * statFs.blockSizeLong
        val availBytes = statFs.availableBlocksLong * statFs.blockSizeLong
        val storageTotalGb = totalBytes / (1024.0 * 1024.0 * 1024.0)
        val storageFreeGb = availBytes / (1024.0 * 1024.0 * 1024.0)
        val storageUsedPct = if (totalBytes > 0) {
            (((totalBytes - availBytes).toDouble() / totalBytes) * 100.0).roundToInt().coerceIn(1, 99)
        } else 50

        // Battery Telemetry
        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else 100
        val tempTenths = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280) ?: 280
        val batteryTempC = tempTenths / 10.0
        val voltageMv = batIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 3900) ?: 3900
        val healthCode = batIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
            ?: BatteryManager.BATTERY_HEALTH_GOOD
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheating!"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead / Needs Replacement"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over-Voltage Alert"
            BatteryManager.BATTERY_HEALTH_COLD -> "Too Cold"
            else -> "Good"
        }
        val statusCode = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = statusCode == BatteryManager.BATTERY_STATUS_CHARGING ||
            statusCode == BatteryManager.BATTERY_STATUS_FULL
        val plugged = batIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargingType = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "Fast AC / PD Adapter"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB Port"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless Charger"
            else -> "On Battery"
        }
        val cycleCount = if (Build.VERSION.SDK_INT >= 34) {
            batIntent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1) ?: -1
        } else -1

        // Thermal Status
        val powerMgr = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        var thermalLevel = 0
        val thermalLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            thermalLevel = powerMgr.currentThermalStatus
            when (thermalLevel) {
                PowerManager.THERMAL_STATUS_NONE -> "Cool & Nominal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Warm (Light Load)"
                PowerManager.THERMAL_STATUS_MODERATE -> "Warming (Moderate)"
                PowerManager.THERMAL_STATUS_SEVERE -> "Hot — Throttling!"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical Overheat!"
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Emergency Thermal!"
                else -> "Nominal"
            }
        } else {
            if (batteryTempC >= 43.0) { thermalLevel = 3; "Hot (${batteryTempC}°C)" } else "Cool & Nominal"
        }

        // Display metrics & refresh rate
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display = dm.getDisplay(Display.DEFAULT_DISPLAY)
        val activeHz = (display?.refreshRate ?: 60f).roundToInt().coerceAtLeast(60)
        val supportedModes = display?.supportedModes ?: emptyArray()
        val maxHz = supportedModes.maxOfOrNull { it.refreshRate.roundToInt() }?.coerceAtLeast(activeHz) ?: activeHz
        val metrics = context.resources.displayMetrics
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val (pxW, pxH) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = wm.currentWindowMetrics.bounds
            b.width() to b.height()
        } else {
            metrics.widthPixels to metrics.heightPixels
        }
        val shortSide = min(pxW, pxH)
        val displayQualityTier = when {
            shortSide >= 2100 -> "4K Ultra-HD Mobile"
            shortSide >= 1400 -> "2K QHD+ Flagship"
            shortSide >= 1150 -> "1.5K High-Density OLED/LCD"
            shortSide >= 1000 -> "FHD+ Everyday Crisp"
            else -> "HD+ Standard"
        }

        val hdrList = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val hdrTypes = display?.hdrCapabilities?.supportedHdrTypes ?: intArrayOf()
            hdrTypes.forEach { t ->
                when (t) {
                    Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> hdrList.add("Dolby Vision")
                    Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> hdrList.add("HDR10+")
                    Display.HdrCapabilities.HDR_TYPE_HDR10 -> hdrList.add("HDR10")
                    Display.HdrCapabilities.HDR_TYPE_HLG -> hdrList.add("HLG")
                }
            }
        }
        val wideColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) cfg.isScreenWideColorGamut else false

        val speakerTier = when {
            friendlyModel.contains("iPad", true) || isTablet -> "Quad / Dual Landscape Stereo"
            friendlyModel.contains("Ultra", true) || friendlyModel.contains("ROG", true) ||
                friendlyModel.contains("Pro", true) -> "Tuned Dual Dolby / Stereo"
            else -> "Mobile Stereo / Dual Speaker"
        }

        // Network & VPN
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNet = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(activeNet)
        val vpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val transport = when {
            caps == null -> "Offline (No Active Network)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile 5G / LTE Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "USB-C / Ethernet"
            else -> "Connected"
        }

        // Sensors
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val wantedSensors = listOf(
            Sensor.TYPE_ACCELEROMETER to "Accelerometer",
            Sensor.TYPE_GYROSCOPE to "Gyroscope",
            Sensor.TYPE_MAGNETIC_FIELD to "Magnetometer / Compass",
            Sensor.TYPE_PRESSURE to "Barometer",
            Sensor.TYPE_PROXIMITY to "Proximity Sensor",
            Sensor.TYPE_LIGHT to "Ambient Light Sensor",
            Sensor.TYPE_STEP_COUNTER to "Hardware Step Counter"
        )
        val sensors = wantedSensors.map { (type, label) ->
            val s = sm.getDefaultSensor(type)
            PhysicalSensorStatus(
                name = label,
                vendor = s?.vendor ?: "Not Equipped",
                available = s != null
            )
        }

        val pingMs = if (caps != null) measureQuickPingMs() else -1
        val uptimeHrs = SystemClock.elapsedRealtime() / 3_600_000.0

        // Overall health calculation
        var healthScore = 100
        if (healthCode != BatteryManager.BATTERY_HEALTH_GOOD) healthScore -= 25
        if (batteryTempC >= 43.0) healthScore -= 14 else if (batteryTempC >= 39.0) healthScore -= 6
        if (thermalLevel >= 3) healthScore -= 15
        if (storageUsedPct >= 92) healthScore -= 14 else if (storageUsedPct >= 85) healthScore -= 6
        if (secAgeDays > 180) healthScore -= 12 else if (secAgeDays > 90) healthScore -= 5
        healthScore = healthScore.coerceIn(15, 100)

        val isGaming = listOf("rog", "redmagic", "legion", "black shark", "poco f", "poco x", "iqoo", "gt", "y700")
            .any { friendlyModel.contains(it, ignoreCase = true) } || maxHz >= 120
        val stylusHint = friendlyModel.contains("Ultra", true) ||
            friendlyModel.contains("Tab S", true) ||
            friendlyModel.contains("Pad", true) ||
            friendlyModel.contains("Stylus", true) ||
            isTablet

        return DeviceHardwareSnapshot(
            timestamp = currentStamp(),
            formFactor = formFactor,
            manufacturer = mfg,
            marketingModel = friendlyModel,
            socChip = socChip,
            abiArch = abi,
            cpuCores = cores,
            maxCpuMhz = maxMhz,
            osVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatchDate = secPatch.ifBlank { "Unknown" },
            securityPatchAgeDays = secAgeDays,
            ramTotalGb = totalRamGb,
            ramAvailableGb = availRamGb,
            ramUsedPct = ramUsedPct,
            storageTotalGb = storageTotalGb,
            storageFreeGb = storageFreeGb,
            storageUsedPct = storageUsedPct,
            batteryPct = batteryPct,
            batteryTempC = batteryTempC,
            batteryVoltageMv = voltageMv,
            batteryHealthLabel = healthLabel,
            isCharging = isCharging,
            chargingType = chargingType,
            batteryCycleCount = cycleCount,
            thermalStatusLabel = thermalLabel,
            thermalLevel = thermalLevel,
            displayWidthPx = pxW,
            displayHeightPx = pxH,
            displayDpi = metrics.densityDpi,
            activeHz = activeHz,
            maxSupportedHz = maxHz,
            displayQualityTier = displayQualityTier,
            hdrFormats = hdrList.distinct(),
            wideColorGamut = wideColor,
            speakerTier = speakerTier,
            networkTransport = transport,
            vpnActive = vpnActive,
            pingLatencyMs = pingMs,
            uptimeHours = uptimeHrs,
            sensors = sensors,
            overallHealthScore = healthScore,
            isSpecialGamingDevice = isGaming,
            isTabletOrFoldable = isTablet || hasHinge,
            hasStylusSupportHint = stylusHint
        )
    }

    private fun readMaxCpuMhz(cores: Int): Int {
        var bestKhz = 0
        for (i in 0 until min(cores, 16)) {
            try {
                val f = File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
                if (f.exists()) {
                    val v = f.readText().trim().toIntOrNull() ?: 0
                    if (v > bestKhz) bestKhz = v
                }
            } catch (_: Exception) {}
        }
        return if (bestKhz > 0) bestKhz / 1000 else 0
    }

    fun computeDateAgeDays(ymd: String): Int {
        if (ymd.isBlank()) return 0
        return try {
            val dt = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(ymd) ?: return 0
            val diff = Date().time - dt.time
            max(0, (diff / 86_400_000L).toInt())
        } catch (_: Exception) {
            0
        }
    }

    private fun measureQuickPingMs(): Int {
        return try {
            val t0 = SystemClock.elapsedRealtime()
            Socket().use { s ->
                s.connect(InetSocketAddress("1.1.1.1", 443), 1200)
            }
            (SystemClock.elapsedRealtime() - t0).toInt().coerceAtLeast(1)
        } catch (_: Exception) {
            -1
        }
    }

    fun openAndroidSettings(context: Context, action: String?) {
        if (action.isNullOrBlank()) return
        val intents = when (action) {
            "battery" -> listOf(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "display" -> listOf(Intent(Settings.ACTION_DISPLAY_SETTINGS))
            "storage" -> listOf(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "system_update" -> listOf(Intent("android.settings.SYSTEM_UPDATE_SETTINGS"), Intent(Settings.ACTION_DEVICE_INFO_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "security" -> listOf(Intent(Settings.ACTION_SECURITY_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "accessibility" -> listOf(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            "apps" -> listOf(Intent(Settings.ACTION_APPLICATION_SETTINGS))
            "dev_options" -> listOf(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "notification_access" -> listOf(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"), Intent(Settings.ACTION_SECURITY_SETTINGS))
            "vpn" -> listOf(Intent(Settings.ACTION_VPN_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS))
            "privacy" -> listOf(Intent(Settings.ACTION_PRIVACY_SETTINGS), Intent(Settings.ACTION_SECURITY_SETTINGS))
            else -> listOf(Intent(Settings.ACTION_SETTINGS))
        }
        for (i in intents) {
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(i)
                return
            } catch (_: Exception) {}
        }
    }
}

object AudioHapticsTester {
    suspend fun playSpeakerTone(mode: String) = withContext(Dispatchers.IO) {
        val sampleRate = 44100
        val durationSec = if (mode == "bass") 1.8 else 1.2
        val totalFrames = (sampleRate * durationSec).toInt()
        val pcm = ShortArray(totalFrames * 2) // Stereo L/R interleaved

        for (i in 0 until totalFrames) {
            val t = i.toDouble() / sampleRate
            val env = when {
                t < 0.05 -> t / 0.05
                t > durationSec - 0.1 -> max(0.0, (durationSec - t) / 0.1)
                else -> 1.0
            }
            var left = 0.0
            var right = 0.0
            when (mode) {
                "left" -> {
                    left = sin(2.0 * PI * 523.25 * t) * 0.65 * env
                }
                "right" -> {
                    right = sin(2.0 * PI * 659.25 * t) * 0.65 * env
                }
                "bass" -> {
                    val freq = 55.0 + (125.0 * (t / durationSec))
                    val s = sin(2.0 * PI * freq * t) * 0.72 * env
                    left = s
                    right = s
                }
                else -> { // chime
                    val f = if (t < 0.4) 523.25 else if (t < 0.8) 659.25 else 783.99
                    val s = sin(2.0 * PI * f * t) * 0.55 * env
                    left = s
                    right = s
                }
            }
            pcm[i * 2] = (left * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            pcm[i * 2 + 1] = (right * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(max(minBuf, pcm.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((durationSec * 1000).toLong() + 120L)
            track.stop()
            track.release()
        } catch (_: Exception) {}
    }

    fun triggerHapticPulse(context: Context, heavy: Boolean) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                val ms = if (heavy) 160L else 45L
                val amp = if (heavy) 255 else 140
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
            }
        } catch (_: Exception) {}
    }

    suspend fun runCpuStressBench(seconds: Int = 5): Int = withContext(Dispatchers.Default) {
        val threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 12)
        val stopAt = SystemClock.elapsedRealtime() + seconds * 1000L
        var primesFound = 0
        val workers = (0 until threads).map {
            Thread {
                var count = 0
                var n = 10000 + it * 1000
                while (SystemClock.elapsedRealtime() < stopAt) {
                    var isP = true
                    var d = 2
                    while (d * d <= n) {
                        if (n % d == 0) { isP = false; break }
                        d++
                    }
                    if (isP) count++
                    n++
                }
                synchronized(this) { primesFound += count }
            }.apply { start() }
        }
        workers.forEach { it.join() }
        primesFound
    }
}
