package com.example.data.repository

import com.example.data.model.DateFilter
import com.example.data.model.DuplicateGroup
import com.example.data.model.FileCategory
import com.example.data.model.FileItem
import com.example.data.model.FolderSizeInfo
import com.example.data.model.SearchFilter
import com.example.data.model.SizeFilter
import com.example.data.model.SmartSuggestion
import com.example.data.model.SortDirection
import com.example.data.model.SortOption
import com.example.data.model.StorageBreakdown
import com.example.data.model.StorageVolumeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class OrganizerRepository(private val fileRepository: FileRepository) {

    fun calculateBreakdown(
        files: List<FileItem>,
        primaryVolume: StorageVolumeInfo?
    ): StorageBreakdown {
        var images = 0L
        var videos = 0L
        var audio = 0L
        var docs = 0L
        var pdf = 0L
        var archives = 0L
        var apks = 0L
        var other = 0L
        val counts = mutableMapOf<FileCategory, Int>()

        val downloadRoot = "${fileRepository.internalStoragePath}/Download"
        val largeThreshold = 25L * 1024L * 1024L
        var downloadCount = 0
        var largeCount = 0

        for (file in files) {
            if (file.isDirectory) continue
            when (file.category) {
                FileCategory.IMAGES -> images += file.size
                FileCategory.VIDEOS -> videos += file.size
                FileCategory.AUDIO -> audio += file.size
                FileCategory.DOCUMENTS -> docs += file.size
                FileCategory.PDF -> pdf += file.size
                FileCategory.ARCHIVES -> archives += file.size
                FileCategory.APKS -> apks += file.size
                else -> other += file.size
            }
            counts[file.category] = (counts[file.category] ?: 0) + 1
            if (file.path.startsWith(downloadRoot, ignoreCase = true)) downloadCount++
            if (file.size >= largeThreshold) largeCount++
        }
        counts[FileCategory.DOWNLOADS] = downloadCount
        counts[FileCategory.LARGE] = largeCount

        val total = primaryVolume?.totalBytes ?: (images + videos + audio + docs + pdf + archives + apks + other)
        val free = primaryVolume?.freeBytes ?: 0L
        val used = primaryVolume?.usedBytes ?: (images + videos + audio + docs + pdf + archives + apks + other)

        return StorageBreakdown(
            totalBytes = total,
            usedBytes = used,
            freeBytes = free,
            imagesBytes = images,
            videosBytes = videos,
            audioBytes = audio,
            documentsBytes = docs,
            pdfBytes = pdf,
            archivesBytes = archives,
            apksBytes = apks,
            otherBytes = other,
            categoryCounts = counts
        )
    }

    suspend fun findDuplicates(files: List<FileItem>): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val bySize = files
            .filter { !it.isDirectory && it.size > 0L && File(it.path).exists() }
            .groupBy { it.size }
            .filterValues { it.size > 1 }

        val groups = mutableListOf<DuplicateGroup>()
        for ((size, candidates) in bySize) {
            currentCoroutineContext().ensureActive()
            val byHash = mutableMapOf<String, MutableList<FileItem>>()
            for (item in candidates) {
                currentCoroutineContext().ensureActive()
                val hash = computeSha256(item.path) ?: continue
                byHash.getOrPut(hash) { mutableListOf() }.add(item)
            }
            byHash.forEach { (hash, matched) ->
                if (matched.size > 1) {
                    groups.add(
                        DuplicateGroup(
                            hash = hash,
                            fileSize = size,
                            files = matched.sortedBy { it.lastModified }
                        )
                    )
                }
            }
        }
        groups.sortedByDescending { it.wastedBytes }
    }

    private fun computeSha256(path: String): String? {
        return try {
            val file = File(path)
            if (!file.exists() || !file.canRead()) return null
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            FileInputStream(file).use { input ->
                // For very large files (>50MB), hash first 4MB + last 4MB + size for snappy performance on Galaxy A32
                val len = file.length()
                if (len > 50L * 1024L * 1024L) {
                    digest.update(len.toString().toByteArray())
                    var total = 0
                    val cap = 4 * 1024 * 1024
                    while (total < cap) {
                        val read = input.read(buffer, 0, minOf(buffer.size, cap - total))
                        if (read <= 0) break
                        digest.update(buffer, 0, read)
                        total += read
                    }
                    input.channel.position((len - cap).coerceAtLeast(0L))
                    total = 0
                    while (total < cap) {
                        val read = input.read(buffer, 0, minOf(buffer.size, cap - total))
                        if (read <= 0) break
                        digest.update(buffer, 0, read)
                        total += read
                    }
                } else {
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        digest.update(buffer, 0, read)
                    }
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }

    fun findLargeFiles(files: List<FileItem>, thresholdBytes: Long = 25L * 1024L * 1024L): List<FileItem> {
        return files
            .filter { !it.isDirectory && it.size >= thresholdBytes }
            .sortedByDescending { it.size }
    }

    fun findLargeFolders(files: List<FileItem>, limit: Int = 30): List<FolderSizeInfo> {
        val sizes = mutableMapOf<String, Long>()
        val counts = mutableMapOf<String, Int>()
        for (item in files) {
            if (item.isDirectory || item.parentPath.isBlank()) continue
            sizes[item.parentPath] = (sizes[item.parentPath] ?: 0L) + item.size
            counts[item.parentPath] = (counts[item.parentPath] ?: 0) + 1
        }
        return sizes.map { (path, total) ->
            FolderSizeInfo(
                path = path,
                name = path.substringAfterLast('/').ifEmpty { path },
                totalBytes = total,
                fileCount = counts[path] ?: 0
            )
        }.sortedByDescending { it.totalBytes }.take(limit)
    }

    fun findUnorganizedFiles(files: List<FileItem>): List<FileItem> {
        val root = fileRepository.internalStoragePath
        val looseDirs = setOf(
            root,
            "$root/Download",
            "$root/Downloads",
            "$root/Documents"
        )
        return files.filter { !it.isDirectory && it.parentPath in looseDirs }
            .sortedByDescending { it.size }
    }

    fun findOldFiles(files: List<FileItem>, daysThreshold: Int = 90): List<FileItem> {
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysThreshold.toLong())
        return files.filter { !it.isDirectory && it.lastModified in 1L..cutoff }
            .sortedBy { it.lastModified }
    }

    fun buildSmartSuggestions(files: List<FileItem>, isPersian: Boolean): List<SmartSuggestion> {
        val unorganized = findUnorganizedFiles(files)
        val grouped = unorganized.groupBy { it.category }
            .filterKeys {
                it in setOf(
                    FileCategory.IMAGES,
                    FileCategory.VIDEOS,
                    FileCategory.AUDIO,
                    FileCategory.DOCUMENTS,
                    FileCategory.PDF,
                    FileCategory.ARCHIVES,
                    FileCategory.APKS
                )
            }
            .filterValues { it.isNotEmpty() }

        return grouped.map { (cat, list) ->
            val targetName = when (cat) {
                FileCategory.IMAGES -> "Pictures/Organized_Images"
                FileCategory.VIDEOS -> "Movies/Organized_Videos"
                FileCategory.AUDIO -> "Music/Organized_Audio"
                FileCategory.DOCUMENTS -> "Documents/Organized_Docs"
                FileCategory.PDF -> "Documents/Organized_PDFs"
                FileCategory.ARCHIVES -> "Download/Organized_Archives"
                FileCategory.APKS -> "Download/Organized_APKs"
                else -> "Documents/Other"
            }
            SmartSuggestion(
                id = cat.id,
                targetCategory = cat,
                targetFolderName = if (isPersian) targetName else targetName,
                files = list,
                totalBytes = list.sumOf { it.size }
            )
        }.sortedByDescending { it.totalBytes }
    }

    fun search(
        allFiles: List<FileItem>,
        filter: SearchFilter,
        favoritePaths: Set<String>
    ): List<FileItem> {
        val normQuery = FileTypeClassifier.normalizeForSearch(filter.query)
        val normExt = filter.extensionFilter.trim().lowercase().removePrefix(".")
        val now = System.currentTimeMillis()

        val filtered = allFiles.filter { item ->
            if (!filter.includeFolders && item.isDirectory) return@filter false

            if (normQuery.isNotEmpty()) {
                val matchName = FileTypeClassifier.normalizeForSearch(item.name).contains(normQuery)
                val matchFolder = FileTypeClassifier.normalizeForSearch(item.parentPath.substringAfterLast('/')).contains(normQuery)
                val matchExt = item.extension.lowercase().contains(normQuery)
                if (!matchName && !matchFolder && !matchExt) return@filter false
            }

            if (normExt.isNotEmpty() && item.extension.lowercase() != normExt) return@filter false

            if (filter.categoryFilter != null) {
                val catMatch = when (filter.categoryFilter) {
                    FileCategory.DOWNLOADS -> item.path.contains("/Download", ignoreCase = true)
                    FileCategory.LARGE -> !item.isDirectory && item.size >= 25L * 1024L * 1024L
                    FileCategory.FAVORITES -> item.path in favoritePaths
                    else -> item.category == filter.categoryFilter
                }
                if (!catMatch) return@filter false
            }

            if (filter.dateFilter != DateFilter.ANY) {
                val ageMs = now - item.lastModified
                val ok = when (filter.dateFilter) {
                    DateFilter.ANY -> true
                    DateFilter.TODAY -> ageMs <= TimeUnit.DAYS.toMillis(1)
                    DateFilter.WEEK -> ageMs <= TimeUnit.DAYS.toMillis(7)
                    DateFilter.MONTH -> ageMs <= TimeUnit.DAYS.toMillis(30)
                    DateFilter.OLDER_THAN_3_MONTHS -> ageMs >= TimeUnit.DAYS.toMillis(90)
                }
                if (!ok) return@filter false
            }

            if (filter.sizeFilter != SizeFilter.ANY && !item.isDirectory) {
                val mb = 1024L * 1024L
                val ok = when (filter.sizeFilter) {
                    SizeFilter.ANY -> true
                    SizeFilter.SMALL -> item.size < mb
                    SizeFilter.MEDIUM -> item.size in mb..(10 * mb)
                    SizeFilter.LARGE -> item.size in (10 * mb)..(100 * mb)
                    SizeFilter.HUGE -> item.size > 100 * mb
                }
                if (!ok) return@filter false
            }

            true
        }

        return sortItems(filtered, filter.sortOption, filter.sortDirection)
    }

    fun sortItems(
        items: List<FileItem>,
        sortOption: SortOption,
        direction: SortDirection
    ): List<FileItem> {
        val comparator: Comparator<FileItem> = when (sortOption) {
            SortOption.NAME -> compareBy { it.name.lowercase() }
            SortOption.DATE -> compareBy { it.lastModified }
            SortOption.SIZE -> compareBy { if (it.isDirectory) it.childCount.toLong() else it.size }
            SortOption.TYPE -> compareBy<FileItem> { it.extension.lowercase() }.thenBy { it.name.lowercase() }
        }
        val finalComparator = if (direction == SortDirection.ASC) comparator else comparator.reversed()
        return items.sortedWith(compareBy<FileItem> { !it.isDirectory }.then(finalComparator))
    }
}
