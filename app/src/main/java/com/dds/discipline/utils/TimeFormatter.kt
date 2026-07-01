package com.dds.discipline.utils

object TimeFormatter {

    /**
     * Formats minutes into a human-readable string.
     * Examples:
     * 15 -> "15 min"
     * 60 -> "1 hr"
     * 90 -> "1 hr 30 min"
     */
    fun formatMinutes(minutes: Int): String {
        if (minutes <= 0) return "0 min"
        
        val hours = minutes / 60
        val remainingMinutes = minutes % 60
        
        return when {
            hours > 0 && remainingMinutes > 0 -> "$hours hr $remainingMinutes min"
            hours > 0 -> "$hours hr"
            else -> "$remainingMinutes min"
        }
    }
}
