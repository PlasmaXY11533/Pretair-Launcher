package com.pretair.launcher.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.text.TextUtils
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pretair.launcher.BuildConfig
import com.pretair.launcher.data.AppScanner
import com.pretair.launcher.data.Folder
import com.pretair.launcher.data.InstalledApp
import com.pretair.launcher.data.LauncherRepository
import com.pretair.launcher.data.LauncherSettings
import com.pretair.launcher.data.LauncherState
import com.pretair.launcher.data.PinnedApp
import com.pretair.launcher.system.InstallLaunchResult
import com.pretair.launcher.system.LauncherAccessibilityService
import com.pretair.launcher.system.MetaStoreAppUpdate
import com.pretair.launcher.system.MetaStoreUpdateChecker
import com.pretair.launcher.system.SystemMonitor
import com.pretair.launcher.system.SystemSnapshot
import com.pretair.launcher.system.UpdateInfo
import com.pretair.launcher.system.UpdateManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface UpdateBannerState {
    data object Hidden : UpdateBannerState
    data object Checking : UpdateBannerState
    data class Available(val info: UpdateInfo) : UpdateBannerState
    data class Downloading(
        val info: UpdateInfo,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateBannerState {
        val progress: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else -1f
    }
    data class ReadyToInstall(val info: UpdateInfo, val apkFile: File) : UpdateBannerState
    data class NeedsInstallPermission(val info: UpdateInfo, val apkFile: File) : UpdateBannerState
    data class Error(val info: UpdateInfo?, val message: String) : UpdateBannerState
}

@Immutable
data class LauncherUiState(
    val launcherState: LauncherState = LauncherState(),
    val installedApps: List<InstalledApp> = emptyList(),
    val installedAppsMap: Map<String, InstalledApp> = emptyMap(),
    val isLoading: Boolean = true,
    val openFolderId: String? = null,
    val hasOverlayPermission: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val hasWriteSecureSettings: Boolean = false,
    val updateState: UpdateBannerState = UpdateBannerState.Hidden,
    val metaStoreUpdates: Map<String, MetaStoreAppUpdate> = emptyMap(),
    val storeIconVersions: Map<String, Int> = emptyMap(),
    val sessionStartMillis: Long = System.currentTimeMillis(),
    val sessionPausedAccumulatedMs: Long = 0L,
    val sessionElapsedMinutes: Int = 0,
    val sessionAlarmTriggered: Boolean = false,
    val sessionAutoCloseRemainingSec: Int? = null,
    val sessionAutoCloseCancelled: Boolean = false,
    val sessionReminderDismissed: Boolean = false,
    val activeVrPackage: String? = null,
    val playtimeMinutes: Map<String, Long> = emptyMap(),
    val hasUsageAccess: Boolean = false,
    val snackbarMessage: String? = null
) {
    val sortedFolders: List<Folder>
        get() = launcherState.folders.sortedBy { it.sortOrder }

    val rootPinnedApps: List<PinnedApp>
        get() = launcherState.pinnedApps
            .filter { it.folderId == null }
            .sortedBy { it.sortOrder }

    fun appsInFolder(folderId: String): List<PinnedApp> =
        launcherState.pinnedApps
            .filter { it.folderId == folderId }
            .sortedBy { it.sortOrder }

    fun resolveLabel(pinnedApp: PinnedApp): String =
        pinnedApp.customLabel?.takeIf { it.isNotBlank() }
            ?: installedAppsMap[pinnedApp.packageName]?.label
            ?: pinnedApp.packageName
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = LauncherRepository(appContext)
    private val scanner = AppScanner(appContext)
    private val updateManager = UpdateManager(appContext)
    private val metaStoreUpdateChecker = MetaStoreUpdateChecker(appContext)
    private val systemMonitor = SystemMonitor(appContext)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var downloadJob: Job? = null
    private var pausedAtMillis: Long? = null
    private var screenReceiverRegistered: Boolean = false

    private val screenStateReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: android.content.Intent?) {
            val pauseEnabled = _uiState.value.launcherState.settings.sessionPauseWhenSleeping
            when (intent?.action) {
                android.content.Intent.ACTION_SCREEN_OFF -> {
                    if (pauseEnabled && pausedAtMillis == null) {
                        pausedAtMillis = System.currentTimeMillis()
                    }
                }
                android.content.Intent.ACTION_SCREEN_ON,
                android.content.Intent.ACTION_USER_PRESENT -> {
                    val p = pausedAtMillis
                    if (p != null) {
                        val delta = (System.currentTimeMillis() - p).coerceAtLeast(0L)
                        pausedAtMillis = null
                        _uiState.update {
                            it.copy(sessionPausedAccumulatedMs = it.sessionPausedAccumulatedMs + delta)
                        }
                    }
                }
            }
        }
    }

    init {
        loadInitialData()
        checkForUpdates(silent = true)
        registerScreenStateReceiver()
        startSessionTimerLoop()
    }

    private fun registerScreenStateReceiver() {
        if (screenReceiverRegistered) return
        runCatching {
            val filter = android.content.IntentFilter().apply {
                addAction(android.content.Intent.ACTION_SCREEN_OFF)
                addAction(android.content.Intent.ACTION_SCREEN_ON)
                addAction(android.content.Intent.ACTION_USER_PRESENT)
            }
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(screenStateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                appContext.registerReceiver(screenStateReceiver, filter)
            }
            screenReceiverRegistered = true
        }
    }

    private fun startSessionTimerLoop() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1_000L)
                val state = _uiState.value
                val settings = state.launcherState.settings
                val reminderMin = settings.sessionReminderMinutes
                if (reminderMin <= 0) {
                    if (state.sessionAutoCloseRemainingSec != null || state.sessionAlarmTriggered) {
                        _uiState.update {
                            it.copy(
                                sessionElapsedMinutes = 0,
                                sessionAlarmTriggered = false,
                                sessionAutoCloseRemainingSec = null,
                                sessionAutoCloseCancelled = false
                            )
                        }
                    }
                    continue
                }

                // Compute elapsed playtime minus paused sleep duration
                val now = System.currentTimeMillis()
                val livePaused = pausedAtMillis?.let { (now - it).coerceAtLeast(0L) } ?: 0L
                val activeMs = (now - state.sessionStartMillis - state.sessionPausedAccumulatedMs - livePaused)
                    .coerceAtLeast(0L)
                val elapsedMin = (activeMs / 60_000L).toInt()

                if (elapsedMin >= reminderMin) {
                    val shouldTriggerAlarm = !state.sessionAlarmTriggered
                    var nextRemaining = state.sessionAutoCloseRemainingSec

                    if (settings.sessionAutoCloseGame && !state.sessionAutoCloseCancelled) {
                        if (nextRemaining == null) {
                            nextRemaining = 600 // 10 minutes grace period
                        } else if (nextRemaining > 0) {
                            nextRemaining -= 1
                        }
                    } else {
                        nextRemaining = null
                    }

                    _uiState.update {
                        it.copy(
                            sessionElapsedMinutes = elapsedMin,
                            sessionAlarmTriggered = true,
                            sessionAutoCloseRemainingSec = nextRemaining
                        )
                    }

                    if (shouldTriggerAlarm && settings.sessionAlarmSoundEnabled) {
                        viewModelScope.launch {
                            com.pretair.launcher.system.SessionAlarmPlayer.playChime()
                        }
                    }

                    if (nextRemaining == 0 && settings.sessionAutoCloseGame && !state.sessionAutoCloseCancelled) {
                        closeActiveVrGame()
                        _uiState.update {
                            it.copy(
                                sessionAutoCloseRemainingSec = null,
                                sessionAutoCloseCancelled = true
                            )
                        }
                    }
                } else if (elapsedMin != state.sessionElapsedMinutes) {
                    _uiState.update { it.copy(sessionElapsedMinutes = elapsedMin) }
                }
            }
        }
    }

    fun cancelSessionAutoClose() {
        _uiState.update {
            it.copy(
                sessionAutoCloseCancelled = true,
                sessionAutoCloseRemainingSec = null
            )
        }
        postMessage("Автозакрытие игры отменено")
    }

    override fun onCleared() {
        if (screenReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(screenStateReceiver) }
            screenReceiverRegistered = false
        }
        super.onCleared()
    }

    private fun loadInitialData() {
        // Fast path: show saved state immediately (<50ms) without waiting for PackageManager scan
        viewModelScope.launch {
            val savedState = repository.loadState()
            val canWriteSecure = hasWriteSecureSettingsPermission(appContext)
            var accessibility = isAccessibilityServiceEnabled(appContext)
            if (!accessibility && canWriteSecure && savedState.settings.autoLaunchOnWake) {
                accessibility = tryEnableAccessibilityService(appContext)
            }
            val overlay = Settings.canDrawOverlays(appContext)
            _uiState.update {
                it.copy(
                    launcherState = savedState,
                    isLoading = false,
                    hasOverlayPermission = overlay,
                    isAccessibilityEnabled = accessibility,
                    hasWriteSecureSettings = canWriteSecure
                )
            }
        }

        // Background scan of installed packages + Meta Store updates for pinned apps
        viewModelScope.launch {
            val installed = scanner.scanInstalledApps()
            val installedMap = installed.associateBy { app -> app.packageName }
            _uiState.update {
                it.copy(
                    installedApps = installed,
                    installedAppsMap = installedMap
                )
            }
            detectActiveVrGame()
            refreshMetaStoreUpdatesInternal(installedMap)
        }
    }

    private fun refreshMetaStoreUpdatesInternal(installedMap: Map<String, InstalledApp>) {
        val pinnedPackages = _uiState.value.launcherState.pinnedApps.map { it.packageName }.toSet()
        val pinnedInstalled = pinnedPackages.mapNotNull { installedMap[it] }
        if (pinnedInstalled.isEmpty()) return

        viewModelScope.launch {
            val updates = runCatching {
                metaStoreUpdateChecker.checkUpdatesForApps(pinnedInstalled) { updatedPkg ->
                    scanner.invalidateIcon(updatedPkg)
                    _uiState.update { state ->
                        val nextVer = (state.storeIconVersions[updatedPkg] ?: 0) + 1
                        state.copy(
                            storeIconVersions = state.storeIconVersions + (updatedPkg to nextVer)
                        )
                    }
                }
            }.getOrDefault(emptyMap())
            _uiState.update { it.copy(metaStoreUpdates = updates) }
        }
    }

    fun openMetaStoreUpdate(storeAppId: String) {
        if (!metaStoreUpdateChecker.openInMetaStore(storeAppId)) {
            postMessage("Не удалось открыть Meta Store")
        }
    }

    fun clearAllHomeItems() {
        viewModelScope.launch {
            val updated = repository.clearAllHomeItems()
            _uiState.update { it.copy(launcherState = updated, openFolderId = null) }
            postMessage("Главный экран очищен")
        }
    }

    fun toggleDockPackage(packageName: String) {
        viewModelScope.launch {
            val wasInDock = packageName in _uiState.value.launcherState.dockPackages
            val updated = repository.toggleDockPackage(packageName)
            _uiState.update { it.copy(launcherState = updated) }
            postMessage(if (wasInDock) "Убрано из Dock" else "Добавлено в Dock")
        }
    }

    fun saveDockOrder(orderedPackages: List<String>) {
        viewModelScope.launch {
            val updated = repository.saveDockOrder(orderedPackages)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun setFolderLocked(folderId: String, locked: Boolean, newPinCode: String? = null) {
        viewModelScope.launch {
            val updated = repository.setFolderLocked(folderId, locked, newPinCode)
            _uiState.update {
                it.copy(
                    launcherState = updated,
                    openFolderId = if (locked && it.openFolderId == folderId) null else it.openFolderId
                )
            }
            postMessage(if (locked) "Папка защищена PIN-кодом" else "PIN-код с папки снят")
        }
    }

    fun resetAppearanceSettings() {
        viewModelScope.launch {
            repository.clearWallpaper()
            val defaults = LauncherSettings()
            val updated = repository.updateSettings { current ->
                current.copy(
                    uiStyle = defaults.uiStyle,
                    accentColorHex = defaults.accentColorHex,
                    backgroundColorHex = defaults.backgroundColorHex,
                    uiScale = defaults.uiScale,
                    surfaceOpacity = defaults.surfaceOpacity,
                    glassBlurDp = defaults.glassBlurDp,
                    wallpaperPath = null,
                    wallpaperDim = defaults.wallpaperDim,
                    seasonalEffect = defaults.seasonalEffect,
                    iconScale = defaults.iconScale,
                    fontScale = defaults.fontScale,
                    fontId = defaults.fontId,
                    cornerRadiusScale = defaults.cornerRadiusScale,
                    tintIconsWithAccent = defaults.tintIconsWithAccent,
                    useBannerCards = defaults.useBannerCards
                )
            }
            _uiState.update { it.copy(launcherState = updated) }
            postMessage("Настройки интерфейса сброшены по умолчанию")
        }
    }

    fun resetSessionTimer() {
        pausedAtMillis = null
        _uiState.update {
            it.copy(
                sessionStartMillis = System.currentTimeMillis(),
                sessionPausedAccumulatedMs = 0L,
                sessionElapsedMinutes = 0,
                sessionAlarmTriggered = false,
                sessionAutoCloseRemainingSec = null,
                sessionAutoCloseCancelled = false,
                sessionReminderDismissed = false
            )
        }
        postMessage("Таймер игровой сессии сброшен")
    }

    fun dismissSessionReminder() {
        _uiState.update { it.copy(sessionReminderDismissed = true) }
    }

    fun moveFolderOrder(folderId: String, delta: Int) {
        viewModelScope.launch {
            val updated = repository.moveFolderOrder(folderId, delta)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun moveFolderToIndex(folderId: String, targetIndex: Int) {
        viewModelScope.launch {
            val updated = repository.moveFolderToIndex(folderId, targetIndex)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun movePinnedAppOrder(packageName: String, delta: Int) {
        viewModelScope.launch {
            val updated = repository.movePinnedAppOrder(packageName, delta)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun movePinnedAppToIndex(packageName: String, targetIndex: Int) {
        viewModelScope.launch {
            val updated = repository.movePinnedAppToIndex(packageName, targetIndex)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun saveFoldersOrder(orderedIds: List<String>) {
        viewModelScope.launch {
            val updated = repository.saveFoldersOrder(orderedIds)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun savePinnedAppsOrder(orderedPackages: List<String>) {
        viewModelScope.launch {
            val updated = repository.savePinnedAppsOrder(orderedPackages)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun setCustomAppIcon(packageName: String, uri: Uri) {
        viewModelScope.launch {
            val updated = repository.setCustomAppIconFromUri(packageName, uri)
            if (updated != null) {
                _uiState.update { it.copy(launcherState = updated) }
                postMessage("Обложка приложения обновлена")
            } else {
                postMessage("Не удалось загрузить изображение")
            }
        }
    }

    fun clearCustomAppIcon(packageName: String) {
        viewModelScope.launch {
            val updated = repository.clearCustomAppIcon(packageName)
            _uiState.update { it.copy(launcherState = updated) }
            postMessage("Возвращена стандартная иконка")
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val ok = repository.exportStateToUri(uri)
            if (ok) postMessage("Резервная копия сохранена")
            else postMessage("Не удалось экспортировать настройки")
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val restored = repository.importStateFromUri(uri)
            if (restored != null) {
                _uiState.update { it.copy(launcherState = restored, openFolderId = null) }
                refreshMetaStoreUpdatesInternal(_uiState.value.installedAppsMap)
                postMessage("Настройки и папки успешно восстановлены")
            } else {
                postMessage("Файл повреждён или не является копией Pretair")
            }
        }
    }

    fun onActivityResumed() {
        refreshPermissionStatus()
        // If user just returned from granting "Install unknown apps", immediately trigger installer!
        val currentUpdate = _uiState.value.updateState
        if (currentUpdate is UpdateBannerState.NeedsInstallPermission &&
            updateManager.canRequestPackageInstalls()
        ) {
            installDownloadedUpdate(currentUpdate.info, currentUpdate.apkFile)
        }
        // Re-scan installed versions so Meta Store update badges disappear automatically after an app updates
        refreshInstalledApps(recheckStore = false)
        // Immediately detect if user resumed Pretair while inside a VR game
        detectActiveVrGame()
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (_uiState.value.updateState is UpdateBannerState.Downloading) return
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(updateState = UpdateBannerState.Checking) }
            }
            val result = updateManager.checkForUpdate(BuildConfig.VERSION_NAME)
            result.fold(
                onSuccess = { info ->
                    if (info != null) {
                        _uiState.update { it.copy(updateState = UpdateBannerState.Available(info)) }
                    } else {
                        _uiState.update { it.copy(updateState = UpdateBannerState.Hidden) }
                        if (!silent) {
                            postMessage("Установлена последняя версия (v${BuildConfig.VERSION_NAME})")
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(updateState = UpdateBannerState.Hidden) }
                    if (!silent) {
                        postMessage("Не удалось проверить обновления: ${err.message ?: "нет сети"}")
                    }
                }
            )
        }
    }

    fun startUpdateDownload(info: UpdateInfo) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    updateState = UpdateBannerState.Downloading(
                        info = info,
                        downloadedBytes = 0L,
                        totalBytes = info.apkSizeBytes
                    )
                )
            }

            val downloadResult = updateManager.downloadApk(info) { downloaded, total ->
                _uiState.update { state ->
                    if (state.updateState is UpdateBannerState.Downloading) {
                        state.copy(
                            updateState = UpdateBannerState.Downloading(
                                info = info,
                                downloadedBytes = downloaded,
                                totalBytes = total
                            )
                        )
                    } else {
                        state
                    }
                }
            }

            downloadResult.fold(
                onSuccess = { apkFile ->
                    installDownloadedUpdate(info, apkFile)
                },
                onFailure = { err ->
                    if (err is kotlinx.coroutines.CancellationException) {
                        _uiState.update { it.copy(updateState = UpdateBannerState.Available(info)) }
                    } else {
                        _uiState.update {
                            it.copy(
                                updateState = UpdateBannerState.Error(
                                    info = info,
                                    message = err.message ?: "Ошибка скачивания"
                                )
                            )
                        }
                    }
                }
            )
        }
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    fun installDownloadedUpdate(info: UpdateInfo, apkFile: File) {
        when (updateManager.triggerSystemInstall(apkFile)) {
            InstallLaunchResult.LAUNCHED -> {
                _uiState.update { it.copy(updateState = UpdateBannerState.ReadyToInstall(info, apkFile)) }
            }
            InstallLaunchResult.NEEDS_PERMISSION -> {
                _uiState.update {
                    it.copy(updateState = UpdateBannerState.NeedsInstallPermission(info, apkFile))
                }
                updateManager.openInstallPermissionSettings()
            }
            InstallLaunchResult.FAILED -> {
                _uiState.update {
                    it.copy(
                        updateState = UpdateBannerState.Error(
                            info = info,
                            message = "Не удалось открыть установщик APK"
                        )
                    )
                }
            }
        }
    }

    fun openInstallPermissionSettings() {
        updateManager.openInstallPermissionSettings()
    }

    fun dismissUpdateBanner() {
        downloadJob?.cancel()
        downloadJob = null
        _uiState.update { it.copy(updateState = UpdateBannerState.Hidden) }
    }

    fun refreshInstalledApps(recheckStore: Boolean = true) {
        viewModelScope.launch {
            val installed = scanner.scanInstalledApps()
            val installedMap = installed.associateBy { app -> app.packageName }
            _uiState.update { state ->
                // Immediately remove any Meta Store update badge if installed versionCode caught up!
                val prunedUpdates = state.metaStoreUpdates.filter { (pkg, update) ->
                    val currentVer = installedMap[pkg]?.versionCode ?: 0L
                    currentVer < update.latestVersionCode
                }
                state.copy(
                    installedApps = installed,
                    installedAppsMap = installedMap,
                    metaStoreUpdates = prunedUpdates
                )
            }
            if (recheckStore) {
                refreshMetaStoreUpdatesInternal(installedMap)
            }
        }
    }

    fun refreshPermissionStatus() {
        val canWriteSecure = hasWriteSecureSettingsPermission(appContext)
        var accessibility = isAccessibilityServiceEnabled(appContext)
        if (!accessibility && canWriteSecure && _uiState.value.launcherState.settings.autoLaunchOnWake) {
            accessibility = tryEnableAccessibilityService(appContext)
        }
        val overlay = Settings.canDrawOverlays(appContext)
        val hasUsage = com.pretair.launcher.system.UsageStatsHelper.hasUsageAccess(appContext)
        _uiState.update {
            it.copy(
                hasOverlayPermission = overlay,
                isAccessibilityEnabled = accessibility,
                hasWriteSecureSettings = canWriteSecure,
                hasUsageAccess = hasUsage
            )
        }
        if (hasUsage) {
            refreshPlaytimeStats()
        }
    }

    fun refreshPlaytimeStats() {
        viewModelScope.launch {
            val stats = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.pretair.launcher.system.UsageStatsHelper.queryPlaytimeMinutes(appContext)
            }
            _uiState.update {
                it.copy(
                    playtimeMinutes = stats,
                    hasUsageAccess = com.pretair.launcher.system.UsageStatsHelper.hasUsageAccess(appContext)
                )
            }
        }
    }

    fun openUsageAccessSettings() {
        com.pretair.launcher.system.UsageStatsHelper.openUsageAccessSettings(appContext)
    }

    fun addQuickNote(title: String, content: String, isUrl: Boolean) {
        viewModelScope.launch {
            val updated = repository.addQuickNote(title, content, isUrl)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun deleteQuickNote(noteId: String) {
        viewModelScope.launch {
            val updated = repository.deleteQuickNote(noteId)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun hidePackage(packageName: String) {
        viewModelScope.launch {
            val updated = repository.hidePackage(packageName)
            _uiState.update { it.copy(launcherState = updated) }
            postMessage("Приложение скрыто (вернуть можно в Расширениях)")
        }
    }

    fun unhidePackage(packageName: String) {
        viewModelScope.launch {
            val updated = repository.unhidePackage(packageName)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun addWallpaperToSlideshow(uri: Uri) {
        viewModelScope.launch {
            val updated = repository.addWallpaperToSlideshow(uri)
            if (updated != null) {
                _uiState.update { it.copy(launcherState = updated) }
                postMessage("Добавлено в слайдшоу (${updated.settings.wallpaperSlideshowPaths.size})")
            } else {
                postMessage("Не удалось добавить файл в слайдшоу")
            }
        }
    }

    fun clearWallpaperSlideshow() {
        viewModelScope.launch {
            val updated = repository.clearWallpaperSlideshow()
            _uiState.update { it.copy(launcherState = updated) }
            postMessage("Слайдшоу очищено")
        }
    }

    fun rotateSlideshowWallpaper() {
        val list = _uiState.value.launcherState.settings.wallpaperSlideshowPaths
        if (list.size < 2) return
        val curIdx = list.indexOf(_uiState.value.launcherState.settings.wallpaperPath)
        val nextPath = list[(curIdx + 1) % list.size]
        updateSettings { it.copy(wallpaperPath = nextPath) }
    }

    fun playUiClick() {
        com.pretair.launcher.system.UiSoundPlayer.playClick(
            appContext,
            _uiState.value.launcherState.settings.uiSoundsEnabled
        )
    }

    fun triggerGlobalAction(action: Int) {
        val svc = LauncherAccessibilityService.instance
        if (svc != null) {
            runCatching { svc.performGlobalAction(action) }
        } else {
            postMessage("Нужен активный Accessibility Service")
        }
    }

    fun readSystemSnapshot(): SystemSnapshot = systemMonitor.readSnapshot()

    fun isVpnActive(): Boolean = systemMonitor.isVpnConnected()

    fun openSystemAction(action: String) {
        if (!systemMonitor.openSystemAction(action)) {
            postMessage("Не удалось открыть системный раздел")
        }
    }

    fun clearUpdateCache() {
        systemMonitor.clearUpdateCache()
        postMessage("Кэш обновлений очищен")
    }

    fun launchApp(packageName: String) {
        val launched = scanner.launchApp(packageName)
        if (launched) {
            val isVr = _uiState.value.installedAppsMap[packageName]?.isVrApp == true
            viewModelScope.launch {
                val updated = repository.recordRecentLaunch(packageName)
                _uiState.update {
                    it.copy(
                        launcherState = updated,
                        activeVrPackage = if (isVr) packageName else it.activeVrPackage
                    )
                }
            }
        } else {
            postMessage("Не удалось запустить приложение ($packageName)")
        }
    }

    fun openMetaStorePageForPackage(packageName: String) {
        val update = _uiState.value.metaStoreUpdates[packageName]
        if (update != null) {
            openMetaStoreUpdate(update.storeAppId)
            return
        }
        val opened = runCatching {
            val intent = android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("oculus.store://link/products?item_id=$packageName")
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                val webIntent = android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://www.meta.com/experiences/search/?q=$packageName")
                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(webIntent)
            }
        }
    }

    fun detectActiveVrGame() {
        val installedMap = _uiState.value.installedAppsMap
        // 1. Real-time ground truth from LauncherAccessibilityService (works even from Quest Library!)
        val svcPkg = LauncherAccessibilityService.currentForegroundVrPackage
        if (svcPkg != null && svcPkg != appContext.packageName) {
            if (_uiState.value.activeVrPackage != svcPkg) {
                _uiState.update { it.copy(activeVrPackage = svcPkg) }
            }
            return
        }

        // 2. Backup: check UsageEvents (ACTIVITY_RESUMED / ACTIVITY_PAUSED) if GET_USAGE_STATS is granted
        val detectedFromEvents = runCatching {
            val usm = appContext.getSystemService(Context.USAGE_STATS_SERVICE) as? android.app.usage.UsageStatsManager
                ?: return@runCatching null
            val end = System.currentTimeMillis()
            val start = end - 30 * 60_000L
            val events = usm.queryEvents(start, end)
            val event = android.app.usage.UsageEvents.Event()
            var lastVrPkg: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (pkg == appContext.packageName) continue
                when (event.eventType) {
                    android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED -> {
                        if (pkg == "com.oculus.vrshell") {
                            lastVrPkg = null
                        } else if (installedMap[pkg]?.isVrApp == true) {
                            lastVrPkg = pkg
                        }
                    }
                    android.app.usage.UsageEvents.Event.ACTIVITY_STOPPED,
                    android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED -> {
                        if (pkg == lastVrPkg && pkg == "com.oculus.vrshell") {
                            lastVrPkg = null
                        }
                    }
                }
            }
            lastVrPkg
        }.getOrNull()

        if (detectedFromEvents != null) {
            _uiState.update { it.copy(activeVrPackage = detectedFromEvents) }
        } else if (LauncherAccessibilityService.instance != null && svcPkg == null) {
            // AccessibilityService explicitly sees Quest Home (no VR game running)
            if (_uiState.value.activeVrPackage != null) {
                _uiState.update { it.copy(activeVrPackage = null) }
            }
        }
    }

    fun closeActiveVrGame() {
        val pkg = _uiState.value.activeVrPackage ?: return
        runCatching {
            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            am?.killBackgroundProcesses(pkg)
        }
        // Return cleanly to Horizon OS home / exit the immersive VR game space
        runCatching {
            val homeIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_HOME)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(homeIntent)
        }
        _uiState.update { it.copy(activeVrPackage = null) }
    }

    fun openFolder(folderId: String?) {
        _uiState.update { it.copy(openFolderId = folderId) }
    }

    fun createFolder(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val updated = repository.createFolder(name)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun renameFolder(folderId: String, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            val updated = repository.renameFolder(folderId, newName)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun setFolderPreviewGridSize(folderId: String, gridSize: Int) {
        viewModelScope.launch {
            val updated = repository.setFolderPreviewGridSize(folderId, gridSize)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            val updated = repository.deleteFolder(folderId)
            _uiState.update { state ->
                state.copy(
                    launcherState = updated,
                    openFolderId = if (state.openFolderId == folderId) null else state.openFolderId
                )
            }
            postMessage("Папка удалена, приложения перенесены на главный экран")
        }
    }

    fun syncPinnedApps(selectedPackages: Set<String>, defaultFolderId: String? = null) {
        viewModelScope.launch {
            val updated = if (defaultFolderId != null) {
                repository.syncFolderApps(defaultFolderId, selectedPackages)
            } else {
                repository.syncPinnedApps(selectedPackages, null)
            }
            _uiState.update { it.copy(launcherState = updated) }
            refreshMetaStoreUpdatesInternal(_uiState.value.installedAppsMap)
        }
    }

    fun moveAppToFolder(packageName: String, folderId: String?) {
        viewModelScope.launch {
            val updated = repository.moveAppToFolder(packageName, folderId)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun renamePinnedApp(packageName: String, customLabel: String?) {
        viewModelScope.launch {
            val updated = repository.renamePinnedApp(packageName, customLabel)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun unpinApp(packageName: String) {
        viewModelScope.launch {
            val updated = repository.unpinApp(packageName)
            _uiState.update { it.copy(launcherState = updated) }
        }
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch {
            val updated = repository.updateSettings(transform)
            _uiState.update { it.copy(launcherState = updated) }
            if (updated.settings.autoLaunchOnWake &&
                !isAccessibilityServiceEnabled(appContext) &&
                hasWriteSecureSettingsPermission(appContext)
            ) {
                val restored = tryEnableAccessibilityService(appContext)
                if (restored) {
                    _uiState.update { it.copy(isAccessibilityEnabled = true) }
                    postMessage("Отслеживание пробуждения автоматически активировано")
                }
            }
        }
    }

    fun setWallpaperFromUri(uri: Uri) {
        viewModelScope.launch {
            val updated = repository.saveWallpaperFromUri(uri)
            if (updated != null) {
                _uiState.update { it.copy(launcherState = updated) }
                postMessage("Обои обновлены")
            } else {
                postMessage("Не удалось загрузить выбранный файл")
            }
        }
    }

    fun clearWallpaper() {
        viewModelScope.launch {
            val updated = repository.clearWallpaper()
            _uiState.update { it.copy(launcherState = updated) }
            postMessage("Обои сброшены")
        }
    }

    fun setCustomFontFromUri(uri: Uri) {
        viewModelScope.launch {
            val displayName = runCatching {
                appContext.contentResolver.query(
                    uri,
                    arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull()

            val updated = repository.saveCustomFontFromUri(uri, displayName)
            if (updated != null) {
                _uiState.update { it.copy(launcherState = updated) }
                postMessage("Шрифт «${updated.settings.customFontName ?: "Свой"}» применён")
            } else {
                postMessage("Не удалось загрузить файл шрифта (.ttf / .otf)")
            }
        }
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? = scanner.loadAppIcon(packageName)

    fun getCachedIcon(packageName: String): ImageBitmap? = scanner.getCachedIcon(packageName)

    fun postMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    companion object {
        fun hasWriteSecureSettingsPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.WRITE_SECURE_SETTINGS
            ) == PackageManager.PERMISSION_GRANTED

        fun tryEnableAccessibilityService(context: Context): Boolean {
            if (!hasWriteSecureSettingsPermission(context)) return false
            return runCatching {
                val resolver = context.contentResolver
                val expected = ComponentName(context, LauncherAccessibilityService::class.java)
                val expectedShort = expected.flattenToShortString()
                val existing = Settings.Secure.getString(
                    resolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                ).orEmpty()

                val services = existing.split(':')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toMutableList()

                val alreadyPresent = services.any { raw ->
                    val parsed = ComponentName.unflattenFromString(raw)
                    parsed == expected ||
                        raw.equals(expectedShort, ignoreCase = true) ||
                        raw.equals(expected.flattenToString(), ignoreCase = true)
                }

                if (!alreadyPresent) {
                    services.add(expectedShort)
                    Settings.Secure.putString(
                        resolver,
                        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                        services.joinToString(":")
                    )
                }

                Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
                isAccessibilityServiceEnabled(context)
            }.getOrDefault(false)
        }

        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            val expectedComponent = ComponentName(context, LauncherAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val raw = splitter.next()
                val parsed = ComponentName.unflattenFromString(raw)
                if (parsed != null && parsed == expectedComponent) {
                    return true
                }
                if (raw.equals(expectedComponent.flattenToShortString(), ignoreCase = true) ||
                    raw.equals(expectedComponent.flattenToString(), ignoreCase = true)
                ) {
                    return true
                }
            }
            return false
        }
    }
}
