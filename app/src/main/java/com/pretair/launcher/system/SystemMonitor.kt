package com.pretair.launcher.system

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.compose.runtime.Immutable
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface

@Immutable
data class SystemSnapshot(
    val cpuUsagePercent: Int?,         // Estimated from core scaling frequencies if readable
    val cpuCores: Int,
    val cpuAvgFreqMhz: Int?,
    val cpuMaxFreqMhz: Int?,
    val deviceModel: String,
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val storageUsedGb: Float,
    val storageTotalGb: Float,
    val storageFreeGb: Float,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val batteryTempC: Float?,
    val batteryVoltageV: Float?,
    val isWifiConnected: Boolean,
    val isVpnActive: Boolean,
    val localIpAddress: String?,
    val updateCacheSizeMb: Float
) {
    val ramProgress: Float
        get() = if (ramTotalMb > 0L) (ramUsedMb.toFloat() / ramTotalMb.toFloat()).coerceIn(0f, 1f) else 0f

    val storageProgress: Float
        get() = if (storageTotalGb > 0f) (storageUsedGb / storageTotalGb).coerceIn(0f, 1f) else 0f
}

class SystemMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun readSnapshot(): SystemSnapshot {
        // RAM
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)

        // Storage
        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.totalBytes
        val freeBytes = statFs.availableBytes
        val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)
        val gbDiv = 1024f * 1024f * 1024f

        // CPU cores & frequency-based load estimate (works even when /proc/stat is blocked on Android 10+)
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val (cpuPct, avgMhz, maxMhz) = readCpuFreqStats(cores)

        // Battery & Temperature
        val batteryIntent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val tempC = if (tempTenths > 0) tempTenths / 10f else null
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageV = if (voltageMv > 0) voltageMv / 1000f else null

        // Network & VPN
        val activeNetwork = connectivityManager.activeNetwork
        val caps = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isVpn = isVpnConnected()
        val ip = readLocalIpv4()

        // Update cache size
        val updatesDir = File(appContext.cacheDir, "updates")
        val cacheBytes = updatesDir.listFiles()?.sumOf { it.length() } ?: 0L

        val model = buildString {
            append(Build.MODEL)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && Build.SOC_MODEL.isNotBlank() && Build.SOC_MODEL != "unknown") {
                append(" · ")
                append(Build.SOC_MODEL)
            }
        }

        return SystemSnapshot(
            cpuUsagePercent = cpuPct,
            cpuCores = cores,
            cpuAvgFreqMhz = avgMhz,
            cpuMaxFreqMhz = maxMhz,
            deviceModel = model,
            ramUsedMb = usedRamMb,
            ramTotalMb = totalRamMb,
            storageUsedGb = usedBytes / gbDiv,
            storageTotalGb = totalBytes / gbDiv,
            storageFreeGb = freeBytes / gbDiv,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempC,
            batteryVoltageV = voltageV,
            isWifiConnected = isWifi,
            isVpnActive = isVpn,
            localIpAddress = ip,
            updateCacheSizeMb = cacheBytes / (1024f * 1024f)
        )
    }

    fun isVpnConnected(): Boolean {
        return runCatching {
            val allNetworks = connectivityManager.allNetworks
            allNetworks.any { network ->
                connectivityManager.getNetworkCapabilities(network)
                    ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
            }
        }.getOrDefault(false)
    }

    fun clearUpdateCache(): Boolean {
        return runCatching {
            val dir = File(appContext.cacheDir, "updates")
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
            true
        }.getOrDefault(false)
    }

    fun openSystemAction(action: String): Boolean {
        if (action == ACTION_ANDROID_SETTINGS) {
            // Exact GoToSettings trick for Meta Quest Horizon OS:
            // ACTION_APPLICATION_DETAILS_SETTINGS targeting package:com.android.settings
            try {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:com.android.settings")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(intent)
                return true
            } catch (_: Throwable) {
                // Fall through to implicit settings intents
            }

            val actions = arrayOf(
                Settings.ACTION_SETTINGS,
                Settings.ACTION_APPLICATION_SETTINGS,
                Settings.ACTION_WIFI_SETTINGS
            )
            for (fallbackAction in actions) {
                try {
                    val intent = Intent(fallbackAction).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    appContext.startActivity(intent)
                    return true
                } catch (_: Throwable) {
                    // Try next fallback implicit settings intent
                }
            }
            return false
        }
        return runCatching {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun readCpuFreqStats(cores: Int): Triple<Int?, Int?, Int?> {
        var curSumKhz = 0L
        var maxSumKhz = 0L
        var readableCores = 0

        for (i in 0 until cores) {
            val cur = readLongFile("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
            val max = readLongFile("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
            if (cur != null && max != null && max > 0L) {
                curSumKhz += cur
                maxSumKhz += max
                readableCores++
            }
        }

        if (readableCores == 0 || maxSumKhz <= 0L) {
            return Triple(null, null, null)
        }

        val pct = ((curSumKhz.toDouble() / maxSumKhz.toDouble()) * 100.0).toInt().coerceIn(1, 100)
        val avgMhz = ((curSumKhz / readableCores) / 1000L).toInt()
        val maxMhz = ((maxSumKhz / readableCores) / 1000L).toInt()
        return Triple(pct, avgMhz, maxMhz)
    }

    private fun readLongFile(path: String): Long? = runCatching {
        File(path).readText().trim().toLongOrNull()
    }.getOrNull()

    private fun readLocalIpv4(): String? = runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
        for (intf in interfaces) {
            if (!intf.isUp || intf.isLoopback) continue
            val name = intf.name.lowercase()
            if (name.startsWith("tun") || name.startsWith("wg")) continue
            for (addr in intf.inetAddresses) {
                if (!addr.isLoopbackAddress && addr is Inet4Address) {
                    return@runCatching addr.hostAddress
                }
            }
        }
        null
    }.getOrNull()

    companion object {
        const val ACTION_WIFI = Settings.ACTION_WIFI_SETTINGS
        const val ACTION_BLUETOOTH = Settings.ACTION_BLUETOOTH_SETTINGS
        const val ACTION_APPS = Settings.ACTION_APPLICATION_SETTINGS
        const val ACTION_STORAGE = Settings.ACTION_INTERNAL_STORAGE_SETTINGS
        const val ACTION_ANDROID_SETTINGS = Settings.ACTION_SETTINGS
    }
}
