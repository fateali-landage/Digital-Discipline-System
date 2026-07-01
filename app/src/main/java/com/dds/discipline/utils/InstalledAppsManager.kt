package com.dds.discipline.utils

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.dds.discipline.data.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Utility class for fetching and filtering installed applications on the device.
 */
object InstalledAppsManager {

    /**
     * Fetches all installed user applications asynchronously.
     * Excludes disabled apps, this application itself, and non-launchable apps.
     * The list is sorted alphabetically by the application name.
     *
     * @param context Application context used to access PackageManager.
     * @return A sorted list of [InstalledApp].
     */
    suspend fun getInstalledApps(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val packageManager = context.packageManager
        
        val packages = packageManager.getInstalledPackages(0)
        android.util.Log.d("InstalledAppsManager", "Total packages found by PackageManager: ${packages.size}")

        val myPackageName = context.packageName

        val result = packages.mapNotNull { packageInfo ->
            val appInfo = packageInfo.applicationInfo
            if (appInfo != null) {
                // Filter out disabled apps
                if (!appInfo.enabled) return@mapNotNull null

                // Filter out apps that are not launchable (no launcher activity)
                if (packageManager.getLaunchIntentForPackage(appInfo.packageName) == null) {
                    return@mapNotNull null
                }

                // Filter out this application itself
                if (appInfo.packageName == myPackageName) return@mapNotNull null

                val appName = packageManager.getApplicationLabel(appInfo).toString()
                
                InstalledApp(
                    packageName = appInfo.packageName,
                    appName = appName,
                    selected = false
                )
            } else {
                null
            }
        }.sortedBy { it.appName.lowercase() }
        
        android.util.Log.d("InstalledAppsManager", "Apps remaining after filtering: ${result.size}")
        return@withContext result
    }
}
