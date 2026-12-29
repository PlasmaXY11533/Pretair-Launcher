package com.pretair.launcher.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pretair.launcher.BuildConfig
import com.pretair.launcher.data.InstalledApp
import com.pretair.launcher.data.LauncherSettings
import com.pretair.launcher.data.UiStyle
import com.pretair.launcher.system.UpdateInfo
import com.pretair.launcher.ui.UpdateBannerState
import com.pretair.launcher.ui.components.AppIconImage
import com.pretair.launcher.ui.glass.LocalLiquidGlassBackdrop
import com.pretair.launcher.ui.glass.liquidGlassBackdropSource
import com.pretair.launcher.ui.glass.rememberLiquidGlassBackdropState
import com.pretair.launcher.ui.particles.ParticleConstants
import com.pretair.launcher.ui.theme.LocalPretairAppearance
import com.pretair.launcher.ui.theme.LocalPretairStrings
import com.pretair.launcher.ui.theme.PretairColors
import com.pretair.launcher.ui.theme.pretairSurface
import java.io.File
import kotlin.math.roundToInt

private const val GITHUB_REPO_URL = "https://github.com/PlasmaXY11533/Pretair-Launcher"
private const val GITHUB_ADB_GUIDE_URL = "https://github.com/PlasmaXY11533/Pretair-Launcher#включение-автозапуска-по-желанию"

private val GitHubLogoIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "GitHubLogo",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 2f)
            curveTo(6.477f, 2f, 2f, 6.484f, 2f, 12.017f)
            curveTo(2f, 16.442f, 4.865f, 20.197f, 8.839f, 21.52f)
            curveTo(9.339f, 21.611f, 9.521f, 21.304f, 9.521f, 21.038f)
            curveTo(9.521f, 20.801f, 9.512f, 20.173f, 9.508f, 19.34f)
            curveTo(6.726f, 19.946f, 6.139f, 17.997f, 6.139f, 17.997f)
            curveTo(5.684f, 16.842f, 5.029f, 16.535f, 5.029f, 16.535f)
            curveTo(4.121f, 15.915f, 5.098f, 15.927f, 5.098f, 15.927f)
            curveTo(6.101f, 15.998f, 6.629f, 16.957f, 6.629f, 16.957f)
            curveTo(7.521f, 18.485f, 8.97f, 18.044f, 9.54f, 17.788f)
            curveTo(9.631f, 17.142f, 9.889f, 16.701f, 10.175f, 16.451f)
            curveTo(7.954f, 16.198f, 5.62f, 15.34f, 5.62f, 11.509f)
            curveTo(5.62f, 10.417f, 6.01f, 9.524f, 6.649f, 8.826f)
            curveTo(6.546f, 8.573f, 6.203f, 7.557f, 6.747f, 6.181f)
            curveTo(6.747f, 6.181f, 7.586f, 5.912f, 9.497f, 7.206f)
            curveTo(10.295f, 6.984f, 11.15f, 6.873f, 12f, 6.869f)
            curveTo(12.85f, 6.873f, 13.705f, 6.984f, 14.505f, 7.206f)
            curveTo(16.414f, 5.912f, 17.251f, 6.181f, 17.251f, 6.181f)
            curveTo(17.797f, 7.557f, 17.454f, 8.573f, 17.351f, 8.826f)
            curveTo(17.991f, 9.524f, 18.379f, 10.417f, 18.379f, 11.509f)
            curveTo(18.379f, 15.35f, 16.041f, 16.195f, 13.813f, 16.442f)
            curveTo(14.172f, 16.752f, 14.491f, 17.362f, 14.491f, 18.297f)
            curveTo(14.491f, 19.635f, 14.479f, 20.715f, 14.479f, 21.038f)
            curveTo(14.479f, 21.306f, 14.659f, 21.616f, 15.168f, 21.519f)
            curveTo(19.139f, 20.193f, 22f, 16.44f, 22f, 12.017f)
            curveTo(22f, 6.484f, 17.522f, 2f, 12f, 2f)
            close()
        }
    }.build()
}

private enum class SettingsTab {
    APPEARANCE,
    MEDIA,
    SYSTEM,
    EXTENSIONS,
    UPDATES
}

@Composable
fun SettingsDialog(
    settings: LauncherSettings,
    installedApps: List<InstalledApp>,
    hasOverlayPermission: Boolean,
    isAccessibilityEnabled: Boolean,
    hasWriteSecureSettings: Boolean,
    hasUsageAccess: Boolean = false,
    hiddenPackages: Set<String> = emptySet(),
    onOpenUsageAccess: () -> Unit = {},
    onUnhidePackage: (String) -> Unit = {},
    onAddSlideshowWallpaper: (Uri) -> Unit = {},
    onClearSlideshow: () -> Unit = {},
    updateState: UpdateBannerState,
    snackbarMessage: String?,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onResetAppearance: () -> Unit,
    onClearAllHomeItems: () -> Unit,
    onResetSessionTimer: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onPickWallpaper: (Uri) -> Unit,
    onClearWallpaper: () -> Unit,
    onPickCustomFont: (Uri) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (UpdateInfo) -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onInstallUpdate: (UpdateInfo, File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onDismissUpdateBanner: () -> Unit,
    onClearSnackbar: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onNotifyCopied: () -> Unit,
    onDismiss: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    val context = LocalContext.current
    var showTriggerPicker by remember { mutableStateOf(false) }
    var showAccentColorPicker by remember { mutableStateOf(false) }
    var showBackgroundColorPicker by remember { mutableStateOf(false) }
    var showClearHomeConfirm by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(SettingsTab.APPEARANCE) }
    val dialogSnackbarHostState = remember { SnackbarHostState() }
    val isCheckingUpdates = updateState is UpdateBannerState.Checking

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            dialogSnackbarHostState.showSnackbar(snackbarMessage)
            onClearSnackbar()
        }
    }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickWallpaper(uri)
        }
    }

    val customFontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickCustomFont(uri)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackup(uri)
        }
    }

    val slideshowPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onAddSlideshowWallpaper(uri)
        }
    }

    val selectedTriggerApp = remember(settings.hijackTriggerPackage, installedApps) {
        settings.hijackTriggerPackage?.let { pkg ->
            installedApps.firstOrNull { it.packageName == pkg }
        }
    }

    val wallpaperFileName = remember(settings.wallpaperPath) {
        settings.wallpaperPath?.let { File(it).name }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(90f)
            .background(Color.Black.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(28.dp),
            color = if (appearance.isLiquidGlass) Color.Transparent else appearance.tonalBackground,
            tonalElevation = 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .let { m ->
                        if (appearance.isLiquidGlass) {
                            m.pretairSurface(
                                appearance = appearance,
                                shape = RoundedCornerShape(28.dp),
                                isHovered = false,
                                isAccentTinted = false,
                                useHazeBackdrop = true,
                                borderWidth = 1.dp
                            )
                        } else {
                            m.border(1.dp, appearance.tonalBorder, RoundedCornerShape(28.dp))
                        }
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(appearance.tonalSurfaceElevated)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.settings} · Pretair",
                            style = MaterialTheme.typography.titleLarge,
                            color = PretairColors.TextPrimary
                        )
                        Text(
                            text = strings.settingsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PretairColors.TextSecondary
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(appearance.tonalSurfaceHover)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = PretairColors.TextPrimary
                        )
                    }
                }

                HorizontalDivider(color = PretairColors.BorderSubtle)

                // Update banner rendered ABOVE settings content so it's never hidden behind the dialog
                if (updateState != UpdateBannerState.Hidden && updateState != UpdateBannerState.Checking) {
                    Spacer(modifier = Modifier.height(12.dp))
                    UpdateNotificationBanner(
                        state = updateState,
                        onDownload = onDownloadUpdate,
                        onCancelDownload = onCancelUpdateDownload,
                        onInstall = onInstallUpdate,
                        onOpenInstallPermission = onOpenInstallPermission,
                        onDismiss = onDismissUpdateBanner,
                        useHazeBackdrop = false
                    )
                }

                // Body with Left Sidebar Tabs + Scrollable Content Pane
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // Left Tab Navigation Rail (16:9 friendly)
                    Column(
                        modifier = Modifier
                            .width(230.dp)
                            .fillMaxHeight()
                            .background(appearance.tonalSurfaceElevated.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val tabs = listOf(
                            Triple(SettingsTab.APPEARANCE, strings.tabAppearance, Icons.Rounded.Palette),
                            Triple(SettingsTab.MEDIA, strings.tabMedia, Icons.Rounded.Image),
                            Triple(SettingsTab.SYSTEM, strings.tabSystem, Icons.Rounded.Security),
                            Triple(SettingsTab.EXTENSIONS, strings.tabExtensions, Icons.Rounded.Tune),
                            Triple(SettingsTab.UPDATES, strings.tabUpdates, Icons.Rounded.SystemUpdate)
                        )
                        tabs.forEach { (tab, label, icon) ->
                            val isSelected = selectedTab == tab
                            val showDot = tab == SettingsTab.SYSTEM && (!hasOverlayPermission || !isAccessibilityEnabled)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) appearance.accentSoft else Color.Transparent)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.dp,
                                        color = if (isSelected) appearance.accent else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedTab = tab }
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) appearance.accentBright else PretairColors.TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) appearance.accentBright else PretairColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (showDot) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(PretairColors.Warning)
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(PretairColors.BorderSubtle)
                    )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (selectedTab == SettingsTab.APPEARANCE) {
                    // Section 0: Appearance (Material 3 / Liquid Glass, Color, Scale, Opacity)
                    SettingsSectionCard(
                        title = strings.appearance,
                        icon = Icons.Rounded.Palette,
                        headerAction = {
                            OutlinedButton(
                                onClick = onResetAppearance,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = PretairColors.TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.reset, color = PretairColors.TextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    ) {
                        // Live mini preview card with diagonal refraction test lines
                        Text(
                            text = strings.livePreview,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = PretairColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val previewBackdrop = rememberLiquidGlassBackdropState("preview")
                        val previewBgShape = RoundedCornerShape((18f * appearance.cornerRadiusScale).dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(previewBgShape)
                                .border(1.dp, appearance.tonalBorder, previewBgShape)
                        ) {
                            // Backdrop layer with diagonal lines so optical lens refraction is immediately visible
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .let { m ->
                                        if (appearance.isLiquidGlass) m.liquidGlassBackdropSource(previewBackdrop) else m
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                appearance.accent.copy(alpha = 0.45f),
                                                Color(0xFF1A1628),
                                                Color(0xFF9333EA).copy(alpha = 0.35f)
                                            )
                                        )
                                    )
                                    val step = 34.dp.toPx()
                                    var x = -size.height
                                    while (x < size.width + size.height) {
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.24f),
                                            start = Offset(x, 0f),
                                            end = Offset(x + size.height * 0.45f, size.height),
                                            strokeWidth = 2.dp.toPx()
                                        )
                                        x += step
                                    }
                                }
                            }

                            androidx.compose.runtime.CompositionLocalProvider(
                                LocalLiquidGlassBackdrop provides if (appearance.isLiquidGlass) previewBackdrop else null
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    val previewShape = RoundedCornerShape((18f * appearance.cornerRadiusScale).dp)
                                    Box(
                                        modifier = Modifier
                                            .width(170.dp)
                                            .height(72.dp)
                                            .pretairSurface(
                                                appearance = appearance,
                                                shape = previewShape,
                                                isHovered = false,
                                                isAccentTinted = false,
                                                useHazeBackdrop = false
                                            )
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape((10f * appearance.cornerRadiusScale).dp))
                                                    .background(appearance.accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("P", color = Color.White, style = MaterialTheme.typography.titleMedium)
                                            }
                                            Text(
                                                text = "Pretair",
                                                color = PretairColors.TextPrimary,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    // Language toggle (RU / EN)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("ru" to "RU", "en" to "EN").forEach { (code, label) ->
                                            val selected = settings.appLanguage == code
                                            Box(
                                                modifier = Modifier
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (selected) appearance.accent else appearance.tonalSurfaceElevated)
                                                    .border(
                                                        1.dp,
                                                        if (selected) appearance.accent else appearance.tonalBorder,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable { onUpdateSettings { it.copy(appLanguage = code) } }
                                                    .padding(horizontal = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) Color.White else PretairColors.TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // One-tap Theme Presets
                        Text(
                            text = strings.themePresets,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = PretairColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                Triple("Nothing Dark", 0xFFFF2D55, 0xFF07080A) to { s: LauncherSettings ->
                                    s.copy(
                                        uiStyle = UiStyle.MATERIAL3,
                                        accentColorHex = 0xFFFF2D55,
                                        backgroundColorHex = 0xFF07080A,
                                        fontId = "ndot77",
                                        cornerRadiusScale = 0.45f,
                                        tintIconsWithAccent = true,
                                        surfaceOpacity = 0.96f
                                    )
                                },
                                Triple("Liquid Neon", 0xFF22D3EE, 0xFF0E1525) to { s: LauncherSettings ->
                                    s.copy(
                                        uiStyle = UiStyle.LIQUID_GLASS,
                                        accentColorHex = 0xFF22D3EE,
                                        backgroundColorHex = 0xFF0E1525,
                                        glassBlurDp = 26f,
                                        cornerRadiusScale = 1.0f,
                                        tintIconsWithAccent = false,
                                        surfaceOpacity = 0.72f
                                    )
                                },
                                Triple("Minimal Glass", 0xFF94A3B8, 0xFF121418) to { s: LauncherSettings ->
                                    s.copy(
                                        uiStyle = UiStyle.LIQUID_GLASS,
                                        accentColorHex = 0xFF94A3B8,
                                        backgroundColorHex = 0xFF121418,
                                        glassBlurDp = 20f,
                                        cornerRadiusScale = 0.85f,
                                        tintIconsWithAccent = false,
                                        surfaceOpacity = 0.65f
                                    )
                                },
                                Triple("iOS Tinted", 0xFF8B5CF6, 0xFF141022) to { s: LauncherSettings ->
                                    s.copy(
                                        uiStyle = UiStyle.LIQUID_GLASS,
                                        accentColorHex = 0xFF8B5CF6,
                                        backgroundColorHex = 0xFF141022,
                                        fontId = "system",
                                        cornerRadiusScale = 1.2f,
                                        tintIconsWithAccent = true,
                                        surfaceOpacity = 0.78f
                                    )
                                }
                            ).forEach { (meta, transform) ->
                                val (presetName, accentHex, _) = meta
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(appearance.tonalSurfaceElevated)
                                        .border(1.dp, Color(accentHex).copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                        .clickable { onUpdateSettings(transform) }
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(accentHex))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = presetName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PretairColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = strings.uiStyle,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = PretairColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StyleOptionCard(
                                title = "Material 3",
                                subtitle = strings.materialSubtitle,
                                icon = Icons.Rounded.Layers,
                                selected = settings.uiStyle == UiStyle.MATERIAL3,
                                onClick = {
                                    onUpdateSettings { it.copy(uiStyle = UiStyle.MATERIAL3) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            StyleOptionCard(
                                title = "Liquid Glass",
                                subtitle = strings.glassSubtitle,
                                icon = Icons.Rounded.AutoAwesome,
                                selected = settings.uiStyle == UiStyle.LIQUID_GLASS,
                                onClick = {
                                    onUpdateSettings { it.copy(uiStyle = UiStyle.LIQUID_GLASS) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = strings.accentColor,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = PretairColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PretairColors.AccentPresets.forEach { preset ->
                                val isSelected = settings.accentColorHex == preset.hex
                                AccentSwatch(
                                    color = Color(preset.hex),
                                    selected = isSelected,
                                    onClick = {
                                        onUpdateSettings { it.copy(accentColorHex = preset.hex) }
                                    }
                                )
                            }
                            CustomColorWheelSwatch(
                                currentColor = Color(settings.accentColorHex),
                                isCustomSelected = PretairColors.AccentPresets.none { it.hex == settings.accentColorHex },
                                onClick = { showAccentColorPicker = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = strings.backgroundColor,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = PretairColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            PretairColors.BackgroundPresets.forEach { preset ->
                                val isSelected = settings.backgroundColorHex == preset.hex
                                AccentSwatch(
                                    color = Color(preset.hex),
                                    selected = isSelected,
                                    ringColor = appearance.accent,
                                    onClick = {
                                        onUpdateSettings { it.copy(backgroundColorHex = preset.hex) }
                                    }
                                )
                            }
                            CustomColorWheelSwatch(
                                currentColor = Color(settings.backgroundColorHex),
                                isCustomSelected = PretairColors.BackgroundPresets.none { it.hex == settings.backgroundColorHex },
                                onClick = { showBackgroundColorPicker = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        LabeledSliderRow(
                            title = strings.cornerRadius,
                            valueText = "${(settings.cornerRadiusScale * 100).roundToInt()}%",
                            value = settings.cornerRadiusScale,
                            valueRange = 0.25f..1.4f,
                            onValueChange = { v ->
                                val snapped = (v * 20f).roundToInt() / 20f
                                onUpdateSettings { it.copy(cornerRadiusScale = snapped) }
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        LabeledSliderRow(
                            title = strings.uiScale,
                            valueText = "${(settings.uiScale * 100).roundToInt()}%",
                            value = settings.uiScale,
                            valueRange = 0.8f..1.3f,
                            onValueChange = { v ->
                                val snapped = (v * 20f).roundToInt() / 20f
                                onUpdateSettings { it.copy(uiScale = snapped) }
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        LabeledSliderRow(
                            title = strings.iconSize,
                            valueText = "${(settings.iconScale * 100).roundToInt()}%",
                            value = settings.iconScale,
                            valueRange = 0.85f..1.4f,
                            onValueChange = { v ->
                                val snapped = (v * 20f).roundToInt() / 20f
                                onUpdateSettings { it.copy(iconScale = snapped) }
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        LabeledSliderRow(
                            title = if (strings.isEnglish) "VR Exit Card Size" else "Размер плашки выхода из игры",
                            valueText = "${(settings.vrExitCardScale * 100).roundToInt()}%",
                            value = settings.vrExitCardScale,
                            valueRange = 0.75f..1.40f,
                            onValueChange = { v ->
                                val snapped = (v * 20f).roundToInt() / 20f
                                onUpdateSettings { it.copy(vrExitCardScale = snapped) }
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        LabeledSliderRow(
                            title = strings.textScale,
                            valueText = "${(settings.fontScale * 100).roundToInt()}%",
                            value = settings.fontScale,
                            valueRange = 0.85f..1.25f,
                            onValueChange = { v ->
                                val snapped = (v * 20f).roundToInt() / 20f
                                onUpdateSettings { it.copy(fontScale = snapped) }
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = strings.fontLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = PretairColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val fontOptions = listOf(
                            "ndot77" to "Ndot 77",
                            "system" to strings.fontSystem,
                            "mono" to strings.fontMono,
                            "custom" to (settings.customFontName?.take(14) ?: strings.fontCustom)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            fontOptions.forEach { (id, label) ->
                                val selected = settings.fontId == id
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) appearance.accentSoft else appearance.tonalSurfaceElevated)
                                        .border(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) appearance.accent else appearance.tonalBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            if (id == "custom") {
                                                customFontPickerLauncher.launch(
                                                    arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream", "*/*")
                                                )
                                            } else {
                                                onUpdateSettings { it.copy(fontId = id) }
                                            }
                                        }
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) appearance.accentBright else PretairColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LabeledSliderRow(
                            title = strings.opacity,
                            valueText = "${(settings.surfaceOpacity * 100).roundToInt()}%",
                            value = settings.surfaceOpacity,
                            valueRange = 0.25f..1.0f,
                            onValueChange = { v ->
                                val snapped = (v * 20f).roundToInt() / 20f
                                onUpdateSettings { it.copy(surfaceOpacity = snapped) }
                            }
                        )

                        if (settings.uiStyle == UiStyle.LIQUID_GLASS) {
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = PretairColors.BorderSubtle)
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Liquid Glass Optics" else "Оптика Liquid Glass",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = PretairColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        onUpdateSettings {
                                            it.copy(
                                                glassTransparency = 0.60f,
                                                glassPanelTransparency = 0.50f,
                                                glassBlurDp = 24f,
                                                glassRefraction = 0.90f,
                                                glassEdgeDistortion = 0.95f,
                                                glassSpecular = 0.72f,
                                                glassBorderContrast = 0.68f,
                                                glassShadowIntensity = 0.65f,
                                                glassDepth = 0.76f,
                                                glassProfile = "max"
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text(strings.reset, color = PretairColors.TextPrimary, style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            LabeledSliderRow(
                                title = if (strings.isEnglish) "Transparency" else "Прозрачность",
                                valueText = "${(settings.glassTransparency * 100).roundToInt()}%",
                                value = settings.glassTransparency,
                                valueRange = 0.25f..0.95f,
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(glassTransparency = (v * 20f).roundToInt() / 20f) }
                                }
                            )
                            LabeledSliderRow(
                                title = if (strings.isEnglish) "Background Transparency" else "Прозрачность фона",
                                valueText = "${(settings.glassPanelTransparency * 100).roundToInt()}%",
                                value = settings.glassPanelTransparency,
                                valueRange = 0.10f..0.95f,
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(glassPanelTransparency = (v * 20f).roundToInt() / 20f) }
                                }
                            )
                            LabeledSliderRow(
                                title = if (strings.isEnglish) "Backdrop Blur" else "Размытие фона",
                                valueText = "${settings.glassBlurDp.roundToInt()} dp",
                                value = settings.glassBlurDp,
                                valueRange = 0f..48f,
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(glassBlurDp = v.roundToInt().toFloat()) }
                                }
                            )
                            LabeledSliderRow(
                                title = if (strings.isEnglish) "Lens Refraction" else "Преломление линзы",
                                valueText = "${(settings.glassRefraction * 100).roundToInt()}%",
                                value = settings.glassRefraction,
                                valueRange = 0f..2.5f,
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(glassRefraction = (v * 20f).roundToInt() / 20f) }
                                }
                            )
                            LabeledSliderRow(
                                title = if (strings.isEnglish) "Edge Distortion" else "Искажение по краям",
                                valueText = "${(settings.glassEdgeDistortion * 100).roundToInt()}%",
                                value = settings.glassEdgeDistortion,
                                valueRange = 0f..2.0f,
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(glassEdgeDistortion = (v * 20f).roundToInt() / 20f) }
                                }
                            )
                            LabeledSliderRow(
                                title = if (strings.isEnglish) "Specular Highlight" else "Яркость бликов",
                                valueText = "${(settings.glassSpecular * 100).roundToInt()}%",
                                value = settings.glassSpecular,
                                valueRange = 0f..1.0f,
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(glassSpecular = (v * 20f).roundToInt() / 20f) }
                                }
                            )
                            LabeledSliderRow(
                                title = if (strings.isEnglish) "Border Contrast" else "Контраст границ",
                                valueText = "${(settings.glassBorderContrast * 100).roundToInt()}%",
                                value = settings.glassBorderContrast,
                                valueRange = 0f..1.0f,
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(glassBorderContrast = (v * 20f).roundToInt() / 20f) }
                                }
                            )
                            LabeledSliderRow(
                                title = if (strings.isEnglish) "Shadow Intensity" else "Интенсивность теней",
                                valueText = "${(settings.glassShadowIntensity * 100).roundToInt()}%",
                                value = settings.glassShadowIntensity,
                                valueRange = 0f..1.0f,
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(glassShadowIntensity = (v * 20f).roundToInt() / 20f) }
                                }
                            )
                            LabeledSliderRow(
                                title = if (strings.isEnglish) "Volume & Depth" else "Объём и глубина",
                                valueText = "${(settings.glassDepth * 100).roundToInt()}%",
                                value = settings.glassDepth,
                                valueRange = 0f..1.0f,
                                onValueChange = { v ->
                                    onUpdateSettings { it.copy(glassDepth = (v * 20f).roundToInt() / 20f) }
                                }
                            )
                        }

                        HorizontalDivider(
                            color = PretairColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )

                        SettingSwitchRow(
                            title = strings.monochromeIcons,
                            subtitle = strings.monochromeSubtitle,
                            checked = settings.tintIconsWithAccent,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(tintIconsWithAccent = enabled) }
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        SettingSwitchRow(
                            title = strings.bannerCards,
                            subtitle = strings.bannerSubtitle,
                            checked = settings.useBannerCards,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(useBannerCards = enabled) }
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        SettingSwitchRow(
                            title = strings.showDock,
                            subtitle = strings.showDockSubtitle,
                            checked = settings.showDock,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(showDock = enabled) }
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        SettingSwitchRow(
                            title = strings.showHomeWidgets,
                            subtitle = strings.showHomeWidgetsSubtitle,
                            checked = settings.showHomeWidgets,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(showHomeWidgets = enabled) }
                            }
                        )
                    }
                    } // end APPEARANCE tab

                    if (selectedTab == SettingsTab.MEDIA) {
                    SettingsSectionCard(
                        title = strings.wallpaperTitle,
                        icon = Icons.Rounded.Image
                    ) {
                        // Wallpaper / GIF / Video picker
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(appearance.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = appearance.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.wallpaperTitle,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = PretairColors.TextPrimary
                                )
                                Text(
                                    text = wallpaperFileName ?: strings.wallpaperDefault,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PretairColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.wallpaperFormats,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PretairColors.TextMuted
                                )
                            }

                            if (settings.wallpaperPath != null) {
                                OutlinedButton(
                                    onClick = onClearWallpaper,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(strings.reset, color = PretairColors.Danger)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            Button(
                                onClick = { wallpaperPickerLauncher.launch(arrayOf("image/*", "video/*")) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = appearance.accent,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(strings.choose)
                            }
                        }

                        if (settings.wallpaperPath != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            LabeledSliderRow(
                                title = strings.wallpaperDim,
                                valueText = "${(settings.wallpaperDim * 100).roundToInt()}%",
                                value = settings.wallpaperDim,
                                valueRange = 0f..0.85f,
                                onValueChange = { v ->
                                    val snapped = (v * 20f).roundToInt() / 20f
                                    onUpdateSettings { it.copy(wallpaperDim = snapped) }
                                }
                            )
                        }

                        HorizontalDivider(
                            color = PretairColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )

                        // Wallpaper Slideshow controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isEnglish) "Wallpaper Slideshow" else "Автосмена обоев (слайдшоу)",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = PretairColors.TextPrimary
                                )
                                Text(
                                    text = if (strings.isEnglish) {
                                        "${settings.wallpaperSlideshowPaths.size} slides added"
                                    } else {
                                        "Добавлено слайдов: ${settings.wallpaperSlideshowPaths.size}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PretairColors.TextSecondary
                                )
                            }
                            if (settings.wallpaperSlideshowPaths.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onClearSlideshow,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Text(strings.reset, color = PretairColors.Danger)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Button(
                                onClick = { slideshowPickerLauncher.launch(arrayOf("image/*", "video/*")) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = appearance.accent,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text(strings.add)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        val slidePresets = listOf(0 to strings.timerOff, 5 to "5m", 15 to "15m", 30 to "30m", 60 to "60m")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            slidePresets.forEach { (mins, label) ->
                                val selected = settings.wallpaperSlideshowMinutes == mins
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (selected) appearance.accentSoft else appearance.tonalSurfaceElevated)
                                        .border(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) appearance.accent else appearance.tonalBorder,
                                            RoundedCornerShape(11.dp)
                                        )
                                        .clickable {
                                            onUpdateSettings { it.copy(wallpaperSlideshowMinutes = mins) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) appearance.accentBright else PretairColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Procedural atmospheric particles (ported from seasons_flow.plugin)
                    SettingsSectionCard(
                        title = if (strings.isEnglish) "Atmospheric Particles" else "Атмосферные частицы",
                        icon = Icons.Rounded.AutoAwesome
                    ) {
                        SettingSwitchRow(
                            title = if (strings.isEnglish) "Enable particles" else "Включить частицы",
                            subtitle = if (strings.isEnglish) {
                                "Procedural sprites with 3 depth layers rendered behind cards"
                            } else {
                                "Процедурные спрайты с 3 слоями глубины позади карточек"
                            },
                            checked = settings.particlesEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(particlesEnabled = enabled) }
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val themeNames = if (strings.isEnglish) {
                            ParticleConstants.THEME_NAMES_EN
                        } else {
                            ParticleConstants.THEME_NAMES_RU
                        }
                        Text(
                            text = if (strings.isEnglish) "Theme" else "Тема",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = PretairColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (idx in 0 until ParticleConstants.THEME_COUNT) {
                                val selected = settings.particleTheme == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) appearance.accentSoft else appearance.tonalSurfaceElevated)
                                        .border(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) appearance.accent else appearance.tonalBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onUpdateSettings { it.copy(particleTheme = idx) } }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = themeNames[idx],
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) appearance.accentBright else PretairColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (settings.particleTheme == 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (strings.isEnglish) "Snow Style" else "Стиль снега",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = PretairColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val winterStyles = if (strings.isEnglish) {
                                listOf(0 to "Bokeh", 1 to "Snowflakes", 2 to "Mixed")
                            } else {
                                listOf(0 to "Боке", 1 to "Снежинки", 2 to "Смешанный")
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                winterStyles.forEach { (id, label) ->
                                    val selected = settings.winterStyle == id
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) appearance.accentSoft else appearance.tonalSurfaceElevated)
                                            .border(
                                                if (selected) 1.5.dp else 1.dp,
                                                if (selected) appearance.accent else appearance.tonalBorder,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onUpdateSettings { it.copy(winterStyle = id) } },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) appearance.accentBright else PretairColors.TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val densityLabels = listOf("16", "28", "44", "64")
                        LabeledSliderRow(
                            title = if (strings.isEnglish) "Count" else "Количество",
                            valueText = densityLabels[settings.particleDensity.coerceIn(0, 3)],
                            value = settings.particleDensity.coerceIn(0, 3).toFloat(),
                            valueRange = 0f..3f,
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(particleDensity = v.roundToInt().coerceIn(0, 3)) }
                            }
                        )

                        val speedLabels = listOf("0.6×", "1.0×", "1.5×")
                        LabeledSliderRow(
                            title = if (strings.isEnglish) "Speed" else "Скорость",
                            valueText = speedLabels[settings.particleSpeed.coerceIn(0, 2)],
                            value = settings.particleSpeed.coerceIn(0, 2).toFloat(),
                            valueRange = 0f..2f,
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(particleSpeed = v.roundToInt().coerceIn(0, 2)) }
                            }
                        )

                        val windLabels = if (strings.isEnglish) {
                            listOf("Calm", "Breeze", "Strong")
                        } else {
                            listOf("Штиль", "Бриз", "Сильный")
                        }
                        LabeledSliderRow(
                            title = if (strings.isEnglish) "Wind" else "Ветер",
                            valueText = windLabels[settings.particleWind.coerceIn(0, 2)],
                            value = settings.particleWind.coerceIn(0, 2).toFloat(),
                            valueRange = 0f..2f,
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(particleWind = v.roundToInt().coerceIn(0, 2)) }
                            }
                        )

                        val sizeLabels = listOf("0.45×", "0.70×", "1.00×", "1.35×", "1.70×")
                        LabeledSliderRow(
                            title = if (strings.isEnglish) "Size" else "Размер",
                            valueText = sizeLabels[settings.particleSize.coerceIn(0, 4)],
                            value = settings.particleSize.coerceIn(0, 4).toFloat(),
                            valueRange = 0f..4f,
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(particleSize = v.roundToInt().coerceIn(0, 4)) }
                            }
                        )

                        val opLabels = listOf("0.30", "0.55", "0.80", "1.00", "1.30")
                        LabeledSliderRow(
                            title = if (strings.isEnglish) "Opacity" else "Прозрачность",
                            valueText = opLabels[settings.particleOpacity.coerceIn(0, 4)],
                            value = settings.particleOpacity.coerceIn(0, 4).toFloat(),
                            valueRange = 0f..4f,
                            onValueChange = { v ->
                                onUpdateSettings { it.copy(particleOpacity = v.roundToInt().coerceIn(0, 4)) }
                            }
                        )
                    }
                    } // end MEDIA tab

                    if (selectedTab == SettingsTab.SYSTEM) {
                    // Section 1: Auto-launch
                    SettingsSectionCard(
                        title = strings.autostartTitle,
                        icon = Icons.Rounded.PowerSettingsNew
                    ) {
                        SettingSwitchRow(
                            title = strings.autoBootTitle,
                            subtitle = strings.autoBootSub,
                            checked = settings.autoLaunchOnBoot,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(autoLaunchOnBoot = enabled) }
                            }
                        )

                        HorizontalDivider(
                            color = PretairColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        SettingSwitchRow(
                            title = strings.autoWakeTitle,
                            subtitle = strings.autoWakeSub,
                            checked = settings.autoLaunchOnWake,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(autoLaunchOnWake = enabled) }
                            }
                        )
                    }

                    // Section 2: Shortcut Hijack Trigger
                    SettingsSectionCard(
                        title = strings.shortcutHijackTitle,
                        icon = Icons.Rounded.Bolt
                    ) {
                        Text(
                            text = strings.shortcutHijackSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PretairColors.TextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(appearance.tonalSurfaceElevated)
                                .border(1.dp, appearance.tonalBorder, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (settings.hijackTriggerPackage != null) {
                                AppIconImage(
                                    packageName = settings.hijackTriggerPackage,
                                    label = selectedTriggerApp?.label ?: settings.hijackTriggerPackage,
                                    getCachedIcon = getCachedIcon,
                                    loadIcon = loadIcon,
                                    size = 44.dp,
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedTriggerApp?.label ?: settings.hijackTriggerPackage,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = PretairColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = settings.hijackTriggerPackage,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                        color = PretairColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    text = strings.noTriggerSelected,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = PretairColors.TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            if (settings.hijackTriggerPackage != null) {
                                OutlinedButton(
                                    onClick = { onUpdateSettings { it.copy(hijackTriggerPackage = null) } },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(strings.reset, color = PretairColors.Danger)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            Button(
                                onClick = { showTriggerPicker = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = appearance.accent,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(strings.choose)
                            }
                        }
                    }

                    // Section 3: Permission status
                    SettingsSectionCard(
                        title = strings.permissionsTitle,
                        icon = Icons.Rounded.Security,
                        headerAction = {
                            OutlinedButton(
                                onClick = onRefreshPermissions,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = PretairColors.TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.refresh, color = PretairColors.TextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    ) {
                        PermissionStatusRow(
                            title = "SYSTEM_ALERT_WINDOW",
                            description = strings.overlayPermSub,
                            isGranted = hasOverlayPermission,
                            onOpenSettings = {
                                runCatching {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                }
                            }
                        )

                        HorizontalDivider(
                            color = PretairColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )

                        PermissionStatusRow(
                            title = "LauncherAccessibilityService",
                            description = strings.accessibilityPermSub,
                            isGranted = isAccessibilityEnabled,
                            onOpenSettings = {
                                runCatching {
                                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                }
                            }
                        )

                        HorizontalDivider(
                            color = PretairColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )

                        PermissionStatusRow(
                            title = "WRITE_SECURE_SETTINGS",
                            description = strings.writeSecureSub,
                            isGranted = hasWriteSecureSettings,
                            showActionWhenDenied = false,
                            onOpenSettings = {}
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(appearance.accentSoft)
                                .border(1.dp, appearance.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .clickable {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_ADB_GUIDE_URL))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = GitHubLogoIcon,
                                contentDescription = null,
                                tint = appearance.accentBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.adbGuideBanner,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = PretairColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "GitHub",
                                tint = appearance.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    } // end SYSTEM tab

                    if (selectedTab == SettingsTab.EXTENSIONS) {
                    // Section 4: GoToSettings (optional Android OS Settings shortcut)
                    val gtsPackage = remember(installedApps) {
                        installedApps.firstOrNull {
                            it.packageName == "mobi.omegacentauri.gotosettings" ||
                                it.packageName.contains("gotosettings", ignoreCase = true)
                        }?.packageName
                    }
                    val gtsInstalled = gtsPackage != null
                    SettingsSectionCard(
                        title = "GoToSettings (Android OS)",
                        icon = Icons.Rounded.Bolt
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isEnglish) {
                                        "Opens the hidden native Android Settings on Meta Quest (useful for VPN, accessibility, apps, and storage). Once installed, an «Android OS» button will automatically appear in Widgets."
                                    } else {
                                        "Открывает скрытые стандартные настройки Android на Meta Quest (удобно для VPN, приложений, памяти и специальных возможностей). После установки кнопка «Android OS» автоматически появится в Виджетах."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PretairColors.TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (gtsInstalled) PretairColors.SuccessSoft else PretairColors.WarningSoft)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (gtsInstalled) {
                                        if (strings.isEnglish) "Installed" else "Установлено"
                                    } else {
                                        if (strings.isEnglish) "Not installed" else "Не установлено"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (gtsInstalled) PretairColors.Success else PretairColors.Warning
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (gtsInstalled && gtsPackage != null) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = context.packageManager.getLaunchIntentForPackage(gtsPackage)
                                            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        if (intent != null) context.startActivity(intent)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(46.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = PretairColors.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (strings.isEnglish) "Open GoToSettings" else "Открыть GoToSettings",
                                    color = PretairColors.TextPrimary
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://sidequestvr.com/app/41329/go-to-settings")
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = appearance.accent,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(46.dp)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (strings.isEnglish) "Install GoToSettings" else "Установить GoToSettings")
                            }
                        }
                    }

                    // Section 4: Advanced / Special Extensions
                    SettingsSectionCard(
                        title = strings.extensionsTitle,
                        icon = Icons.Rounded.Tune
                    ) {
                        SettingSwitchRow(
                            title = strings.systemProcsTitle,
                            subtitle = strings.systemProcsSub,
                            checked = settings.showSystemProcesses,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(showSystemProcesses = enabled) }
                            }
                        )

                        HorizontalDivider(
                            color = PretairColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )

                        SettingSwitchRow(
                            title = if (strings.isEnglish) "UI Sound Effects" else "Звуки интерфейса (UI SFX)",
                            subtitle = if (strings.isEnglish) {
                                "Subtle system click sound on taps and actions"
                            } else {
                                "Тихие системные клики при нажатии на кнопки и иконки"
                            },
                            checked = settings.uiSoundsEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(uiSoundsEnabled = enabled) }
                            }
                        )

                        HorizontalDivider(
                            color = PretairColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )

                        PermissionStatusRow(
                            title = if (strings.isEnglish) "Playtime Stats (Usage Access)" else "Статистика времени в играх",
                            description = if (strings.isEnglish) {
                                "Shows total playtime per VR game (including past history kept by Horizon OS)"
                            } else {
                                "Показывает общее время в каждой VR-игре (подтягивает и прошлую историю Horizon OS)"
                            },
                            isGranted = hasUsageAccess,
                            onOpenSettings = onOpenUsageAccess
                        )

                        if (hiddenPackages.isNotEmpty()) {
                            HorizontalDivider(
                                color = PretairColors.BorderSubtle,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (strings.isEnglish) {
                                        "Hidden apps: ${hiddenPackages.size}"
                                    } else {
                                        "Скрытые приложения: ${hiddenPackages.size}"
                                    },
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = PretairColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = { hiddenPackages.forEach { onUnhidePackage(it) } },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Text(
                                        if (strings.isEnglish) "Unhide all" else "Показать все",
                                        color = appearance.accentBright
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = PretairColors.BorderSubtle,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = appearance.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.sessionTimerTitle,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = PretairColors.TextPrimary
                                )
                                Text(
                                    text = strings.sessionTimerSub,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PretairColors.TextSecondary
                                )
                            }
                            if (settings.sessionReminderMinutes > 0) {
                                OutlinedButton(
                                    onClick = onResetSessionTimer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Text(strings.reset, color = PretairColors.TextPrimary, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val timerPresets = listOf(0 to strings.timerOff, 30 to "30m", 45 to "45m", 60 to "60m", 90 to "90m", 120 to "120m")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            timerPresets.forEach { (minutes, label) ->
                                val selected = settings.sessionReminderMinutes == minutes
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) appearance.accentSoft else appearance.tonalSurfaceElevated)
                                        .border(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) appearance.accent else appearance.tonalBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            onUpdateSettings { it.copy(sessionReminderMinutes = minutes) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) appearance.accentBright else PretairColors.TextPrimary
                                    )
                                }
                            }
                        }

                        if (settings.sessionReminderMinutes > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            SettingSwitchRow(
                                title = if (strings.isEnglish) "Alarm Sound" else "Звуковой сигнал (будильник)",
                                subtitle = if (strings.isEnglish) {
                                    "Plays a 3-chime alert on STREAM_ALARM when the timer rings"
                                } else {
                                    "Проигрывает звуковой сигнал, когда время сессии истекло (слышно даже в игре)"
                                },
                                checked = settings.sessionAlarmSoundEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { it.copy(sessionAlarmSoundEnabled = enabled) }
                                }
                            )
                            SettingSwitchRow(
                                title = if (strings.isEnglish) "Pause When Sleeping" else "Ставить на паузу во сне",
                                subtitle = if (strings.isEnglish) {
                                    "Pauses the timer when the headset screen turns off"
                                } else {
                                    "Если шлем снят или уснул, время сессии не засчитывается"
                                },
                                checked = settings.sessionPauseWhenSleeping,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { it.copy(sessionPauseWhenSleeping = enabled) }
                                }
                            )
                            SettingSwitchRow(
                                title = if (strings.isEnglish) "Auto-Close Game (10m grace)" else "Закрытие игры через 10 мин",
                                subtitle = if (strings.isEnglish) {
                                    "Closes the active VR game 10 minutes after the timer rings (can be cancelled)"
                                } else {
                                    "Закрывает VR-игру через 10 минут после сигнала (можно отменить в плашке)"
                                },
                                checked = settings.sessionAutoCloseGame,
                                onCheckedChange = { enabled ->
                                    onUpdateSettings { it.copy(sessionAutoCloseGame = enabled) }
                                }
                            )
                        }
                    }

                    // Section 4.5: Backup & Restore JSON
                    SettingsSectionCard(
                        title = strings.backupTitle,
                        icon = Icons.Rounded.Save
                    ) {
                        Text(
                            text = strings.backupSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PretairColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { exportBackupLauncher.launch("pretair-backup.json") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = appearance.accent,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.exportJson)
                            }
                            OutlinedButton(
                                onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = PretairColors.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.importJson, color = PretairColors.TextPrimary)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showClearHomeConfirm = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text(strings.clearHome, color = PretairColors.Danger)
                        }
                    }
                    } // end EXTENSIONS tab

                    if (selectedTab == SettingsTab.UPDATES) {
                    // Section 5: Updates & About
                    SettingsSectionCard(
                        title = strings.updatesTitle,
                        icon = Icons.Rounded.SystemUpdate,
                        headerAction = {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_REPO_URL))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(appearance.accentSoft)
                                    .border(1.dp, appearance.accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            ) {
                                Icon(
                                    imageVector = GitHubLogoIcon,
                                    contentDescription = "GitHub",
                                    tint = appearance.accentBright,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pretair Launcher v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = PretairColors.TextPrimary
                                )
                                Text(
                                    text = "${strings.repoPrefix}: github.com/${BuildConfig.GITHUB_REPO}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PretairColors.TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = onCheckForUpdates,
                                enabled = !isCheckingUpdates,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = appearance.accent,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                if (isCheckingUpdates) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(if (isCheckingUpdates) strings.checkingUpdates else strings.checkUpdates)
                            }
                        }
                    }
                    } // end UPDATES tab
                }
                } // end Row (sidebar + content)
                }

                // Floating snackbar ABOVE the settings dialog window
                SnackbarHost(
                    hostState = dialogSnackbarHostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 14.dp, start = 24.dp, end = 24.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = appearance.tonalSurfaceHover,
                        contentColor = PretairColors.TextPrimary,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        }
    }

    if (showTriggerPicker) {
        TriggerAppPickerDialog(
            installedApps = installedApps,
            selectedPackage = settings.hijackTriggerPackage,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            onSelect = { pkg ->
                onUpdateSettings { it.copy(hijackTriggerPackage = pkg) }
                showTriggerPicker = false
            },
            onDismiss = { showTriggerPicker = false }
        )
    }

    if (showAccentColorPicker) {
        HsvColorPickerDialog(
            title = strings.accentColor,
            initialColor = Color(settings.accentColorHex),
            onConfirm = { chosen ->
                val hex = (chosen.toArgb().toLong() and 0xFFFFFFFFL)
                onUpdateSettings { it.copy(accentColorHex = hex) }
                showAccentColorPicker = false
            },
            onDismiss = { showAccentColorPicker = false }
        )
    }

    if (showBackgroundColorPicker) {
        HsvColorPickerDialog(
            title = strings.backgroundColor,
            initialColor = Color(settings.backgroundColorHex),
            onConfirm = { chosen ->
                val hex = (chosen.toArgb().toLong() and 0xFFFFFFFFL)
                onUpdateSettings { it.copy(backgroundColorHex = hex) }
                showBackgroundColorPicker = false
            },
            onDismiss = { showBackgroundColorPicker = false }
        )
    }

    if (showClearHomeConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showClearHomeConfirm = false },
            containerColor = appearance.tonalSurfaceElevated,
            titleContentColor = PretairColors.TextPrimary,
            textContentColor = PretairColors.TextSecondary,
            shape = RoundedCornerShape(24.dp),
            title = { Text(strings.clearHomeConfirmTitle) },
            text = { Text(strings.clearHomeConfirmText) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllHomeItems()
                        showClearHomeConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PretairColors.Danger,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.clearHome)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = { showClearHomeConfirm = false },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.cancel, color = PretairColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun CustomColorWheelSwatch(
    currentColor: Color,
    isCustomSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val rainbowBrush = remember {
        Brush.sweepGradient(
            listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red
            )
        )
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (isCustomSelected || isHovered) currentColor.copy(alpha = 0.25f) else Color.Transparent)
            .border(
                width = if (isCustomSelected) 2.dp else 1.dp,
                color = if (isCustomSelected) currentColor else Color.White.copy(alpha = 0.22f),
                shape = CircleShape
            )
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(rainbowBrush),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (isCustomSelected) currentColor else PretairColors.Background)
                    .border(1.5.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun HsvColorPickerDialog(
    title: String,
    initialColor: Color,
    onConfirm: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalPretairStrings.current
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by remember { mutableStateOf(initialHsv[0]) }
    var saturation by remember { mutableStateOf(initialHsv[1]) }
    var value by remember { mutableStateOf(initialHsv[2].coerceAtLeast(0.08f)) }

    val selectedColor = remember(hue, saturation, value) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value)))
    }
    val hexText = remember(selectedColor) {
        String.format("#%06X", selectedColor.toArgb() and 0xFFFFFF)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PretairColors.SurfaceElevated,
            modifier = Modifier
                .width(420.dp)
                .border(1.dp, PretairColors.Border, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = PretairColors.TextPrimary)

                // Interactive Hue/Saturation color wheel
                Box(
                    modifier = Modifier.size(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val hueWheelBrush = remember {
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFFFF0000),
                                Color(0xFFFFFF00),
                                Color(0xFF00FF00),
                                Color(0xFF00FFFF),
                                Color(0xFF0000FF),
                                Color(0xFFFF00FF),
                                Color(0xFFFF0000)
                            )
                        )
                    }

                    fun updateFromOffset(offset: Offset, width: Float, height: Float) {
                        val cx = width / 2f
                        val cy = height / 2f
                        val radius = minOf(cx, cy)
                        val dx = offset.x - cx
                        val dy = offset.y - cy
                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                        if (angle < 0f) angle += 360f
                        val dist = (hypot(dx.toDouble(), dy.toDouble()).toFloat() / radius).coerceIn(0f, 1f)
                        hue = angle
                        saturation = dist
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    updateFromOffset(offset, size.width.toFloat(), size.height.toFloat())
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    updateFromOffset(change.position, size.width.toFloat(), size.height.toFloat())
                                }
                            }
                    ) {
                        drawCircle(brush = hueWheelBrush)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White, Color.Transparent),
                                radius = size.minDimension / 2f
                            )
                        )
                        val angleRad = hue * (PI / 180.0)
                        val radius = size.minDimension / 2f
                        val selectorX = center.x + (cos(angleRad) * saturation * radius).toFloat()
                        val selectorY = center.y + (sin(angleRad) * saturation * radius).toFloat()
                        drawCircle(
                            color = Color.White,
                            radius = 12.dp.toPx(),
                            center = Offset(selectorX, selectorY),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = selectedColor,
                            radius = 9.dp.toPx(),
                            center = Offset(selectorX, selectorY)
                        )
                    }
                }

                // Brightness (Value) slider
                LabeledSliderRow(
                    title = "Яркость",
                    valueText = "${(value * 100).roundToInt()}%",
                    value = value,
                    valueRange = 0.05f..1.0f,
                    onValueChange = { value = it }
                )

                // Live preview + HEX
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PretairColors.Surface)
                        .border(1.dp, PretairColors.Border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(selectedColor)
                            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = hexText,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                        color = PretairColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(strings.cancel, color = PretairColors.TextSecondary)
                    }
                    Button(
                        onClick = { onConfirm(selectedColor) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = selectedColor,
                            contentColor = if (value > 0.72f && saturation < 0.45f) Color.Black else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(strings.save, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalPretairAppearance.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg by animateColorAsState(
        targetValue = when {
            selected -> appearance.accentSoft
            isHovered -> appearance.tonalSurfaceHover
            else -> appearance.tonalSurfaceElevated
        },
        animationSpec = tween(140),
        label = "styleOptBg"
    )
    val border by animateColorAsState(
        targetValue = when {
            selected || isHovered -> appearance.accent
            else -> appearance.tonalBorder
        },
        animationSpec = tween(140),
        label = "styleOptBorder"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(16.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) appearance.accent else appearance.tonalSurfaceHover),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else PretairColors.TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PretairColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = PretairColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AccentSwatch(
    color: Color,
    selected: Boolean,
    ringColor: Color = color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (selected || isHovered) ringColor.copy(alpha = 0.25f) else Color.Transparent)
            .border(
                width = if (selected) 2.dp else if (isHovered) 1.5.dp else 1.dp,
                color = if (selected || isHovered) ringColor else Color.White.copy(alpha = 0.16f),
                shape = CircleShape
            )
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Выбрано",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun LabeledSliderRow(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val appearance = LocalPretairAppearance.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = PretairColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(appearance.accentSoft)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = appearance.accentBright
                )
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = appearance.accent,
                activeTrackColor = appearance.accent,
                inactiveTrackColor = appearance.tonalSurfaceHover
            )
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    initiallyExpanded: Boolean = true,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val chevronRot by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (expanded) 0f else -90f,
        animationSpec = tween(200),
        label = "sectionChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(appearance.tonalSurface)
            .border(1.dp, appearance.tonalBorder, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(appearance.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = appearance.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PretairColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            headerAction?.invoke()
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = PretairColors.TextSecondary,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = chevronRot }
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = expanded,
            enter = androidx.compose.animation.expandVertically(tween(200)) + androidx.compose.animation.fadeIn(tween(180)),
            exit = androidx.compose.animation.shrinkVertically(tween(180)) + androidx.compose.animation.fadeOut(tween(140))
        ) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = PretairColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = PretairColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = appearance.accent,
                uncheckedThumbColor = PretairColors.TextSecondary,
                uncheckedTrackColor = appearance.tonalSurfaceHover
            )
        )
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    description: String,
    isGranted: Boolean,
    showActionWhenDenied: Boolean = true,
    onOpenSettings: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = if (isGranted) PretairColors.Success else PretairColors.Warning,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = PretairColors.TextPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = PretairColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isGranted) PretairColors.SuccessSoft else PretairColors.WarningSoft)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (isGranted) strings.active else strings.inactive,
                style = MaterialTheme.typography.labelMedium,
                color = if (isGranted) PretairColors.Success else PretairColors.Warning
            )
        }
        if (!isGranted && showActionWhenDenied) {
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(appearance.tonalSurfaceHover)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Открыть настройки",
                    tint = PretairColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun TriggerAppPickerDialog(
    installedApps: List<InstalledApp>,
    selectedPackage: String?,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(installedApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) installedApps
        else installedApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .fillMaxHeight(0.8f),
            shape = RoundedCornerShape(24.dp),
            color = appearance.tonalBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, appearance.tonalBorder, RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(appearance.tonalSurfaceElevated)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.pickTriggerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = PretairColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(appearance.tonalSurfaceHover)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = PretairColors.TextPrimary)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(strings.searchPlaceholder, color = PretairColors.TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = PretairColors.TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = appearance.accent,
                        unfocusedBorderColor = appearance.tonalBorder,
                        focusedTextColor = PretairColors.TextPrimary,
                        unfocusedTextColor = PretairColors.TextPrimary,
                        focusedContainerColor = appearance.tonalSurface,
                        unfocusedContainerColor = appearance.tonalSurface
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                )

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val isHovered by interactionSource.collectIsHoveredAsState()
                        val isSelected = app.packageName == selectedPackage

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isSelected -> appearance.accentSoft
                                        isHovered -> appearance.tonalSurfaceHover
                                        else -> appearance.tonalSurface
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (isSelected || isHovered) appearance.accent else appearance.tonalBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .hoverable(interactionSource)
                                .clickable(interactionSource = interactionSource, indication = null) {
                                    onSelect(app.packageName)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconImage(
                                packageName = app.packageName,
                                label = app.label,
                                getCachedIcon = getCachedIcon,
                                loadIcon = loadIcon,
                                size = 40.dp,
                                cornerRadius = 10.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = PretairColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = PretairColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
