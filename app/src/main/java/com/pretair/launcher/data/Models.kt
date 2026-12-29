package com.pretair.launcher.data

import kotlinx.serialization.Serializable

@Serializable
enum class UiStyle {
    MATERIAL3,
    LIQUID_GLASS
}

@Serializable
enum class SortMode {
    MANUAL,
    ALPHABETICAL,
    MOST_USED,
    RECENT,
    VR_FIRST
}

@Serializable
data class QuickNoteItem(
    val id: String,
    val title: String,
    val content: String,
    val isUrl: Boolean = false
)

@Serializable
data class LauncherState(
    val folders: List<Folder> = emptyList(),
    val pinnedApps: List<PinnedApp> = emptyList(),
    val recentPackages: List<String> = emptyList(),
    val dockPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val quickNotes: List<QuickNoteItem> = emptyList(),
    val launchCounts: Map<String, Int> = emptyMap(),
    val lastLaunchedAt: Map<String, Long> = emptyMap(),
    val settings: LauncherSettings = LauncherSettings()
)

@Serializable
data class Folder(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val previewGridSize: Int = 2,
    val isLocked: Boolean = false
)

@Serializable
data class PinnedApp(
    val packageName: String,
    val folderId: String? = null,
    val customLabel: String? = null,
    val customIconPath: String? = null,
    val sortOrder: Int
)

@Serializable
data class LauncherSettings(
    val autoLaunchOnBoot: Boolean = true,
    val autoLaunchOnWake: Boolean = true,
    val hijackTriggerPackage: String? = null,
    val uiStyle: UiStyle = UiStyle.MATERIAL3,
    val accentColorHex: Long = 0xFF4C8DFF,
    val backgroundColorHex: Long = 0xFF121418,
    val uiScale: Float = 1.0f,
    val iconScale: Float = 1.15f,
    val vrExitCardScale: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val cornerRadiusScale: Float = 1.0f,
    val fontId: String = "ndot77",
    val customFontPath: String? = null,
    val customFontName: String? = null,
    val surfaceOpacity: Float = 0.92f,
    val glassBlurDp: Float = 24f,
    val glassPanelBlurDp: Float = 24f,
    val glassTransparency: Float = 0.60f,
    val glassPanelTransparency: Float = 0.50f,
    val glassRefraction: Float = 0.90f,
    val glassEdgeDistortion: Float = 0.95f,
    val glassSpecular: Float = 0.72f,
    val glassBorderContrast: Float = 0.68f,
    val glassShadowIntensity: Float = 0.65f,
    val glassDepth: Float = 0.76f,
    val glassProfile: String = "max",
    val wallpaperPath: String? = null,
    val wallpaperDim: Float = 0.45f,
    val wallpaperSlideshowPaths: List<String> = emptyList(),
    val wallpaperSlideshowMinutes: Int = 0,
    val uiSoundsEnabled: Boolean = false,
    val seasonalEffect: String = "none",
    val particlesEnabled: Boolean = false,
    val particleTheme: Int = 0,
    val particleDensity: Int = 1,
    val particleSpeed: Int = 1,
    val particleWind: Int = 1,
    val particleSize: Int = 2,
    val particleOpacity: Int = 3,
    val winterStyle: Int = 2,
    val useBannerCards: Boolean = false,
    val tintIconsWithAccent: Boolean = false,
    val showDock: Boolean = true,
    val showHomeWidgets: Boolean = true,
    val sortMode: SortMode = SortMode.MANUAL,
    val folderPinCode: String? = null,
    val appLanguage: String = "ru",
    val sessionReminderMinutes: Int = 0,
    val sessionAlarmSoundEnabled: Boolean = true,
    val sessionPauseWhenSleeping: Boolean = true,
    val sessionAutoCloseGame: Boolean = false,
    val showSystemProcesses: Boolean = false
)

data class InstalledApp(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val isVrApp: Boolean,
    val isSystemProcess: Boolean = false,
    val isMetaStoreApp: Boolean = false,
    val versionCode: Long = 0L
)
