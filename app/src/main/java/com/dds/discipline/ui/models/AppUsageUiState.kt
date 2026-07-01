package com.dds.discipline.ui.models

/**
 * UI State model representing the usage statistics of a monitored application.
 */
data class AppUsageUiState(
    val packageName: String,
    val appName: String,
    val dailyLimitMinutes: Int,
    val usedTodayMinutes: Int,
    val isEnabled: Boolean
) {
    val remainingMinutes: Int
        get() = maxOf(0, dailyLimitMinutes - usedTodayMinutes)
        
    val isOverLimit: Boolean
        get() = usedTodayMinutes > dailyLimitMinutes
        
    val progress: Float
        get() = if (dailyLimitMinutes > 0) {
            (usedTodayMinutes.toFloat() / dailyLimitMinutes).coerceAtMost(1.0f)
        } else {
            0f
        }
}
