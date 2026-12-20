package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FavoriteEntity
import com.example.data.local.RecentFileEntity
import com.example.data.model.FileCategory
import com.example.data.model.FileItem
import com.example.data.model.StorageVolumeInfo
import com.example.data.model.ToolSection
import com.example.data.repository.FileTypeClassifier
import com.example.ui.components.FileThumbnailBox
import com.example.ui.components.PermissionBannerCard
import com.example.ui.theme.CatFavorites
import com.example.ui.theme.FolderAmber
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsPersian
import com.example.ui.theme.OfflineEmerald
import com.example.ui.theme.categoryColor
import com.example.ui.theme.categoryLabel
import com.example.ui.theme.formatFileSize
import com.example.ui.theme.localizeDigits
import com.example.ui.viewmodel.MainUiState

@Composable
fun HomeScreen(
    state: MainUiState,
    favorites: List<FavoriteEntity>,
    recentFiles: List<RecentFileEntity>,
    onOpenSearch: () -> Unit,
    onOpenVolume: (StorageVolumeInfo) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onSeeAllCategories: () -> Unit,
    onOpenTool: (ToolSection) -> Unit,
    onOpenRecent: (FileItem) -> Unit,
    onRescan: () -> Unit,
    onGrantAllFiles: () -> Unit,
    onGrantMedia: () -> Unit,
    onPickSaf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current

    val quickCats = listOf(
        FileCategory.IMAGES,
        FileCategory.VIDEOS,
        FileCategory.AUDIO,
        FileCategory.DOCUMENTS,
        FileCategory.PDF,
        FileCategory.ARCHIVES,
        FileCategory.APKS,
        FileCategory.DOWNLOADS
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header brand + offline pill + rescan
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = OfflineEmerald.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = OfflineEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.offlineBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OfflineEmerald,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (state.isScanning) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.scanning,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else if (state.allIndexedFiles.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.indexedFiles(state.allIndexedFiles.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onRescan,
                    modifier = Modifier.testTag("home_rescan_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.refresh,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Large hero search bar
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenSearch)
                    .testTag("home_search_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = strings.searchHint,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.searchHint,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Transparent permission prompt if neither access is active
        if (!state.hasAllFilesAccess && !state.hasMediaAccess) {
            item {
                PermissionBannerCard(
                    onGrantAllFiles = onGrantAllFiles,
                    onGrantMedia = onGrantMedia,
                    onPickSaf = onPickSaf
                )
            }
        }

        // Storage Volume cards (Internal + SD Card if present)
        item {
            SectionHeader(title = strings.storageStatus)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.volumes.forEach { volume ->
                    StorageVolumeHeroCard(
                        volume = volume,
                        onClick = { onOpenVolume(volume) }
                    )
                }
            }
        }

        // Quick Categories Grid (4x2)
        item {
            SectionHeader(
                title = strings.quickCategories,
                actionLabel = strings.seeAll,
                onAction = onSeeAllCategories
            )
            Spacer(modifier = Modifier.height(8.dp))
            val rows = quickCats.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { rowCats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowCats.forEach { cat ->
                            val count = state.breakdown?.categoryCounts?.get(cat) ?: 0
                            QuickCategoryTile(
                                category = cat,
                                count = count,
                                onClick = { onOpenCategory(cat) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Organizer shortcuts
        item {
            SectionHeader(
                title = strings.organizerShortcuts,
                actionLabel = strings.seeAll,
                onAction = { onOpenTool(ToolSection.HUB) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OrganizerChipCard(
                    title = strings.toolAnalyzer,
                    icon = Icons.Rounded.PieChart,
                    color = MaterialTheme.colorScheme.primary,
                    onClick = { onOpenTool(ToolSection.ANALYZER) },
                    modifier = Modifier.weight(1f)
                )
                OrganizerChipCard(
                    title = strings.toolDuplicates,
                    icon = Icons.Rounded.FileCopy,
                    color = Color(0xFFEA580C),
                    onClick = { onOpenTool(ToolSection.DUPLICATES) },
                    modifier = Modifier.weight(1f)
                )
                OrganizerChipCard(
                    title = strings.toolSuggestions,
                    icon = Icons.Rounded.CleaningServices,
                    color = Color(0xFF059669),
                    onClick = { onOpenTool(ToolSection.SMART_SUGGESTIONS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick system folders
        if (state.quickFolders.isNotEmpty()) {
            item {
                SectionHeader(title = strings.quickFolders)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.quickFolders, key = { it.path }) { folder ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenFolder(folder.path) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = FolderAmber, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(folder.name, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Favorite folders
        item {
            SectionHeader(
                title = strings.favoriteFolders,
                actionLabel = if (favorites.isNotEmpty()) strings.seeAll else null,
                onAction = if (favorites.isNotEmpty()) ({ onOpenCategory(FileCategory.FAVORITES) }) else null
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (favorites.isEmpty()) {
                SubtleEmptyStrip(strings.noFavorites)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favorites.take(10), key = { it.path }) { fav ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (fav.isDirectory) onOpenFolder(fav.path)
                                    else onOpenRecent(
                                        FileItem(
                                            path = fav.path,
                                            name = fav.name,
                                            isDirectory = false,
                                            size = fav.size,
                                            lastModified = fav.addedAt,
                                            extension = FileTypeClassifier.getExtension(fav.name),
                                            mimeType = FileTypeClassifier.getMimeType(fav.name, false),
                                            category = FileTypeClassifier.classify(fav.name, fav.path),
                                            isHidden = fav.name.startsWith(".")
                                        )
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = CatFavorites, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(fav.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Recent Files
        item {
            SectionHeader(
                title = strings.recentFiles,
                actionLabel = if (recentFiles.isNotEmpty()) strings.seeAll else null,
                onAction = if (recentFiles.isNotEmpty()) ({ onOpenCategory(FileCategory.RECENT) }) else null
            )
        }
        if (recentFiles.isEmpty()) {
            item { SubtleEmptyStrip(strings.noRecentFiles) }
        } else {
            items(recentFiles.take(8), key = { it.path }) { rec ->
                val item = FileItem(
                    path = rec.path,
                    name = rec.name,
                    isDirectory = rec.isDirectory,
                    size = rec.size,
                    lastModified = rec.openedAt,
                    extension = FileTypeClassifier.getExtension(rec.name),
                    mimeType = rec.mimeType,
                    category = FileCategory.entries.find { it.id == rec.categoryId } ?: FileCategory.OTHER,
                    isHidden = rec.name.startsWith(".")
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenRecent(item) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FileThumbnailBox(item = item, size = 42.dp, cornerRadius = 10.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatFileSize(item.size, isFa), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun StorageVolumeHeroCard(
    volume: StorageVolumeInfo,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current
    val pct = (volume.usedFraction * 100f).toInt()

    val gradient = if (!volume.isRemovable) {
        Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.secondary,
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.82f)
            )
        )
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(gradient)
            .clickable(onClick = onClick)
            .testTag("volume_card_${volume.id}")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (volume.isRemovable) Icons.Rounded.SdStorage else Icons.Rounded.Storage,
                        contentDescription = volume.label,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = volume.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.freeSpace(formatFileSize(volume.freeBytes, isFa)),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f)
                    )
                }
                Text(
                    text = "${localizeDigits(pct.toString(), isFa)}%",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { volume.usedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.usedOf(
                    formatFileSize(volume.usedBytes, isFa),
                    formatFileSize(volume.totalBytes, isFa)
                ),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun QuickCategoryTile(
    category: FileCategory,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current
    val color = categoryColor(category)
    val icon: ImageVector = when (category) {
        FileCategory.IMAGES -> Icons.Rounded.Image
        FileCategory.VIDEOS -> Icons.Rounded.VideoFile
        FileCategory.AUDIO -> Icons.Rounded.AudioFile
        FileCategory.DOCUMENTS -> Icons.Rounded.Description
        FileCategory.PDF -> Icons.Rounded.PictureAsPdf
        FileCategory.ARCHIVES -> Icons.Rounded.FolderZip
        FileCategory.APKS -> Icons.Rounded.Android
        FileCategory.DOWNLOADS -> Icons.Rounded.Download
        else -> Icons.Rounded.Folder
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_cat_${category.id}")
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = strings.categoryLabel(category), tint = color, modifier = Modifier.size(21.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.categoryLabel(category),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = localizeDigits(count.toString(), isFa),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OrganizerChipCard(
    title: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.1f),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SubtleEmptyStrip(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}
