package com.pretair.launcher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pretair.launcher.system.MetaStoreAppUpdate
import com.pretair.launcher.ui.theme.LocalPretairAppearance
import com.pretair.launcher.ui.theme.PretairColors
import com.pretair.launcher.ui.theme.pretairSurface
import java.io.File

@Composable
fun AppIconImage(
    packageName: String,
    label: String,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    cornerRadius: Dp = 16.dp
) {
    var bitmap by remember(packageName) { mutableStateOf(getCachedIcon(packageName)) }

    LaunchedEffect(packageName) {
        if (bitmap == null) {
            bitmap = loadIcon(packageName)
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(PretairColors.SurfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = PretairColors.TextMuted,
                modifier = Modifier.size(size * 0.5f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    packageName: String,
    label: String,
    isVrApp: Boolean,
    isInFolder: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunch: () -> Unit,
    onMoveToFolder: () -> Unit,
    onRemoveFromFolder: () -> Unit,
    onRename: () -> Unit,
    onUnpin: () -> Unit,
    customIconPath: String? = null,
    useBannerCard: Boolean = false,
    isEditMode: Boolean = false,
    isSelectedForMove: Boolean = false,
    onSelectForMove: (() -> Unit)? = null,
    onEnterEditMode: (() -> Unit)? = null,
    canMoveLeft: Boolean = false,
    canMoveRight: Boolean = false,
    onMoveLeft: (() -> Unit)? = null,
    onMoveRight: (() -> Unit)? = null,
    onChangeCustomIcon: (() -> Unit)? = null,
    onResetCustomIcon: (() -> Unit)? = null,
    metaStoreUpdate: MetaStoreAppUpdate? = null,
    onOpenMetaStoreUpdate: ((String) -> Unit)? = null,
    useHazeBackdrop: Boolean = true,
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
            isSelectedForMove -> 1.03f
            isEditMode -> 0.97f
            isHovered -> 1.035f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "appTileScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelectedForMove || isEditMode || isHovered || menuExpanded) 2.dp else 1.dp,
        animationSpec = tween(150),
        label = "appTileBorderWidth"
    )

    val tileShape = RoundedCornerShape((22f * uiScale).dp)
    val maxTileHeightBonus = ((iconScale - 1.0f).coerceAtLeast(0f) * 32f)
    val tileHeight = if (useBannerCard) {
        (148f * uiScale).dp
    } else {
        ((174f + maxTileHeightBonus) * uiScale).dp
    }
    val iconSize = (70f * iconScale).coerceIn(52f, 94f).times(uiScale).dp
    val iconCorner = (iconSize * 0.25f).coerceIn(12.dp, 24.dp)
    val customIconFile = remember(customIconPath) {
        customIconPath?.let { File(it) }?.takeIf { it.exists() }
    }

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
                isHovered = isSelectedForMove || isEditMode || isHovered || menuExpanded,
                isAccentTinted = isSelectedForMove || isEditMode,
                useHazeBackdrop = useHazeBackdrop,
                borderWidth = borderWidth
            )
            .hoverable(interactionSource = interactionSource)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (isEditMode) {
                        onSelectForMove?.invoke()
                    } else {
                        onLaunch()
                    }
                },
                onLongClick = {
                    if (onEnterEditMode != null) {
                        onEnterEditMode()
                    } else {
                        menuExpanded = true
                    }
                }
            )
    ) {
        if (useBannerCard) {
            if (customIconFile != null) {
                AsyncImage(
                    model = customIconFile,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AppIconImage(
                        packageName = packageName,
                        label = label,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        size = (64f * uiScale).dp,
                        cornerRadius = (16f * uiScale).dp
                    )
                }
            }

            // Bottom gradient scrim + title for wide 16:9 banner card
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.15f),
                            0.48f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.84f)
                        )
                    )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (15f * uiScale).coerceIn(13f, 19f).sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = (14f * uiScale).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(contentAlignment = Alignment.Center) {
                    if (isHovered) {
                        Box(
                            modifier = Modifier
                                .size(iconSize + 14.dp)
                                .clip(RoundedCornerShape(iconCorner + 4.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            appearance.accent.copy(alpha = 0.32f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                    if (customIconFile != null) {
                        AsyncImage(
                            model = customIconFile,
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(iconSize)
                                .clip(RoundedCornerShape(iconCorner))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = if (appearance.isLiquidGlass) 0.24f else 0.10f),
                                    shape = RoundedCornerShape(iconCorner)
                                )
                        )
                    } else {
                        AppIconImage(
                            packageName = packageName,
                            label = label,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            size = iconSize,
                            cornerRadius = iconCorner,
                            modifier = Modifier.border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = if (appearance.isLiquidGlass) 0.24f else 0.10f),
                                shape = RoundedCornerShape(iconCorner)
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height((11f * uiScale).dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = (14f * uiScale).coerceIn(12f, 18f).sp
                    ),
                    color = PretairColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (isVrApp || metaStoreUpdate != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isVrApp) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(appearance.accentSoft)
                            .border(1.dp, appearance.accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "VR",
                            style = MaterialTheme.typography.labelSmall,
                            color = appearance.accentBright
                        )
                    }
                }
                if (metaStoreUpdate != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(PretairColors.SuccessSoft)
                            .border(1.dp, PretairColors.Success.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "ОБНОВА",
                            style = MaterialTheme.typography.labelSmall,
                            color = PretairColors.Success
                        )
                    }
                }
            }
        }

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
                    contentDescription = "Действия",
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
                if (metaStoreUpdate != null && onOpenMetaStoreUpdate != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Обновить в Meta Store (${metaStoreUpdate.latestVersionName})",
                                color = PretairColors.Success
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = PretairColors.Success
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenMetaStoreUpdate(metaStoreUpdate.storeAppId)
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Переместить в папку", color = PretairColors.TextPrimary) },
                    leadingIcon = {
                        Icon(
                            Icons.AutoMirrored.Rounded.DriveFileMove,
                            contentDescription = null,
                            tint = appearance.accent
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onMoveToFolder()
                    }
                )
                if (isInFolder) {
                    DropdownMenuItem(
                        text = { Text("Убрать из папки", color = PretairColors.TextPrimary) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.FolderOff,
                                contentDescription = null,
                                tint = PretairColors.TextSecondary
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRemoveFromFolder()
                        }
                    )
                }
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
                if (onChangeCustomIcon != null) {
                    DropdownMenuItem(
                        text = { Text("Сменить иконку / баннер", color = PretairColors.TextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Image, null, tint = appearance.accent)
                        },
                        onClick = {
                            menuExpanded = false
                            onChangeCustomIcon()
                        }
                    )
                }
                if (customIconFile != null && onResetCustomIcon != null) {
                    DropdownMenuItem(
                        text = { Text("Сбросить иконку", color = PretairColors.TextPrimary) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Restore, null, tint = PretairColors.TextSecondary)
                        },
                        onClick = {
                            menuExpanded = false
                            onResetCustomIcon()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Переименовать", color = PretairColors.TextPrimary) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = PretairColors.TextSecondary
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Убрать с главного экрана", color = PretairColors.Danger) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = PretairColors.Danger
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onUnpin()
                    }
                )
            }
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
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (canMoveLeft) appearance.accent else Color.White.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Сдвинуть влево",
                        tint = if (canMoveLeft) Color.White else PretairColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (onSelectForMove != null) {
                    IconButton(
                        onClick = onSelectForMove,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (isSelectedForMove) PretairColors.Success
                                else Color.White.copy(alpha = 0.16f)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                            contentDescription = "В папку",
                            tint = if (isSelectedForMove) Color(0xFF062318) else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { onMoveRight?.invoke() },
                    enabled = canMoveRight,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (canMoveRight) appearance.accent else Color.White.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Сдвинуть вправо",
                        tint = if (canMoveRight) Color.White else PretairColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
