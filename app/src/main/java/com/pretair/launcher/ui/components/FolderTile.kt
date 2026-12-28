package com.pretair.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import android.os.SystemClock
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
    storeIconVersions: Map<String, Int> = emptyMap(),
    onChangePreviewSize: (Int) -> Unit = {},
    onToggleLock: (() -> Unit)? = null,
    useBannerHeight: Boolean = false,
    isEditMode: Boolean = false,
    isDropTargetActive: Boolean = false,
    onDropSelectedApp: (() -> Unit)? = null,
    onEnterEditMode: (() -> Unit)? = null,
    canMoveLeft: Boolean = false,
    canMoveRight: Boolean = false,
    onMoveLeft: (() -> Unit)? = null,
    onMoveRight: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val appearance = LocalPretairAppearance.current
    val strings = com.pretair.launcher.ui.theme.LocalPretairStrings.current
    val uiScale = appearance.uiScale
    val iconScale = appearance.iconScale
    val cornerScale = appearance.cornerRadiusScale
    val gridSize = folder.previewGridSize.coerceIn(2, 4)

    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    val highlightDrop = isDropTargetActive && isHovered
    val scale by animateFloatAsState(
        targetValue = when {
            highlightDrop -> 1.07f
            isDropTargetActive -> 1.02f
            isEditMode -> 0.97f
            isHovered -> 1.035f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "folderTileScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (highlightDrop || isDropTargetActive || isEditMode || isHovered || menuExpanded) 2.dp else 1.dp,
        animationSpec = tween(150),
        label = "folderTileBorderWidth"
    )

    val tileShape = RoundedCornerShape((22f * uiScale * cornerScale).dp)
    val maxTileHeightBonus = ((iconScale - 1.0f).coerceAtLeast(0f) * 32f)
    val tileHeight = if (useBannerHeight) {
        (148f * uiScale).dp
    } else {
        ((174f + maxTileHeightBonus) * uiScale).dp
    }
    val previewBoxSize = (74f * iconScale).coerceIn(58f, 98f).times(uiScale).dp
    val innerPadding = when (gridSize) {
        2 -> 6.dp
        3 -> 5.dp
        else -> 4.dp
    }
    val gap = when (gridSize) {
        2 -> 4.dp
        3 -> 3.dp
        else -> 2.dp
    }
    val miniSlotSize = ((previewBoxSize - innerPadding * 2 - gap * (gridSize - 1)) / gridSize)
        .coerceAtLeast(10.dp)
    val slotCorner = when (gridSize) {
        2 -> 7.dp
        3 -> 5.dp
        else -> 3.dp
    }
    val previewApps = remember(appsInFolder, gridSize) { appsInFolder.take(gridSize * gridSize) }

    val dropBorderColor by animateColorAsState(
        targetValue = if (highlightDrop) PretairColors.Success else appearance.accent,
        animationSpec = tween(140),
        label = "dropBorder"
    )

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
                isHovered = isDropTargetActive || isEditMode || isHovered || menuExpanded,
                isAccentTinted = true,
                useHazeBackdrop = true,
                borderWidth = borderWidth
            )
            .then(
                if (isDropTargetActive) {
                    Modifier.border(
                        width = if (highlightDrop) 2.5.dp else 1.5.dp,
                        color = dropBorderColor,
                        shape = tileShape
                    )
                } else {
                    Modifier
                }
            )
            .hoverable(interactionSource = interactionSource)
            .then(
                if (!isEditMode || isDropTargetActive) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = {
                            when {
                                isDropTargetActive && onDropSelectedApp != null -> onDropSelectedApp()
                                !isEditMode -> onOpen()
                            }
                        },
                        onLongClick = {
                            if (!isEditMode) {
                                if (onEnterEditMode != null) onEnterEditMode()
                                else menuExpanded = true
                            }
                        }
                    )
                } else {
                    Modifier
                }
            )
    ) {
        // Count badge
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (appearance.isLiquidGlass) Color.White.copy(alpha = 0.14f)
                    else appearance.accentSoft
                )
                .border(
                    1.dp,
                    if (appearance.isLiquidGlass) Color.White.copy(alpha = 0.30f)
                    else appearance.accent.copy(alpha = 0.4f),
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = appsInFolder.size.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = if (appearance.isLiquidGlass) Color.White else appearance.accentBright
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
                        if (menuBtnHovered || menuExpanded) Color.White.copy(alpha = 0.14f)
                        else Color.Transparent
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = strings.folder,
                    tint = if (isHovered || menuBtnHovered || menuExpanded) {
                        PretairColors.TextPrimary
                    } else {
                        PretairColors.TextSecondary.copy(alpha = 0.72f)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = appearance.tonalSurfaceElevated
            ) {
                listOf(2, 3, 4).forEach { sizeOption ->
                    val selected = gridSize == sizeOption
                    DropdownMenuItem(
                        text = {
                            Text(
                                "${strings.previewLabel}: ${sizeOption}×${sizeOption}",
                                color = if (selected) appearance.accentBright else PretairColors.TextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (selected) Icons.Rounded.Check else Icons.Rounded.GridView,
                                contentDescription = null,
                                tint = if (selected) appearance.accent else PretairColors.TextSecondary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onChangePreviewSize(sizeOption)
                        }
                    )
                }
                HorizontalDivider(color = PretairColors.BorderSubtle)
                if (onToggleLock != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (folder.isLocked) strings.unlockFolder else strings.lockFolder,
                                color = if (folder.isLocked) PretairColors.Warning else PretairColors.TextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                if (folder.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (folder.isLocked) PretairColors.Warning else appearance.accent
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleLock()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(strings.rename, color = PretairColors.TextPrimary) },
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
                    text = { Text(strings.deleteFolderMenu, color = PretairColors.Danger) },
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

            // Liquid Glass / Material 3 preview container (2x2 / 3x3 / 4x4)
            val boxShape = RoundedCornerShape((20f * uiScale).dp)
            Box(
                modifier = Modifier
                    .size(previewBoxSize)
                    .clip(boxShape)
                    .then(
                        if (appearance.isLiquidGlass) {
                            Modifier
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.22f),
                                            appearance.accent.copy(alpha = 0.14f),
                                            Color.Black.copy(alpha = 0.22f)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.4.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.55f),
                                            Color.White.copy(alpha = 0.10f),
                                            appearance.accentBright.copy(alpha = 0.45f)
                                        )
                                    ),
                                    shape = boxShape
                                )
                        } else {
                            Modifier
                                .background(appearance.tonalSurfaceElevated)
                                .border(
                                    width = 1.dp,
                                    color = appearance.accent.copy(alpha = 0.35f),
                                    shape = boxShape
                                )
                        }
                    )
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                if (folder.isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = PretairColors.Warning,
                        modifier = Modifier.size((32f * uiScale).dp)
                    )
                } else if (previewApps.isEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = if (appearance.isLiquidGlass) Color.White.copy(alpha = 0.9f) else appearance.accent,
                        modifier = Modifier.size((34f * uiScale).dp)
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(gap),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (row in 0 until gridSize) {
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                for (col in 0 until gridSize) {
                                    val idx = row * gridSize + col
                                    MiniPreviewSlot(
                                        app = previewApps.getOrNull(idx),
                                        slotSize = miniSlotSize,
                                        cornerRadius = slotCorner,
                                        resolveLabel = resolveLabel,
                                        getCachedIcon = getCachedIcon,
                                        loadIcon = loadIcon,
                                        iconVersion = storeIconVersions[previewApps.getOrNull(idx)?.packageName] ?: 0
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height((11f * uiScale).dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = (MaterialTheme.typography.labelLarge.fontSize.value * uiScale)
                        .coerceIn(11f, 18f).sp
                ),
                color = PretairColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        // Drop target overlay when moving an app into a folder in edit mode
        if (isDropTargetActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        if (highlightDrop) PretairColors.Success.copy(alpha = 0.90f)
                        else appearance.accent.copy(alpha = 0.78f)
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                        contentDescription = null,
                        tint = if (highlightDrop) Color(0xFF062318) else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (highlightDrop) {
                            if (strings.isEnglish) "Drop here" else "Перенести сюда"
                        } else {
                            if (strings.isEnglish) "To folder" else "В эту папку"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (highlightDrop) Color(0xFF062318) else Color.White
                    )
                }
            }
        } else if (isEditMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragIndicator,
                    contentDescription = "Перетащите для перемещения",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniPreviewSlot(
    app: PinnedApp?,
    slotSize: Dp,
    cornerRadius: Dp,
    resolveLabel: (PinnedApp) -> String,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    iconVersion: Int = 0
) {
    if (app == null) {
        Box(
            modifier = Modifier
                .size(slotSize)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Color.White.copy(alpha = 0.08f))
        )
    } else {
        AppIconImage(
            packageName = app.packageName,
            label = resolveLabel(app),
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            size = slotSize,
            cornerRadius = cornerRadius,
            iconVersion = iconVersion
        )
    }
}

@Composable
fun FolderContentDialog(
    folder: Folder,
    appsInFolder: List<PinnedApp>,
    installedAppsMap: Map<String, InstalledApp>,
    metaStoreUpdates: Map<String, MetaStoreAppUpdate>,
    storeIconVersions: Map<String, Int> = emptyMap(),
    dockPackages: List<String> = emptyList(),
    onToggleDock: (String) -> Unit = {},
    resolveLabel: (PinnedApp) -> String,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onAddAppsToFolder: () -> Unit,
    onRenameFolder: () -> Unit,
    onChangePreviewSize: (Int) -> Unit = {},
    onDeleteFolder: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenMetaStoreUpdate: (String) -> Unit,
    onMoveApp: (PinnedApp) -> Unit,
    onRemoveAppFromFolder: (PinnedApp) -> Unit,
    onRenameApp: (PinnedApp) -> Unit,
    onUnpinApp: (PinnedApp) -> Unit,
    useBannerCards: Boolean = false,
    onMoveAppToIndex: (String, Int) -> Unit = { _, _ -> },
    onSaveFolderAppsOrder: ((List<String>) -> Unit)? = null,
    onChangeAppCustomIcon: (PinnedApp) -> Unit = {},
    onResetAppCustomIcon: (PinnedApp) -> Unit = {}
) {
    val appearance = LocalPretairAppearance.current
    val strings = com.pretair.launcher.ui.theme.LocalPretairStrings.current
    var isEditMode by remember { mutableStateOf(false) }
    val itemBounds = remember { mutableStateMapOf<String, Rect>() }
    var draggingPkg by remember { mutableStateOf<String?>(null) }
    var dragGrabOffset by remember { mutableStateOf(Offset.Zero) }
    var dragPointerInRoot by remember { mutableStateOf(Offset.Zero) }
    var dragGhostSize by remember { mutableStateOf(Size.Zero) }
    var lastSwapElapsedMs by remember { mutableStateOf(0L) }

    var workingApps by remember { mutableStateOf(appsInFolder) }
    LaunchedEffect(appsInFolder, draggingPkg) {
        if (draggingPkg == null) workingApps = appsInFolder
    }

    val jiggleTransition = rememberInfiniteTransition(label = "folderEditJiggle")
    val jiggleBase by jiggleTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 155, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "folderJiggleBase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(80f)
            .background(Color.Black.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(28.dp),
            color = if (appearance.isLiquidGlass) Color.Transparent else appearance.tonalBackground,
            tonalElevation = 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pretairSurface(
                        appearance = appearance,
                        shape = RoundedCornerShape(28.dp),
                        isHovered = false,
                        isAccentTinted = false,
                        useHazeBackdrop = true,
                        borderWidth = 1.dp
                    )
            ) {
            Column(
                modifier = Modifier.fillMaxSize()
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
                            contentDescription = strings.back,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.back, style = MaterialTheme.typography.labelLarge)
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
                            text = "${workingApps.size} ${strings.appsShort} · ${strings.previewLabel} ${folder.previewGridSize}×${folder.previewGridSize}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PretairColors.TextSecondary
                        )
                    }

                    if (isEditMode) {
                        Button(
                            onClick = {
                                if (draggingPkg != null && onSaveFolderAppsOrder != null) {
                                    onSaveFolderAppsOrder(workingApps.map { it.packageName })
                                }
                                draggingPkg = null
                                isEditMode = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PretairColors.Success,
                                contentColor = Color(0xFF062318)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.done, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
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
                            Text(strings.add, style = MaterialTheme.typography.labelLarge)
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
                                contentDescription = strings.folder,
                                tint = PretairColors.TextPrimary
                            )
                        }

                        DropdownMenu(
                            expanded = folderMenuExpanded,
                            onDismissRequest = { folderMenuExpanded = false },
                            containerColor = appearance.tonalSurfaceElevated
                        ) {
                            listOf(2, 3, 4).forEach { sizeOption ->
                                val selected = folder.previewGridSize == sizeOption
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${strings.previewLabel}: ${sizeOption}×${sizeOption}",
                                            color = if (selected) appearance.accentBright else PretairColors.TextPrimary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (selected) Icons.Rounded.Check else Icons.Rounded.GridView,
                                            contentDescription = null,
                                            tint = if (selected) appearance.accent else PretairColors.TextSecondary
                                        )
                                    },
                                    onClick = {
                                        folderMenuExpanded = false
                                        onChangePreviewSize(sizeOption)
                                    }
                                )
                            }
                            HorizontalDivider(color = PretairColors.BorderSubtle)
                            DropdownMenuItem(
                                text = { Text(strings.renameFolderTitle, color = PretairColors.TextPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Edit, null, tint = appearance.accent)
                                },
                                onClick = {
                                    folderMenuExpanded = false
                                    onRenameFolder()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.deleteFolderMenu, color = PretairColors.Danger) },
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

                if (workingApps.isEmpty()) {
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
                                text = strings.folderEmptyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = PretairColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.folderEmptySub,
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
                        itemsIndexed(workingApps, key = { _, item -> item.packageName }) { index, pinned ->
                            val installed = installedAppsMap[pinned.packageName]
                            val isDragging = draggingPkg == pinned.packageName
                            val phaseSign = if (index % 2 == 0) 1f else -1f
                            val phaseScale = 1.0f + ((index % 3) * 0.15f)
                            val jiggleDeg = if (isEditMode && !isDragging) jiggleBase * 1.4f * phaseSign * phaseScale else 0f

                            val dragModifier = Modifier
                                .animateItem(
                                    fadeInSpec = null,
                                    fadeOutSpec = null,
                                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                )
                                .onGloballyPositioned { coords ->
                                    itemBounds[pinned.packageName] = coords.boundsInRoot()
                                }
                                .graphicsLayer {
                                    rotationZ = jiggleDeg
                                    alpha = if (isDragging) 0f else 1f
                                }
                                .pointerInput(isEditMode, pinned.packageName) {
                                    if (!isEditMode) return@pointerInput
                                    detectDragGestures(
                                        onDragStart = { localOffset ->
                                            val startRect = itemBounds[pinned.packageName] ?: return@detectDragGestures
                                            draggingPkg = pinned.packageName
                                            dragGrabOffset = localOffset
                                            dragGhostSize = startRect.size
                                            dragPointerInRoot = startRect.topLeft + localOffset
                                            lastSwapElapsedMs = 0L
                                        },
                                        onDragEnd = {
                                            if (onSaveFolderAppsOrder != null) {
                                                onSaveFolderAppsOrder(workingApps.map { it.packageName })
                                            }
                                            draggingPkg = null
                                        },
                                        onDragCancel = {
                                            if (onSaveFolderAppsOrder != null) {
                                                onSaveFolderAppsOrder(workingApps.map { it.packageName })
                                            }
                                            draggingPkg = null
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            if (draggingPkg != pinned.packageName) return@detectDragGestures
                                            dragPointerInRoot += amount
                                            val now = SystemClock.elapsedRealtime()
                                            if (now - lastSwapElapsedMs < 130L) return@detectDragGestures

                                            val list = workingApps
                                            val fromIdx = list.indexOfFirst { it.packageName == pinned.packageName }
                                            if (fromIdx < 0) return@detectDragGestures

                                            val bestIdx = list.indices.minByOrNull { idx ->
                                                val r = itemBounds[list[idx].packageName]
                                                if (r == null) Float.MAX_VALUE
                                                else {
                                                    val dx = dragPointerInRoot.x - r.center.x
                                                    val dy = dragPointerInRoot.y - r.center.y
                                                    dx * dx + dy * dy
                                                }
                                            } ?: fromIdx

                                            if (bestIdx != fromIdx) {
                                                lastSwapElapsedMs = now
                                                val mutable = list.toMutableList()
                                                val moved = mutable.removeAt(fromIdx)
                                                mutable.add(bestIdx, moved)
                                                workingApps = mutable
                                                if (onSaveFolderAppsOrder == null) {
                                                    onMoveAppToIndex(pinned.packageName, bestIdx)
                                                }
                                            }
                                        }
                                    )
                                }

                            Box(
                                modifier = if (isDragging) {
                                    Modifier
                                        .fillMaxWidth()
                                        .height((if (useBannerCards) 148f else 174f).times(appearance.uiScale).dp)
                                        .clip(RoundedCornerShape((22f * appearance.uiScale * appearance.cornerRadiusScale).dp))
                                        .border(
                                            width = 1.5.dp,
                                            color = appearance.accent.copy(alpha = 0.45f),
                                            shape = RoundedCornerShape((22f * appearance.uiScale * appearance.cornerRadiusScale).dp)
                                        )
                                        .background(appearance.accent.copy(alpha = 0.08f))
                                } else {
                                    Modifier
                                }
                            ) {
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
                                    onEnterEditMode = { isEditMode = true },
                                    onChangeCustomIcon = { onChangeAppCustomIcon(pinned) },
                                    onResetCustomIcon = { onResetAppCustomIcon(pinned) },
                                    metaStoreUpdate = metaStoreUpdates[pinned.packageName],
                                    onOpenMetaStoreUpdate = onOpenMetaStoreUpdate,
                                    isInDock = pinned.packageName in dockPackages,
                                    onToggleDock = { onToggleDock(pinned.packageName) },
                                    iconVersion = storeIconVersions[pinned.packageName] ?: 0,
                                    useHazeBackdrop = true,
                                    modifier = dragModifier
                                )
                            }
                        }
                    }
                }
            }

            // Floating ghost overlay inside FolderContentDialog
            val activePkg = draggingPkg
            if (activePkg != null && dragGhostSize.width > 0f && dragGhostSize.height > 0f) {
                val pinned = workingApps.firstOrNull { it.packageName == activePkg }
                if (pinned != null) {
                    var dialogOrigin by remember { mutableStateOf(Offset.Zero) }
                    val density = LocalDensity.current
                    val ghostW = with(density) { dragGhostSize.width.toDp() }
                    val ghostH = with(density) { dragGhostSize.height.toDp() }
                    val topLeftInDialog = (dragPointerInRoot - dragGrabOffset) - dialogOrigin
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { dialogOrigin = it.boundsInRoot().topLeft }
                            .zIndex(40f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(ghostW, ghostH)
                                .graphicsLayer {
                                    translationX = topLeftInDialog.x
                                    translationY = topLeftInDialog.y
                                    scaleX = 1.08f
                                    scaleY = 1.08f
                                    shadowElevation = 28f
                                    shape = RoundedCornerShape((22f * appearance.uiScale * appearance.cornerRadiusScale).dp)
                                    clip = true
                                }
                        ) {
                            AppTile(
                                packageName = pinned.packageName,
                                label = resolveLabel(pinned),
                                isVrApp = installedAppsMap[pinned.packageName]?.isVrApp == true,
                                isInFolder = true,
                                getCachedIcon = getCachedIcon,
                                loadIcon = loadIcon,
                                onLaunch = {},
                                onMoveToFolder = {},
                                onRemoveFromFolder = {},
                                onRename = {},
                                onUnpin = {},
                                customIconPath = pinned.customIconPath,
                                useBannerCard = useBannerCards,
                                isEditMode = false,
                                iconVersion = storeIconVersions[pinned.packageName] ?: 0,
                                useHazeBackdrop = false
                            )
                        }
                    }
                }
            }
            }
        }
    }
}
