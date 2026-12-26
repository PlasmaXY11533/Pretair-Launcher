package com.pretair.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppScanner(context: Context) {

    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val ownPackageName: String = appContext.packageName

    private val iconCache = LruCache<String, ImageBitmap>(180)

    suspend fun scanInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val launcherMatches = queryActivitiesForCategory(Intent.CATEGORY_LAUNCHER)
        val vrMatches = queryActivitiesForCategory(CATEGORY_OCULUS_VR)
        val infoMatches = queryActivitiesForCategory(Intent.CATEGORY_INFO)

        val vrPackages = vrMatches.mapNotNull { it.activityInfo?.packageName }.toMutableSet()
        val combinedByPackage = linkedMapOf<String, ResolveInfo>()

        for (info in vrMatches + launcherMatches + infoMatches) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == ownPackageName) continue
            combinedByPackage.putIfAbsent(pkg, info)
        }

        combinedByPackage.mapNotNull { (pkg, resolveInfo) ->
            val appInfo = getApplicationInfoCompat(pkg) ?: resolveInfo.activityInfo?.applicationInfo
            val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val hasVrMetadata = appInfo?.metaData?.let { meta ->
                meta.containsKey("com.oculus.supportedDevices") ||
                    meta.containsKey("com.samsung.android.vr.application.mode") ||
                    meta.containsKey("com.oculus.ossplash")
            } == true
            val isVr = pkg in vrPackages || hasVrMetadata

            val label = runCatching {
                resolveInfo.loadLabel(packageManager)?.toString()?.trim()
            }.getOrNull().takeUnless { it.isNullOrBlank() }
                ?: runCatching {
                    appInfo?.let { packageManager.getApplicationLabel(it).toString().trim() }
                }.getOrNull().takeUnless { it.isNullOrBlank() }
                ?: pkg

            InstalledApp(
                packageName = pkg,
                label = label,
                isSystemApp = isSystem,
                isVrApp = isVr
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun launchApp(packageName: String): Boolean {
        val launchIntent = resolveLaunchIntent(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            appContext.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? {
        iconCache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            iconCache.get(packageName)?.let { return@withContext it }
            val drawable = runCatching {
                packageManager.getApplicationIcon(packageName)
            }.getOrNull() ?: return@withContext null

            val bitmap = drawableToBitmap(drawable, ICON_SIZE_PX)
            val imageBitmap = bitmap.asImageBitmap()
            iconCache.put(packageName, imageBitmap)
            imageBitmap
        }
    }

    fun getCachedIcon(packageName: String): ImageBitmap? = iconCache.get(packageName)

    private fun resolveLaunchIntent(packageName: String): Intent? {
        packageManager.getLaunchIntentForPackage(packageName)?.let { return it }

        val vrIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(CATEGORY_OCULUS_VR)
            setPackage(packageName)
        }
        val vrMatch = queryActivitiesCompat(vrIntent).firstOrNull()
        if (vrMatch?.activityInfo != null) {
            return Intent(Intent.ACTION_MAIN).apply {
                addCategory(CATEGORY_OCULUS_VR)
                component = ComponentName(
                    vrMatch.activityInfo.packageName,
                    vrMatch.activityInfo.name
                )
            }
        }

        val infoIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_INFO)
            setPackage(packageName)
        }
        val infoMatch = queryActivitiesCompat(infoIntent).firstOrNull()
        if (infoMatch?.activityInfo != null) {
            return Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_INFO)
                component = ComponentName(
                    infoMatch.activityInfo.packageName,
                    infoMatch.activityInfo.name
                )
            }
        }

        return vrIntent
    }

    private fun queryActivitiesForCategory(category: String): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(category)
        }
        return queryActivitiesCompat(intent)
    }

    private fun queryActivitiesCompat(intent: Intent): List<ResolveInfo> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())
    }

    private fun getApplicationInfoCompat(packageName: String): ApplicationInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
            }
        }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable, targetSize: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width <= targetSize && bmp.height <= targetSize) {
                return bmp
            }
            return Bitmap.createScaledBitmap(bmp, targetSize, targetSize, true)
        }

        val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(targetSize) ?: targetSize
        val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(targetSize) ?: targetSize
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        const val CATEGORY_OCULUS_VR = "com.oculus.intent.category.VR"
        private const val ICON_SIZE_PX = 144
    }
}
