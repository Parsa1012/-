package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.FileItem
import com.example.data.model.SortDirection
import com.example.data.model.SortOption
import com.example.data.model.ViewMode
import com.example.ui.components.BreadcrumbBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileGridItem
import com.example.ui.components.FileRowItem
import com.example.ui.components.FolderDestinationDialog
import com.example.ui.components.PermissionBannerCard
import com.example.ui.components.SortDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.LocalAppStrings
import com.example.ui.viewmodel.MainUiState

@Composable
fun FilesScreen(
    state: MainUiState,
    settings: AppSettings,
    favoritePaths: Set<String>,
    safTreeUris: Set<String>,
    rootStoragePath: String,
    onNavigateBack: () -> Boolean,
    onLoadDirectory: (String) -> Unit,
    onOpenSafTree: (String) -> Unit,
    onPickSaf: () -> Unit,
    onOpenItem: (FileItem) -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAll: (List<String>) -> Unit,
    onClearSelection: () -> Unit,
    onToggleViewMode: () -> Unit,
    onToggleHidden: () -> Unit,
    onApplySort: (SortOption, SortDirection) -> Unit,
    onOpenSearch: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRename: (FileItem, String) -> Unit,
    onToggleFavorite: (FileItem) -> Unit,
    onSetClipboard: (List<FileItem>, Boolean) -> Unit,
    onPasteHere: () -> Unit,
    onClearClipboard: () -> Unit,
    onCopyOrMoveTo: (List<FileItem>, String, Boolean) -> Unit,
    onDeleteItems: (List<FileItem>) -> Unit,
    onShareItems: (List<FileItem>) -> Unit,
    onShowDetails: (FileItem) -> Unit,
    onCreateZip: (List<FileItem>, String) -> Unit,
    onGrantAllFiles: () -> Unit,
    onGrantMedia: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val selectionMode = state.selectedPaths.isNotEmpty()
    val selectedItems = remember(state.selectedPaths, state.directoryItems) {
        state.directoryItems.filter { it.path in state.selectedPaths }
    }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItem?>(null) }
    var deleteTargets by remember { mutableStateOf<List<FileItem>?>(null) }
    var zipTargets by remember { mutableStateOf<List<FileItem>?>(null) }
    var moveOrCopyTargets by remember { mutableStateOf<Pair<List<FileItem>, Boolean>?>(null) }
    var showSortDialog by remember { mutableStateOf(false) }

    val volumeRoots = remember(state.volumes, rootStoragePath) {
        state.volumes.map { it.path }.toSet() + rootStoragePath
    }
    val isAtRoot = state.activeSafTreeUri == null && state.currentPath in volumeRoots

    BackHandler(enabled = selectionMode || !isAtRoot || state.activeSafTreeUri != null) {
        if (selectionMode) {
            onClearSelection()
        } else {
            onNavigateBack()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (!selectionMode && state.activeSafTreeUri == null && (state.hasAllFilesAccess || state.hasMediaAccess)) {
                FloatingActionButton(
                    onClick = { showNewFolderDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("files_new_folder_fab")
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = strings.newFolder)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top bar or Selection bar
            if (selectionMode) {
                Surface(
                    tonalElevation = 3.dp,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onClearSelection) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.deselectAll)
                            }
                            Text(
                                text = strings.selectedCount(selectedItems.size),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onSelectAll(state.directoryItems.map { it.path }) }) {
                                Icon(Icons.Rounded.SelectAll, contentDescription = strings.selectAll)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(onClick = { onSetClipboard(selectedItems, false) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copy)
                            }
                            IconButton(onClick = { onSetClipboard(selectedItems, true) }) {
                                Icon(Icons.Rounded.DriveFileMove, contentDescription = strings.move)
                            }
                            IconButton(onClick = { zipTargets = selectedItems }) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = strings.createZip)
                            }
                            IconButton(onClick = { onShareItems(selectedItems) }) {
                                Icon(Icons.Rounded.Share, contentDescription = strings.share)
                            }
                            IconButton(onClick = { deleteTargets = selectedItems }) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isAtRoot) {
                        IconButton(onClick = { onNavigateBack() }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                        }
                    }
                    Text(
                        text = strings.tabFiles,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                    )
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = strings.searchTitle)
                    }
                    IconButton(onClick = onToggleHidden) {
                        Icon(
                            imageVector = if (settings.showHiddenFiles) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = strings.showHidden
                        )
                    }
                    IconButton(onClick = { showSortDialog = true }) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = strings.sortBy)
                    }
                    IconButton(onClick = onToggleViewMode, modifier = Modifier.testTag("files_toggle_view_button")) {
                        Icon(
                            imageVector = if (settings.viewMode == ViewMode.LIST) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                            contentDescription = if (settings.viewMode == ViewMode.LIST) strings.gridView else strings.listView
                        )
                    }
                }
            }

            // Volume & SAF quick switcher chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.volumes.forEach { vol ->
                    FilterChip(
                        selected = state.activeSafTreeUri == null && state.currentPath.startsWith(vol.path),
                        onClick = { onLoadDirectory(vol.path) },
                        label = { Text(vol.label) }
                    )
                }
                safTreeUris.forEachIndexed { idx, uriStr ->
                    FilterChip(
                        selected = state.activeSafTreeUri == uriStr,
                        onClick = { onOpenSafTree(uriStr) },
                        label = { Text("SAF ${idx + 1}") }
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = onPickSaf,
                    label = { Text(strings.pickFolderSaf) }
                )
            }

            // Breadcrumb tree path
            val activeVol = state.volumes.firstOrNull { state.currentPath.startsWith(it.path) }
            if (state.activeSafTreeUri == null) {
                BreadcrumbBar(
                    currentPath = state.currentPath,
                    rootPath = activeVol?.path ?: rootStoragePath,
                    rootLabel = activeVol?.label ?: strings.rootStorage,
                    onNavigate = onLoadDirectory
                )
            }

            // Clipboard paste banner
            AnimatedVisibility(visible = state.clipboard != null && state.activeSafTreeUri == null) {
                val clip = state.clipboard
                if (clip != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.clipboardLabel(clip.items.size, clip.isCut),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(onClick = onClearClipboard) { Text(strings.cancel) }
                            TextButton(onClick = onPasteHere) { Text(strings.pasteHere) }
                        }
                    }
                }
            }

            // Main content
            when {
                !state.hasAllFilesAccess && !state.hasMediaAccess && state.activeSafTreeUri == null -> {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        PermissionBannerCard(
                            onGrantAllFiles = onGrantAllFiles,
                            onGrantMedia = onGrantMedia,
                            onPickSaf = onPickSaf
                        )
                    }
                }
                state.isLoadingDirectory -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.directoryError != null -> {
                    EmptyStateView(
                        title = strings.error,
                        description = state.directoryError,
                        actionLabel = strings.pickFolderSaf,
                        onAction = onPickSaf
                    )
                }
                state.directoryItems.isEmpty() -> {
                    EmptyStateView(
                        title = strings.emptyFolderTitle,
                        description = strings.emptyFolderDesc
                    )
                }
                settings.viewMode == ViewMode.LIST -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.directoryItems, key = { it.path }) { item ->
                            FileRowItem(
                                item = item,
                                isSelected = item.path in state.selectedPaths,
                                selectionMode = selectionMode,
                                isFavorite = item.path in favoritePaths,
                                onClick = {
                                    if (selectionMode) onToggleSelect(item.path) else onOpenItem(item)
                                },
                                onLongClick = { onToggleSelect(item.path) },
                                onToggleFavorite = { onToggleFavorite(item) },
                                onRename = { renameTarget = item },
                                onCopy = { moveOrCopyTargets = listOf(item) to false },
                                onMove = { moveOrCopyTargets = listOf(item) to true },
                                onDelete = { deleteTargets = listOf(item) },
                                onShare = { onShareItems(listOf(item)) },
                                onDetails = { onShowDetails(item) },
                                onCreateZip = { zipTargets = listOf(item) }
                            )
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.directoryItems, key = { it.path }) { item ->
                            FileGridItem(
                                item = item,
                                isSelected = item.path in state.selectedPaths,
                                selectionMode = selectionMode,
                                isFavorite = item.path in favoritePaths,
                                onClick = {
                                    if (selectionMode) onToggleSelect(item.path) else onOpenItem(item)
                                },
                                onLongClick = { onToggleSelect(item.path) },
                                onToggleFavorite = { onToggleFavorite(item) },
                                onRename = { renameTarget = item },
                                onCopy = { moveOrCopyTargets = listOf(item) to false },
                                onMove = { moveOrCopyTargets = listOf(item) to true },
                                onDelete = { deleteTargets = listOf(item) },
                                onShare = { onShareItems(listOf(item)) },
                                onDetails = { onShowDetails(item) },
                                onCreateZip = { zipTargets = listOf(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        TextInputDialog(
            title = strings.newFolder,
            hint = strings.newFolderHint,
            confirmLabel = strings.confirm,
            onConfirm = onCreateFolder,
            onDismiss = { showNewFolderDialog = false }
        )
    }

    renameTarget?.let { target ->
        TextInputDialog(
            title = strings.rename,
            hint = strings.renameHint,
            initialValue = target.name,
            confirmLabel = strings.save,
            onConfirm = { newName -> onRename(target, newName) },
            onDismiss = { renameTarget = null }
        )
    }

    deleteTargets?.let { targets ->
        ConfirmDeleteDialog(
            count = targets.size,
            useRecycleBin = settings.useRecycleBin,
            onConfirm = { onDeleteItems(targets) },
            onDismiss = { deleteTargets = null }
        )
    }

    zipTargets?.let { targets ->
        TextInputDialog(
            title = strings.createZip,
            hint = strings.zipNameHint,
            initialValue = if (targets.size == 1) targets.first().name.substringBeforeLast('.') else "archive",
            confirmLabel = strings.createZip,
            onConfirm = { name -> onCreateZip(targets, name) },
            onDismiss = { zipTargets = null }
        )
    }

    moveOrCopyTargets?.let { (targets, isMove) ->
        FolderDestinationDialog(
            initialPath = state.currentPath,
            rootPath = rootStoragePath,
            confirmLabel = if (isMove) strings.moveToHere else strings.copyToHere,
            onSelect = { dest -> onCopyOrMoveTo(targets, dest, isMove) },
            onDismiss = { moveOrCopyTargets = null }
        )
    }

    if (showSortDialog) {
        SortDialog(
            currentOption = state.currentSortOption,
            currentDirection = state.currentSortDirection,
            onApply = onApplySort,
            onDismiss = { showSortDialog = false }
        )
    }
}
