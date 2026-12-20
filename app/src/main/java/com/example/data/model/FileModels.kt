package com.example.data.model

import androidx.compose.runtime.Immutable

enum class FileCategory(val id: String) {
    IMAGES("images"),
    VIDEOS("videos"),
    AUDIO("audio"),
    DOCUMENTS("documents"),
    PDF("pdf"),
    ARCHIVES("archives"),
    APKS("apks"),
    DOWNLOADS("downloads"),
    LARGE("large"),
    RECENT("recent"),
    FAVORITES("favorites"),
    OTHER("other")
}

enum class SortOption(val id: String) {
    NAME("name"),
    DATE("date"),
    SIZE("size"),
    TYPE("type")
}

enum class SortDirection(val id: String) {
    ASC("asc"),
    DESC("desc")
}

enum class ViewMode(val id: String) {
    LIST("list"),
    GRID("grid")
}

enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark")
}

enum class DateFilter(val id: String) {
    ANY("any"),
    TODAY("today"),
    WEEK("week"),
    MONTH("month"),
    OLDER_THAN_3_MONTHS("old_3m")
}

enum class SizeFilter(val id: String) {
    ANY("any"),
    SMALL("small"),       // < 1 MB
    MEDIUM("medium"),     // 1 MB - 10 MB
    LARGE("large"),       // 10 MB - 100 MB
    HUGE("huge")          // > 100 MB
}

enum class MainTab(val id: String) {
    HOME("home"),
    FILES("files"),
    CATEGORIES("categories"),
    TOOLS("tools"),
    SETTINGS("settings")
}

enum class ToolSection(val id: String) {
    HUB("hub"),
    ANALYZER("analyzer"),
    DUPLICATES("duplicates"),
    LARGE_FILES("large_files"),
    LARGE_FOLDERS("large_folders"),
    UNORGANIZED("unorganized"),
    OLD_FILES("old_files"),
    SMART_SUGGESTIONS("smart_suggestions"),
    RECYCLE_BIN("recycle_bin"),
    ZIP_MANAGER("zip_manager")
}

@Immutable
data class FileItem(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val extension: String,
    val mimeType: String,
    val category: FileCategory,
    val isHidden: Boolean,
    val childCount: Int = 0,
    val parentPath: String = "",
    val isSafDocument: Boolean = false,
    val safUriString: String? = null
)

@Immutable
data class StorageVolumeInfo(
    val id: String,
    val label: String,
    val path: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val isRemovable: Boolean,
    val isSaf: Boolean = false
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class CategorySummary(
    val category: FileCategory,
    val count: Int,
    val totalBytes: Long
)

@Immutable
data class StorageBreakdown(
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long,
    val imagesBytes: Long,
    val videosBytes: Long,
    val audioBytes: Long,
    val documentsBytes: Long,
    val pdfBytes: Long,
    val archivesBytes: Long,
    val apksBytes: Long,
    val otherBytes: Long,
    val categoryCounts: Map<FileCategory, Int>
)

@Immutable
data class TransferProgress(
    val isActive: Boolean = false,
    val operation: TransferOperation = TransferOperation.COPY,
    val currentFileName: String = "",
    val processedCount: Int = 0,
    val totalCount: Int = 0,
    val bytesProcessed: Long = 0L,
    val totalBytes: Long = 0L,
    val errorMessage: String? = null,
    val completedMessage: String? = null
) {
    val percent: Int
        get() = when {
            totalBytes > 0L -> ((bytesProcessed * 100L) / totalBytes).toInt().coerceIn(0, 100)
            totalCount > 0 -> ((processedCount * 100) / totalCount).coerceIn(0, 100)
            else -> 0
        }
}

enum class TransferOperation {
    COPY,
    MOVE,
    DELETE,
    TRASH,
    RESTORE,
    ZIP_CREATE,
    ZIP_EXTRACT
}

@Immutable
data class DuplicateGroup(
    val hash: String,
    val fileSize: Long,
    val files: List<FileItem>
) {
    val wastedBytes: Long get() = fileSize * (files.size - 1).coerceAtLeast(0)
}

@Immutable
data class FolderSizeInfo(
    val path: String,
    val name: String,
    val totalBytes: Long,
    val fileCount: Int
)

@Immutable
data class SmartSuggestion(
    val id: String,
    val targetCategory: FileCategory,
    val targetFolderName: String,
    val files: List<FileItem>,
    val totalBytes: Long
)

@Immutable
data class ZipEntryInfo(
    val name: String,
    val displayName: String,
    val size: Long,
    val compressedSize: Long,
    val isDirectory: Boolean,
    val lastModified: Long
)

@Immutable
data class ApkInfo(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val fileSize: Long,
    val minSdk: Int?,
    val targetSdk: Int?
)

@Immutable
data class SearchFilter(
    val query: String = "",
    val extensionFilter: String = "",
    val categoryFilter: FileCategory? = null,
    val dateFilter: DateFilter = DateFilter.ANY,
    val sizeFilter: SizeFilter = SizeFilter.ANY,
    val includeFolders: Boolean = true,
    val sortOption: SortOption = SortOption.NAME,
    val sortDirection: SortDirection = SortDirection.ASC
)

@Immutable
data class AppSettings(
    val language: String = "fa", // "fa" or "en"
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val viewMode: ViewMode = ViewMode.LIST,
    val defaultSortOption: SortOption = SortOption.NAME,
    val defaultSortDirection: SortDirection = SortDirection.ASC,
    val showHiddenFiles: Boolean = false,
    val useRecycleBin: Boolean = true,
    val autoKeepTrashDays: Int = 30
)

@Immutable
data class PendingClipboard(
    val items: List<FileItem>,
    val isCut: Boolean
)
