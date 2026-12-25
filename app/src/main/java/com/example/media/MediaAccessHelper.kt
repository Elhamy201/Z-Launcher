package com.example.media

import android.Manifest
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.session.MediaController
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Helpers for Notification Access, listener rebinding, package classification (Maps/Music/YouTube),
 * bitmap extraction, and safe PendingIntent/app launching across Android 11–14+.
 */
object MediaAccessHelper {

    private const val TAG = "MediaAccessHelper"

    private val KNOWN_YOUTUBE_VIDEO_PACKAGES = setOf(
        "com.google.android.youtube",
        "app.revanced.android.youtube",
        "app.rvx.android.youtube",
        "com.vanced.android.youtube",
        "com.google.android.youtube.tv",
        "org.schabi.newpipe",
        "com.github.libretube",
    )

    private val KNOWN_NAV_PACKAGES = setOf(
        "com.google.android.apps.maps",
        "com.waze",
        "com.sygic.aura",
        "com.here.app.maps",
        "com.tomtom.gplay.navapp",
        "net.osmand",
        "net.osmand.plus",
    )

    fun serviceComponent(context: Context): ComponentName =
        ComponentName(context.applicationContext, MediaListenerService::class.java)

    fun isYouTubeVideoPackage(packageName: String): Boolean {
        val pkg = packageName.lowercase()
        if (pkg.isBlank()) return false
        if (pkg in KNOWN_YOUTUBE_VIDEO_PACKAGES) return true
        // Explicitly keep YouTube Music inside the Music card!
        if (pkg.contains("music")) return false
        return pkg.contains("youtube")
    }

    fun isNavigationPackage(packageName: String): Boolean =
        packageName.lowercase() in KNOWN_NAV_PACKAGES

    fun isNotificationAccessEnabled(context: Context): Boolean {
        return try {
            val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
            if (enabledPackages.contains(context.packageName)) return true

            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ).orEmpty()
            val expected = serviceComponent(context).flattenToString()
            flat.contains(expected) || flat.contains(context.packageName)
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to query enabled notification listeners", t)
            false
        }
    }

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun openNotificationAccessSettings(context: Context): Boolean {
        val component = serviceComponent(context)
        val primaryIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    component.flattenToString(),
                )
            }
        }
        if (tryStartActivity(context, primaryIntent)) return true

        val fallbackIntent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return tryStartActivity(context, fallbackIntent)
    }

    fun requestListenerRebind(context: Context) {
        if (!isNotificationAccessEnabled(context)) return
        try {
            NotificationListenerService.requestRebind(serviceComponent(context))
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to request listener rebind", t)
        }
    }

    fun resolveAppLabel(context: Context, packageName: String): String {
        if (packageName.isBlank()) return "Media"
        return try {
            val pm = context.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString().ifBlank { fallbackLabelForPackage(packageName) }
        } catch (_: Throwable) {
            fallbackLabelForPackage(packageName)
        }
    }

    private fun fallbackLabelForPackage(packageName: String): String = when (packageName) {
        "com.spotify.music" -> "Spotify"
        "com.google.android.apps.youtube.music" -> "YT Music"
        "com.google.android.youtube", "app.revanced.android.youtube", "com.vanced.android.youtube" -> "YouTube"
        "com.google.android.apps.maps" -> "Google Maps"
        "com.waze" -> "Waze"
        "com.sygic.aura" -> "Sygic"
        "com.here.app.maps" -> "HERE WeGo"
        "com.apple.android.music" -> "Apple Music"
        "com.aspiro.tidal" -> "TIDAL"
        "com.amazon.mp3" -> "Amazon Music"
        "au.com.shiftyjelly.pocketcasts" -> "Pocket Casts"
        else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }

    fun drawableToBitmap(drawable: Drawable?, maxSizePx: Int = 256): Bitmap? {
        if (drawable == null) return null
        return try {
            if (drawable is BitmapDrawable && drawable.bitmap != null) {
                return drawable.bitmap
            }
            val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: 96
            val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxSizePx) ?: 96
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            null
        }
    }

    fun sendPendingIntent(pendingIntent: PendingIntent?): Boolean {
        pendingIntent ?: return false
        return try {
            pendingIntent.send()
            true
        } catch (t: Throwable) {
            Log.w(TAG, "PendingIntent dispatch failed", t)
            false
        }
    }

    fun openActiveMediaApp(context: Context, controller: MediaController?): Boolean {
        if (sendPendingIntent(controller?.sessionActivity)) return true
        val pkg = controller?.packageName ?: return false
        return launchPackage(context, pkg)
    }

    fun launchPackage(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false
        return tryStartActivity(context, launchIntent)
    }

    fun openSystemSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return tryStartActivity(context, intent)
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to start activity for intent: ${intent.action}", t)
            false
        }
    }
}
