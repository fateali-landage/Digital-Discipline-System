package com.dds.discipline.data.repository

import android.content.Context
import com.dds.discipline.utils.PermissionUtils
import com.dds.discipline.utils.UsageStatsManagerHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository responsible for providing processed usage statistics.
 */
class UsageRepository(private val context: Context) {

    /**
     * Checks permission and retrieves today's usage in minutes.
     * 
     * @return A map of packageName to minutes used today. Returns an empty map 
     *         if permission is missing or no data is available.
     */
    suspend fun getDailyUsageInMinutes(): Map<String, Int> = withContext(Dispatchers.IO) {
        if (!PermissionUtils.hasUsageAccessPermission(context)) {
            return@withContext emptyMap()
        }

        val rawUsage = UsageStatsManagerHelper.getTodayUsage(context)
        
        rawUsage.mapValues { (_, timeMs) ->
            (timeMs / 60_000).toInt()
        }
    }
    
    /**
     * Checks if the usage permission is currently granted.
     */
    fun hasUsagePermission(): Boolean {
        return PermissionUtils.hasUsageAccessPermission(context)
    }
}
