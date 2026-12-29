package com.pretair.launcher.system

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings

/**
 * Reads accumulated per-app foreground playtime from Android's UsageStatsManager.
 * Works retroactively with whatever history Horizon OS has kept (typically weeks to a year).
 */
object UsageStatsHelper {

    fun hasUsageAccess(context: Context): Boolean {
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return false
            val mode = appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    fun openUsageAccessSettings(context: Context): Boolean {
        return runCatching {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun queryPlaytimeMinutes(context: Context): Map<String, Long> {
        if (!hasUsageAccess(context)) return emptyMap()
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return@runCatching emptyMap()
            val end = System.currentTimeMillis()
            val start = end - 365L * 24L * 60L * 60L * 1000L
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_YEARLY, start, end)
                ?: return@runCatching emptyMap()

            val totals = HashMap<String, Long>()
            for (s in stats) {
                val ms = s.totalTimeInForeground
                if (ms > 0L) {
                    val prev = totals[s.packageName] ?: 0L
                    if (ms > prev) totals[s.packageName] = ms
                }
            }
            totals.mapValues { (_, ms) -> ms / 60_000L }
                .filterValues { it > 0L }
        }.getOrDefault(emptyMap())
    }

    fun formatPlaytime(minutes: Long, isEnglish: Boolean): String {
        if (minutes < 60L) {
            return if (isEnglish) "${minutes}m" else "${minutes}м"
        }
        val hours = minutes / 60L
        val mins = minutes % 60L
        return if (mins == 0L) {
            if (isEnglish) "${hours}h" else "${hours}ч"
        } else {
            if (isEnglish) "${hours}h ${mins}m" else "${hours}ч ${mins}м"
        }
    }
}
