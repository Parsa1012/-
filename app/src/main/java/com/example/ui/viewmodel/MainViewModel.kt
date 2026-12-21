package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmartFileManagerApp
import com.example.data.local.FavoriteEntity
import com.example.data.local.RecentFileEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.TrashEntryEntity
import com.example.data.model.ApkInfo
import com.example.data.model.AppSettings
import com.example.data.model.DuplicateGroup
import com.example.data.model.FileCategory
import com.example.data.model.FileItem
import com.example.data.model.FolderSizeInfo
import com.example.data.model.MainTab
import com.example.data.model.PendingClipboard
import com.example.data.model.SearchFilter
import com.example.data.model.SmartSuggestion
import com.example.data.model.SortDirection
import com.example.data.model.SortOption
import com.example.data.model.StorageBreakdown
import com.example.data.model.StorageVolumeInfo
import com.example.data.model.ThemeMode
import com.example.data.model.ToolSection
import com.example.data.model.TransferOperation
import com.example.data.model.TransferProgress
import com.example.data.model.ViewMode
import com.example.data.model.ZipEntryInfo
import com.example.data.repository.FileTypeClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class MainUiState(
    val activeTab: MainTab = MainTab.HOME,
    val isSearchOpen: Boolean = false,
    val selectedCategory: FileCategory? = null,
    val activeToolSection: ToolSection = ToolSection.HUB,
    val hasAllFilesAccess: Boolean = false,
    val hasMediaAccess: Boolean = false,
    val volumes: List<StorageVolumeInfo> = emptyList(),
    val quickFolders: List<FileItem> = emptyList(),
    val currentPath: String = "",
    val directoryItems: List<FileItem> = emptyList(),
    val directoryError: String? = null,
    val isLoadingDirectory: Boolean = false,
    val activeSafTreeUri: String? = null,
    val safBreadcrumbDocIds: List<Pair<String, String>> = emptyList(),
    val selectedPaths: Set<String> = emptySet(),
    val clipboard: PendingClipboard? = null,
    val allIndexedFiles: List<FileItem> = emptyList(),
    val isScanning: Boolean = false,
    val breakdown: StorageBreakdown? = null,
    val searchFilter: SearchFilter = SearchFilter(),
    val searchResults: List<FileItem> = emptyList(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val isScanningDuplicates: Boolean = false,
    val largeFiles: List<FileItem> = emptyList(),
    val largeFolders: List<FolderSizeInfo> = emptyList(),
    val unorganizedFiles: List<FileItem> = emptyList(),
    val oldFiles: List<FileItem> = emptyList(),
    val smartSuggestions: List<SmartSuggestion> = emptyList(),
    val zipFiles: List<FileItem> = emptyList(),
    val transferProgress: TransferProgress = TransferProgress(),
    val previewItem: FileItem? = null,
    val previewTextContent: String? = null,
    val previewApkInfo: ApkInfo? = null,
    val previewZipEntries: List<ZipEntryInfo> = emptyList(),
    val isLoadingPreview: Boolean = false,
    val detailItem: FileItem? = null,
    val userMessage: String? = null,
    val currentSortOption: SortOption = SortOption.NAME,
    val currentSortDirection: SortDirection = SortDirection.ASC
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SmartFileManagerApp
    val fileRepo = app.fileRepository
    val zipRepo = app.zipRepository
    val organizerRepo = app.organizerRepository
    private val dbRepo = app.localDbRepository
    private val prefsRepo = app.preferencesRepository

    val settings: StateFlow<AppSettings> = prefsRepo.settings.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AppSettings()
    )

    val safTreeUris: StateFlow<Set<String>> = prefsRepo.safTreeUris.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet()
    )

    val favorites: StateFlow<List<FavoriteEntity>> = dbRepo.favorites.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val recentFiles: StateFlow<List<RecentFileEntity>> = dbRepo.recentFiles.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = dbRepo.searchHistory.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val trashEntries: StateFlow<List<TrashEntryEntity>> = dbRepo.trashEntries.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _uiState = MutableStateFlow(
        MainUiState(currentPath = fileRepo.internalStoragePath)
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val favoritePaths: StateFlow<Set<String>> = favorites.combine(settings) { list, _ ->
        list.map { it.path }.toSet()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private var scanJob: Job? = null
    private var transferJob: Job? = null
    private var duplicateJob: Job? = null
    private var hasInitializedSort = false

    init {
        viewModelScope.launch {
            settings.collect { s ->
                if (!hasInitializedSort) {
                    hasInitializedSort = true
                    _uiState.update {
                        it.copy(
                            currentSortOption = s.defaultSortOption,
                            currentSortDirection = s.defaultSortDirection
                        )
                    }
                }
                refreshVolumes()
            }
        }
        viewModelScope.launch {
            val cached = dbRepo.getCachedOnce()
            if (cached.isNotEmpty()) {
                val mapped = cached.map { fileRepo.cachedToFileItem(it) }
                applyIndexedFiles(mapped)
            }
        }
        refreshPermissionsAndData()
    }

    fun refreshPermissionsAndData() {
        val allAccess = fileRepo.hasAllFilesAccess()
        val mediaAccess = fileRepo.hasMediaPermission()
        _uiState.update {
            it.copy(hasAllFilesAccess = allAccess, hasMediaAccess = mediaAccess)
        }
        refreshVolumes()
        if (allAccess || mediaAccess) {
            viewModelScope.launch {
                val quick = fileRepo.listQuickFolders()
                _uiState.update { it.copy(quickFolders = quick) }
            }
            if (_uiState.value.activeSafTreeUri == null) {
                loadDirectory(_uiState.value.currentPath.ifEmpty { fileRepo.internalStoragePath })
            }
            startBackgroundScan()
        }
    }

    private fun refreshVolumes() {
        val isFa = settings.value.language == "fa"
        val vols = fileRepo.getStorageVolumes(isFa)
        _uiState.update { it.copy(volumes = vols) }
    }

    fun startBackgroundScan() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val showHidden = settings.value.showHiddenFiles
            val files = fileRepo.scanAllAccessibleFiles(showHidden)
            applyIndexedFiles(files)
            withContext(Dispatchers.IO) {
                dbRepo.replaceCache(files.take(6000).map { fileRepo.fileItemToCached(it) })
            }
            _uiState.update { it.copy(isScanning = false) }
            runSearchInternal(_uiState.value.searchFilter)
        }
    }

    private suspend fun applyIndexedFiles(files: List<FileItem>) = withContext(Dispatchers.Default) {
        val isFa = settings.value.language == "fa"
        val primary = _uiState.value.volumes.firstOrNull()
        val breakdown = organizerRepo.calculateBreakdown(files, primary)
        val large = organizerRepo.findLargeFiles(files)
        val largeFolders = organizerRepo.findLargeFolders(files)
        val unorganized = organizerRepo.findUnorganizedFiles(files)
        val oldFiles = organizerRepo.findOldFiles(files)
        val suggestions = organizerRepo.buildSmartSuggestions(files, isFa)
        val zips = files.filter { !it.isDirectory && it.extension.equals("zip", ignoreCase = true) }
        _uiState.update {
            it.copy(
                allIndexedFiles = files,
                breakdown = breakdown,
                largeFiles = large,
                largeFolders = largeFolders,
                unorganizedFiles = unorganized,
                oldFiles = oldFiles,
                smartSuggestions = suggestions,
                zipFiles = zips
            )
        }
    }

    // --- Navigation ---
    fun selectTab(tab: MainTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                isSearchOpen = false,
                selectedPaths = if (tab != MainTab.FILES && tab != MainTab.CATEGORIES) emptySet() else it.selectedPaths
            )
        }
        if (tab == MainTab.FILES && _uiState.value.directoryItems.isEmpty() && _uiState.value.activeSafTreeUri == null) {
            loadDirectory(_uiState.value.currentPath.ifEmpty { fileRepo.internalStoragePath })
        }
    }

    fun openSearch(initialQuery: String = "", category: FileCategory? = null) {
        val filter = _uiState.value.searchFilter.copy(
            query = initialQuery,
            categoryFilter = category
        )
        _uiState.update { it.copy(isSearchOpen = true, searchFilter = filter) }
        runSearchInternal(filter)
    }

    fun closeSearch() {
        _uiState.update { it.copy(isSearchOpen = false) }
    }

    fun openCategory(category: FileCategory) {
        _uiState.update {
            it.copy(
                activeTab = MainTab.CATEGORIES,
                selectedCategory = category,
                isSearchOpen = false,
                selectedPaths = emptySet()
            )
        }
    }

    fun closeCategoryDetail() {
        _uiState.update { it.copy(selectedCategory = null, selectedPaths = emptySet()) }
    }

    fun openToolSection(section: ToolSection) {
        _uiState.update {
            it.copy(
                activeTab = MainTab.TOOLS,
                activeToolSection = section,
                isSearchOpen = false
            )
        }
        if (section == ToolSection.DUPLICATES && _uiState.value.duplicateGroups.isEmpty()) {
            scanDuplicates()
        }
    }

    fun backToToolsHub() {
        _uiState.update { it.copy(activeToolSection = ToolSection.HUB) }
    }

    fun openFolderInBrowser(path: String) {
        _uiState.update {
            it.copy(
                activeTab = MainTab.FILES,
                activeSafTreeUri = null,
                safBreadcrumbDocIds = emptyList(),
                isSearchOpen = false,
                selectedPaths = emptySet()
            )
        }
        loadDirectory(path)
    }

    fun loadDirectory(path: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    currentPath = path,
                    activeSafTreeUri = null,
                    isLoadingDirectory = true,
                    directoryError = null,
                    selectedPaths = emptySet()
                )
            }
            val result = fileRepo.listDirectory(path, settings.value.showHiddenFiles)
            result.onSuccess { items ->
                val sorted = organizerRepo.sortItems(
                    items,
                    _uiState.value.currentSortOption,
                    _uiState.value.currentSortDirection
                )
                _uiState.update {
                    it.copy(directoryItems = sorted, isLoadingDirectory = false, directoryError = null)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        directoryItems = emptyList(),
                        isLoadingDirectory = false,
                        directoryError = err.localizedMessage ?: "Access denied"
                    )
                }
            }
        }
    }

    fun navigateUpDirectory(): Boolean {
        val state = _uiState.value
        if (state.activeSafTreeUri != null) {
            if (state.safBreadcrumbDocIds.size > 1) {
                val next = state.safBreadcrumbDocIds.dropLast(1)
                openSafFolder(state.activeSafTreeUri, next.last().first, next)
                return true
            } else {
                _uiState.update { it.copy(activeSafTreeUri = null, safBreadcrumbDocIds = emptyList()) }
                loadDirectory(fileRepo.internalStoragePath)
                return true
            }
        }
        val rootPaths = state.volumes.map { it.path }.toSet() + fileRepo.internalStoragePath
        if (state.currentPath in rootPaths) return false
        val parent = File(state.currentPath).parent ?: return false
        loadDirectory(parent)
        return true
    }

    // --- SAF ---
    fun addSafTreeUri(uri: Uri) {
        viewModelScope.launch {
            prefsRepo.addSafTreeUri(uri.toString())
            openSafFolder(uri.toString(), null, listOf("root" to (uri.lastPathSegment ?: "SAF")))
        }
    }

    fun removeSafTreeUri(uriString: String) {
        viewModelScope.launch {
            prefsRepo.removeSafTreeUri(uriString)
        }
    }

    fun openSafFolder(treeUriString: String, parentDocId: String? = null, crumbs: List<Pair<String, String>>? = null) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeTab = MainTab.FILES,
                    activeSafTreeUri = treeUriString,
                    isLoadingDirectory = true,
                    directoryError = null,
                    selectedPaths = emptySet(),
                    safBreadcrumbDocIds = crumbs ?: listOf((parentDocId ?: "") to "SAF")
                )
            }
            val uri = treeUriString.toUri()
            val items = fileRepo.listSafChildren(uri, parentDocId)
            val sorted = organizerRepo.sortItems(
                items,
                _uiState.value.currentSortOption,
                _uiState.value.currentSortDirection
            )
            _uiState.update { it.copy(directoryItems = sorted, isLoadingDirectory = false) }
        }
    }

    // --- Selection ---
    fun toggleSelection(path: String) {
        _uiState.update { state ->
            val next = state.selectedPaths.toMutableSet()
            if (!next.add(path)) next.remove(path)
            state.copy(selectedPaths = next)
        }
    }

    fun selectAll(paths: Collection<String>) {
        _uiState.update { it.copy(selectedPaths = paths.toSet()) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPaths = emptySet()) }
    }

    // --- Sort / View ---
    fun setSort(option: SortOption, direction: SortDirection) {
        _uiState.update { state ->
            state.copy(
                currentSortOption = option,
                currentSortDirection = direction,
                directoryItems = organizerRepo.sortItems(state.directoryItems, option, direction)
            )
        }
    }

    fun toggleViewMode() {
        viewModelScope.launch {
            val next = if (settings.value.viewMode == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
            prefsRepo.setViewMode(next)
        }
    }

    // --- File Actions ---
    fun createFolder(name: String) {
        viewModelScope.launch {
            val res = fileRepo.createFolder(_uiState.value.currentPath, name)
            res.onSuccess {
                showMessage(if (settings.value.language == "fa") "پوشه ایجاد شد" else "Folder created")
                loadDirectory(_uiState.value.currentPath)
            }.onFailure {
                showMessage(it.localizedMessage ?: "Error")
            }
        }
    }

    fun renameItem(item: FileItem, newName: String) {
        viewModelScope.launch {
            val res = fileRepo.renameItem(item, newName)
            res.onSuccess {
                showMessage(if (settings.value.language == "fa") "نام تغییر یافت" else "Renamed successfully")
                clearSelection()
                reloadCurrentContext()
            }.onFailure {
                showMessage(it.localizedMessage ?: "Error")
            }
        }
    }

    fun setClipboard(items: List<FileItem>, isCut: Boolean) {
        _uiState.update { it.copy(clipboard = PendingClipboard(items, isCut), selectedPaths = emptySet()) }
    }

    fun clearClipboard() {
        _uiState.update { it.copy(clipboard = null) }
    }

    fun pasteClipboard(destinationDir: String = _uiState.value.currentPath) {
        val clip = _uiState.value.clipboard ?: return
        executeCopyOrMove(clip.items, destinationDir, clip.isCut)
    }

    fun executeCopyOrMove(items: List<FileItem>, destinationDir: String, isMove: Boolean) {
        transferJob?.cancel()
        transferJob = viewModelScope.launch {
            val res = fileRepo.copyOrMoveItems(items, destinationDir, isMove) { progress ->
                _uiState.update { it.copy(transferProgress = progress) }
            }
            res.onSuccess { count ->
                _uiState.update {
                    it.copy(
                        clipboard = if (isMove) null else it.clipboard,
                        selectedPaths = emptySet(),
                        transferProgress = TransferProgress(
                            isActive = false,
                            operation = if (isMove) TransferOperation.MOVE else TransferOperation.COPY,
                            processedCount = count,
                            totalCount = count,
                            completedMessage = if (settings.value.language == "fa") "عملیات انجام شد ($count مورد)" else "Done ($count items)"
                        )
                    )
                }
                reloadCurrentContext()
                startBackgroundScan()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        transferProgress = TransferProgress(
                            isActive = false,
                            errorMessage = err.localizedMessage ?: "Transfer failed"
                        )
                    )
                }
            }
        }
    }

    fun deleteItems(items: List<FileItem>, forcePermanent: Boolean = false) {
        val useTrash = settings.value.useRecycleBin && !forcePermanent
        transferJob?.cancel()
        transferJob = viewModelScope.launch {
            val op = if (useTrash) TransferOperation.TRASH else TransferOperation.DELETE
            var done = 0
            var lastError: String? = null
            for (item in items) {
                _uiState.update {
                    it.copy(
                        transferProgress = TransferProgress(
                            isActive = true,
                            operation = op,
                            currentFileName = item.name,
                            processedCount = done,
                            totalCount = items.size
                        )
                    )
                }
                if (useTrash) {
                    fileRepo.moveToTrash(item).onSuccess { entry ->
                        dbRepo.addTrashEntry(entry)
                        dbRepo.removeFavorite(item.path)
                        dbRepo.removeRecent(item.path)
                        done++
                    }.onFailure { lastError = it.localizedMessage }
                } else {
                    fileRepo.deletePermanently(item.path).onSuccess {
                        dbRepo.removeFavorite(item.path)
                        dbRepo.removeRecent(item.path)
                        done++
                    }.onFailure { lastError = it.localizedMessage }
                }
            }
            _uiState.update {
                it.copy(
                    selectedPaths = emptySet(),
                    transferProgress = TransferProgress(isActive = false, errorMessage = lastError)
                )
            }
            if (lastError == null) {
                val msg = if (settings.value.language == "fa") {
                    if (useTrash) "$done مورد به سطل زباله منتقل شد" else "$done مورد حذف شد"
                } else {
                    if (useTrash) "Moved $done item(s) to Recycle Bin" else "Deleted $done item(s)"
                }
                showMessage(msg)
            }
            reloadCurrentContext()
            startBackgroundScan()
        }
    }

    fun cancelActiveOperation() {
        transferJob?.cancel()
        _uiState.update { it.copy(transferProgress = TransferProgress(isActive = false)) }
        showMessage(if (settings.value.language == "fa") "عملیات لغو شد" else "Operation cancelled")
    }

    fun dismissTransferDialog() {
        _uiState.update { it.copy(transferProgress = TransferProgress(isActive = false)) }
    }

    // --- Recycle Bin ---
    fun restoreTrashEntry(entry: TrashEntryEntity) {
        viewModelScope.launch {
            fileRepo.restoreFromTrash(entry).onSuccess {
                dbRepo.removeTrashEntry(entry.id)
                showMessage(if (settings.value.language == "fa") "فایل بازیابی شد" else "File restored")
                startBackgroundScan()
            }.onFailure {
                showMessage(it.localizedMessage ?: "Restore failed")
            }
        }
    }

    fun deleteTrashPermanently(entry: TrashEntryEntity) {
        viewModelScope.launch {
            fileRepo.deletePermanently(entry.trashPath)
            dbRepo.removeTrashEntry(entry.id)
            showMessage(if (settings.value.language == "fa") "حذف دائمی انجام شد" else "Deleted permanently")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val freed = fileRepo.emptyTrashFiles()
            dbRepo.clearTrashEntries()
            showMessage(
                if (settings.value.language == "fa") "سطل زباله خالی شد (${com.example.ui.theme.formatFileSize(freed, true)})"
                else "Recycle Bin emptied (${com.example.ui.theme.formatFileSize(freed, false)})"
            )
        }
    }

    // --- Favorites & Recents ---
    fun toggleFavorite(item: FileItem) {
        viewModelScope.launch {
            val current = favoritePaths.value
            if (item.path in current) {
                dbRepo.removeFavorite(item.path)
                showMessage(if (settings.value.language == "fa") "از علاقه‌مندی‌ها حذف شد" else "Removed from favorites")
            } else {
                dbRepo.addFavorite(
                    FavoriteEntity(
                        path = item.path,
                        name = item.name,
                        isDirectory = item.isDirectory,
                        size = item.size
                    )
                )
                showMessage(if (settings.value.language == "fa") "به علاقه‌مندی‌ها اضافه شد" else "Added to favorites")
            }
        }
    }

    fun recordFileOpened(item: FileItem) {
        viewModelScope.launch {
            dbRepo.recordRecent(
                RecentFileEntity(
                    path = item.path,
                    name = item.name,
                    isDirectory = item.isDirectory,
                    size = item.size,
                    mimeType = item.mimeType,
                    categoryId = item.category.id
                )
            )
        }
    }

    // --- Preview & Details ---
    fun openItem(item: FileItem) {
        if (item.isDirectory) {
            if (item.isSafDocument && _uiState.value.activeSafTreeUri != null) {
                val parsedUri = (item.safUriString ?: item.path).toUri()
                val docId = try {
                    DocumentsContract.getDocumentId(parsedUri)
                } catch (_: Exception) {
                    parsedUri.lastPathSegment ?: item.name
                }
                val nextCrumbs = _uiState.value.safBreadcrumbDocIds + (docId to item.name)
                openSafFolder(_uiState.value.activeSafTreeUri!!, docId, nextCrumbs)
            } else {
                openFolderInBrowser(item.path)
            }
            return
        }
        recordFileOpened(item)
        if (item.isSafDocument || item.path.startsWith("content://")) {
            openWithExternalApp(item)
            return
        }
        _uiState.update {
            it.copy(
                previewItem = item,
                previewTextContent = null,
                previewApkInfo = null,
                previewZipEntries = emptyList(),
                isLoadingPreview = true
            )
        }
        viewModelScope.launch {
            val ext = item.extension
            when {
                FileTypeClassifier.isPreviewableText(ext) -> {
                    val text = withContext(Dispatchers.IO) { fileRepo.readTextPreview(item.path).getOrNull() }
                    _uiState.update { it.copy(previewTextContent = text, isLoadingPreview = false) }
                }
                FileTypeClassifier.isApk(ext) -> {
                    val apk = withContext(Dispatchers.IO) { fileRepo.readApkInfo(item.path) }
                    _uiState.update { it.copy(previewApkInfo = apk, isLoadingPreview = false) }
                }
                FileTypeClassifier.isZip(ext) -> {
                    val entries = zipRepo.listEntries(item.path).getOrDefault(emptyList())
                    _uiState.update { it.copy(previewZipEntries = entries, isLoadingPreview = false) }
                }
                else -> {
                    _uiState.update { it.copy(isLoadingPreview = false) }
                }
            }
        }
    }

    fun closePreview() {
        _uiState.update {
            it.copy(
                previewItem = null,
                previewTextContent = null,
                previewApkInfo = null,
                previewZipEntries = emptyList()
            )
        }
    }

    fun showDetails(item: FileItem) {
        _uiState.update { it.copy(detailItem = item) }
    }

    fun closeDetails() {
        _uiState.update { it.copy(detailItem = null) }
    }

    fun openWithExternalApp(item: FileItem) {
        fileRepo.openFileWithExternalApp(item).onFailure {
            showMessage(if (settings.value.language == "fa") "برنامه مناسبی برای باز کردن یافت نشد" else "No app found to open this file")
        }
    }

    fun shareItems(items: List<FileItem>) {
        fileRepo.shareItems(items).onFailure {
            showMessage(if (settings.value.language == "fa") "اشتراک‌گذاری ناموفق بود" else "Unable to share")
        }
    }

    // --- ZIP ---
    fun createZipArchive(items: List<FileItem>, archiveName: String) {
        val cleanName = archiveName.trim().removeSuffix(".zip").ifEmpty { "archive_${System.currentTimeMillis()}" }
        val outputPath = "${_uiState.value.currentPath.ifEmpty { fileRepo.internalStoragePath }}/$cleanName.zip"
        transferJob?.cancel()
        transferJob = viewModelScope.launch {
            val res = zipRepo.createZip(items, outputPath) { progress ->
                _uiState.update { it.copy(transferProgress = progress) }
            }
            res.onSuccess { file ->
                _uiState.update {
                    it.copy(
                        selectedPaths = emptySet(),
                        transferProgress = TransferProgress(
                            isActive = false,
                            completedMessage = if (settings.value.language == "fa") "فایل ${file.name} ساخته شد" else "Created ${file.name}"
                        )
                    )
                }
                reloadCurrentContext()
                startBackgroundScan()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        transferProgress = TransferProgress(
                            isActive = false,
                            errorMessage = err.localizedMessage ?: "ZIP failed"
                        )
                    )
                }
            }
        }
    }

    fun extractZipArchive(
        zipPath: String,
        destinationDir: String,
        selectedEntries: Set<String>? = null
    ) {
        transferJob?.cancel()
        transferJob = viewModelScope.launch {
            val res = zipRepo.extractZip(zipPath, destinationDir, selectedEntries) { progress ->
                _uiState.update { it.copy(transferProgress = progress) }
            }
            res.onSuccess { count ->
                _uiState.update {
                    it.copy(
                        transferProgress = TransferProgress(
                            isActive = false,
                            completedMessage = if (settings.value.language == "fa") "$count فایل استخراج شد" else "Extracted $count item(s)"
                        )
                    )
                }
                reloadCurrentContext()
                startBackgroundScan()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        transferProgress = TransferProgress(
                            isActive = false,
                            errorMessage = err.localizedMessage ?: "Extract failed"
                        )
                    )
                }
            }
        }
    }

    // --- Search ---
    fun updateSearchFilter(transform: (SearchFilter) -> SearchFilter) {
        val next = transform(_uiState.value.searchFilter)
        _uiState.update { it.copy(searchFilter = next) }
        runSearchInternal(next)
    }

    fun commitSearchQuery(query: String) {
        viewModelScope.launch {
            dbRepo.addSearchHistory(query)
        }
        updateSearchFilter { it.copy(query = query) }
    }

    fun removeSearchHistoryItem(query: String) {
        viewModelScope.launch { dbRepo.removeSearchHistory(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            dbRepo.clearSearchHistory()
            showMessage(if (settings.value.language == "fa") "تاریخچه جست‌وجو پاک شد" else "Search history cleared")
        }
    }

    private fun runSearchInternal(filter: SearchFilter) {
        viewModelScope.launch(Dispatchers.Default) {
            val results = organizerRepo.search(
                _uiState.value.allIndexedFiles,
                filter,
                favoritePaths.value
            )
            _uiState.update { it.copy(searchResults = results) }
        }
    }

    // --- Tools ---
    fun scanDuplicates() {
        duplicateJob?.cancel()
        duplicateJob = viewModelScope.launch {
            _uiState.update { it.copy(isScanningDuplicates = true) }
            val groups = organizerRepo.findDuplicates(_uiState.value.allIndexedFiles)
            _uiState.update { it.copy(duplicateGroups = groups, isScanningDuplicates = false) }
        }
    }

    fun removeDuplicatesKeepOldest(group: DuplicateGroup) {
        val extras = group.files.drop(1)
        if (extras.isEmpty()) return
        val useTrash = settings.value.useRecycleBin
        transferJob?.cancel()
        transferJob = viewModelScope.launch {
            var done = 0
            var lastError: String? = null
            val op = if (useTrash) TransferOperation.TRASH else TransferOperation.DELETE
            for (item in extras) {
                _uiState.update {
                    it.copy(
                        transferProgress = TransferProgress(
                            isActive = true,
                            operation = op,
                            currentFileName = item.name,
                            processedCount = done,
                            totalCount = extras.size
                        )
                    )
                }
                val res = if (useTrash) {
                    fileRepo.moveToTrash(item).onSuccess { dbRepo.addTrashEntry(it) }
                } else {
                    fileRepo.deletePermanently(item.path)
                }
                res.onSuccess {
                    dbRepo.removeFavorite(item.path)
                    dbRepo.removeRecent(item.path)
                    done++
                }.onFailure { lastError = it.localizedMessage }
            }
            _uiState.update { state ->
                state.copy(
                    duplicateGroups = if (lastError == null) state.duplicateGroups.filterNot { it.hash == group.hash } else state.duplicateGroups,
                    transferProgress = TransferProgress(isActive = false, errorMessage = lastError)
                )
            }
            if (lastError == null) {
                showMessage(
                    if (settings.value.language == "fa") "$done فایل تکراری پاک‌سازی شد"
                    else "Removed $done duplicate file(s)"
                )
                startBackgroundScan()
            }
        }
    }

    fun applySmartSuggestion(suggestion: SmartSuggestion) {
        val targetDir = "${fileRepo.internalStoragePath}/${suggestion.targetFolderName}"
        File(targetDir).mkdirs()
        executeCopyOrMove(suggestion.files, targetDir, isMove = true)
    }

    // --- Category items helper ---
    fun getFilesForCategory(category: FileCategory): List<FileItem> {
        val indexed = _uiState.value.allIndexedFiles
        val favPaths = favoritePaths.value
        val downloadRoot = "${fileRepo.internalStoragePath}/Download"
        val items = when (category) {
            FileCategory.DOWNLOADS -> indexed.filter { it.path.startsWith(downloadRoot, ignoreCase = true) }
            FileCategory.LARGE -> indexed.filter { !it.isDirectory && it.size >= 25L * 1024L * 1024L }
                .sortedByDescending { it.size }
            FileCategory.RECENT -> recentFiles.value.map {
                FileItem(
                    path = it.path,
                    name = it.name,
                    isDirectory = it.isDirectory,
                    size = it.size,
                    lastModified = it.openedAt,
                    extension = FileTypeClassifier.getExtension(it.name),
                    mimeType = it.mimeType,
                    category = FileCategory.entries.find { c -> c.id == it.categoryId } ?: FileCategory.OTHER,
                    isHidden = it.name.startsWith(".")
                )
            }
            FileCategory.FAVORITES -> favorites.value.map {
                val f = File(it.path)
                if (f.exists()) fileRepo.toFileItem(f) else FileItem(
                    path = it.path,
                    name = it.name,
                    isDirectory = it.isDirectory,
                    size = it.size,
                    lastModified = it.addedAt,
                    extension = FileTypeClassifier.getExtension(it.name),
                    mimeType = FileTypeClassifier.getMimeType(it.name, it.isDirectory),
                    category = FileTypeClassifier.classify(it.name, it.path),
                    isHidden = it.name.startsWith(".")
                )
            }
            else -> indexed.filter { it.category == category }
        }
        return if (category == FileCategory.RECENT || category == FileCategory.LARGE) items
        else organizerRepo.sortItems(items, _uiState.value.currentSortOption, _uiState.value.currentSortDirection)
    }

    // --- Settings ---
    fun setLanguage(lang: String) {
        viewModelScope.launch {
            prefsRepo.setLanguage(lang)
            refreshVolumes()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setDefaultViewMode(mode: ViewMode) {
        viewModelScope.launch { prefsRepo.setViewMode(mode) }
    }

    fun setDefaultSort(option: SortOption, direction: SortDirection) {
        viewModelScope.launch {
            prefsRepo.setDefaultSort(option, direction)
            setSort(option, direction)
        }
    }

    fun setShowHiddenFiles(show: Boolean) {
        viewModelScope.launch {
            prefsRepo.setShowHiddenFiles(show)
            loadDirectory(_uiState.value.currentPath)
            startBackgroundScan()
        }
    }

    fun setUseRecycleBin(use: Boolean) {
        viewModelScope.launch { prefsRepo.setUseRecycleBin(use) }
    }

    fun clearCache() {
        viewModelScope.launch {
            val cleared = withContext(Dispatchers.IO) { fileRepo.clearAppTempCache() }
            dbRepo.clearCache()
            val formatted = com.example.ui.theme.formatFileSize(cleared, settings.value.language == "fa")
            showMessage(
                if (settings.value.language == "fa") "داده‌های موقت پاک شد ($formatted)"
                else "Temporary cache cleared ($formatted)"
            )
            startBackgroundScan()
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            prefsRepo.resetSettings()
            setSort(SortOption.NAME, SortDirection.ASC)
            showMessage(if (settings.value.language == "fa") "تنظیمات بازنشانی شد" else "Settings reset to defaults")
        }
    }

    fun reloadCurrentContext() {
        if (_uiState.value.activeSafTreeUri == null) {
            loadDirectory(_uiState.value.currentPath)
        }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(userMessage = msg) }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
