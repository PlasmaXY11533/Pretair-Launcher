package com.pretair.launcher.data

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class LauncherRepository(context: Context) {

    private val appContext = context.applicationContext
    private val stateFile = File(appContext.filesDir, STATE_FILE_NAME)
    private val tempFile = File(appContext.filesDir, "$STATE_FILE_NAME.tmp")
    private val mutex = Mutex()

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun loadStateSync(): LauncherState {
        return synchronized(FILE_LOCK) {
            if (!stateFile.exists()) return@synchronized LauncherState()
            runCatching {
                val raw = stateFile.readText(Charsets.UTF_8)
                if (raw.isBlank()) LauncherState() else json.decodeFromString<LauncherState>(raw)
            }.getOrDefault(LauncherState())
        }
    }

    suspend fun loadState(): LauncherState = mutex.withLock {
        withContext(Dispatchers.IO) {
            loadStateSync()
        }
    }

    suspend fun saveState(state: LauncherState) = mutex.withLock {
        withContext(Dispatchers.IO) {
            writeStateSync(state)
        }
    }

    suspend fun updateState(transform: (LauncherState) -> LauncherState): LauncherState =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val current = loadStateSync()
                val updated = transform(current)
                writeStateSync(updated)
                updated
            }
        }

    suspend fun createFolder(name: String): LauncherState = updateState { state ->
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@updateState state
        val nextOrder = (state.folders.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val newFolder = Folder(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            sortOrder = nextOrder
        )
        state.copy(folders = state.folders + newFolder)
    }

    suspend fun renameFolder(folderId: String, newName: String): LauncherState = updateState { state ->
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return@updateState state
        state.copy(
            folders = state.folders.map { folder ->
                if (folder.id == folderId) folder.copy(name = trimmed) else folder
            }
        )
    }

    suspend fun setFolderPreviewGridSize(folderId: String, gridSize: Int): LauncherState =
        updateState { state ->
            val clamped = gridSize.coerceIn(2, 4)
            state.copy(
                folders = state.folders.map { folder ->
                    if (folder.id == folderId) folder.copy(previewGridSize = clamped) else folder
                }
            )
        }

    suspend fun deleteFolder(folderId: String): LauncherState = updateState { state ->
        val remainingFolders = state.folders
            .filterNot { it.id == folderId }
            .sortedBy { it.sortOrder }
            .mapIndexed { index, folder -> folder.copy(sortOrder = index) }

        val updatedApps = state.pinnedApps.map { app ->
            if (app.folderId == folderId) app.copy(folderId = null) else app
        }

        state.copy(
            folders = remainingFolders,
            pinnedApps = updatedApps
        )
    }

    suspend fun syncPinnedApps(
        selectedPackages: Set<String>,
        defaultFolderId: String? = null
    ): LauncherState = updateState { state ->
        val existingByPackage = state.pinnedApps.associateBy { it.packageName }
        val keptApps = state.pinnedApps.filter { it.packageName in selectedPackages }
        var nextOrder = (keptApps.maxOfOrNull { it.sortOrder } ?: -1) + 1

        val newlyAdded = selectedPackages
            .filterNot { it in existingByPackage }
            .sorted()
            .map { pkg ->
                PinnedApp(
                    packageName = pkg,
                    folderId = defaultFolderId,
                    customLabel = null,
                    sortOrder = nextOrder++
                )
            }

        state.copy(pinnedApps = keptApps + newlyAdded)
    }

    /**
     * Synchronizes the exact set of apps assigned to [targetFolderId].
     * - Selected apps that are not yet pinned are added directly to [targetFolderId].
     * - Selected apps that are currently on home screen or in another folder are moved into [targetFolderId].
     * - Apps previously in [targetFolderId] that are unchecked are returned to the home screen (folderId = null).
     */
    suspend fun syncFolderApps(
        targetFolderId: String,
        selectedPackages: Set<String>
    ): LauncherState = updateState { state ->
        val updatedExisting = state.pinnedApps.map { app ->
            when {
                app.packageName in selectedPackages -> app.copy(folderId = targetFolderId)
                app.folderId == targetFolderId -> app.copy(folderId = null)
                else -> app
            }
        }
        val existingPkgs = state.pinnedApps.map { it.packageName }.toSet()
        var nextOrder = (updatedExisting.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val newlyAdded = selectedPackages
            .filterNot { it in existingPkgs }
            .sorted()
            .map { pkg ->
                PinnedApp(
                    packageName = pkg,
                    folderId = targetFolderId,
                    customLabel = null,
                    sortOrder = nextOrder++
                )
            }
        state.copy(pinnedApps = updatedExisting + newlyAdded)
    }

    suspend fun moveAppToFolder(packageName: String, folderId: String?): LauncherState =
        updateState { state ->
            state.copy(
                pinnedApps = state.pinnedApps.map { app ->
                    if (app.packageName == packageName) app.copy(folderId = folderId) else app
                }
            )
        }

    suspend fun renamePinnedApp(packageName: String, customLabel: String?): LauncherState =
        updateState { state ->
            val normalized = customLabel?.trim()?.takeIf { it.isNotEmpty() }
            state.copy(
                pinnedApps = state.pinnedApps.map { app ->
                    if (app.packageName == packageName) app.copy(customLabel = normalized) else app
                }
            )
        }

    suspend fun unpinApp(packageName: String): LauncherState = updateState { state ->
        state.copy(
            pinnedApps = state.pinnedApps.filterNot { it.packageName == packageName }
        )
    }

    suspend fun recordRecentLaunch(packageName: String, maxItems: Int = 6): LauncherState =
        updateState { state ->
            val updatedRecents = (listOf(packageName) + state.recentPackages.filterNot { it == packageName })
                .take(maxItems)
            val newCount = (state.launchCounts[packageName] ?: 0) + 1
            val updatedCounts = state.launchCounts + (packageName to newCount)
            val updatedTimestamps = state.lastLaunchedAt + (packageName to System.currentTimeMillis())
            state.copy(
                recentPackages = updatedRecents,
                launchCounts = updatedCounts,
                lastLaunchedAt = updatedTimestamps
            )
        }

    suspend fun toggleDockPackage(packageName: String, maxItems: Int = 6): LauncherState =
        updateState { state ->
            val updated = if (packageName in state.dockPackages) {
                state.dockPackages - packageName
            } else {
                (state.dockPackages + packageName).take(maxItems)
            }
            state.copy(dockPackages = updated)
        }

    suspend fun saveDockOrder(orderedPackages: List<String>): LauncherState =
        updateState { state ->
            state.copy(dockPackages = orderedPackages)
        }

    suspend fun setFolderLocked(folderId: String, locked: Boolean, newPinCode: String? = null): LauncherState =
        updateState { state ->
            val nextPin = newPinCode ?: state.settings.folderPinCode
            state.copy(
                folders = state.folders.map { folder ->
                    if (folder.id == folderId) folder.copy(isLocked = locked) else folder
                },
                settings = if (nextPin != null) state.settings.copy(folderPinCode = nextPin) else state.settings
            )
        }

    suspend fun clearAllHomeItems(): LauncherState = updateState { state ->
        state.copy(
            folders = emptyList(),
            pinnedApps = emptyList(),
            dockPackages = emptyList()
        )
    }

    suspend fun moveFolderOrder(folderId: String, delta: Int): LauncherState = updateState { state ->
        val sorted = state.folders.sortedBy { it.sortOrder }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == folderId }
        val targetIdx = idx + delta
        if (idx < 0 || targetIdx !in sorted.indices) return@updateState state
        val moved = sorted.removeAt(idx)
        sorted.add(targetIdx, moved)
        state.copy(
            folders = sorted.mapIndexed { index, folder -> folder.copy(sortOrder = index) }
        )
    }

    suspend fun moveFolderToIndex(folderId: String, targetIndex: Int): LauncherState = updateState { state ->
        val sorted = state.folders.sortedBy { it.sortOrder }.toMutableList()
        val fromIdx = sorted.indexOfFirst { it.id == folderId }
        if (fromIdx < 0) return@updateState state
        val toIdx = targetIndex.coerceIn(0, sorted.lastIndex)
        if (fromIdx == toIdx) return@updateState state
        val moved = sorted.removeAt(fromIdx)
        sorted.add(toIdx, moved)
        state.copy(
            folders = sorted.mapIndexed { index, folder -> folder.copy(sortOrder = index) }
        )
    }

    suspend fun movePinnedAppOrder(packageName: String, delta: Int): LauncherState = updateState { state ->
        val targetApp = state.pinnedApps.firstOrNull { it.packageName == packageName } ?: return@updateState state
        val scopeApps = state.pinnedApps
            .filter { it.folderId == targetApp.folderId }
            .sortedBy { it.sortOrder }
            .toMutableList()
        val idx = scopeApps.indexOfFirst { it.packageName == packageName }
        val targetIdx = idx + delta
        if (idx < 0 || targetIdx !in scopeApps.indices) return@updateState state

        val moved = scopeApps.removeAt(idx)
        scopeApps.add(targetIdx, moved)
        val newOrderByPkg = scopeApps.mapIndexed { index, app -> app.packageName to index }.toMap()

        state.copy(
            pinnedApps = state.pinnedApps.map { app ->
                val newOrder = newOrderByPkg[app.packageName]
                if (newOrder != null) app.copy(sortOrder = newOrder) else app
            }
        )
    }

    suspend fun movePinnedAppToIndex(packageName: String, targetIndex: Int): LauncherState = updateState { state ->
        val targetApp = state.pinnedApps.firstOrNull { it.packageName == packageName } ?: return@updateState state
        val scopeApps = state.pinnedApps
            .filter { it.folderId == targetApp.folderId }
            .sortedBy { it.sortOrder }
            .toMutableList()
        val fromIdx = scopeApps.indexOfFirst { it.packageName == packageName }
        if (fromIdx < 0) return@updateState state
        val toIdx = targetIndex.coerceIn(0, scopeApps.lastIndex)
        if (fromIdx == toIdx) return@updateState state

        val moved = scopeApps.removeAt(fromIdx)
        scopeApps.add(toIdx, moved)
        val newOrderByPkg = scopeApps.mapIndexed { index, app -> app.packageName to index }.toMap()

        state.copy(
            pinnedApps = state.pinnedApps.map { app ->
                val newOrder = newOrderByPkg[app.packageName]
                if (newOrder != null) app.copy(sortOrder = newOrder) else app
            }
        )
    }

    suspend fun saveFoldersOrder(orderedIds: List<String>): LauncherState = updateState { state ->
        val orderMap = orderedIds.mapIndexed { index, id -> id to index }.toMap()
        state.copy(
            folders = state.folders.map { folder ->
                val newOrder = orderMap[folder.id]
                if (newOrder != null) folder.copy(sortOrder = newOrder) else folder
            }
        )
    }

    suspend fun savePinnedAppsOrder(orderedPackages: List<String>): LauncherState = updateState { state ->
        val orderMap = orderedPackages.mapIndexed { index, pkg -> pkg to index }.toMap()
        state.copy(
            pinnedApps = state.pinnedApps.map { app ->
                val newOrder = orderMap[app.packageName]
                if (newOrder != null) app.copy(sortOrder = newOrder) else app
            }
        )
    }

    suspend fun setCustomAppIconFromUri(packageName: String, uri: Uri): LauncherState? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val iconsDir = File(appContext.filesDir, "custom_icons").apply { mkdirs() }
            val mimeType = appContext.contentResolver.getType(uri)
            val ext = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mimeType)
                ?.lowercase()
                ?.takeIf { it.isNotBlank() }
                ?: "png"

            val safePkg = packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val targetFile = File(iconsDir, "${safePkg}_${System.currentTimeMillis()}.$ext")
            val copied = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output -> input.copyTo(output) }
                } ?: return@runCatching false
                true
            }.getOrDefault(false)

            if (!copied || !targetFile.exists()) {
                targetFile.delete()
                return@withContext null
            }

            val current = loadStateSync()
            current.pinnedApps.firstOrNull { it.packageName == packageName }?.customIconPath?.let { oldPath ->
                val oldFile = File(oldPath)
                if (oldFile.exists() && oldFile.absolutePath != targetFile.absolutePath) {
                    oldFile.delete()
                }
            }

            val updated = current.copy(
                pinnedApps = current.pinnedApps.map { app ->
                    if (app.packageName == packageName) app.copy(customIconPath = targetFile.absolutePath)
                    else app
                }
            )
            writeStateSync(updated)
            updated
        }
    }

    suspend fun clearCustomAppIcon(packageName: String): LauncherState = mutex.withLock {
        withContext(Dispatchers.IO) {
            val current = loadStateSync()
            current.pinnedApps.firstOrNull { it.packageName == packageName }?.customIconPath?.let { oldPath ->
                runCatching { File(oldPath).delete() }
            }
            val updated = current.copy(
                pinnedApps = current.pinnedApps.map { app ->
                    if (app.packageName == packageName) app.copy(customIconPath = null) else app
                }
            )
            writeStateSync(updated)
            updated
        }
    }

    suspend fun exportStateToUri(uri: Uri): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val state = loadStateSync()
                val encoded = json.encodeToString(state)
                appContext.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(encoded.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: return@runCatching false
                true
            }.getOrDefault(false)
        }
    }

    suspend fun importStateFromUri(uri: Uri): LauncherState? = mutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = appContext.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: return@runCatching null

                val parsed = json.decodeFromString<LauncherState>(raw)
                // Clean up file paths that don't exist on this device
                val sanitizedWallpaper = parsed.settings.wallpaperPath?.takeIf { File(it).exists() }
                val sanitizedApps = parsed.pinnedApps.map { app ->
                    val iconPath = app.customIconPath?.takeIf { File(it).exists() }
                    app.copy(customIconPath = iconPath)
                }
                val sanitized = parsed.copy(
                    pinnedApps = sanitizedApps,
                    settings = parsed.settings.copy(wallpaperPath = sanitizedWallpaper)
                )
                writeStateSync(sanitized)
                sanitized
            }.getOrNull()
        }
    }

    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings): LauncherState =
        updateState { state ->
            state.copy(settings = transform(state.settings))
        }

    suspend fun saveWallpaperFromUri(uri: Uri): LauncherState? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val mimeType = appContext.contentResolver.getType(uri)
            val ext = MimeTypeMap.getSingleton()
                .getExtensionFromMimeType(mimeType)
                ?.lowercase()
                ?.takeIf { it.isNotBlank() }
                ?: "img"

            val targetFile = File(appContext.filesDir, "wallpaper_${System.currentTimeMillis()}.$ext")
            val copied = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching false
                true
            }.getOrDefault(false)

            if (!copied || !targetFile.exists()) {
                targetFile.delete()
                return@withContext null
            }

            val current = loadStateSync()
            current.settings.wallpaperPath?.let { oldPath ->
                val oldFile = File(oldPath)
                if (oldFile.exists() && oldFile.absolutePath != targetFile.absolutePath) {
                    oldFile.delete()
                }
            }

            val updated = current.copy(
                settings = current.settings.copy(wallpaperPath = targetFile.absolutePath)
            )
            writeStateSync(updated)
            updated
        }
    }

    suspend fun clearWallpaper(): LauncherState = mutex.withLock {
        withContext(Dispatchers.IO) {
            val current = loadStateSync()
            current.settings.wallpaperPath?.let { oldPath ->
                runCatching { File(oldPath).delete() }
            }
            val updated = current.copy(
                settings = current.settings.copy(wallpaperPath = null)
            )
            writeStateSync(updated)
            updated
        }
    }

    suspend fun saveCustomFontFromUri(uri: Uri, displayName: String?): LauncherState? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val fontsDir = File(appContext.filesDir, "custom_fonts").apply { mkdirs() }
            val ext = displayName
                ?.substringAfterLast('.', missingDelimiterValue = "")
                ?.lowercase()
                ?.takeIf { it == "ttf" || it == "otf" }
                ?: "ttf"

            val targetFile = File(fontsDir, "custom_font_${System.currentTimeMillis()}.$ext")
            val copied = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output -> input.copyTo(output) }
                } ?: return@runCatching false
                true
            }.getOrDefault(false)

            if (!copied || !targetFile.exists() || targetFile.length() < 1024L) {
                targetFile.delete()
                return@withContext null
            }

            // Validate that Android can actually parse this font file before saving
            val isValidFont = runCatching {
                android.graphics.Typeface.createFromFile(targetFile) != null
            }.getOrDefault(false)
            if (!isValidFont) {
                targetFile.delete()
                return@withContext null
            }

            val current = loadStateSync()
            current.settings.customFontPath?.let { oldPath ->
                val oldFile = File(oldPath)
                if (oldFile.exists() && oldFile.absolutePath != targetFile.absolutePath) {
                    oldFile.delete()
                }
            }

            val cleanName = displayName
                ?.substringBeforeLast('.')
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "Свой шрифт"

            val updated = current.copy(
                settings = current.settings.copy(
                    fontId = "custom",
                    customFontPath = targetFile.absolutePath,
                    customFontName = cleanName
                )
            )
            writeStateSync(updated)
            updated
        }
    }

    suspend fun addQuickNote(title: String, content: String, isUrl: Boolean): LauncherState =
        updateState { state ->
            val note = QuickNoteItem(
                id = java.util.UUID.randomUUID().toString(),
                title = title,
                content = content,
                isUrl = isUrl
            )
            state.copy(quickNotes = listOf(note) + state.quickNotes)
        }

    suspend fun deleteQuickNote(noteId: String): LauncherState =
        updateState { state ->
            state.copy(quickNotes = state.quickNotes.filterNot { it.id == noteId })
        }

    suspend fun hidePackage(packageName: String): LauncherState =
        updateState { state ->
            state.copy(hiddenPackages = state.hiddenPackages + packageName)
        }

    suspend fun unhidePackage(packageName: String): LauncherState =
        updateState { state ->
            state.copy(hiddenPackages = state.hiddenPackages - packageName)
        }

    suspend fun addWallpaperToSlideshow(uri: Uri): LauncherState? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val wallDir = File(appContext.filesDir, "slideshow").apply { mkdirs() }
            val mime = appContext.contentResolver.getType(uri)
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.takeIf { it.isNotBlank() } ?: "jpg"
            val target = File(wallDir, "slide_${System.currentTimeMillis()}.$ext")
            val copied = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { out -> input.copyTo(out) }
                } ?: return@runCatching false
                true
            }.getOrDefault(false)
            if (!copied || !target.exists()) {
                target.delete()
                return@withContext null
            }
            val current = loadStateSync()
            val updatedList = current.settings.wallpaperSlideshowPaths + target.absolutePath
            val updated = current.copy(
                settings = current.settings.copy(
                    wallpaperSlideshowPaths = updatedList,
                    wallpaperPath = current.settings.wallpaperPath ?: target.absolutePath
                )
            )
            writeStateSync(updated)
            updated
        }
    }

    suspend fun clearWallpaperSlideshow(): LauncherState = updateState { state ->
        state.settings.wallpaperSlideshowPaths.forEach { path ->
            runCatching { File(path).delete() }
        }
        state.copy(
            settings = state.settings.copy(
                wallpaperSlideshowPaths = emptyList(),
                wallpaperSlideshowMinutes = 0
            )
        )
    }

    private fun writeStateSync(state: LauncherState) {
        synchronized(FILE_LOCK) {
            val encoded = json.encodeToString(state)
            tempFile.writeText(encoded, Charsets.UTF_8)
            if (stateFile.exists() && !stateFile.delete()) {
                stateFile.writeText(encoded, Charsets.UTF_8)
                tempFile.delete()
            } else if (!tempFile.renameTo(stateFile)) {
                stateFile.writeText(encoded, Charsets.UTF_8)
                tempFile.delete()
            }
        }
    }

    companion object {
        private const val STATE_FILE_NAME = "launcher_state.json"
        private val FILE_LOCK = Any()
    }
}
