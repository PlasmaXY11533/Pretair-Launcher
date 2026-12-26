package com.pretair.launcher.ui.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import android.os.SystemClock
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.pretair.launcher.data.Folder
import com.pretair.launcher.data.InstalledApp
import com.pretair.launcher.data.LauncherSettings
import com.pretair.launcher.data.PinnedApp
import com.pretair.launcher.data.SortMode
import com.pretair.launcher.system.SystemSnapshot
import com.pretair.launcher.system.UpdateInfo
import com.pretair.launcher.ui.LauncherUiState
import com.pretair.launcher.ui.LauncherViewModel
import com.pretair.launcher.ui.UpdateBannerState
import com.pretair.launcher.ui.components.AppIconImage
import com.pretair.launcher.ui.components.AppTile
import com.pretair.launcher.ui.components.FolderContentDialog
import com.pretair.launcher.ui.components.FolderTile
import com.pretair.launcher.ui.components.SeasonalEffectOverlay
import com.pretair.launcher.ui.theme.LocalPretairAppearance
import com.pretair.launcher.ui.theme.LocalPretairStrings
import com.pretair.launcher.ui.theme.PretairColors
import com.pretair.launcher.ui.theme.pretairSurface
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object WallpaperImageLoaderHolder {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: ImageLoader.Builder(context.applicationContext)
                .components {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        add(ImageDecoderDecoder.Factory())
                    } else {
                        add(GifDecoder.Factory())
                    }
                }
                .crossfade(true)
                .build()
                .also { instance = it }
        }
    }
}

private enum class HomeQuickFilter(val label: String) {
    ALL("Все"),
    VR("VR"),
    FLAT_2D("2D")
}

@Composable
fun HomeScreen(viewModel: LauncherViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    HomeScreenContent(
        uiState = uiState,
        getCachedIcon = viewModel::getCachedIcon,
        loadIcon = viewModel::loadAppIcon,
        onRefreshApps = viewModel::refreshInstalledApps,
        onRefreshPermissions = viewModel::refreshPermissionStatus,
        onLaunchApp = viewModel::launchApp,
        onOpenFolder = viewModel::openFolder,
        onCreateFolder = viewModel::createFolder,
        onRenameFolder = viewModel::renameFolder,
        onChangeFolderPreviewSize = viewModel::setFolderPreviewGridSize,
        onDeleteFolder = viewModel::deleteFolder,
        onSaveFoldersOrder = viewModel::saveFoldersOrder,
        onSyncPinnedApps = viewModel::syncPinnedApps,
        onMoveAppToFolder = viewModel::moveAppToFolder,
        onMovePinnedAppToIndex = viewModel::movePinnedAppToIndex,
        onSavePinnedAppsOrder = viewModel::savePinnedAppsOrder,
        onRenamePinnedApp = viewModel::renamePinnedApp,
        onSetCustomAppIcon = viewModel::setCustomAppIcon,
        onClearCustomAppIcon = viewModel::clearCustomAppIcon,
        onUnpinApp = viewModel::unpinApp,
        onUpdateSettings = viewModel::updateSettings,
        onResetAppearance = viewModel::resetAppearanceSettings,
        onClearAllHomeItems = viewModel::clearAllHomeItems,
        onToggleDockPackage = viewModel::toggleDockPackage,
        onSaveDockOrder = viewModel::saveDockOrder,
        onSetFolderLocked = viewModel::setFolderLocked,
        onResetSessionTimer = viewModel::resetSessionTimer,
        onDismissSessionReminder = viewModel::dismissSessionReminder,
        onExportBackup = viewModel::exportBackup,
        onImportBackup = viewModel::importBackup,
        onPickWallpaper = viewModel::setWallpaperFromUri,
        onClearWallpaper = viewModel::clearWallpaper,
        onPickCustomFont = viewModel::setCustomFontFromUri,
        onOpenMetaStoreUpdate = viewModel::openMetaStoreUpdate,
        onReadSystemSnapshot = viewModel::readSystemSnapshot,
        onIsVpnActive = viewModel::isVpnActive,
        onOpenSystemAction = viewModel::openSystemAction,
        onClearUpdateCache = viewModel::clearUpdateCache,
        onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
        onDownloadUpdate = viewModel::startUpdateDownload,
        onCancelUpdateDownload = viewModel::cancelUpdateDownload,
        onInstallUpdate = viewModel::installDownloadedUpdate,
        onOpenInstallPermission = viewModel::openInstallPermissionSettings,
        onDismissUpdateBanner = viewModel::dismissUpdateBanner,
        onNotify = viewModel::postMessage,
        onClearMessage = viewModel::clearMessage
    )
}

@Composable
fun HomeScreenContent(
    uiState: LauncherUiState,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onRefreshApps: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenFolder: (String?) -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onChangeFolderPreviewSize: (String, Int) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onSaveFoldersOrder: (List<String>) -> Unit,
    onSyncPinnedApps: (Set<String>, String?) -> Unit,
    onMoveAppToFolder: (String, String?) -> Unit,
    onMovePinnedAppToIndex: (String, Int) -> Unit,
    onSavePinnedAppsOrder: (List<String>) -> Unit,
    onRenamePinnedApp: (String, String?) -> Unit,
    onSetCustomAppIcon: (String, Uri) -> Unit,
    onClearCustomAppIcon: (String) -> Unit,
    onUnpinApp: (String) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onResetAppearance: () -> Unit,
    onClearAllHomeItems: () -> Unit,
    onToggleDockPackage: (String) -> Unit,
    onSaveDockOrder: (List<String>) -> Unit,
    onSetFolderLocked: (String, Boolean, String?) -> Unit,
    onResetSessionTimer: () -> Unit,
    onDismissSessionReminder: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onPickWallpaper: (Uri) -> Unit,
    onClearWallpaper: () -> Unit,
    onPickCustomFont: (Uri) -> Unit,
    onOpenMetaStoreUpdate: (String) -> Unit,
    onReadSystemSnapshot: () -> SystemSnapshot,
    onIsVpnActive: () -> Boolean,
    onOpenSystemAction: (String) -> Unit,
    onClearUpdateCache: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (UpdateInfo) -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onInstallUpdate: (UpdateInfo, File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onDismissUpdateBanner: () -> Unit,
    onNotify: (String) -> Unit,
    onClearMessage: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showAppPickerForFolderId by remember { mutableStateOf<String?>(null) }
    var showAppPicker by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showWidgetsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var isEditMode by remember { mutableStateOf(false) }
    var selectedAppForMovePkg by remember { mutableStateOf<String?>(null) }
    var folderPendingUnlock by remember { mutableStateOf<Folder?>(null) }
    var folderPendingSetPin by remember { mutableStateOf<Folder?>(null) }
    var folderPendingRemovePin by remember { mutableStateOf<Folder?>(null) }

    val itemBounds = remember { mutableStateMapOf<String, Rect>() }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragGrabOffset by remember { mutableStateOf(Offset.Zero) }
    var dragPointerInRoot by remember { mutableStateOf(Offset.Zero) }
    var dragGhostSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size.Zero) }
    var lastSwapElapsedMs by remember { mutableStateOf(0L) }
    var hoveredDropFolderId by remember { mutableStateOf<String?>(null) }

    // Synchronous working lists mutated instantly during drag (persisted once on drop!)
    var workingFolders by remember { mutableStateOf(uiState.sortedFolders) }
    var workingRootApps by remember { mutableStateOf(uiState.rootPinnedApps) }
    LaunchedEffect(uiState.sortedFolders, draggingKey) {
        if (draggingKey == null) workingFolders = uiState.sortedFolders
    }
    LaunchedEffect(uiState.rootPinnedApps, draggingKey) {
        if (draggingKey == null) workingRootApps = uiState.rootPinnedApps
    }

    // Subtle iOS-style jiggle angle shared by all tiles in edit mode (per-item phase applied below)
    val jiggleTransition = rememberInfiniteTransition(label = "editJiggle")
    val jiggleBase by jiggleTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 155, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jiggleBase"
    )

    var folderToRename by remember { mutableStateOf<Folder?>(null) }
    var folderToDelete by remember { mutableStateOf<Folder?>(null) }
    var appToRename by remember { mutableStateOf<PinnedApp?>(null) }
    var appToMove by remember { mutableStateOf<PinnedApp?>(null) }
    var iconPickerTargetPkg by remember { mutableStateOf<String?>(null) }

    val customIconLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val pkg = iconPickerTargetPkg
        iconPickerTargetPkg = null
        if (uri != null && pkg != null) {
            onSetCustomAppIcon(pkg, uri)
        }
    }

    var sessionElapsedMinutes by remember { mutableIntStateOf(0) }
    LaunchedEffect(uiState.sessionStartMillis, uiState.launcherState.settings.sessionReminderMinutes) {
        while (true) {
            sessionElapsedMinutes = ((System.currentTimeMillis() - uiState.sessionStartMillis) / 60_000L)
                .toInt()
                .coerceAtLeast(0)
            delay(20_000L)
        }
    }

    var homeQuery by remember { mutableStateOf("") }
    var quickFilter by remember { mutableStateOf(HomeQuickFilter.ALL) }

    LaunchedEffect(uiState.snackbarMessage, showSettingsDialog) {
        val msg = uiState.snackbarMessage
        if (msg != null && !showSettingsDialog) {
            snackbarHostState.showSnackbar(msg)
            onClearMessage()
        }
    }

    val needsPermissionsAttention = !uiState.hasOverlayPermission || !uiState.isAccessibilityEnabled
    val settings = uiState.launcherState.settings
    val hasAnyContent = uiState.sortedFolders.isNotEmpty() || uiState.rootPinnedApps.isNotEmpty()

    val filteredFolders = remember(uiState.sortedFolders, homeQuery, quickFilter) {
        if (quickFilter != HomeQuickFilter.ALL) {
            emptyList()
        } else {
            val q = homeQuery.trim().lowercase()
            if (q.isEmpty()) uiState.sortedFolders
            else uiState.sortedFolders.filter { it.name.lowercase().contains(q) }
        }
    }

    val filteredRootApps = remember(
        uiState.rootPinnedApps,
        uiState.launcherState.pinnedApps,
        uiState.launcherState.launchCounts,
        uiState.launcherState.lastLaunchedAt,
        uiState.installedAppsMap,
        settings.sortMode,
        homeQuery,
        quickFilter
    ) {
        val q = homeQuery.trim().lowercase()
        val sourceList = if (quickFilter == HomeQuickFilter.ALL) {
            uiState.rootPinnedApps
        } else {
            uiState.launcherState.pinnedApps.sortedBy { it.sortOrder }
        }
        val filtered = sourceList.filter { pinned ->
            val isVr = uiState.installedAppsMap[pinned.packageName]?.isVrApp == true
            val matchesFilter = when (quickFilter) {
                HomeQuickFilter.ALL -> true
                HomeQuickFilter.VR -> isVr
                HomeQuickFilter.FLAT_2D -> !isVr
            }
            val matchesQuery = q.isEmpty() ||
                uiState.resolveLabel(pinned).lowercase().contains(q) ||
                pinned.packageName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
        when (settings.sortMode) {
            SortMode.MANUAL -> filtered
            SortMode.ALPHABETICAL -> filtered.sortedBy { uiState.resolveLabel(it).lowercase() }
            SortMode.MOST_USED -> filtered.sortedByDescending { uiState.launcherState.launchCounts[it.packageName] ?: 0 }
            SortMode.RECENT -> filtered.sortedByDescending { uiState.launcherState.lastLaunchedAt[it.packageName] ?: 0L }
            SortMode.VR_FIRST -> filtered.sortedByDescending { uiState.installedAppsMap[it.packageName]?.isVrApp == true }
        }
    }

    val qgoPackageName = remember(uiState.installedApps) {
        uiState.installedApps.firstOrNull {
            it.packageName == "com.anagan.qgo" || it.packageName.contains("questgamesoptimizer", ignoreCase = true)
        }?.packageName
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperBackdropLayer(
            wallpaperPath = settings.wallpaperPath,
            wallpaperDim = settings.wallpaperDim,
            modifier = Modifier
                .fillMaxSize()
                .let { mod ->
                    val hazeState = appearance.hazeState
                    if (hazeState != null) mod.haze(state = hazeState) else mod
                }
        )

        SeasonalEffectOverlay(
            effect = settings.seasonalEffect,
            modifier = Modifier.fillMaxSize()
        )

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = appearance.tonalSurfaceElevated,
                        contentColor = PretairColors.TextPrimary,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                TopHeaderBar(
                    folderCount = uiState.sortedFolders.size,
                    appCount = uiState.launcherState.pinnedApps.size,
                    showPermissionDot = needsPermissionsAttention,
                    sessionElapsedMinutes = sessionElapsedMinutes,
                    sessionReminderMinutes = settings.sessionReminderMinutes,
                    isVpnActiveProvider = onIsVpnActive,
                    onRefresh = onRefreshApps,
                    onAddApps = {
                        onRefreshApps()
                        showAppPickerForFolderId = null
                        showAppPicker = true
                    },
                    onCreateFolder = { showCreateFolderDialog = true },
                    onOpenWidgets = { showWidgetsDialog = true },
                    onOpenSettings = {
                        onRefreshPermissions()
                        showSettingsDialog = true
                    }
                )

                // In-app GitHub Releases auto-update banner
                UpdateNotificationBanner(
                    state = uiState.updateState,
                    onDownload = onDownloadUpdate,
                    onCancelDownload = onCancelUpdateDownload,
                    onInstall = onInstallUpdate,
                    onOpenInstallPermission = onOpenInstallPermission,
                    onDismiss = onDismissUpdateBanner
                )

                // Session rest reminder banner
                val showRestReminder = settings.sessionReminderMinutes > 0 &&
                    sessionElapsedMinutes >= settings.sessionReminderMinutes &&
                    !uiState.sessionReminderDismissed
                SessionReminderBanner(
                    visible = showRestReminder,
                    elapsedMinutes = sessionElapsedMinutes,
                    onResetTimer = onResetSessionTimer,
                    onDismiss = onDismissSessionReminder
                )

                // Edit / Reorder mode bar (activated by long-pressing any tile)
                AnimatedVisibility(
                    visible = isEditMode,
                    enter = expandVertically(animationSpec = tween(180)) + fadeIn(animationSpec = tween(180)),
                    exit = shrinkVertically(animationSpec = tween(150)) + fadeOut(animationSpec = tween(150))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
                            .pretairSurface(
                                appearance = appearance,
                                shape = RoundedCornerShape(18.dp),
                                isHovered = true,
                                isAccentTinted = true,
                                useHazeBackdrop = true,
                                borderWidth = 1.5.dp
                            )
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedAppForMovePkg != null) {
                                strings.selectFolderHint
                            } else {
                                strings.editModeHint
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = PretairColors.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedAppForMovePkg != null) {
                            TextButton(
                                onClick = { selectedAppForMovePkg = null },
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text(strings.cancel, color = PretairColors.TextSecondary)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Button(
                            onClick = {
                                selectedAppForMovePkg = null
                                isEditMode = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PretairColors.Success,
                                contentColor = Color(0xFF062318)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text(strings.done, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Quick filter + sort + search bar for 16:9 widescreen navigation
                if (hasAnyContent) {
                    HomeQuickControlBar(
                        query = homeQuery,
                        onQueryChange = { homeQuery = it },
                        selectedFilter = quickFilter,
                        onSelectFilter = { quickFilter = it },
                        sortMode = settings.sortMode,
                        onCycleSortMode = {
                            val values = SortMode.entries
                            val next = values[(values.indexOf(settings.sortMode) + 1) % values.size]
                            onUpdateSettings { it.copy(sortMode = next) }
                        }
                    )

                    if (settings.showHomeWidgets) {
                        HomeMiniMonitorStrip(
                            readSystemSnapshot = onReadSystemSnapshot,
                            onClick = { showWidgetsDialog = true }
                        )
                    }
                }

                when {
                    uiState.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = appearance.accent)
                        }
                    }

                    !hasAnyContent -> {
                        EmptyLauncherState(
                            onAddApps = {
                                onRefreshApps()
                                showAppPickerForFolderId = null
                                showAppPicker = true
                            },
                            onCreateFolder = { showCreateFolderDialog = true }
                        )
                    }

                    filteredFolders.isEmpty() && filteredRootApps.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = strings.nothingFound,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PretairColors.TextSecondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                TextButton(
                                    onClick = {
                                        homeQuery = ""
                                        quickFilter = HomeQuickFilter.ALL
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(strings.resetFilter, color = appearance.accentBright)
                                }
                            }
                        }
                    }

                    else -> {
                        val canReorder = settings.sortMode == SortMode.MANUAL && homeQuery.isBlank() && quickFilter == HomeQuickFilter.ALL
                        val displayFolders = if (canReorder) workingFolders else filteredFolders
                        val displayApps = if (canReorder) workingRootApps else filteredRootApps

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(
                                minSize = (if (settings.useBannerCards) 230f else 148f).times(appearance.uiScale).dp
                            ),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 8.dp,
                                bottom = if (settings.showDock && uiState.launcherState.dockPackages.isNotEmpty()) 104.dp else 28.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(
                                items = displayFolders,
                                key = { _, item -> "folder_${item.id}" },
                                contentType = { _, _ -> "folder" }
                            ) { index, folder ->
                                val folderKey = "folder_${folder.id}"
                                val isDraggingFolder = draggingKey == folderKey
                                val isAppDraggedOverThisFolder = hoveredDropFolderId == folder.id
                                val phaseSign = if (index % 2 == 0) 1f else -1f
                                val phaseScale = 1.0f + ((index % 3) * 0.15f)
                                val jiggleDeg = if (isEditMode && !isDraggingFolder) jiggleBase * 1.4f * phaseSign * phaseScale else 0f

                                val folderDragMod = Modifier
                                    .animateItem(
                                        fadeInSpec = null,
                                        fadeOutSpec = null,
                                        placementSpec = androidx.compose.animation.core.spring(
                                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                                        )
                                    )
                                    .onGloballyPositioned { coords ->
                                        itemBounds[folderKey] = coords.boundsInRoot()
                                    }
                                    .graphicsLayer {
                                        rotationZ = jiggleDeg
                                        alpha = if (isDraggingFolder) 0f else 1f
                                    }
                                    .pointerInput(isEditMode, canReorder, folder.id) {
                                        if (!isEditMode || !canReorder) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = { localOffset ->
                                                val startRect = itemBounds[folderKey] ?: return@detectDragGestures
                                                draggingKey = folderKey
                                                dragGrabOffset = localOffset
                                                dragGhostSize = startRect.size
                                                dragPointerInRoot = startRect.topLeft + localOffset
                                                lastSwapElapsedMs = 0L
                                            },
                                            onDragEnd = {
                                                onSaveFoldersOrder(workingFolders.map { it.id })
                                                draggingKey = null
                                                hoveredDropFolderId = null
                                            },
                                            onDragCancel = {
                                                onSaveFoldersOrder(workingFolders.map { it.id })
                                                draggingKey = null
                                                hoveredDropFolderId = null
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                if (draggingKey != folderKey) return@detectDragGestures
                                                dragPointerInRoot += amount
                                                val now = SystemClock.elapsedRealtime()
                                                if (now - lastSwapElapsedMs < 130L) return@detectDragGestures

                                                // Pick the nearest folder slot center (handles first, middle & last slot cleanly!)
                                                val list = workingFolders
                                                val fromIdx = list.indexOfFirst { it.id == folder.id }
                                                if (fromIdx < 0) return@detectDragGestures

                                                val bestIdx = list.indices.minByOrNull { idx ->
                                                    val r = itemBounds["folder_${list[idx].id}"]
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
                                                    workingFolders = mutable
                                                }
                                            }
                                        )
                                    }

                                Box(
                                    modifier = if (isDraggingFolder) {
                                        Modifier
                                            .fillMaxWidth()
                                            .height((if (settings.useBannerCards) 148f else 174f).times(appearance.uiScale).dp)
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
                                    FolderTile(
                                        folder = folder,
                                        appsInFolder = uiState.appsInFolder(folder.id),
                                        resolveLabel = uiState::resolveLabel,
                                        getCachedIcon = getCachedIcon,
                                        loadIcon = loadIcon,
                                        onOpen = {
                                            if (folder.isLocked && !settings.folderPinCode.isNullOrBlank()) {
                                                folderPendingUnlock = folder
                                            } else {
                                                onOpenFolder(folder.id)
                                            }
                                        },
                                        onRename = { folderToRename = folder },
                                        storeIconVersions = uiState.storeIconVersions,
                                        onChangePreviewSize = { newSize -> onChangeFolderPreviewSize(folder.id, newSize) },
                                        onToggleLock = {
                                            if (folder.isLocked) {
                                                if (!settings.folderPinCode.isNullOrBlank()) {
                                                    folderPendingRemovePin = folder
                                                } else {
                                                    onSetFolderLocked(folder.id, false, null)
                                                }
                                            } else if (settings.folderPinCode.isNullOrBlank()) {
                                                folderPendingSetPin = folder
                                            } else {
                                                onSetFolderLocked(folder.id, true, null)
                                            }
                                        },
                                        onDelete = { folderToDelete = folder },
                                        useBannerHeight = settings.useBannerCards,
                                        isEditMode = isEditMode,
                                        isDropTargetActive = isAppDraggedOverThisFolder || (isEditMode && selectedAppForMovePkg != null),
                                        onDropSelectedApp = {
                                            val movingPkg = selectedAppForMovePkg
                                            if (movingPkg != null) {
                                                onMoveAppToFolder(movingPkg, folder.id)
                                                selectedAppForMovePkg = null
                                                onNotify("Перенесено в папку «${folder.name}»")
                                            }
                                        },
                                        onEnterEditMode = {
                                            isEditMode = true
                                        },
                                        modifier = folderDragMod
                                    )
                                }
                            }

                            itemsIndexed(
                                items = displayApps,
                                key = { _, item -> "app_${item.packageName}" },
                                contentType = { _, _ -> "app" }
                            ) { index, pinned ->
                                val installed = uiState.installedAppsMap[pinned.packageName]
                                val appKey = "app_${pinned.packageName}"
                                val isDraggingApp = draggingKey == appKey
                                val phaseSign = if ((index + 1) % 2 == 0) 1f else -1f
                                val phaseScale = 1.0f + ((index % 3) * 0.15f)
                                val jiggleDeg = if (isEditMode && !isDraggingApp) jiggleBase * 1.4f * phaseSign * phaseScale else 0f

                                val appDragMod = Modifier
                                    .animateItem(
                                        fadeInSpec = null,
                                        fadeOutSpec = null,
                                        placementSpec = androidx.compose.animation.core.spring(
                                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                                        )
                                    )
                                    .onGloballyPositioned { coords ->
                                        itemBounds[appKey] = coords.boundsInRoot()
                                    }
                                    .graphicsLayer {
                                        rotationZ = jiggleDeg
                                        alpha = if (isDraggingApp) 0f else 1f
                                    }
                                    .pointerInput(isEditMode, canReorder, pinned.packageName) {
                                        if (!isEditMode || !canReorder) return@pointerInput
                                        detectDragGestures(
                                            onDragStart = { localOffset ->
                                                val startRect = itemBounds[appKey] ?: return@detectDragGestures
                                                draggingKey = appKey
                                                dragGrabOffset = localOffset
                                                dragGhostSize = startRect.size
                                                dragPointerInRoot = startRect.topLeft + localOffset
                                                lastSwapElapsedMs = 0L
                                                hoveredDropFolderId = null
                                            },
                                            onDragEnd = {
                                                val dropFolderId = hoveredDropFolderId
                                                if (dropFolderId != null) {
                                                    val targetFolder = workingFolders.firstOrNull { it.id == dropFolderId }
                                                    onMoveAppToFolder(pinned.packageName, dropFolderId)
                                                    if (targetFolder != null) {
                                                        onNotify("Перенесено в папку «${targetFolder.name}»")
                                                    }
                                                } else {
                                                    onSavePinnedAppsOrder(workingRootApps.map { it.packageName })
                                                }
                                                hoveredDropFolderId = null
                                                draggingKey = null
                                            },
                                            onDragCancel = {
                                                onSavePinnedAppsOrder(workingRootApps.map { it.packageName })
                                                hoveredDropFolderId = null
                                                draggingKey = null
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                if (draggingKey != appKey) return@detectDragGestures
                                                dragPointerInRoot += amount

                                                // Check drop into folder first
                                                val overFolder = workingFolders.firstOrNull { f ->
                                                    itemBounds["folder_${f.id}"]?.contains(dragPointerInRoot) == true
                                                }
                                                hoveredDropFolderId = overFolder?.id
                                                if (overFolder != null) return@detectDragGestures

                                                val now = SystemClock.elapsedRealtime()
                                                if (now - lastSwapElapsedMs < 130L) return@detectDragGestures

                                                // Nearest-slot center distance: works accurately for FIRST, MIDDLE, and VERY LAST slot!
                                                val list = workingRootApps
                                                val fromIdx = list.indexOfFirst { it.packageName == pinned.packageName }
                                                if (fromIdx < 0) return@detectDragGestures

                                                val bestIdx = list.indices.minByOrNull { idx ->
                                                    val r = itemBounds["app_${list[idx].packageName}"]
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
                                                    workingRootApps = mutable
                                                }
                                            }
                                        )
                                    }

                                Box(
                                    modifier = if (isDraggingApp) {
                                        Modifier
                                            .fillMaxWidth()
                                            .height((if (settings.useBannerCards) 148f else 174f).times(appearance.uiScale).dp)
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
                                        label = uiState.resolveLabel(pinned),
                                        isVrApp = installed?.isVrApp == true,
                                        isInFolder = false,
                                        getCachedIcon = getCachedIcon,
                                        loadIcon = loadIcon,
                                        onLaunch = { onLaunchApp(pinned.packageName) },
                                        onMoveToFolder = { appToMove = pinned },
                                        onRemoveFromFolder = { onMoveAppToFolder(pinned.packageName, null) },
                                        onRename = { appToRename = pinned },
                                        onUnpin = { onUnpinApp(pinned.packageName) },
                                        customIconPath = pinned.customIconPath,
                                        useBannerCard = settings.useBannerCards,
                                        isEditMode = isEditMode,
                                        isSelectedForMove = selectedAppForMovePkg == pinned.packageName,
                                        onSelectForMove = {
                                            selectedAppForMovePkg = if (selectedAppForMovePkg == pinned.packageName) {
                                                null
                                            } else {
                                                pinned.packageName
                                            }
                                        },
                                        onEnterEditMode = {
                                            isEditMode = true
                                        },
                                        onChangeCustomIcon = {
                                            iconPickerTargetPkg = pinned.packageName
                                            customIconLauncher.launch(arrayOf("image/*"))
                                        },
                                        onResetCustomIcon = { onClearCustomAppIcon(pinned.packageName) },
                                        metaStoreUpdate = uiState.metaStoreUpdates[pinned.packageName],
                                        onOpenMetaStoreUpdate = onOpenMetaStoreUpdate,
                                        isInDock = pinned.packageName in uiState.launcherState.dockPackages,
                                        onToggleDock = { onToggleDockPackage(pinned.packageName) },
                                        iconVersion = uiState.storeIconVersions[pinned.packageName] ?: 0,
                                        modifier = appDragMod
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
        // Floating Ghost Copy rendered ABOVE the entire grid (translate3d + scale(1.08) + shadow)
        val activeGhostKey = draggingKey
        if (activeGhostKey != null && dragGhostSize.width > 0f && dragGhostSize.height > 0f) {
            val density = androidx.compose.ui.platform.LocalDensity.current
            val ghostWidthDp = with(density) { dragGhostSize.width.toDp() }
            val ghostHeightDp = with(density) { dragGhostSize.height.toDp() }
            val topLeft = dragPointerInRoot - dragGrabOffset

            Box(
                modifier = Modifier
                    .zIndex(50f)
                    .size(ghostWidthDp, ghostHeightDp)
                    .graphicsLayer {
                        translationX = topLeft.x
                        translationY = topLeft.y
                        scaleX = 1.08f
                        scaleY = 1.08f
                        shadowElevation = 28f
                        shape = RoundedCornerShape((22f * appearance.uiScale * appearance.cornerRadiusScale).dp)
                        clip = true
                    }
            ) {
                when {
                    activeGhostKey.startsWith("app_") -> {
                        val pkg = activeGhostKey.removePrefix("app_")
                        val pinned = workingRootApps.firstOrNull { it.packageName == pkg }
                        if (pinned != null) {
                            AppTile(
                                packageName = pinned.packageName,
                                label = uiState.resolveLabel(pinned),
                                isVrApp = uiState.installedAppsMap[pinned.packageName]?.isVrApp == true,
                                isInFolder = false,
                                getCachedIcon = getCachedIcon,
                                loadIcon = loadIcon,
                                onLaunch = {},
                                onMoveToFolder = {},
                                onRemoveFromFolder = {},
                                onRename = {},
                                onUnpin = {},
                                customIconPath = pinned.customIconPath,
                                useBannerCard = settings.useBannerCards,
                                isEditMode = false,
                                iconVersion = uiState.storeIconVersions[pinned.packageName] ?: 0,
                                useHazeBackdrop = false
                            )
                        }
                    }
                    activeGhostKey.startsWith("folder_") -> {
                        val fid = activeGhostKey.removePrefix("folder_")
                        val folder = workingFolders.firstOrNull { it.id == fid }
                        if (folder != null) {
                            FolderTile(
                                folder = folder,
                                appsInFolder = uiState.appsInFolder(folder.id),
                                resolveLabel = uiState::resolveLabel,
                                getCachedIcon = getCachedIcon,
                                loadIcon = loadIcon,
                                onOpen = {},
                                onRename = {},
                                onDelete = {},
                                storeIconVersions = uiState.storeIconVersions,
                                useBannerHeight = settings.useBannerCards,
                                isEditMode = false
                            )
                        }
                    }
                }
            }
        }

        // Floating Bottom Dock Bar (always visible across filters/searches when enabled)
        if (settings.showDock && uiState.launcherState.dockPackages.isNotEmpty() && !uiState.isLoading) {
            val dockApps = uiState.launcherState.dockPackages.mapNotNull { pkg ->
                uiState.installedAppsMap[pkg]
            }
            if (dockApps.isNotEmpty()) {
                FloatingDockBar(
                    dockApps = dockApps,
                    isEditMode = isEditMode,
                    jiggleBase = jiggleBase,
                    storeIconVersions = uiState.storeIconVersions,
                    getCachedIcon = getCachedIcon,
                    loadIcon = loadIcon,
                    onLaunchApp = onLaunchApp,
                    onSaveDockOrder = onSaveDockOrder,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                )
            }
        }
    }

    // Folder PIN unlock dialog
    folderPendingUnlock?.let { lockedFolder ->
        FolderPinDialog(
            title = "${strings.enterPin} · ${lockedFolder.name}",
            expectedPin = settings.folderPinCode,
            onSuccess = {
                folderPendingUnlock = null
                onOpenFolder(lockedFolder.id)
            },
            onDismiss = { folderPendingUnlock = null }
        )
    }

    // Folder PIN removal dialog (requires entering current PIN)
    folderPendingRemovePin?.let { lockedFolder ->
        FolderPinDialog(
            title = "${strings.unlockFolder} · ${lockedFolder.name}",
            expectedPin = settings.folderPinCode,
            onSuccess = {
                folderPendingRemovePin = null
                onSetFolderLocked(lockedFolder.id, false, null)
            },
            onDismiss = { folderPendingRemovePin = null }
        )
    }

    // Folder PIN setup dialog
    folderPendingSetPin?.let { folderToLock ->
        FolderPinDialog(
            title = strings.setPin,
            expectedPin = null,
            onSuccess = { enteredPin ->
                folderPendingSetPin = null
                onSetFolderLocked(folderToLock.id, true, enteredPin)
            },
            onDismiss = { folderPendingSetPin = null }
        )
    }

    // Open folder modal
    val activeFolder = uiState.openFolderId?.let { id ->
        uiState.sortedFolders.firstOrNull { it.id == id }
    }
    if (activeFolder != null) {
        FolderContentDialog(
            folder = activeFolder,
            appsInFolder = uiState.appsInFolder(activeFolder.id),
            installedAppsMap = uiState.installedAppsMap,
            metaStoreUpdates = uiState.metaStoreUpdates,
            storeIconVersions = uiState.storeIconVersions,
            dockPackages = uiState.launcherState.dockPackages,
            onToggleDock = onToggleDockPackage,
            resolveLabel = uiState::resolveLabel,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            onDismiss = { onOpenFolder(null) },
            onAddAppsToFolder = {
                onRefreshApps()
                showAppPickerForFolderId = activeFolder.id
                showAppPicker = true
            },
            onRenameFolder = { folderToRename = activeFolder },
            onChangePreviewSize = { newSize -> onChangeFolderPreviewSize(activeFolder.id, newSize) },
            onDeleteFolder = { folderToDelete = activeFolder },
            onLaunchApp = onLaunchApp,
            onOpenMetaStoreUpdate = onOpenMetaStoreUpdate,
            onMoveApp = { appToMove = it },
            onRemoveAppFromFolder = { onMoveAppToFolder(it.packageName, null) },
            onRenameApp = { appToRename = it },
            onUnpinApp = { onUnpinApp(it.packageName) },
            useBannerCards = settings.useBannerCards,
            onMoveAppToIndex = onMovePinnedAppToIndex,
            onSaveFolderAppsOrder = onSavePinnedAppsOrder,
            onChangeAppCustomIcon = { pinned ->
                iconPickerTargetPkg = pinned.packageName
                customIconLauncher.launch(arrayOf("image/*"))
            },
            onResetAppCustomIcon = { pinned -> onClearCustomAppIcon(pinned.packageName) }
        )
    }

    // App picker modal
    if (showAppPicker) {
        val targetFolder = showAppPickerForFolderId?.let { id ->
            uiState.sortedFolders.firstOrNull { it.id == id }
        }
        val initialSelected = if (targetFolder != null) {
            uiState.appsInFolder(targetFolder.id).map { it.packageName }.toSet()
        } else {
            uiState.launcherState.pinnedApps.map { it.packageName }.toSet()
        }
        AppPickerDialog(
            installedApps = uiState.installedApps,
            currentlyPinnedPackages = initialSelected,
            showSystemProcesses = settings.showSystemProcesses,
            targetFolderName = targetFolder?.name,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            onDismiss = { showAppPicker = false },
            onConfirm = { selectedPackages ->
                onSyncPinnedApps(selectedPackages, showAppPickerForFolderId)
                showAppPicker = false
            }
        )
    }

    // Widgets / System Monitor modal
    if (showWidgetsDialog) {
        val recentInstalledApps = remember(uiState.launcherState.recentPackages, uiState.installedAppsMap) {
            uiState.launcherState.recentPackages.mapNotNull { uiState.installedAppsMap[it] }
        }
        WidgetsDialog(
            readSystemSnapshot = onReadSystemSnapshot,
            recentApps = recentInstalledApps,
            launchCounts = uiState.launcherState.launchCounts,
            qgoPackageName = qgoPackageName,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            onLaunchApp = onLaunchApp,
            onOpenSystemAction = onOpenSystemAction,
            onClearUpdateCache = onClearUpdateCache,
            onDismiss = { showWidgetsDialog = false }
        )
    }

    // Settings modal
    if (showSettingsDialog) {
        SettingsDialog(
            settings = settings,
            installedApps = uiState.installedApps,
            hasOverlayPermission = uiState.hasOverlayPermission,
            isAccessibilityEnabled = uiState.isAccessibilityEnabled,
            hasWriteSecureSettings = uiState.hasWriteSecureSettings,
            updateState = uiState.updateState,
            snackbarMessage = uiState.snackbarMessage,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            onUpdateSettings = onUpdateSettings,
            onResetAppearance = onResetAppearance,
            onClearAllHomeItems = onClearAllHomeItems,
            onResetSessionTimer = onResetSessionTimer,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onPickWallpaper = onPickWallpaper,
            onClearWallpaper = onClearWallpaper,
            onPickCustomFont = onPickCustomFont,
            onCheckForUpdates = onCheckForUpdates,
            onDownloadUpdate = onDownloadUpdate,
            onCancelUpdateDownload = onCancelUpdateDownload,
            onInstallUpdate = onInstallUpdate,
            onOpenInstallPermission = onOpenInstallPermission,
            onDismissUpdateBanner = onDismissUpdateBanner,
            onClearSnackbar = onClearMessage,
            onRefreshPermissions = onRefreshPermissions,
            onNotifyCopied = { onNotify("ADB-команды скопированы в буфер обмена") },
            onDismiss = { showSettingsDialog = false }
        )
    }

    // Create folder dialog
    if (showCreateFolderDialog) {
        TextInputDialog(
            title = strings.newFolderTitle,
            placeholder = strings.newFolderPlaceholder,
            initialValue = "",
            confirmLabel = strings.createBtn,
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { name ->
                onCreateFolder(name)
                showCreateFolderDialog = false
            }
        )
    }

    // Rename folder dialog
    folderToRename?.let { folder ->
        TextInputDialog(
            title = strings.renameFolderTitle,
            placeholder = strings.folder,
            initialValue = folder.name,
            confirmLabel = strings.save,
            onDismiss = { folderToRename = null },
            onConfirm = { newName ->
                onRenameFolder(folder.id, newName)
                folderToRename = null
            }
        )
    }

    // Delete folder confirmation
    folderToDelete?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            containerColor = appearance.tonalSurfaceElevated,
            titleContentColor = PretairColors.TextPrimary,
            textContentColor = PretairColors.TextSecondary,
            shape = RoundedCornerShape(24.dp),
            title = { Text("${strings.deleteFolderTitlePrefix} «${folder.name}»?") },
            text = {
                Text(strings.deleteFolderBody)
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFolder(folder.id)
                        folderToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PretairColors.Danger,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { folderToDelete = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.cancel, color = PretairColors.TextSecondary)
                }
            }
        )
    }

    // Rename pinned app dialog
    appToRename?.let { pinned ->
        val defaultLabel = uiState.installedAppsMap[pinned.packageName]?.label ?: pinned.packageName
        TextInputDialog(
            title = strings.renameAppTitle,
            placeholder = defaultLabel,
            initialValue = pinned.customLabel ?: defaultLabel,
            confirmLabel = strings.save,
            secondaryActionLabel = if (pinned.customLabel != null) strings.reset else null,
            onSecondaryAction = {
                onRenamePinnedApp(pinned.packageName, null)
                appToRename = null
            },
            onDismiss = { appToRename = null },
            onConfirm = { newLabel ->
                val custom = if (newLabel.trim() == defaultLabel) null else newLabel
                onRenamePinnedApp(pinned.packageName, custom)
                appToRename = null
            }
        )
    }

    // Move app to folder dialog
    appToMove?.let { pinned ->
        MoveToFolderDialog(
            appLabel = uiState.resolveLabel(pinned),
            currentFolderId = pinned.folderId,
            folders = uiState.sortedFolders,
            onSelectFolder = { targetFolderId ->
                onMoveAppToFolder(pinned.packageName, targetFolderId)
                appToMove = null
            },
            onDismiss = { appToMove = null }
        )
    }
}

@Composable
internal fun UpdateNotificationBanner(
    state: UpdateBannerState,
    onDownload: (UpdateInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (UpdateInfo, File) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onDismiss: () -> Unit,
    useHazeBackdrop: Boolean = true
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    val visible = state != UpdateBannerState.Hidden && state != UpdateBannerState.Checking

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(220)),
        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(180))
    ) {
        val bannerShape = RoundedCornerShape(20.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
                .pretairSurface(
                    appearance = appearance,
                    shape = bannerShape,
                    isHovered = false,
                    isAccentTinted = true,
                    useHazeBackdrop = useHazeBackdrop,
                    borderWidth = 1.5.dp
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (state) {
                is UpdateBannerState.Available -> {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(appearance.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = appearance.accentBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isEnglish) {
                                "Pretair v${state.info.versionName} update available"
                            } else {
                                "Доступно обновление Pretair v${state.info.versionName}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = PretairColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = state.info.releaseNotes
                            .lineSequence()
                            .firstOrNull { it.isNotBlank() }
                            ?.replace(Regex("^[#*-]+\\s*"), "")
                            ?: if (strings.isEnglish) {
                                "Tap Update to automatically download and install APK"
                            } else {
                                "Нажмите «Обновить» для автоматической загрузки и установки APK"
                            }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PretairColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.later, color = PretairColors.TextSecondary)
                    }

                    Button(
                        onClick = { onDownload(state.info) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = appearance.accent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.update, style = MaterialTheme.typography.labelLarge)
                    }
                }

                is UpdateBannerState.Downloading -> {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(appearance.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = appearance.accentBright,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        val progress = state.progress
                        val sizeText = if (state.totalBytes > 0L) {
                            "${formatMegabytes(state.downloadedBytes)} / ${formatMegabytes(state.totalBytes)} МБ (${(progress * 100).toInt()}%)"
                        } else {
                            "${formatMegabytes(state.downloadedBytes)} МБ"
                        }
                        Text(
                            text = "Загрузка Pretair v${state.info.versionName} · $sizeText",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = PretairColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { progress },
                                color = appearance.accent,
                                trackColor = PretairColors.SurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            LinearProgressIndicator(
                                color = appearance.accent,
                                trackColor = PretairColors.SurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onCancelDownload,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.cancel, color = PretairColors.TextPrimary)
                    }
                }

                is UpdateBannerState.ReadyToInstall -> {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(PretairColors.SuccessSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            tint = PretairColors.Success,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isEnglish) {
                                "Update v${state.info.versionName} is ready to install"
                            } else {
                                "Обновление v${state.info.versionName} готово к установке"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = PretairColors.TextPrimary
                        )
                        Text(
                            text = if (strings.isEnglish) {
                                "Confirm installation in the Android system dialog"
                            } else {
                                "Подтвердите установку в системном окне Android"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = PretairColors.TextSecondary
                        )
                    }

                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text(strings.hide, color = PretairColors.TextSecondary)
                    }

                    Button(
                        onClick = { onInstall(state.info, state.apkFile) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PretairColors.Success,
                            contentColor = Color(0xFF062318)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (strings.isEnglish) "Install" else "Установить", fontWeight = FontWeight.SemiBold)
                    }
                }

                is UpdateBannerState.NeedsInstallPermission -> {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(PretairColors.WarningSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            tint = PretairColors.Warning,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isEnglish) "Allow update installation" else "Разрешите установку обновлений",
                            style = MaterialTheme.typography.titleMedium,
                            color = PretairColors.TextPrimary
                        )
                        Text(
                            text = if (strings.isEnglish) {
                                "Enable 'Allow from this source' for Pretair and install will continue automatically"
                            } else {
                                "Включите «Разрешить из этого источника» для Pretair, затем установка продолжится сама"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = PretairColors.TextSecondary
                        )
                    }

                    Button(
                        onClick = onOpenInstallPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PretairColors.Warning,
                            contentColor = Color(0xFF211600)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.allow, fontWeight = FontWeight.SemiBold)
                    }
                }

                is UpdateBannerState.Error -> {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(PretairColors.DangerSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = PretairColors.Danger,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ошибка обновления",
                            style = MaterialTheme.typography.titleMedium,
                            color = PretairColors.TextPrimary
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PretairColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                        Text(strings.hide, color = PretairColors.TextSecondary)
                    }

                    if (state.info != null) {
                        Button(
                            onClick = { onDownload(state.info) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = appearance.accent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.retry)
                        }
                    }
                }

                else -> Unit
            }
        }
    }
}

private fun formatMegabytes(bytes: Long): String =
    String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0))

@Composable
private fun SessionReminderBanner(
    visible: Boolean,
    elapsedMinutes: Int,
    onResetTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(220)),
        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(180))
    ) {
        val shape = RoundedCornerShape(20.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
                .pretairSurface(
                    appearance = appearance,
                    shape = shape,
                    isHovered = false,
                    isAccentTinted = true,
                    useHazeBackdrop = true,
                    borderWidth = 1.5.dp
                )
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(PretairColors.WarningSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = PretairColors.Warning,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.restReminderTitle} $elapsedMinutes ${if (strings.isEnglish) "min" else "мин"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = PretairColors.TextPrimary
                )
                Text(
                    text = strings.restReminderSub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PretairColors.TextSecondary
                )
            }
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text(strings.hide, color = PretairColors.TextSecondary)
            }
            Button(
                onClick = onResetTimer,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PretairColors.Warning,
                    contentColor = Color(0xFF211600)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(strings.reset, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun HomeQuickControlBar(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedFilter: HomeQuickFilter,
    onSelectFilter: (HomeQuickFilter) -> Unit,
    sortMode: SortMode = SortMode.MANUAL,
    onCycleSortMode: () -> Unit = {}
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeQuickFilter.entries.forEach { tab ->
            val selected = selectedFilter == tab
            val interactionSource = remember { MutableInteractionSource() }
            val isHovered by interactionSource.collectIsHoveredAsState()
            val chipShape = RoundedCornerShape((14f * appearance.cornerRadiusScale).dp)

            Box(
                modifier = Modifier
                    .height(44.dp)
                    .pretairSurface(
                        appearance = appearance,
                        shape = chipShape,
                        isHovered = isHovered || selected,
                        isAccentTinted = selected,
                        useHazeBackdrop = true,
                        borderWidth = if (selected) 1.5.dp else 1.dp
                    )
                    .hoverable(interactionSource)
                    .clickable(interactionSource = interactionSource, indication = null) {
                        onSelectFilter(tab)
                    }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (tab == HomeQuickFilter.ALL) strings.all else tab.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selected) appearance.accentBright else PretairColors.TextPrimary
                )
            }
        }

        // One-tap sort cycle pill
        val sortLabel = when (sortMode) {
            SortMode.MANUAL -> strings.sortManual
            SortMode.ALPHABETICAL -> strings.sortAlpha
            SortMode.MOST_USED -> strings.sortMostUsed
            SortMode.RECENT -> strings.sortRecent
            SortMode.VR_FIRST -> strings.sortVrFirst
        }
        Row(
            modifier = Modifier
                .height(44.dp)
                .pretairSurface(
                    appearance = appearance,
                    shape = RoundedCornerShape((14f * appearance.cornerRadiusScale).dp),
                    isHovered = sortMode != SortMode.MANUAL,
                    isAccentTinted = sortMode != SortMode.MANUAL,
                    useHazeBackdrop = true,
                    borderWidth = 1.dp
                )
                .clickable(onClick = onCycleSortMode)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Sort,
                contentDescription = null,
                tint = if (sortMode != SortMode.MANUAL) appearance.accentBright else PretairColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = sortLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (sortMode != SortMode.MANUAL) appearance.accentBright else PretairColors.TextPrimary
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Compact widescreen search pill
        val searchShape = RoundedCornerShape((14f * appearance.cornerRadiusScale).dp)
        Row(
            modifier = Modifier
                .width(260.dp)
                .height(44.dp)
                .pretairSurface(
                    appearance = appearance,
                    shape = searchShape,
                    isHovered = query.isNotEmpty(),
                    isAccentTinted = false,
                    useHazeBackdrop = true,
                    borderWidth = 1.dp
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = PretairColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = strings.searchPlaceholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PretairColors.TextMuted
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = PretairColors.TextPrimary),
                    cursorBrush = SolidColor(appearance.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Очистить",
                    tint = PretairColors.TextSecondary,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onQueryChange("") }
                )
            }
        }
    }
}

@Composable
private fun HomeMiniMonitorStrip(
    readSystemSnapshot: () -> SystemSnapshot,
    onClick: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    var snap by remember { mutableStateOf(readSystemSnapshot()) }

    LaunchedEffect(Unit) {
        while (true) {
            snap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { readSystemSnapshot() }
            delay(3_000L)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
            .pretairSurface(
                appearance = appearance,
                shape = RoundedCornerShape((14f * appearance.cornerRadiusScale).dp),
                isHovered = false,
                isAccentTinted = false,
                useHazeBackdrop = true,
                borderWidth = 1.dp
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "CPU ${snap.cpuUsagePercent?.let { "$it%" } ?: "${snap.cpuCores}c"}",
            style = MaterialTheme.typography.labelLarge,
            color = appearance.accentBright
        )
        Text(
            text = "RAM ${(snap.ramProgress * 100).toInt()}%",
            style = MaterialTheme.typography.labelLarge,
            color = PretairColors.TextPrimary
        )
        Text(
            text = String.format(Locale.US, "%s %.1f GB", strings.storage, snap.storageFreeGb),
            style = MaterialTheme.typography.labelLarge,
            color = PretairColors.TextPrimary
        )
        snap.batteryTempC?.let { temp ->
            Text(
                text = String.format(Locale.US, "%.0f°C", temp),
                style = MaterialTheme.typography.labelLarge,
                color = if (temp >= 42f) PretairColors.Warning else PretairColors.TextSecondary
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = if (snap.isVpnActive) "VPN ON" else if (snap.isWifiConnected) "Wi-Fi" else "Offline",
            style = MaterialTheme.typography.labelMedium,
            color = if (snap.isVpnActive || snap.isWifiConnected) PretairColors.Success else PretairColors.TextMuted
        )
    }
}

@Composable
private fun FloatingDockBar(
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
    val density = androidx.compose.ui.platform.LocalDensity.current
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
        // Dock surface + mathematically slotted icons (zero layout/bounds feedback loop!)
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

                        // Exact slot hit-test inside stationary dock container (instant grab, zero touchSlop!)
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

                    val animatedSlotX by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = index * slotPitchPx,
                        animationSpec = androidx.compose.animation.core.spring(
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                        ),
                        label = "dockSlotX_${app.packageName}"
                    )

                    // Empty highlighted placeholder slot where the dragged icon will land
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

        // Floating Ghost Copy rendered ABOVE the entire dock (never overlaps/clips under neighbors)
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

@Composable
private fun FolderPinDialog(
    title: String,
    expectedPin: String?,
    onSuccess: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    var input by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = appearance.tonalSurfaceElevated,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, null, tint = appearance.accent)
                Text(title, style = MaterialTheme.typography.titleLarge, color = PretairColors.TextPrimary)
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < input.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isError -> PretairColors.Danger
                                        filled -> appearance.accent
                                        else -> appearance.tonalSurfaceHover
                                    }
                                )
                        )
                    }
                }
                if (isError) {
                    Text(strings.wrongPin, color = PretairColors.Danger, style = MaterialTheme.typography.labelLarge)
                }
                val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "⌫"))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .size(64.dp, 54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(appearance.tonalSurface)
                                        .border(1.dp, appearance.tonalBorder, RoundedCornerShape(14.dp))
                                        .clickable {
                                            isError = false
                                            when (key) {
                                                "C" -> input = ""
                                                "⌫" -> if (input.isNotEmpty()) input = input.dropLast(1)
                                                else -> if (input.length < 4) {
                                                    input += key
                                                    if (input.length == 4) {
                                                        if (expectedPin == null || input == expectedPin) {
                                                            onSuccess(input)
                                                        } else {
                                                            isError = true
                                                            input = ""
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(key, style = MaterialTheme.typography.titleLarge, color = PretairColors.TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text(strings.cancel, color = PretairColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun WallpaperBackdropLayer(
    wallpaperPath: String?,
    wallpaperDim: Float,
    modifier: Modifier = Modifier
) {
    val appearance = LocalPretairAppearance.current
    val context = LocalContext.current
    val imageLoader = remember(context) { WallpaperImageLoaderHolder.get(context) }

    val wallpaperFile = remember(wallpaperPath) {
        wallpaperPath?.let { File(it) }?.takeIf { it.exists() }
    }
    val isVideoWallpaper = remember(wallpaperFile) {
        val ext = wallpaperFile?.extension?.lowercase().orEmpty()
        ext in setOf("mp4", "webm", "mkv", "mov", "m4v", "3gp")
    }

    Box(
        modifier = modifier
            .background(appearance.tonalBackground)
    ) {
        if (wallpaperFile != null) {
            if (isVideoWallpaper) {
                MutedVideoWallpaper(
                    videoFile = wallpaperFile,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(wallpaperFile)
                        .crossfade(true)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = "Обои",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = wallpaperDim.coerceIn(0f, 0.85f)))
            )
        } else {
            val infiniteTransition = rememberInfiniteTransition(label = "ambientShimmer")
            val phase1 by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 14_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "shimmerPhase1"
            )
            val phase2 by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 19_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "shimmerPhase2"
            )

            val primaryAlpha = if (appearance.isLiquidGlass) 0.34f else 0.16f
            val secondaryAlpha = if (appearance.isLiquidGlass) 0.24f else 0.10f
            val tertiaryAlpha = if (appearance.isLiquidGlass) 0.18f else 0.06f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                appearance.accent.copy(alpha = primaryAlpha + 0.04f * phase1),
                                Color.Transparent
                            ),
                            center = Offset(180f + 420f * phase1, 60f + 180f * phase2),
                            radius = 960f
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                appearance.accentBright.copy(alpha = secondaryAlpha + 0.03f * (1f - phase2)),
                                Color.Transparent
                            ),
                            center = Offset(1140f - 360f * phase2, 660f - 220f * phase1),
                            radius = 860f
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                appearance.accent.copy(alpha = tertiaryAlpha),
                                Color.Transparent
                            ),
                            center = Offset(640f + 220f * (phase1 - 0.5f), 380f + 160f * (phase2 - 0.5f)),
                            radius = 700f
                        )
                    )
            )
        }
    }
}

@Composable
private fun MutedVideoWallpaper(
    videoFile: File,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var playerA by remember(videoFile.absolutePath) { mutableStateOf<MediaPlayer?>(null) }
    var playerB by remember(videoFile.absolutePath) { mutableStateOf<MediaPlayer?>(null) }
    var preparedA by remember(videoFile.absolutePath) { mutableStateOf(false) }
    var preparedB by remember(videoFile.absolutePath) { mutableStateOf(false) }
    var activeSlot by remember(videoFile.absolutePath) { mutableIntStateOf(0) }
    var isHandingOff by remember(videoFile.absolutePath) { mutableStateOf(false) }

    val alphaB by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (activeSlot == 1) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "videoCrossfade"
    )

    fun applyCenterCrop(textureView: TextureView, videoWidth: Int, videoHeight: Int) {
        val viewWidth = textureView.width.toFloat()
        val viewHeight = textureView.height.toFloat()
        if (viewWidth <= 0f || viewHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) return

        val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
        val viewRatio = viewWidth / viewHeight
        val scaleX: Float
        val scaleY: Float
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
        textureView.setTransform(matrix)
    }

    // Zero-freeze handoff: standby is ALREADY pre-seeked to frame 0 while hidden!
    // Never call seekTo(0) right before start() — only seek the old player AFTER it's hidden & paused.
    LaunchedEffect(videoFile.absolutePath, preparedA, preparedB) {
        if (!preparedA) return@LaunchedEffect
        while (true) {
            val active = if (activeSlot == 0) playerA else playerB
            val standby = if (activeSlot == 0) playerB else playerA
            val standbyReady = if (activeSlot == 0) preparedB else preparedA

            if (active != null && standby != null && standbyReady && !isHandingOff) {
                runCatching {
                    val dur = active.duration
                    val pos = active.currentPosition
                    if (dur > 800 && active.isPlaying && (dur - pos) <= 360) {
                        isHandingOff = true
                        standby.start()
                        val oldPlayer = active
                        activeSlot = if (activeSlot == 0) 1 else 0
                        delay(320L)
                        runCatching {
                            oldPlayer.pause()
                            oldPlayer.seekTo(0)
                        }
                        isHandingOff = false
                    }
                }
            }
            delay(25L)
        }
    }

    DisposableEffect(lifecycleOwner, playerA, playerB) {
        val observer = LifecycleEventObserver { _, event ->
            val active = if (activeSlot == 0) playerA else playerB
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> {
                        if (playerA?.isPlaying == true) playerA?.pause()
                        if (playerB?.isPlaying == true) playerB?.pause()
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        if (active != null && !active.isPlaying) active.start()
                    }
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = modifier) {
        // Slot A (base)
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val tv = TextureView(ctx)
                tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var localMp: MediaPlayer? = null
                    private var localSurface: Surface? = null
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                        runCatching {
                            val surface = Surface(st)
                            localSurface = surface
                            val mp = MediaPlayer().apply {
                                setSurface(surface)
                                setDataSource(videoFile.absolutePath)
                                isLooping = false
                                setVolume(0f, 0f)
                                setOnPreparedListener { p ->
                                    p.setVolume(0f, 0f)
                                    applyCenterCrop(tv, p.videoWidth, p.videoHeight)
                                    preparedA = true
                                    if (activeSlot == 0) p.start()
                                }
                                setOnVideoSizeChangedListener { _, vw, vh -> applyCenterCrop(tv, vw, vh) }
                                prepareAsync()
                            }
                            localMp = mp
                            playerA = mp
                        }
                    }
                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                        localMp?.let { mp -> runCatching { applyCenterCrop(tv, mp.videoWidth, mp.videoHeight) } }
                    }
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        preparedA = false
                        runCatching { localMp?.stop() }
                        runCatching { localMp?.release() }
                        localMp = null
                        playerA = null
                        runCatching { localSurface?.release() }
                        localSurface = null
                        return true
                    }
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
                tv
            }
        )

        // Slot B (standby crossfade overlay)
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = alphaB },
            factory = { ctx ->
                val tv = TextureView(ctx)
                tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var localMp: MediaPlayer? = null
                    private var localSurface: Surface? = null
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                        runCatching {
                            val surface = Surface(st)
                            localSurface = surface
                            val mp = MediaPlayer().apply {
                                setSurface(surface)
                                setDataSource(videoFile.absolutePath)
                                isLooping = false
                                setVolume(0f, 0f)
                                setOnPreparedListener { p ->
                                    p.setVolume(0f, 0f)
                                    applyCenterCrop(tv, p.videoWidth, p.videoHeight)
                                    p.seekTo(0)
                                    preparedB = true
                                }
                                setOnVideoSizeChangedListener { _, vw, vh -> applyCenterCrop(tv, vw, vh) }
                                prepareAsync()
                            }
                            localMp = mp
                            playerB = mp
                        }
                    }
                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
                        localMp?.let { mp -> runCatching { applyCenterCrop(tv, mp.videoWidth, mp.videoHeight) } }
                    }
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        preparedB = false
                        runCatching { localMp?.stop() }
                        runCatching { localMp?.release() }
                        localMp = null
                        playerB = null
                        runCatching { localSurface?.release() }
                        localSurface = null
                        return true
                    }
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
                tv
            }
        )
    }
}

@Composable
private fun TopHeaderBar(
    folderCount: Int,
    appCount: Int,
    showPermissionDot: Boolean,
    sessionElapsedMinutes: Int,
    sessionReminderMinutes: Int,
    isVpnActiveProvider: () -> Boolean,
    onRefresh: () -> Unit,
    onAddApps: () -> Unit,
    onCreateFolder: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    val headerShape = RoundedCornerShape(24.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp)
            .pretairSurface(
                appearance = appearance,
                shape = headerShape,
                isHovered = false,
                isAccentTinted = false,
                useHazeBackdrop = true,
                borderWidth = 1.dp
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Brand emblem + title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(appearance.accentBright, appearance.accent)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "P",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "Pretair",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PretairColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = when {
                    appCount == 0 && folderCount == 0 -> "Meta Quest Launcher"
                    folderCount == 0 -> "$appCount ${strings.appsShort}"
                    else -> "$folderCount ${strings.foldersShort} · $appCount ${strings.appsShort}"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = PretairColors.TextSecondary,
                    maxLines = 1
                )
            }
        }

        // Live VR headset clock, session timer, VPN & battery pill (tapping opens Widgets Monitor!)
        QuestStatusPill(
            sessionElapsedMinutes = sessionElapsedMinutes,
            sessionReminderMinutes = sessionReminderMinutes,
            isVpnActiveProvider = isVpnActiveProvider,
            onClick = onOpenWidgets
        )

        VrActionPillButton(
            text = strings.add,
            icon = Icons.Rounded.Add,
            isPrimary = true,
            onClick = onAddApps
        )

        VrActionPillButton(
            text = strings.folder,
            icon = Icons.Rounded.CreateNewFolder,
            isPrimary = false,
            onClick = onCreateFolder
        )

        VrIconPillButton(
            icon = Icons.Rounded.Refresh,
            contentDescription = strings.refresh,
            showBadgeDot = false,
            onClick = onRefresh
        )

        VrIconPillButton(
            icon = Icons.Rounded.Settings,
            contentDescription = strings.settings,
            showBadgeDot = showPermissionDot,
            onClick = onOpenSettings
        )
    }
}

@Composable
private fun QuestStatusPill(
    sessionElapsedMinutes: Int,
    sessionReminderMinutes: Int,
    isVpnActiveProvider: () -> Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val appearance = LocalPretairAppearance.current
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    var timeText by remember { mutableStateOf(timeFormat.format(Date())) }
    var batteryPct by remember { mutableIntStateOf(-1) }
    var isCharging by remember { mutableStateOf(false) }
    var isVpnActive by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        while (true) {
            timeText = timeFormat.format(Date())
            isVpnActive = isVpnActiveProvider()
            val batteryIntent = runCatching {
                context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }.getOrNull()
            if (batteryIntent != null) {
                val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) {
                    batteryPct = (level * 100) / scale
                }
                val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
            delay(15_000L)
        }
    }

    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    appearance.isLiquidGlass && isHovered -> Color.White.copy(alpha = 0.16f)
                    appearance.isLiquidGlass -> Color.White.copy(alpha = 0.08f)
                    isHovered -> appearance.tonalSurfaceHover
                    else -> appearance.tonalSurfaceElevated
                }
            )
            .border(
                1.dp,
                when {
                    isHovered -> appearance.accent
                    appearance.isLiquidGlass -> Color.White.copy(alpha = 0.16f)
                    else -> appearance.tonalBorder
                },
                RoundedCornerShape(16.dp)
            )
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = timeText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = PretairColors.TextPrimary
        )

        if (isVpnActive) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = "VPN активен",
                tint = PretairColors.Success,
                modifier = Modifier.size(16.dp)
            )
        }

        if (sessionReminderMinutes > 0) {
            val timerColor = if (sessionElapsedMinutes >= sessionReminderMinutes) {
                PretairColors.Warning
            } else {
                PretairColors.TextSecondary
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = "Время сессии",
                    tint = timerColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "${sessionElapsedMinutes}м",
                    style = MaterialTheme.typography.labelLarge,
                    color = timerColor
                )
            }
        }

        if (batteryPct in 0..100) {
            val batteryColor = when {
                isCharging -> PretairColors.Success
                batteryPct <= 20 -> PretairColors.Danger
                else -> PretairColors.TextSecondary
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                    contentDescription = "Заряд батареи",
                    tint = batteryColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "$batteryPct%",
                    style = MaterialTheme.typography.labelLarge,
                    color = batteryColor
                )
            }
        }
    }
}

@Composable
private fun VrActionPillButton(
    text: String,
    icon: ImageVector,
    isPrimary: Boolean,
    onClick: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bgColor by animateColorAsState(
        targetValue = when {
            isPrimary && isHovered -> appearance.accentBright
            isPrimary -> appearance.accent
            appearance.isLiquidGlass && isHovered -> Color.White.copy(alpha = 0.22f)
            appearance.isLiquidGlass -> Color.White.copy(alpha = 0.11f)
            isHovered -> appearance.tonalSurfaceHover
            else -> appearance.tonalSurfaceElevated
        },
        animationSpec = tween(140),
        label = "pillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isPrimary -> Color.White.copy(alpha = if (appearance.isLiquidGlass) 0.35f else 0.0f)
            isHovered -> appearance.accent
            appearance.isLiquidGlass -> Color.White.copy(alpha = 0.24f)
            else -> appearance.tonalBorder
        },
        animationSpec = tween(140),
        label = "pillBorder"
    )

    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.2.dp, borderColor, RoundedCornerShape(16.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isPrimary) Color.White else PretairColors.TextPrimary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (isPrimary) Color.White else PretairColors.TextPrimary
        )
    }
}

@Composable
private fun VrIconPillButton(
    icon: ImageVector,
    contentDescription: String,
    showBadgeDot: Boolean,
    onClick: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bgColor by animateColorAsState(
        targetValue = when {
            appearance.isLiquidGlass && isHovered -> Color.White.copy(alpha = 0.22f)
            appearance.isLiquidGlass -> Color.White.copy(alpha = 0.11f)
            isHovered -> appearance.tonalSurfaceHover
            else -> appearance.tonalSurfaceElevated
        },
        animationSpec = tween(140),
        label = "iconBtnBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isHovered -> appearance.accent
            appearance.isLiquidGlass -> Color.White.copy(alpha = 0.24f)
            else -> appearance.tonalBorder
        },
        animationSpec = tween(140),
        label = "iconBtnBorder"
    )

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.2.dp, borderColor, RoundedCornerShape(16.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = PretairColors.TextPrimary,
            modifier = Modifier.size(22.dp)
        )
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(PretairColors.Warning)
                    .border(1.5.dp, PretairColors.Surface, CircleShape)
            )
        }
    }
}

@Composable
private fun EmptyLauncherState(
    onAddApps: () -> Unit,
    onCreateFolder: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .pretairSurface(
                    appearance = appearance,
                    shape = shape,
                    isHovered = false,
                    isAccentTinted = false,
                    useHazeBackdrop = true
                )
                .padding(horizontal = 32.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(appearance.accentSoft)
                    .border(1.dp, appearance.accent.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.RocketLaunch,
                    contentDescription = null,
                    tint = appearance.accent,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = strings.welcomeTitle,
                style = MaterialTheme.typography.titleLarge,
                color = PretairColors.TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = strings.welcomeSub,
                style = MaterialTheme.typography.bodyLarge,
                color = PretairColors.TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAddApps,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = appearance.accent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.addAppsFull, style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onCreateFolder,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Icon(
                        Icons.Rounded.CreateNewFolder,
                        contentDescription = null,
                        tint = PretairColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.createFolderFull, color = PretairColors.TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun TextInputDialog(
    title: String,
    placeholder: String,
    initialValue: String,
    confirmLabel: String,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val appearance = LocalPretairAppearance.current
    var text by remember(initialValue) { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = appearance.tonalSurfaceElevated,
        titleContentColor = PretairColors.TextPrimary,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                placeholder = { Text(placeholder, color = PretairColors.TextMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = appearance.accent,
                    unfocusedBorderColor = appearance.tonalBorder,
                    focusedTextColor = PretairColors.TextPrimary,
                    unfocusedTextColor = PretairColors.TextPrimary,
                    cursorColor = appearance.accent,
                    focusedContainerColor = appearance.tonalSurface,
                    unfocusedContainerColor = appearance.tonalSurface
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onConfirm(text.trim()) },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = appearance.accent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    TextButton(
                        onClick = onSecondaryAction,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(secondaryActionLabel, color = PretairColors.Warning)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(LocalPretairStrings.current.cancel, color = PretairColors.TextSecondary)
                }
            }
        }
    )
}

@Composable
private fun MoveToFolderDialog(
    appLabel: String,
    currentFolderId: String?,
    folders: List<Folder>,
    onSelectFolder: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val strings = LocalPretairStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = appearance.tonalSurfaceElevated,
        titleContentColor = PretairColors.TextPrimary,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(strings.moveToFolder, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = appLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PretairColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "root_home") {
                    FolderPickRow(
                        label = strings.rootHomeOption,
                        icon = Icons.Rounded.Home,
                        isSelected = currentFolderId == null,
                        onClick = { onSelectFolder(null) }
                    )
                }
                items(folders, key = { it.id }) { folder ->
                    FolderPickRow(
                        label = folder.name,
                        icon = Icons.Rounded.Folder,
                        isSelected = currentFolderId == folder.id,
                        onClick = { onSelectFolder(folder.id) }
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text(strings.close, color = PretairColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun FolderPickRow(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val appearance = LocalPretairAppearance.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val bg = when {
        isSelected -> appearance.accentSoft
        isHovered -> appearance.tonalSurfaceHover
        else -> appearance.tonalSurface
    }
    val border = when {
        isSelected || isHovered -> appearance.accent
        else -> appearance.tonalBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) appearance.accent else PretairColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = PretairColors.TextPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Выбрано",
                tint = appearance.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
