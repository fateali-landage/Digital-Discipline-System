package com.dds.discipline.utils

import android.app.AppOpsManager
import android.content.Context
import android.os.Process

/**
 * Utility functions for checking system-level permissions required by DDS.
 *
 * Centralised here so that permission logic is not scattered across UI components.
 * Future permissions (e.g. overlay, notification) should be added to this file.
 */
object PermissionUtils {

    /**
     * Returns `true` when the app holds the Usage Access (PACKAGE_USAGE_STATS) permission.
     *
     * Usage Access is a *special* permission that cannot be granted via a runtime dialog;
     * the user must enable it manually in **Settings → Apps → Special app access → Usage access**.
     *
     * @param context Any valid [Context] — typically [Activity] or [Application] context.
     */
    fun hasUsageAccessPermission(context: Context): Boolean {
        val appOpsManager = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOpsManager.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }
}
