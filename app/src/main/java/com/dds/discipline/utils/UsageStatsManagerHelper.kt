package com.dds.discipline.utils

import android.app.usage.UsageStatsManager
import android.content.Context
import java.util.Calendar

/**
 * Encapsulates Android's UsageStatsManager API to retrieve raw usage data.
 */
object UsageStatsManagerHelper {

    /**
     * Retrieves today's foreground usage for all applications.
     * Uses [UsageStatsManager.INTERVAL_DAILY] starting from 00:00 today.
     *
     * @param context Application context.
     * @return A map where the key is the package name and the value is the total foreground time in milliseconds.
     */
    fun getTodayUsage(context: Context): Map<String, Long> {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        
        val beginTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            beginTime,
            endTime
        )

        if (stats.isNullOrEmpty()) {
            return emptyMap()
        }

        val usageMap = mutableMapOf<String, Long>()
        for (usageStat in stats) {
            val packageName = usageStat.packageName
            val timeInForeground = usageStat.totalTimeInForeground
            if (timeInForeground > 0) {
                val existing = usageMap.getOrDefault(packageName, 0L)
                usageMap[packageName] = existing + timeInForeground
            }
        }
        return usageMap
    }
}
