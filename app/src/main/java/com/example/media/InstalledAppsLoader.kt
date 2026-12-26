package com.example.media

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Represents a real launchable application installed on the Android device.
 */
data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Bitmap?,
)

/**
 * Queries PackageManager for EVERY launchable application installed on Android 7–14+
 * using the manifest <queries> MAIN + LAUNCHER declaration (no restricted permission needed).
 */
object InstalledAppsLoader {

    suspend fun loadAllLaunchableApps(context: Context): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }

            val resolved = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(
                        launcherIntent,
                        PackageManager.ResolveInfoFlags.of(0),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(launcherIntent, 0)
                }
            } catch (_: Throwable) {
                emptyList()
            }

            resolved
                .asSequence()
                .mapNotNull { info ->
                    val activityInfo = info.activityInfo ?: return@mapNotNull null
                    val pkg = activityInfo.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = runCatching { info.loadLabel(pm).toString() }
                        .getOrDefault(pkg)
                        .ifBlank { pkg }
                    val iconBitmap = runCatching {
                        MediaAccessHelper.drawableToBitmap(info.loadIcon(pm), maxSizePx = 128)
                    }.getOrNull()
                    InstalledAppInfo(
                        label = label,
                        packageName = pkg,
                        activityName = activityInfo.name.orEmpty(),
                        icon = iconBitmap,
                    )
                }
                .distinctBy { "${it.packageName}/${it.activityName}" }
                .sortedBy { it.label.lowercase() }
                .toList()
        }

    fun launchInstalledApp(context: Context, app: InstalledAppInfo): Boolean {
        val explicitIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            if (app.activityName.isNotBlank()) {
                setClassName(app.packageName, app.activityName)
            } else {
                setPackage(app.packageName)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        val launchedExplicit = runCatching {
            context.startActivity(explicitIntent)
            true
        }.getOrDefault(false)
        if (launchedExplicit) return true

        return MediaAccessHelper.launchPackage(context, app.packageName)
    }
}
