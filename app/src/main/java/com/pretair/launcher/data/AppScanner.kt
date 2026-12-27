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
    private val storeIconsDir = java.io.File(appContext.filesDir, "store_icons").apply { mkdirs() }

    fun getStoreIconFile(packageName: String): java.io.File {
        val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return java.io.File(storeIconsDir, "$safePkg.jpg")
    }

    fun invalidateIcon(packageName: String) {
        iconCache.remove(packageName)
    }

    suspend fun scanInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val launcherMatches = queryActivitiesForCategory(Intent.CATEGORY_LAUNCHER)
        val vrMatches = queryActivitiesForCategory(CATEGORY_OCULUS_VR)
        val infoMatches = queryActivitiesForCategory(Intent.CATEGORY_INFO)

        val vrPackages = vrMatches.mapNotNull { it.activityInfo?.packageName }.toMutableSet()
        val launcherPackages = launcherMatches.mapNotNull { it.activityInfo?.packageName }.toSet()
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

            val isSystemProcess = isSystem && isInternalSystemProcess(
                packageName = pkg,
                label = label,
                hasLauncherCategory = pkg in launcherPackages
            )
            val installer = getInstallerPackageCompat(pkg)
            val isMetaStore = installer == "com.oculus.ocms" || installer == "com.oculus.store"
            val versionCode = getVersionCodeCompat(pkg)

            InstalledApp(
                packageName = pkg,
                label = label,
                isSystemApp = isSystem,
                isVrApp = isVr,
                isSystemProcess = isSystemProcess,
                isMetaStoreApp = isMetaStore,
                versionCode = versionCode
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun launchApp(packageName: String): Boolean {
        if (packageName == "com.android.settings") {
            return openAndroidSettings()
        }
        val launchIntent = resolveLaunchIntent(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            appContext.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    private fun openAndroidSettings(): Boolean {
        // Exact GoToSettings trick for Meta Quest Horizon OS:
        // ACTION_APPLICATION_DETAILS_SETTINGS targeting package:com.android.settings
        try {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:com.android.settings")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            return true
        } catch (_: Throwable) {
            // Fall through to implicit settings intents
        }

        val actions = arrayOf(
            android.provider.Settings.ACTION_SETTINGS,
            android.provider.Settings.ACTION_APPLICATION_SETTINGS,
            android.provider.Settings.ACTION_WIFI_SETTINGS
        )
        for (action in actions) {
            try {
                val intent = Intent(action).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(intent)
                return true
            } catch (_: Throwable) {
                // Try next fallback implicit settings intent
            }
        }
        return false
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? {
        iconCache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            iconCache.get(packageName)?.let { return@withContext it }

            // Prefer cached Meta Store image if available; fallback to APK icon for Unknown Sources
            val storeFile = getStoreIconFile(packageName)
            if (storeFile.exists() && storeFile.length() > 512L) {
                val decoded = runCatching {
                    android.graphics.BitmapFactory.decodeFile(storeFile.absolutePath)
                }.getOrNull()
                if (decoded != null) {
                    val imageBitmap = decoded.asImageBitmap()
                    iconCache.put(packageName, imageBitmap)
                    return@withContext imageBitmap
                }
            }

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

    private fun getInstallerPackageCompat(packageName: String): String? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                packageManager.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstallerPackageName(packageName)
            }
        }.getOrNull()
    }

    private fun getVersionCodeCompat(packageName: String): Long {
        return runCatching {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            pkgInfo.longVersionCode
        }.getOrDefault(0L)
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

    private fun isInternalSystemProcess(
        packageName: String,
        label: String,
        hasLauncherCategory: Boolean
    ): Boolean {
        val pkgLower = packageName.lowercase()
        val labelLower = label.lowercase().trim()

        // Explicit user-facing Quest preinstalled apps that should always stay in main tabs
        if (pkgLower in USER_FACING_SYSTEM_PACKAGES) return false

        // Labels that look like raw Java package/class names (e.g. com.oculus.os.clearactivity, com.unity3d.player...)
        if (labelLower.startsWith("com.") ||
            labelLower.startsWith("org.") ||
            labelLower.startsWith("android.") ||
            labelLower.startsWith("meta.") ||
            labelLower.startsWith("oculus.") ||
            labelLower == pkgLower
        ) {
            return true
        }

        // Known internal Horizon OS / Android system services & helper activities
        if (INTERNAL_SYSTEM_PREFIXES.any { pkgLower.startsWith(it) } ||
            pkgLower in INTERNAL_SYSTEM_EXACT
        ) {
            return true
        }

        // System apps that don't expose CATEGORY_LAUNCHER (only CATEGORY_INFO or hidden VR services)
        if (!hasLauncherCategory && (pkgLower.startsWith("com.oculus.") || pkgLower.startsWith("com.meta.") || pkgLower.startsWith("com.android."))) {
            return true
        }

        return false
    }

    companion object {
        const val CATEGORY_OCULUS_VR = "com.oculus.intent.category.VR"
        private const val ICON_SIZE_PX = 144

        private val USER_FACING_SYSTEM_PACKAGES = setOf(
            "com.oculus.browser",
            "com.meta.curio.toybox",
            "com.oculus.tv",
            "com.oculus.store",
            "com.oculus.explore",
            "com.oculus.gallery",
            "com.oculus.firststeps",
            "com.oculus.firstcontact",
            "com.oculus.handsfirst"
        )

        private val INTERNAL_SYSTEM_PREFIXES = listOf(
            "com.oculus.os.",
            "com.oculus.system",
            "com.oculus.shell",
            "com.oculus.identity",
            "com.oculus.guardian",
            "com.oculus.presence",
            "com.oculus.updater",
            "com.oculus.horizon",
            "com.oculus.vrshell",
            "com.oculus.ocms",
            "com.oculus.nux",
            "com.oculus.telemetry",
            "com.meta.hyperscapehmdcapture",
            "com.android.providers.",
            "com.android.internal.",
            "com.android.systemui",
            "com.qualcomm."
        )

        private val INTERNAL_SYSTEM_EXACT = setOf(
            "com.oculus.accountscenter",
            "com.oculus.socialplatform",
            "com.oculus.metacam",
            "com.oculus.assistant",
            "com.oculus.userserver2",
            "com.oculus.companion.server"
        )
    }
}
