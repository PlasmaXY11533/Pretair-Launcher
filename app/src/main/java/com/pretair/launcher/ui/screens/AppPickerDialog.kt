package com.pretair.launcher.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pretair.launcher.data.InstalledApp
import com.pretair.launcher.ui.components.AppIconImage
import com.pretair.launcher.ui.theme.LocalPretairAppearance
import com.pretair.launcher.ui.theme.LocalPretairStrings
import com.pretair.launcher.ui.theme.PretairColors
import com.pretair.launcher.ui.theme.pretairSurface

private enum class AppFilterTab {
    ALL,
    USER_UNKNOWN,
    VR,
    SYSTEM_PROCESSES
}

@Composable
fun AppPickerDialog(
    installedApps: List<InstalledApp>,
    currentlyPinnedPackages: Set<String>,
    showSystemProcesses: Boolean,
    targetFolderName: String? = null,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(AppFilterTab.ALL) }
    var selectedPackages by remember(currentlyPinnedPackages) {
        mutableStateOf(currentlyPinnedPackages)
    }

    val visibleTabs = remember(showSystemProcesses) {
        if (showSystemProcesses) {
            AppFilterTab.entries
        } else {
            listOf(AppFilterTab.ALL, AppFilterTab.USER_UNKNOWN, AppFilterTab.VR)
        }
    }

    val counts = remember(installedApps) {
        val regularApps = installedApps.filterNot { it.isSystemProcess }
        mapOf(
            AppFilterTab.ALL to regularApps.size,
            AppFilterTab.USER_UNKNOWN to regularApps.count { !it.isSystemApp },
            AppFilterTab.VR to regularApps.count { it.isVrApp },
            AppFilterTab.SYSTEM_PROCESSES to installedApps.count { it.isSystemProcess }
        )
    }

    val filteredApps = remember(installedApps, searchQuery, selectedFilter) {
        val query = searchQuery.trim().lowercase()
        installedApps.filter { app ->
            val matchesFilter = when (selectedFilter) {
                AppFilterTab.ALL -> !app.isSystemProcess
                AppFilterTab.USER_UNKNOWN -> !app.isSystemApp && !app.isSystemProcess
                AppFilterTab.VR -> app.isVrApp && !app.isSystemProcess
                AppFilterTab.SYSTEM_PROCESSES -> app.isSystemProcess
            }
            val matchesQuery = query.isEmpty() ||
                app.label.lowercase().contains(query) ||
                app.packageName.lowercase().contains(query)
            matchesFilter && matchesQuery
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
                .fillMaxWidth(0.92f)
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
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (targetFolderName != null) "${strings.pickerTitleForFolder} «$targetFolderName»" else strings.pickerTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = PretairColors.TextPrimary
                        )
                        Text(
                            text = if (targetFolderName != null) strings.pickerSubForFolder else strings.pickerSub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PretairColors.TextSecondary
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(PretairColors.SurfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = PretairColors.TextPrimary
                        )
                    }
                }

                // Search & Filter chips
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PretairColors.SurfaceElevated)
                        .padding(start = 22.dp, end = 22.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                strings.pickerSearch,
                                color = PretairColors.TextMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = PretairColors.TextSecondary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Очистить",
                                        tint = PretairColors.TextSecondary
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PretairColors.Accent,
                            unfocusedBorderColor = PretairColors.Border,
                            focusedTextColor = PretairColors.TextPrimary,
                            unfocusedTextColor = PretairColors.TextPrimary,
                            cursorColor = PretairColors.Accent,
                            focusedContainerColor = PretairColors.Surface,
                            unfocusedContainerColor = PretairColors.Surface
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        visibleTabs.forEach { tab ->
                            val tabLabel = when (tab) {
                                AppFilterTab.ALL -> strings.all
                                AppFilterTab.USER_UNKNOWN -> strings.tabUserUnknown
                                AppFilterTab.VR -> "VR"
                                AppFilterTab.SYSTEM_PROCESSES -> strings.tabSysProcs
                            }
                            FilterPillChip(
                                label = tabLabel,
                                count = counts[tab] ?: 0,
                                selected = selectedFilter == tab,
                                onClick = { selectedFilter = tab }
                            )
                        }
                    }
                }

                HorizontalDivider(color = PretairColors.BorderSubtle)

                // Apps grid
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.nothingFound,
                            style = MaterialTheme.typography.titleMedium,
                            color = PretairColors.TextSecondary
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 310.dp),
                        contentPadding = PaddingValues(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            val isChecked = app.packageName in selectedPackages
                            AppPickerRow(
                                app = app,
                                isChecked = isChecked,
                                getCachedIcon = getCachedIcon,
                                loadIcon = loadIcon,
                                onToggle = {
                                    selectedPackages = if (isChecked) {
                                        selectedPackages - app.packageName
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = PretairColors.BorderSubtle)

                // Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PretairColors.SurfaceElevated)
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.selectedCount}: ${selectedPackages.size}",
                        style = MaterialTheme.typography.titleMedium,
                        color = PretairColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )

                    val nonSystemPackages = remember(installedApps) {
                        installedApps
                            .filter { !it.isSystemApp && !it.isSystemProcess }
                            .map { it.packageName }
                            .toSet()
                    }
                    if (nonSystemPackages.isNotEmpty()) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = { selectedPackages = selectedPackages + nonSystemPackages },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(
                                text = "${strings.addAll} (${nonSystemPackages.size})",
                                color = appearance.accentBright,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.cancel, color = PretairColors.TextSecondary)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = { onConfirm(selectedPackages) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = appearance.accent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.done, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPillChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg by animateColorAsState(
        targetValue = when {
            selected -> appearance.accentSoft
            isHovered -> appearance.tonalSurfaceHover
            else -> appearance.tonalSurface
        },
        animationSpec = tween(130),
        label = "chipBg"
    )
    val border by animateColorAsState(
        targetValue = when {
            selected -> appearance.accent
            isHovered -> appearance.tonalBorder
            else -> PretairColors.BorderSubtle
        },
        animationSpec = tween(130),
        label = "chipBorder"
    )

    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.5.dp, border, RoundedCornerShape(14.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) appearance.accentBright else PretairColors.TextPrimary
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (selected) appearance.accent.copy(alpha = 0.25f)
                    else PretairColors.SurfaceVariant
                )
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) appearance.accentBright else PretairColors.TextSecondary
            )
        }
    }
}

@Composable
private fun AppPickerRow(
    app: InstalledApp,
    isChecked: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onToggle: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg by animateColorAsState(
        targetValue = when {
            isChecked -> appearance.accentSoft
            isHovered -> appearance.tonalSurfaceHover
            else -> appearance.tonalSurface
        },
        animationSpec = tween(130),
        label = "pickerRowBg"
    )
    val border by animateColorAsState(
        targetValue = when {
            isChecked || isHovered -> appearance.accent
            else -> appearance.tonalBorder
        },
        animationSpec = tween(130),
        label = "pickerRowBorder"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(if (isChecked || isHovered) 1.5.dp else 1.dp, border, RoundedCornerShape(16.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconImage(
            packageName = app.packageName,
            label = app.label,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            size = 46.dp,
            cornerRadius = 12.dp
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = PretairColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (app.isVrApp) {
                    SmallTag(text = "VR", bg = PretairColors.VrBadgeSoft, fg = PretairColors.VrBadge)
                }
                if (app.isSystemApp) {
                    SmallTag(text = "SYS", bg = PretairColors.SurfaceVariant, fg = PretairColors.TextMuted)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = PretairColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Checkbox(
            checked = isChecked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = appearance.accent,
                uncheckedColor = PretairColors.TextMuted,
                checkmarkColor = Color.White
            )
        )
    }
}

@Composable
private fun SmallTag(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 1.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = fg)
    }
}
