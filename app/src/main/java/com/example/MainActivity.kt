package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.MainTab
import com.example.data.model.ViewMode
import com.example.ui.components.FileDetailsDialog
import com.example.ui.components.FilePreviewModal
import com.example.ui.components.TransferProgressDialog
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.SmartFileManagerTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            SmartFileManagerTheme(
                themeMode = settings.themeMode,
                language = settings.language
            ) {
                SmartFileManagerRoot(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestination(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun SmartFileManagerRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalAppStrings.current

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoritePaths by viewModel.favoritePaths.collectAsStateWithLifecycle()
    val recentFiles by viewModel.recentFiles.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val trashEntries by viewModel.trashEntries.collectAsStateWithLifecycle()
    val safTreeUris by viewModel.safTreeUris.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    // Refresh permissions automatically when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionsAndData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.userMessage) {
        state.userMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionsAndData()
    }

    val safTreeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: Exception) {
            }
            viewModel.addSafTreeUri(uri)
        }
    }

    val launchManageAllFiles = {
        try {
            context.startActivity(viewModel.fileRepo.buildManageAllFilesIntent())
        } catch (_: Exception) {
            viewModel.showMessage(strings.permNoAccess)
        }
    }

    val launchMediaPermissions = {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        mediaPermissionLauncher.launch(perms)
    }

    val destinations = remember {
        listOf(
            NavDestination(MainTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
            NavDestination(MainTab.FILES, Icons.Rounded.Folder, Icons.Outlined.Folder),
            NavDestination(MainTab.CATEGORIES, Icons.Rounded.Category, Icons.Outlined.Category),
            NavDestination(MainTab.TOOLS, Icons.Rounded.Tune, Icons.Outlined.Tune),
            NavDestination(MainTab.SETTINGS, Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    fun labelForTab(tab: MainTab): String = when (tab) {
        MainTab.HOME -> strings.tabHome
        MainTab.FILES -> strings.tabFiles
        MainTab.CATEGORIES -> strings.tabCategories
        MainTab.TOOLS -> strings.tabTools
        MainTab.SETTINGS -> strings.tabSettings
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && !state.isSearchOpen) {
                    NavigationBar {
                        destinations.forEach { dest ->
                            val selected = state.activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = labelForTab(dest.tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = labelForTab(dest.tab),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.tab.id}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !state.isSearchOpen) {
                    NavigationRail(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                        destinations.forEach { dest ->
                            val selected = state.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = labelForTab(dest.tab)
                                    )
                                },
                                label = { Text(labelForTab(dest.tab), maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (state.isSearchOpen) {
                        SearchScreen(
                            filter = state.searchFilter,
                            results = state.searchResults,
                            history = searchHistory,
                            favoritePaths = favoritePaths,
                            settings = settings,
                            onUpdateFilter = viewModel::updateSearchFilter,
                            onCommitQuery = viewModel::commitSearchQuery,
                            onRemoveHistory = viewModel::removeSearchHistoryItem,
                            onClearHistory = viewModel::clearSearchHistory,
                            onOpenItem = viewModel::openItem,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onShare = viewModel::shareItems,
                            onDelete = { viewModel.deleteItems(it) },
                            onShowDetails = viewModel::showDetails,
                            onBack = viewModel::closeSearch
                        )
                    } else {
                        when (state.activeTab) {
                            MainTab.HOME -> HomeScreen(
                                state = state,
                                favorites = favorites,
                                recentFiles = recentFiles,
                                onOpenSearch = { viewModel.openSearch() },
                                onOpenVolume = { vol -> viewModel.openFolderInBrowser(vol.path) },
                                onOpenFolder = viewModel::openFolderInBrowser,
                                onOpenCategory = viewModel::openCategory,
                                onSeeAllCategories = { viewModel.selectTab(MainTab.CATEGORIES) },
                                onOpenTool = viewModel::openToolSection,
                                onOpenRecent = viewModel::openItem,
                                onRescan = viewModel::startBackgroundScan,
                                onGrantAllFiles = launchManageAllFiles,
                                onGrantMedia = launchMediaPermissions,
                                onPickSaf = { safTreeLauncher.launch(null) }
                            )
                            MainTab.FILES -> FilesScreen(
                                state = state,
                                settings = settings,
                                favoritePaths = favoritePaths,
                                safTreeUris = safTreeUris,
                                rootStoragePath = viewModel.fileRepo.internalStoragePath,
                                onNavigateBack = viewModel::navigateUpDirectory,
                                onLoadDirectory = viewModel::loadDirectory,
                                onOpenSafTree = { uriStr -> viewModel.openSafFolder(uriStr) },
                                onPickSaf = { safTreeLauncher.launch(null) },
                                onOpenItem = viewModel::openItem,
                                onToggleSelect = viewModel::toggleSelection,
                                onSelectAll = viewModel::selectAll,
                                onClearSelection = viewModel::clearSelection,
                                onToggleViewMode = viewModel::toggleViewMode,
                                onToggleHidden = { viewModel.setShowHiddenFiles(!settings.showHiddenFiles) },
                                onApplySort = viewModel::setSort,
                                onOpenSearch = { viewModel.openSearch() },
                                onCreateFolder = viewModel::createFolder,
                                onRename = viewModel::renameItem,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSetClipboard = viewModel::setClipboard,
                                onPasteHere = { viewModel.pasteClipboard() },
                                onClearClipboard = viewModel::clearClipboard,
                                onCopyOrMoveTo = viewModel::executeCopyOrMove,
                                onDeleteItems = { viewModel.deleteItems(it) },
                                onShareItems = viewModel::shareItems,
                                onShowDetails = viewModel::showDetails,
                                onCreateZip = viewModel::createZipArchive,
                                onGrantAllFiles = launchManageAllFiles,
                                onGrantMedia = launchMediaPermissions
                            )
                            MainTab.CATEGORIES -> CategoriesScreen(
                                state = state,
                                settings = settings,
                                favoritePaths = favoritePaths,
                                rootStoragePath = viewModel.fileRepo.internalStoragePath,
                                getFilesForCategory = viewModel::getFilesForCategory,
                                onSelectCategory = viewModel::openCategory,
                                onCloseCategory = viewModel::closeCategoryDetail,
                                onToggleViewMode = viewModel::toggleViewMode,
                                onOpenItem = viewModel::openItem,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRename = viewModel::renameItem,
                                onCopyOrMoveTo = viewModel::executeCopyOrMove,
                                onDeleteItems = { viewModel.deleteItems(it) },
                                onShareItems = viewModel::shareItems,
                                onShowDetails = viewModel::showDetails,
                                onCreateZip = viewModel::createZipArchive
                            )
                            MainTab.TOOLS -> ToolsScreen(
                                state = state,
                                trashEntries = trashEntries,
                                favoritePaths = favoritePaths,
                                onOpenSection = viewModel::openToolSection,
                                onBackToHub = viewModel::backToToolsHub,
                                onOpenCategory = viewModel::openCategory,
                                onOpenFolder = viewModel::openFolderInBrowser,
                                onOpenItem = viewModel::openItem,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onShare = viewModel::shareItems,
                                onDelete = { viewModel.deleteItems(it) },
                                onShowDetails = viewModel::showDetails,
                                onScanDuplicates = viewModel::scanDuplicates,
                                onRemoveDuplicates = viewModel::removeDuplicatesKeepOldest,
                                onApplySuggestion = viewModel::applySmartSuggestion,
                                onRestoreTrash = viewModel::restoreTrashEntry,
                                onDeleteTrashForever = viewModel::deleteTrashPermanently,
                                onEmptyTrash = viewModel::emptyTrash,
                                onRescanStorage = viewModel::startBackgroundScan
                            )
                            MainTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                hasAllFilesAccess = state.hasAllFilesAccess,
                                hasMediaAccess = state.hasMediaAccess,
                                onSetLanguage = viewModel::setLanguage,
                                onSetTheme = viewModel::setThemeMode,
                                onSetViewMode = viewModel::setDefaultViewMode,
                                onSetDefaultSort = viewModel::setDefaultSort,
                                onSetShowHidden = viewModel::setShowHiddenFiles,
                                onSetUseRecycleBin = viewModel::setUseRecycleBin,
                                onManagePermissions = launchManageAllFiles,
                                onClearCache = viewModel::clearCache,
                                onClearSearchHistory = viewModel::clearSearchHistory,
                                onResetSettings = viewModel::resetSettings
                            )
                        }
                    }
                }
            }
        }

        // Global Modals
        state.previewItem?.let { item ->
            FilePreviewModal(
                item = item,
                isLoading = state.isLoadingPreview,
                textContent = state.previewTextContent,
                apkInfo = state.previewApkInfo,
                zipEntries = state.previewZipEntries,
                rootStoragePath = viewModel.fileRepo.internalStoragePath,
                onDismiss = viewModel::closePreview,
                onOpenExternal = { viewModel.openWithExternalApp(item) },
                onShare = { viewModel.shareItems(listOf(item)) },
                onExtractZip = { destDir, selected ->
                    viewModel.closePreview()
                    viewModel.extractZipArchive(item.path, destDir, selected)
                }
            )
        }

        state.detailItem?.let { item ->
            FileDetailsDialog(item = item, onDismiss = viewModel::closeDetails)
        }

        TransferProgressDialog(
            progress = state.transferProgress,
            onCancel = viewModel::cancelActiveOperation,
            onDismiss = viewModel::dismissTransferDialog
        )
    }
}
