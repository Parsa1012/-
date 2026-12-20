package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoFile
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.FileCategory
import com.example.data.model.FileItem
import com.example.data.model.ViewMode
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileGridItem
import com.example.ui.components.FileRowItem
import com.example.ui.components.FolderDestinationDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsPersian
import com.example.ui.theme.categoryColor
import com.example.ui.theme.categoryLabel
import com.example.ui.theme.formatFileSize
import com.example.ui.viewmodel.MainUiState

@Composable
fun CategoriesScreen(
    state: MainUiState,
    settings: AppSettings,
    favoritePaths: Set<String>,
    rootStoragePath: String,
    getFilesForCategory: (FileCategory) -> List<FileItem>,
    onSelectCategory: (FileCategory) -> Unit,
    onCloseCategory: () -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenItem: (FileItem) -> Unit,
    onToggleFavorite: (FileItem) -> Unit,
    onRename: (FileItem, String) -> Unit,
    onCopyOrMoveTo: (List<FileItem>, String, Boolean) -> Unit,
    onDeleteItems: (List<FileItem>) -> Unit,
    onShareItems: (List<FileItem>) -> Unit,
    onShowDetails: (FileItem) -> Unit,
    onCreateZip: (List<FileItem>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current
    val activeCategory = state.selectedCategory

    if (activeCategory != null) {
        BackHandler { onCloseCategory() }
        val items = remember(activeCategory, state.allIndexedFiles, favoritePaths, state.currentSortOption, state.currentSortDirection) {
            getFilesForCategory(activeCategory)
        }
        var renameTarget by remember { mutableStateOf<FileItem?>(null) }
        var deleteTargets by remember { mutableStateOf<List<FileItem>?>(null) }
        var moveOrCopyTargets by remember { mutableStateOf<Pair<List<FileItem>, Boolean>?>(null) }
        var zipTargets by remember { mutableStateOf<List<FileItem>?>(null) }

        Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCloseCategory) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.categoryLabel(activeCategory),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.itemsCount(items.size)} • ${formatFileSize(items.sumOf { it.size }, isFa)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleViewMode) {
                    Icon(
                        imageVector = if (settings.viewMode == ViewMode.LIST) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                        contentDescription = strings.gridView
                    )
                }
            }

            if (items.isEmpty()) {
                EmptyStateView(
                    icon = iconForCategory(activeCategory),
                    title = strings.emptyFolderTitle,
                    description = strings.emptyFolderDesc
                )
            } else if (settings.viewMode == ViewMode.LIST) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.path }) { item ->
                        FileRowItem(
                            item = item,
                            isSelected = false,
                            selectionMode = false,
                            isFavorite = item.path in favoritePaths,
                            onClick = { onOpenItem(item) },
                            onLongClick = { onShowDetails(item) },
                            onToggleFavorite = { onToggleFavorite(item) },
                            onRename = { renameTarget = item },
                            onCopy = { moveOrCopyTargets = listOf(item) to false },
                            onMove = { moveOrCopyTargets = listOf(item) to true },
                            onDelete = { deleteTargets = listOf(item) },
                            onShare = { onShareItems(listOf(item)) },
                            onDetails = { onShowDetails(item) },
                            onCreateZip = { zipTargets = listOf(item) },
                            showParentPath = true
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { it.path }) { item ->
                        FileGridItem(
                            item = item,
                            isSelected = false,
                            selectionMode = false,
                            isFavorite = item.path in favoritePaths,
                            onClick = { onOpenItem(item) },
                            onLongClick = { onShowDetails(item) },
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

        renameTarget?.let { target ->
            TextInputDialog(
                title = strings.rename,
                hint = strings.renameHint,
                initialValue = target.name,
                confirmLabel = strings.save,
                onConfirm = { onRename(target, it) },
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
                initialValue = targets.firstOrNull()?.name?.substringBeforeLast('.') ?: "archive",
                confirmLabel = strings.createZip,
                onConfirm = { onCreateZip(targets, it) },
                onDismiss = { zipTargets = null }
            )
        }
        moveOrCopyTargets?.let { (targets, isMove) ->
            FolderDestinationDialog(
                initialPath = rootStoragePath,
                rootPath = rootStoragePath,
                confirmLabel = if (isMove) strings.moveToHere else strings.copyToHere,
                onSelect = { onCopyOrMoveTo(targets, it, isMove) },
                onDismiss = { moveOrCopyTargets = null }
            )
        }
        return
    }

    // All 12 Categories grid
    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Text(
            text = strings.tabCategories,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(FileCategory.entries) { category ->
                val catFiles = remember(category, state.allIndexedFiles, favoritePaths) {
                    getFilesForCategory(category)
                }
                val color = categoryColor(category)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectCategory(category) }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(color.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForCategory(category),
                                contentDescription = strings.categoryLabel(category),
                                tint = color,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.categoryLabel(category),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${strings.itemsCount(catFiles.size)} • ${formatFileSize(catFiles.sumOf { it.size }, isFa)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun iconForCategory(category: FileCategory): ImageVector = when (category) {
    FileCategory.IMAGES -> Icons.Rounded.Image
    FileCategory.VIDEOS -> Icons.Rounded.VideoFile
    FileCategory.AUDIO -> Icons.Rounded.AudioFile
    FileCategory.DOCUMENTS -> Icons.Rounded.Description
    FileCategory.PDF -> Icons.Rounded.PictureAsPdf
    FileCategory.ARCHIVES -> Icons.Rounded.FolderZip
    FileCategory.APKS -> Icons.Rounded.Android
    FileCategory.DOWNLOADS -> Icons.Rounded.Download
    FileCategory.LARGE -> Icons.Rounded.SdStorage
    FileCategory.RECENT -> Icons.Rounded.History
    FileCategory.FAVORITES -> Icons.Rounded.Star
    FileCategory.OTHER -> Icons.Rounded.InsertDriveFile
}
