package com.pretair.launcher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pretair.launcher.data.Folder
import com.pretair.launcher.data.InstalledApp
import com.pretair.launcher.data.PinnedApp
import com.pretair.launcher.system.MetaStoreAppUpdate
import com.pretair.launcher.ui.theme.LocalPretairAppearance
import com.pretair.launcher.ui.theme.PretairColors
import com.pretair.launcher.ui.theme.pretairSurface

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderTile(
    folder: Folder,
    appsInFolder: List<PinnedApp>,
    resolveLabel: (PinnedApp) -> String,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    useBannerHeight: Boolean = false,
    isEditMode: Boolean = false,
    onEnterEditMode: (() -> Unit)? = null,
    canMoveLeft: Boolean = false,
    canMoveRight: Boolean = false,
    onMoveLeft: (() -> Unit)? = null,
    onMoveRight: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val appearance = LocalPretairAppearance.current
    val uiScale = appearance.uiScale
    val iconScale = appearance.iconScale

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = when {
            isEditMode -> 0.97f
            isHovered -> 1.035f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "folderTileScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isEditMode || isHovered || menuExpanded) 2.dp else 1.dp,
        animationSpec = tween(150),
        label = "folderTileBorderWidth"
    )

    val tileShape = RoundedCornerShape((22f * uiScale).dp)
    val maxTileHeightBonus = ((iconScale - 1.0f).coerceAtLeast(0f) * 32f)
    val tileHeight = if (useBannerHeight) {
        (148f * uiScale).dp
    } else {
        ((174f + maxTileHeightBonus) * uiScale).dp
    }
    val previewBoxSize = (70f * iconScale).coerceIn(52f, 94f).times(uiScale).dp
    val miniSlotSize = ((previewBoxSize - (16f * uiScale).dp) / 2f).coerceAtLeast(18.dp)
    val previewApps = remember(appsInFolder) { appsInFolder.take(4) }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .fillMaxWidth()
            .height(tileHeight)
            .pretairSurface(
                appearance = appearance,
                shape = tileShape,
                isHovered = isEditMode || isHovered || menuExpanded,
                isAccentTinted = true,
                useHazeBackdrop = true,
                borderWidth = borderWidth
            )
            .hoverable(interactionSource = interactionSource)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { if (!isEditMode) onOpen() },
                onLongClick = {
                    if (onEnterEditMode != null) onEnterEditMode()
                    else menuExpanded = true
                }
            )
    ) {
        // Count badge
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(appearance.accentSoft)
                .border(1.dp, appearance.accent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = appsInFolder.size.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = appearance.accentBright
            )
        }

        // Options menu button
        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            val menuBtnInteraction = remember { MutableInteractionSource() }
            val menuBtnHovered by menuBtnInteraction.collectIsHoveredAsState()

            IconButton(
                onClick = { menuExpanded = true },
                interactionSource = menuBtnInteraction,
                modifier = Modifier
                    .size(48.dp)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(
                        if (menuBtnHovered || menuExpanded) Color.White.copy(alpha = 0.12f)
                        else Color.Transparent
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Опции папки",
                    tint = if (isHovered || menuBtnHovered || menuExpanded) {
                        PretairColors.TextPrimary
                    } else {
                        PretairColors.TextSecondary.copy(alpha = 0.7f)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = appearance.tonalSurfaceElevated
            ) {
                if (canMoveLeft && onMoveLeft != null) {
                    DropdownMenuItem(
                        text = { Text("Сдвинуть влево", color = PretairColors.TextPrimary) },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = PretairColors.TextSecondary)
                        },
                        onClick = {
                            menuExpanded = false
                            onMoveLeft()
                        }
                    )
                }
                if (canMoveRight && onMoveRight != null) {
                    DropdownMenuItem(
                        text = { Text("Сдвинуть вправо", color = PretairColors.TextPrimary) },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = PretairColors.TextSecondary)
                        },
                        onClick = {
                            menuExpanded = false
                            onMoveRight()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Переименовать", color = PretairColors.TextPrimary) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = appearance.accent
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Удалить папку", color = PretairColors.Danger) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = PretairColors.Danger
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = (14f * uiScale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // 2x2 mini icon preview box
            Box(
                modifier = Modifier
                    .size(previewBoxSize)
                    .clip(RoundedCornerShape((18f * uiScale).dp))
                    .background(
                        if (appearance.isLiquidGlass) Color.Black.copy(alpha = 0.25f)
                        else appearance.tonalSurfaceElevated
                    )
                    .border(
                        width = 1.dp,
                        color = if (appearance.isLiquidGlass) Color.White.copy(alpha = 0.22f)
                        else appearance.accent.copy(alpha = 0.35f),
                        shape = RoundedCornerShape((18f * uiScale).dp)
                    )
                    .padding((6f * uiScale).dp),
                contentAlignment = Alignment.Center
            ) {
                if (previewApps.isEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = appearance.accent,
                        modifier = Modifier.size((32f * uiScale).dp)
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            MiniPreviewSlot(previewApps.getOrNull(0), miniSlotSize, resolveLabel, getCachedIcon, loadIcon)
                            MiniPreviewSlot(previewApps.getOrNull(1), miniSlotSize, resolveLabel, getCachedIcon, loadIcon)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            MiniPreviewSlot(previewApps.getOrNull(2), miniSlotSize, resolveLabel, getCachedIcon, loadIcon)
                            MiniPreviewSlot(previewApps.getOrNull(3), miniSlotSize, resolveLabel, getCachedIcon, loadIcon)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height((11f * uiScale).dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (14f * uiScale).coerceIn(12f, 18f).sp
                ),
                color = PretairColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        if (isEditMode && (onMoveLeft != null || onMoveRight != null)) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onMoveLeft?.invoke() },
                    enabled = canMoveLeft,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (canMoveLeft) appearance.accent else Color.White.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Сдвинуть влево",
                        tint = if (canMoveLeft) Color.White else PretairColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { onMoveRight?.invoke() },
                    enabled = canMoveRight,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (canMoveRight) appearance.accent else Color.White.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Сдвинуть вправо",
                        tint = if (canMoveRight) Color.White else PretairColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPreviewSlot(
    app: PinnedApp?,
    slotSize: Dp,
    resolveLabel: (PinnedApp) -> String,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?
) {
    if (app == null) {
        Box(
            modifier = Modifier
                .size(slotSize)
                .clip(RoundedCornerShape(7.dp))
                .background(Color.White.copy(alpha = 0.07f))
        )
    } else {
        AppIconImage(
            packageName = app.packageName,
            label = resolveLabel(app),
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            size = slotSize,
            cornerRadius = 7.dp
        )
    }
}

@Composable
fun FolderContentDialog(
    folder: Folder,
    appsInFolder: List<PinnedApp>,
    installedAppsMap: Map<String, InstalledApp>,
    metaStoreUpdates: Map<String, MetaStoreAppUpdate>,
    resolveLabel: (PinnedApp) -> String,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onAddAppsToFolder: () -> Unit,
    onRenameFolder: () -> Unit,
    onDeleteFolder: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenMetaStoreUpdate: (String) -> Unit,
    onMoveApp: (PinnedApp) -> Unit,
    onRemoveAppFromFolder: (PinnedApp) -> Unit,
    onRenameApp: (PinnedApp) -> Unit,
    onUnpinApp: (PinnedApp) -> Unit,
    useBannerCards: Boolean = false,
    onMoveAppOrder: (String, Int) -> Unit = { _, _ -> },
    onChangeAppCustomIcon: (PinnedApp) -> Unit = {},
    onResetAppCustomIcon: (PinnedApp) -> Unit = {}
) {
    val appearance = LocalPretairAppearance.current
    var isEditMode by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(28.dp),
            color = appearance.tonalBackground,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, appearance.tonalBorder, RoundedCornerShape(28.dp))
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(appearance.tonalSurfaceElevated)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = appearance.tonalSurfaceHover,
                            contentColor = PretairColors.TextPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Назад", style = MaterialTheme.typography.labelLarge)
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = appearance.accent,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = PretairColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${appsInFolder.size} прил.",
                            style = MaterialTheme.typography.labelMedium,
                            color = PretairColors.TextSecondary
                        )
                    }

                    if (isEditMode) {
                        Button(
                            onClick = { isEditMode = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PretairColors.Success,
                                contentColor = Color(0xFF062318)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Готово", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                        }
                    } else {
                        Button(
                            onClick = onAddAppsToFolder,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = appearance.accent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Добавить", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    var folderMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { folderMenuExpanded = true },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(appearance.tonalSurfaceHover)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Опции папки",
                                tint = PretairColors.TextPrimary
                            )
                        }

                        DropdownMenu(
                            expanded = folderMenuExpanded,
                            onDismissRequest = { folderMenuExpanded = false },
                            containerColor = appearance.tonalSurfaceElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Переименовать папку", color = PretairColors.TextPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Edit, null, tint = appearance.accent)
                                },
                                onClick = {
                                    folderMenuExpanded = false
                                    onRenameFolder()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить папку", color = PretairColors.Danger) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.DeleteOutline, null, tint = PretairColors.Danger)
                                },
                                onClick = {
                                    folderMenuExpanded = false
                                    onDeleteFolder()
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = PretairColors.BorderSubtle)

                if (appsInFolder.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = PretairColors.TextMuted,
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "В этой папке пока пусто",
                                style = MaterialTheme.typography.titleMedium,
                                color = PretairColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Добавьте приложения кнопкой выше или перенесите их с главного экрана",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PretairColors.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(
                            minSize = (if (useBannerCards) 230f else 148f).times(appearance.uiScale).dp
                        ),
                        contentPadding = PaddingValues(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(appsInFolder, key = { _, item -> item.packageName }) { index, pinned ->
                            val installed = installedAppsMap[pinned.packageName]
                            AppTile(
                                packageName = pinned.packageName,
                                label = resolveLabel(pinned),
                                isVrApp = installed?.isVrApp == true,
                                isInFolder = true,
                                getCachedIcon = getCachedIcon,
                                loadIcon = loadIcon,
                                onLaunch = { onLaunchApp(pinned.packageName) },
                                onMoveToFolder = { onMoveApp(pinned) },
                                onRemoveFromFolder = { onRemoveAppFromFolder(pinned) },
                                onRename = { onRenameApp(pinned) },
                                onUnpin = { onUnpinApp(pinned) },
                                customIconPath = pinned.customIconPath,
                                useBannerCard = useBannerCards,
                                isEditMode = isEditMode,
                                onEnterEditMode = { isEditMode = !isEditMode },
                                canMoveLeft = index > 0,
                                canMoveRight = index < appsInFolder.lastIndex,
                                onMoveLeft = { onMoveAppOrder(pinned.packageName, -1) },
                                onMoveRight = { onMoveAppOrder(pinned.packageName, 1) },
                                onChangeCustomIcon = { onChangeAppCustomIcon(pinned) },
                                onResetCustomIcon = { onResetAppCustomIcon(pinned) },
                                metaStoreUpdate = metaStoreUpdates[pinned.packageName],
                                onOpenMetaStoreUpdate = onOpenMetaStoreUpdate,
                                useHazeBackdrop = false
                            )
                        }
                    }
                }
            }
        }
    }
}
