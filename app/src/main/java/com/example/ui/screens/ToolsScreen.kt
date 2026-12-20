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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TrashEntryEntity
import com.example.data.model.DuplicateGroup
import com.example.data.model.FileCategory
import com.example.data.model.FileItem
import com.example.data.model.SmartSuggestion
import com.example.data.model.ToolSection
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileRowItem
import com.example.ui.components.StorageDonutChart
import com.example.ui.theme.CatArchives
import com.example.ui.theme.CatLarge
import com.example.ui.theme.FolderAmber
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsPersian
import com.example.ui.theme.categoryColor
import com.example.ui.theme.categoryLabel
import com.example.ui.theme.formatFileSize
import com.example.ui.theme.formatTimestamp
import com.example.ui.viewmodel.MainUiState

@Composable
fun ToolsScreen(
    state: MainUiState,
    trashEntries: List<TrashEntryEntity>,
    favoritePaths: Set<String>,
    onOpenSection: (ToolSection) -> Unit,
    onBackToHub: () -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenItem: (FileItem) -> Unit,
    onToggleFavorite: (FileItem) -> Unit,
    onShare: (List<FileItem>) -> Unit,
    onDelete: (List<FileItem>) -> Unit,
    onShowDetails: (FileItem) -> Unit,
    onScanDuplicates: () -> Unit,
    onRemoveDuplicates: (DuplicateGroup) -> Unit,
    onApplySuggestion: (SmartSuggestion) -> Unit,
    onRestoreTrash: (TrashEntryEntity) -> Unit,
    onDeleteTrashForever: (TrashEntryEntity) -> Unit,
    onEmptyTrash: () -> Unit,
    onRescanStorage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current
    val section = state.activeToolSection

    if (section != ToolSection.HUB) {
        BackHandler { onBackToHub() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (section == ToolSection.HUB) {
            Text(
                text = strings.toolsTitle,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    ToolHubCard(
                        title = strings.toolAnalyzer,
                        desc = strings.toolAnalyzerDesc,
                        icon = Icons.Rounded.PieChart,
                        color = MaterialTheme.colorScheme.primary,
                        badge = state.breakdown?.let { formatFileSize(it.usedBytes, isFa) },
                        onClick = { onOpenSection(ToolSection.ANALYZER) }
                    )
                }
                item {
                    ToolHubCard(
                        title = strings.toolDuplicates,
                        desc = strings.toolDuplicatesDesc,
                        icon = Icons.Rounded.FileCopy,
                        color = Color(0xFFEA580C),
                        badge = if (state.duplicateGroups.isNotEmpty()) strings.itemsCount(state.duplicateGroups.size) else null,
                        onClick = { onOpenSection(ToolSection.DUPLICATES) }
                    )
                }
                item {
                    ToolHubCard(
                        title = strings.toolSuggestions,
                        desc = strings.toolSuggestionsDesc,
                        icon = Icons.Rounded.AutoAwesome,
                        color = Color(0xFF059669),
                        badge = if (state.smartSuggestions.isNotEmpty()) strings.itemsCount(state.smartSuggestions.size) else null,
                        onClick = { onOpenSection(ToolSection.SMART_SUGGESTIONS) }
                    )
                }
                item {
                    ToolHubCard(
                        title = strings.toolLargeFiles,
                        desc = strings.toolLargeFilesDesc,
                        icon = Icons.Rounded.Storage,
                        color = CatLarge,
                        badge = strings.itemsCount(state.largeFiles.size),
                        onClick = { onOpenSection(ToolSection.LARGE_FILES) }
                    )
                }
                item {
                    ToolHubCard(
                        title = strings.toolLargeFolders,
                        desc = strings.toolLargeFoldersDesc,
                        icon = Icons.Rounded.FolderSpecial,
                        color = FolderAmber,
                        badge = strings.itemsCount(state.largeFolders.size),
                        onClick = { onOpenSection(ToolSection.LARGE_FOLDERS) }
                    )
                }
                item {
                    ToolHubCard(
                        title = strings.toolUnorganized,
                        desc = strings.toolUnorganizedDesc,
                        icon = Icons.Rounded.CleaningServices,
                        color = Color(0xFF0284C7),
                        badge = strings.itemsCount(state.unorganizedFiles.size),
                        onClick = { onOpenSection(ToolSection.UNORGANIZED) }
                    )
                }
                item {
                    ToolHubCard(
                        title = strings.toolOldFiles,
                        desc = strings.toolOldFilesDesc,
                        icon = Icons.Rounded.Schedule,
                        color = Color(0xFF64748B),
                        badge = strings.itemsCount(state.oldFiles.size),
                        onClick = { onOpenSection(ToolSection.OLD_FILES) }
                    )
                }
                item {
                    ToolHubCard(
                        title = strings.toolZipManager,
                        desc = strings.toolZipManagerDesc,
                        icon = Icons.Rounded.FolderZip,
                        color = CatArchives,
                        badge = strings.itemsCount(state.zipFiles.size),
                        onClick = { onOpenSection(ToolSection.ZIP_MANAGER) }
                    )
                }
                item {
                    ToolHubCard(
                        title = strings.toolRecycleBin,
                        desc = strings.toolRecycleBinDesc,
                        icon = Icons.Rounded.DeleteSweep,
                        color = MaterialTheme.colorScheme.error,
                        badge = strings.itemsCount(trashEntries.size),
                        onClick = { onOpenSection(ToolSection.RECYCLE_BIN) }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        } else {
            // Section Top Bar
            val title = when (section) {
                ToolSection.ANALYZER -> strings.toolAnalyzer
                ToolSection.DUPLICATES -> strings.toolDuplicates
                ToolSection.LARGE_FILES -> strings.toolLargeFiles
                ToolSection.LARGE_FOLDERS -> strings.toolLargeFolders
                ToolSection.UNORGANIZED -> strings.toolUnorganized
                ToolSection.OLD_FILES -> strings.toolOldFiles
                ToolSection.SMART_SUGGESTIONS -> strings.toolSuggestions
                ToolSection.RECYCLE_BIN -> strings.toolRecycleBin
                ToolSection.ZIP_MANAGER -> strings.toolZipManager
                else -> strings.toolsTitle
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackToHub) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (section == ToolSection.DUPLICATES) {
                    IconButton(onClick = onScanDuplicates) {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.refresh)
                    }
                } else if (section == ToolSection.ANALYZER) {
                    IconButton(onClick = onRescanStorage) {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.refresh)
                    }
                }
            }

            when (section) {
                ToolSection.ANALYZER -> {
                    val bd = state.breakdown
                    if (bd == null) {
                        EmptyStateView(
                            icon = Icons.Rounded.PieChart,
                            title = strings.scanning,
                            description = strings.scanNow,
                            actionLabel = strings.scanNow,
                            onAction = onRescanStorage
                        )
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp)) {
                            item {
                                StorageDonutChart(
                                    breakdown = bd,
                                    onCategoryClick = onOpenCategory
                                )
                            }
                        }
                    }
                }

                ToolSection.DUPLICATES -> {
                    if (state.isScanningDuplicates) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (state.duplicateGroups.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Rounded.FileCopy,
                            title = strings.noDuplicates,
                            description = strings.toolDuplicatesDesc,
                            actionLabel = strings.scanNow,
                            onAction = onScanDuplicates
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.duplicateGroups, key = { it.hash }) { group ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = strings.itemsCount(group.files.size),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = strings.wastedSpace(formatFileSize(group.wastedBytes, isFa)),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        group.files.forEach { file ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onOpenItem(file) }
                                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(file.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(file.parentPath, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                                Text(formatFileSize(file.size, isFa), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = { onRemoveDuplicates(group) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(strings.deleteDuplicatesKeepOldest)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ToolSection.LARGE_FILES -> {
                    SimpleFileListTool(
                        items = state.largeFiles,
                        emptyTitle = strings.noLargeFiles,
                        emptyDesc = strings.toolLargeFilesDesc,
                        favoritePaths = favoritePaths,
                        onOpenItem = onOpenItem,
                        onToggleFavorite = onToggleFavorite,
                        onShare = onShare,
                        onDelete = onDelete,
                        onShowDetails = onShowDetails
                    )
                }

                ToolSection.LARGE_FOLDERS -> {
                    if (state.largeFolders.isEmpty()) {
                        EmptyStateView(icon = Icons.Rounded.Folder, title = strings.emptyFolderTitle, description = strings.toolLargeFoldersDesc)
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.largeFolders, key = { it.path }) { info ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenFolder(info.path) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = FolderAmber, modifier = Modifier.size(32.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(info.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${strings.itemsCount(info.fileCount)} • ${info.path}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            formatFileSize(info.totalBytes, isFa),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ToolSection.UNORGANIZED -> {
                    SimpleFileListTool(
                        items = state.unorganizedFiles,
                        emptyTitle = strings.noUnorganized,
                        emptyDesc = strings.toolUnorganizedDesc,
                        favoritePaths = favoritePaths,
                        onOpenItem = onOpenItem,
                        onToggleFavorite = onToggleFavorite,
                        onShare = onShare,
                        onDelete = onDelete,
                        onShowDetails = onShowDetails
                    )
                }

                ToolSection.OLD_FILES -> {
                    SimpleFileListTool(
                        items = state.oldFiles,
                        emptyTitle = strings.noOldFiles,
                        emptyDesc = strings.toolOldFilesDesc,
                        favoritePaths = favoritePaths,
                        onOpenItem = onOpenItem,
                        onToggleFavorite = onToggleFavorite,
                        onShare = onShare,
                        onDelete = onDelete,
                        onShowDetails = onShowDetails
                    )
                }

                ToolSection.SMART_SUGGESTIONS -> {
                    if (state.smartSuggestions.isEmpty()) {
                        EmptyStateView(icon = Icons.Rounded.AutoAwesome, title = strings.noUnorganized, description = strings.toolSuggestionsDesc)
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.smartSuggestions, key = { it.id }) { suggestion ->
                                val color = categoryColor(suggestion.targetCategory)
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .background(color.copy(alpha = 0.14f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(strings.categoryLabel(suggestion.targetCategory), style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "${strings.itemsCount(suggestion.files.size)} • ${formatFileSize(suggestion.totalBytes, isFa)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "→ ${suggestion.targetFolderName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Button(
                                            onClick = { onApplySuggestion(suggestion) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(strings.organizeNow)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ToolSection.ZIP_MANAGER -> {
                    SimpleFileListTool(
                        items = state.zipFiles,
                        emptyTitle = strings.noZipFiles,
                        emptyDesc = strings.pickFilesToZip,
                        favoritePaths = favoritePaths,
                        onOpenItem = onOpenItem,
                        onToggleFavorite = onToggleFavorite,
                        onShare = onShare,
                        onDelete = onDelete,
                        onShowDetails = onShowDetails
                    )
                }

                ToolSection.RECYCLE_BIN -> {
                    var confirmEmpty by remember { mutableStateOf(false) }
                    if (trashEntries.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Rounded.DeleteSweep,
                            title = strings.trashEmpty,
                            description = strings.toolRecycleBinDesc
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${strings.itemsCount(trashEntries.size)} • ${formatFileSize(trashEntries.sumOf { it.size }, isFa)}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                TextButton(onClick = { confirmEmpty = true }) {
                                    Text(strings.emptyTrash, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(trashEntries, key = { it.id }) { entry ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry.originalName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    "${formatFileSize(entry.size, isFa)} • ${formatTimestamp(entry.deletedAt, isFa)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onRestoreTrash(entry) }) {
                                                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = strings.restore, tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { onDeleteTrashForever(entry) }) {
                                                Icon(Icons.Rounded.DeleteForever, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (confirmEmpty) {
                        AlertDialog(
                            onDismissRequest = { confirmEmpty = false },
                            title = { Text(strings.emptyTrash) },
                            text = { Text(strings.emptyTrashConfirm) },
                            confirmButton = {
                                Button(
                                    onClick = { onEmptyTrash(); confirmEmpty = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) { Text(strings.delete) }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmEmpty = false }) { Text(strings.cancel) }
                            }
                        )
                    }
                }

                ToolSection.HUB -> Unit
            }
        }
    }
}

@Composable
private fun ToolHubCard(
    title: String,
    desc: String,
    icon: ImageVector,
    color: Color,
    badge: String?,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(color.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (badge != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = color.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SimpleFileListTool(
    items: List<FileItem>,
    emptyTitle: String,
    emptyDesc: String,
    favoritePaths: Set<String>,
    onOpenItem: (FileItem) -> Unit,
    onToggleFavorite: (FileItem) -> Unit,
    onShare: (List<FileItem>) -> Unit,
    onDelete: (List<FileItem>) -> Unit,
    onShowDetails: (FileItem) -> Unit
) {
    if (items.isEmpty()) {
        EmptyStateView(title = emptyTitle, description = emptyDesc)
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(items.take(200), key = { it.path }) { item ->
                FileRowItem(
                    item = item,
                    isSelected = false,
                    selectionMode = false,
                    isFavorite = item.path in favoritePaths,
                    onClick = { onOpenItem(item) },
                    onLongClick = { onShowDetails(item) },
                    onToggleFavorite = { onToggleFavorite(item) },
                    onDelete = { onDelete(listOf(item)) },
                    onShare = { onShare(listOf(item)) },
                    onDetails = { onShowDetails(item) },
                    showParentPath = true
                )
            }
        }
    }
}
