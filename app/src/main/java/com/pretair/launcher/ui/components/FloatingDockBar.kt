package com.pretair.launcher.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pretair.launcher.data.InstalledApp
import com.pretair.launcher.ui.theme.LocalPretairAppearance
import com.pretair.launcher.ui.theme.pretairSurface

@Composable
fun FloatingDockBar(
    dockApps: List<InstalledApp>,
    isEditMode: Boolean = false,
    jiggleBase: Float = 0f,
    storeIconVersions: Map<String, Int>,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (String) -> Unit,
    onSaveDockOrder: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val appearance = LocalPretairAppearance.current
    val shape = RoundedCornerShape((24f * appearance.cornerRadiusScale).dp)
    val density = LocalDensity.current
    val iconSizeDp = 52.dp
    val gapDp = 14.dp
    val iconSizePx = with(density) { iconSizeDp.toPx() }
    val slotPitchPx = with(density) { (iconSizeDp + gapDp).toPx() }

    var workingDock by remember { mutableStateOf(dockApps) }
    var draggingPkg by remember { mutableStateOf<String?>(null) }
    var dragGrabOffset by remember { mutableStateOf(Offset.Zero) }
    var dragPointerInBar by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(dockApps, draggingPkg) {
        if (draggingPkg == null) workingDock = dockApps
    }

    val totalWidthDp = if (workingDock.isEmpty()) 0.dp else {
        iconSizeDp * workingDock.size + gapDp * (workingDock.size - 1)
    }

    Box(modifier = modifier) {
        // Dock surface + mathematically slotted icons (zero layout/bounds feedback loop)
        Box(
            modifier = Modifier
                .pretairSurface(
                    appearance = appearance,
                    shape = shape,
                    isHovered = isEditMode,
                    isAccentTinted = true,
                    useHazeBackdrop = true,
                    borderWidth = if (isEditMode) 1.5.dp else 1.2.dp
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .width(totalWidthDp)
                .height(iconSizeDp)
                .pointerInput(isEditMode) {
                    if (!isEditMode) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val list = workingDock
                        if (list.isEmpty()) return@awaitEachGesture

                        // Exact slot hit-test inside stationary dock container (instant grab, zero touchSlop)
                        val hitIdx = (down.position.x / slotPitchPx).toInt().coerceIn(0, list.lastIndex)
                        val slotStartX = hitIdx * slotPitchPx
                        val grabbedApp = list[hitIdx]
                        draggingPkg = grabbedApp.packageName
                        dragGrabOffset = Offset(
                            x = (down.position.x - slotStartX).coerceIn(0f, iconSizePx),
                            y = down.position.y.coerceIn(0f, iconSizePx)
                        )
                        dragPointerInBar = down.position
                        down.consume()

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                dragPointerInBar = change.position

                                val currentList = workingDock
                                val fromIdx = currentList.indexOfFirst { it.packageName == grabbedApp.packageName }
                                if (fromIdx >= 0) {
                                    val draggedCenterX = dragPointerInBar.x - dragGrabOffset.x + iconSizePx * 0.5f
                                    val bestIdx = (draggedCenterX / slotPitchPx).toInt().coerceIn(0, currentList.lastIndex)
                                    if (bestIdx != fromIdx) {
                                        val mutable = currentList.toMutableList()
                                        val moved = mutable.removeAt(fromIdx)
                                        mutable.add(bestIdx, moved)
                                        workingDock = mutable
                                    }
                                }
                            }
                        } finally {
                            onSaveDockOrder(workingDock.map { it.packageName })
                            draggingPkg = null
                        }
                    }
                }
        ) {
            workingDock.forEachIndexed { index, app ->
                key(app.packageName) {
                    val interactionSource = remember { MutableInteractionSource() }
                    val isHovered by interactionSource.collectIsHoveredAsState()
                    val isDragging = draggingPkg == app.packageName
                    val phaseSign = if (index % 2 == 0) 1f else -1f
                    val jiggleDeg = if (isEditMode && !isDragging) jiggleBase * 2.1f * phaseSign else 0f

                    val animatedSlotX by animateFloatAsState(
                        targetValue = index * slotPitchPx,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "dockSlotX_${app.packageName}"
                    )

                    if (isDragging) {
                        Box(
                            modifier = Modifier
                                .size(iconSizeDp)
                                .graphicsLayer {
                                    translationX = animatedSlotX
                                }
                                .clip(RoundedCornerShape((14f * appearance.cornerRadiusScale).dp))
                                .border(
                                    width = 1.5.dp,
                                    color = appearance.accent.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape((14f * appearance.cornerRadiusScale).dp)
                                )
                                .background(appearance.accent.copy(alpha = 0.12f))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(iconSizeDp)
                            .graphicsLayer {
                                translationX = animatedSlotX
                                rotationZ = jiggleDeg
                                alpha = if (isDragging) 0f else 1f
                                val s = if (isHovered && !isEditMode) 1.15f else 1f
                                scaleX = s
                                scaleY = s
                            }
                            .hoverable(interactionSource)
                            .then(
                                if (!isEditMode) {
                                    Modifier.clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) { onLaunchApp(app.packageName) }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        AppIconImage(
                            packageName = app.packageName,
                            label = app.label,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            size = iconSizeDp,
                            cornerRadius = (14f * appearance.cornerRadiusScale).dp,
                            iconVersion = storeIconVersions[app.packageName] ?: 0
                        )
                    }
                }
            }
        }

        // Floating Ghost Copy rendered ABOVE the entire dock
        val activePkg = draggingPkg
        if (activePkg != null) {
            val activeApp = workingDock.firstOrNull { it.packageName == activePkg }
            if (activeApp != null) {
                val padStartPx = with(density) { 16.dp.toPx() }
                val padTopPx = with(density) { 10.dp.toPx() }
                val ghostTopLeft = Offset(
                    x = padStartPx + dragPointerInBar.x - dragGrabOffset.x,
                    y = padTopPx + dragPointerInBar.y - dragGrabOffset.y
                )
                Box(
                    modifier = Modifier
                        .zIndex(40f)
                        .size(iconSizeDp)
                        .graphicsLayer {
                            translationX = ghostTopLeft.x
                            translationY = ghostTopLeft.y
                            scaleX = 1.16f
                            scaleY = 1.16f
                            shadowElevation = 24f
                            this.shape = RoundedCornerShape((14f * appearance.cornerRadiusScale).dp)
                            clip = true
                        }
                ) {
                    AppIconImage(
                        packageName = activeApp.packageName,
                        label = activeApp.label,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        size = iconSizeDp,
                        cornerRadius = (14f * appearance.cornerRadiusScale).dp,
                        iconVersion = storeIconVersions[activeApp.packageName] ?: 0
                    )
                }
            }
        }
    }
}
