package com.wifikey.app.util

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

/**
 * Installed, user-visible launchable app discovery for the "Hide App List" privacy feature.
 * Reads the package manager without any special permissions — names packages the user
 * chooses to keep in a private local list only.
 */
data class InstalledApp(
    val label: String,
    val packageName: String,
)

object AppDiscovery {

    fun launchableApps(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        }

        val self = context.packageName
        return resolved
            .mapNotNull { it.activityInfo?.applicationInfo }
            .filter { it.packageName != self }
            .filter { app ->
                // Only user-installed / non-system apps for relevance.
                (app.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                    (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            }
            .distinctBy { it.packageName }
            .map { app ->
                InstalledApp(
                    label = app.loadLabel(pm).toString().ifBlank { app.packageName },
                    packageName = app.packageName,
                )
            }
            .sortedBy { it.label.lowercase() }
    }
}
