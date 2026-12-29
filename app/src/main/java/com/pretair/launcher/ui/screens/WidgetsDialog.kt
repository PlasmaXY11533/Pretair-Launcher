package com.pretair.launcher.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.accessibilityservice.AccessibilityService
import com.pretair.launcher.data.InstalledApp
import com.pretair.launcher.system.SystemMonitor
import com.pretair.launcher.system.SystemSnapshot
import com.pretair.launcher.system.UsageStatsHelper
import com.pretair.launcher.ui.components.AppIconImage
import com.pretair.launcher.ui.theme.LocalPretairAppearance
import com.pretair.launcher.ui.theme.LocalPretairStrings
import com.pretair.launcher.ui.theme.PretairColors
import com.pretair.launcher.ui.theme.pretairSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun WidgetsDialog(
    readSystemSnapshot: () -> SystemSnapshot,
    recentApps: List<InstalledApp>,
    launchCounts: Map<String, Int> = emptyMap(),
    playtimeMinutes: Map<String, Long> = emptyMap(),
    qgoPackageName: String? = null,
    goToSettingsPackageName: String? = null,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (String) -> Unit,
    onOpenSystemAction: (String) -> Unit,
    onGlobalAction: (Int) -> Unit = {},
    onClearUpdateCache: () -> Unit,
    onDismiss: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    var snapshot by remember { mutableStateOf(readSystemSnapshot()) }

    LaunchedEffect(Unit) {
        while (true) {
            snapshot = withContext(Dispatchers.IO) { readSystemSnapshot() }
            delay(1_500L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(85f)
            .background(Color.Black.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(28.dp),
            color = if (appearance.isLiquidGlass) Color.Transparent else appearance.tonalBackground,
            tonalElevation = 0.dp
        ) {
            Column(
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
                            text = strings.widgetsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = PretairColors.TextPrimary
                        )
                        Text(
                            text = snapshot.deviceModel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PretairColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                            contentDescription = "Закрыть",
                            tint = PretairColors.TextPrimary
                        )
                    }
                }

                HorizontalDivider(color = PretairColors.BorderSubtle)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Row 1: CPU & RAM
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val cpuPct = snapshot.cpuUsagePercent
                        val cpuTitleValue = if (cpuPct != null) "$cpuPct%" else "${snapshot.cpuCores} ${strings.coresWord}"
                        val cpuSubtitle = when {
                            snapshot.cpuAvgFreqMhz != null && snapshot.cpuMaxFreqMhz != null ->
                                "${snapshot.cpuCores} ${strings.coresWord} · ${snapshot.cpuAvgFreqMhz} / ${snapshot.cpuMaxFreqMhz} MHz"
                            else ->
                                "${snapshot.cpuCores} ${strings.coresHidden}"
                        }
                        TelemetryMeterCard(
                            title = strings.cpuLabel,
                            valueText = cpuTitleValue,
                            subtitle = cpuSubtitle,
                            progress = (cpuPct ?: 0) / 100f,
                            showProgressBar = cpuPct != null,
                            icon = Icons.Rounded.DeveloperBoard,
                            accentColor = when {
                                (cpuPct ?: 0) >= 85 -> PretairColors.Danger
                                (cpuPct ?: 0) >= 65 -> PretairColors.Warning
                                else -> appearance.accent
                            },
                            modifier = Modifier.weight(1f)
                        )

                        val ramUsedGb = snapshot.ramUsedMb / 1024f
                        val ramTotalGb = snapshot.ramTotalMb / 1024f
                        val ramFreeGb = (ramTotalGb - ramUsedGb).coerceAtLeast(0f)
                        TelemetryMeterCard(
                            title = strings.ramLabel,
                            valueText = "${(snapshot.ramProgress * 100).toInt()}%",
                            subtitle = String.format(
                                Locale.US,
                                "${strings.usedLabel} %.1f / %.1f GB · ${strings.freeLabel} %.1f GB",
                                ramUsedGb,
                                ramTotalGb,
                                ramFreeGb
                            ),
                            progress = snapshot.ramProgress,
                            showProgressBar = true,
                            icon = Icons.Rounded.Memory,
                            accentColor = when {
                                snapshot.ramProgress >= 0.85f -> PretairColors.Danger
                                snapshot.ramProgress >= 0.70f -> PretairColors.Warning
                                else -> PretairColors.VrBadge
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Row 2: Storage & Battery/Network
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TelemetryMeterCard(
                            title = strings.storageLabel,
                            valueText = String.format(Locale.US, "%.1f GB", snapshot.storageFreeGb),
                            subtitle = String.format(
                                Locale.US,
                                "${strings.freeLabel} · ${strings.usedLabel} %.1f / %.1f GB (%d%%)",
                                snapshot.storageUsedGb,
                                snapshot.storageTotalGb,
                                (snapshot.storageProgress * 100).toInt()
                            ),
                            progress = snapshot.storageProgress,
                            showProgressBar = true,
                            icon = Icons.Rounded.Storage,
                            accentColor = when {
                                snapshot.storageProgress >= 0.90f -> PretairColors.Danger
                                snapshot.storageProgress >= 0.78f -> PretairColors.Warning
                                else -> PretairColors.Success
                            },
                            modifier = Modifier.weight(1f)
                        )

                        BatteryAndNetworkCard(
                            snapshot = snapshot,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Recent apps quick-launch strip
                    if (recentApps.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(appearance.tonalSurface)
                                .border(1.dp, appearance.tonalBorder, RoundedCornerShape(20.dp))
                                .padding(18.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = appearance.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.recentLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PretairColors.TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(end = 8.dp)
                            ) {
                                items(recentApps, key = { it.packageName }) { app ->
                                    RecentAppChip(
                                        app = app,
                                        launchCount = launchCounts[app.packageName] ?: 0,
                                        playtimeMins = playtimeMinutes[app.packageName] ?: 0L,
                                        getCachedIcon = getCachedIcon,
                                        loadIcon = loadIcon,
                                        onClick = {
                                            onDismiss()
                                            onLaunchApp(app.packageName)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Quick VR System Actions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(appearance.tonalSurface)
                            .border(1.dp, appearance.tonalBorder, RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = strings.quickActionsLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = PretairColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            QuickActionTile(
                                title = "Wi-Fi",
                                icon = Icons.Rounded.Wifi,
                                onClick = { onOpenSystemAction(SystemMonitor.ACTION_WIFI) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                title = "Bluetooth",
                                icon = Icons.Rounded.Bluetooth,
                                onClick = { onOpenSystemAction(SystemMonitor.ACTION_BLUETOOTH) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                title = strings.storage,
                                icon = Icons.Rounded.Storage,
                                onClick = { onOpenSystemAction(SystemMonitor.ACTION_STORAGE) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                title = if (snapshot.updateCacheSizeMb >= 0.1f) {
                                    String.format(Locale.US, "${strings.quickCacheMb} (%.0f MB)", snapshot.updateCacheSizeMb)
                                } else {
                                    strings.quickCacheClean
                                },
                                icon = Icons.Rounded.CleaningServices,
                                onClick = {
                                    onClearUpdateCache()
                                    snapshot = readSystemSnapshot()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (qgoPackageName != null) {
                                QuickActionTile(
                                    title = "QGO",
                                    icon = Icons.Rounded.DeveloperBoard,
                                    onClick = {
                                        onDismiss()
                                        onLaunchApp(qgoPackageName)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            QuickActionTile(
                                title = strings.quickApps,
                                icon = Icons.Rounded.Settings,
                                onClick = { onOpenSystemAction(SystemMonitor.ACTION_APPS) },
                                modifier = Modifier.weight(1f)
                            )
                            if (goToSettingsPackageName != null) {
                                QuickActionTile(
                                    title = "Android OS",
                                    icon = Icons.Rounded.Android,
                                    onClick = {
                                        onDismiss()
                                        onLaunchApp(goToSettingsPackageName)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            QuickActionTile(
                                title = if (strings.isEnglish) "Sleep" else "Сон",
                                icon = Icons.Rounded.Close,
                                onClick = {
                                    onDismiss()
                                    onGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                title = if (strings.isEnglish) "Power / Reboot" else "Питание",
                                icon = Icons.Rounded.DeveloperBoard,
                                onClick = {
                                    onDismiss()
                                    onGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionTile(
                                title = if (strings.isEnglish) "Screenshot" else "Скриншот",
                                icon = Icons.Rounded.History,
                                onClick = {
                                    onDismiss()
                                    onGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMeterCard(
    title: String,
    valueText: String,
    subtitle: String,
    progress: Float,
    showProgressBar: Boolean,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val appearance = LocalPretairAppearance.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(400),
        label = "meterProgress"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(appearance.tonalSurface)
            .border(1.dp, appearance.tonalBorder, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = PretairColors.TextPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (showProgressBar) {
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = accentColor,
                trackColor = appearance.tonalSurfaceHover,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = PretairColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BatteryAndNetworkCard(
    snapshot: SystemSnapshot,
    modifier: Modifier = Modifier
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    val batteryColor = when {
        snapshot.isCharging -> PretairColors.Success
        snapshot.batteryPercent in 0..20 -> PretairColors.Danger
        else -> appearance.accentBright
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(appearance.tonalSurface)
            .border(1.dp, appearance.tonalBorder, RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(batteryColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (snapshot.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                    contentDescription = null,
                    tint = batteryColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = strings.powerNetLabel,
                style = MaterialTheme.typography.titleMedium,
                color = PretairColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (snapshot.batteryPercent >= 0) {
                Text(
                    text = "${snapshot.batteryPercent}%",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = batteryColor
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (snapshot.batteryTempC != null) {
                val tempColor = if (snapshot.batteryTempC >= 42f) PretairColors.Warning else PretairColors.TextSecondary
                InfoMiniPill(
                    icon = Icons.Rounded.Thermostat,
                    text = String.format(Locale.US, "%.1f°C", snapshot.batteryTempC),
                    tint = tempColor
                )
            }
            InfoMiniPill(
                icon = Icons.Rounded.Wifi,
                text = if (snapshot.isWifiConnected) (snapshot.localIpAddress ?: "Wi-Fi") else strings.noWifi,
                tint = if (snapshot.isWifiConnected) PretairColors.Success else PretairColors.TextMuted,
                monospace = snapshot.localIpAddress != null
            )
            if (snapshot.isVpnActive) {
                InfoMiniPill(
                    icon = Icons.Rounded.Shield,
                    text = "VPN",
                    tint = PretairColors.Success
                )
            }
        }
    }
}

@Composable
private fun InfoMiniPill(
    icon: ImageVector,
    text: String,
    tint: Color,
    monospace: Boolean = false
) {
    val appearance = LocalPretairAppearance.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(appearance.tonalSurfaceElevated)
            .border(1.dp, appearance.tonalBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif
            ),
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
private fun RecentAppChip(
    app: InstalledApp,
    launchCount: Int = 0,
    playtimeMins: Long = 0L,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg by animateColorAsState(
        targetValue = if (isHovered) appearance.tonalSurfaceHover else appearance.tonalSurfaceElevated,
        animationSpec = tween(140),
        label = "recentBg"
    )
    val border by animateColorAsState(
        targetValue = if (isHovered) appearance.accent else appearance.tonalBorder,
        animationSpec = tween(140),
        label = "recentBorder"
    )

    Row(
        modifier = Modifier
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.2.dp, border, RoundedCornerShape(14.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppIconImage(
            packageName = app.packageName,
            label = app.label,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            size = 34.dp,
            cornerRadius = 9.dp
        )
        val metaSuffix = buildString {
            if (playtimeMins > 0L) {
                append(" · ")
                append(UsageStatsHelper.formatPlaytime(playtimeMins, strings.isEnglish))
            } else if (launchCount > 0) {
                append(" · ×$launchCount")
            }
        }
        Text(
            text = "${app.label}$metaSuffix",
            style = MaterialTheme.typography.labelLarge,
            color = PretairColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalPretairAppearance.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg by animateColorAsState(
        targetValue = if (isHovered) appearance.accentSoft else appearance.tonalSurfaceElevated,
        animationSpec = tween(140),
        label = "qaBg"
    )
    val border by animateColorAsState(
        targetValue = if (isHovered) appearance.accent else appearance.tonalBorder,
        animationSpec = tween(140),
        label = "qaBorder"
    )

    Column(
        modifier = modifier
            .height(78.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.2.dp, border, RoundedCornerShape(16.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (isHovered) appearance.accentBright else PretairColors.TextPrimary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = PretairColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
