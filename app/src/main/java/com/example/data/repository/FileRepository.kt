package com.example.data.repository

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.local.CachedFileEntity
import com.example.data.local.TrashEntryEntity
import com.example.data.model.ApkInfo
import com.example.data.model.FileCategory
import com.example.data.model.FileItem
import com.example.data.model.StorageVolumeInfo
import com.example.data.model.TransferOperation
import com.example.data.model.TransferProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

class FileRepository(private val context: Context) {

    val trashDirectory: File
        get() = File(context.filesDir, "recycle_bin").apply { if (!exists()) mkdirs() }

    val internalStoragePath: String
        get() = Environment.getExternalStorageDirectory().absolutePath

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasMediaPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasAnyStorageAccess(): Boolean = hasAllFilesAccess() || hasMediaPermission()

    fun buildManageAllFilesIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }

    fun getStorageVolumes(isPersian: Boolean): List<StorageVolumeInfo> {
        val volumes = mutableListOf<StorageVolumeInfo>()
        val primary = Environment.getExternalStorageDirectory()
        val (primaryTotal, primaryFree) = readStatFs(primary.absolutePath)
        volumes.add(
            StorageVolumeInfo(
                id = "internal",
                label = if (isPersian) "حافظه داخلی" else "Internal Storage",
                path = primary.absolutePath,
                totalBytes = primaryTotal,
                freeBytes = primaryFree,
                isRemovable = false
            )
        )

        // Detect removable SD card via app-specific external dirs
        val extDirs = ContextCompat.getExternalFilesDirs(context, null)
        extDirs.drop(1).forEachIndexed { index, appDir ->
            if (appDir != null) {
                val rootPath = appDir.absolutePath.substringBefore("/Android/data")
                val rootFile = File(rootPath)
                if (rootPath != primary.absolutePath && rootFile.exists()) {
                    val (sdTotal, sdFree) = readStatFs(rootPath)
                    if (sdTotal > 0L) {
                        volumes.add(
                            StorageVolumeInfo(
                                id = "sd_$index",
                                label = if (isPersian) "کارت حافظه ${index + 1}" else "SD Card ${index + 1}",
                                path = rootPath,
                                totalBytes = sdTotal,
                                freeBytes = sdFree,
                                isRemovable = true
                            )
                        )
                    }
                }
            }
        }
        return volumes
    }

    private fun readStatFs(path: String): Pair<Long, Long> {
        return try {
            val stat = StatFs(path)
            stat.totalBytes to stat.availableBytes
        } catch (_: Throwable) {
            0L to 0L
        }
    }

    suspend fun listDirectory(
        dirPath: String,
        showHidden: Boolean
    ): Result<List<FileItem>> = withContext(Dispatchers.IO) {
        try {
            val dir = File(dirPath)
            if (!dir.exists() || !dir.isDirectory) {
                return@withContext Result.failure(IOException("Folder not accessible: $dirPath"))
            }
            val raw = dir.listFiles()
                ?: return@withContext Result.failure(IOException("Permission denied for: $dirPath"))

            val items = raw.mapNotNull { file ->
                if (!showHidden && file.name.startsWith(".")) return@mapNotNull null
                toFileItem(file)
            }
            Result.success(items)
        } catch (e: SecurityException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listQuickFolders(): List<FileItem> = withContext(Dispatchers.IO) {
        val names = listOf("Download", "DCIM", "Pictures", "Movies", "Music", "Documents")
        val root = File(internalStoragePath)
        names.mapNotNull { name ->
            val dir = File(root, name)
            if (dir.exists() && dir.isDirectory && dir.canRead()) {
                toFileItem(dir)
            } else null
        }
    }

    suspend fun listSafChildren(treeUri: Uri, parentDocId: String? = null): List<FileItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<FileItem>()
        try {
            val docId = parentDocId ?: DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: id
                    val mime = cursor.getString(2) ?: "application/octet-stream"
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                    val modified = if (cursor.isNull(4)) 0L else cursor.getLong(4)
                    val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                    result.add(
                        FileItem(
                            path = itemUri.toString(),
                            name = name,
                            isDirectory = isDir,
                            size = size,
                            lastModified = modified,
                            extension = if (isDir) "" else FileTypeClassifier.getExtension(name),
                            mimeType = mime,
                            category = if (isDir) FileCategory.OTHER else FileTypeClassifier.classify(name, "", mime),
                            isHidden = name.startsWith("."),
                            parentPath = docId,
                            isSafDocument = true,
                            safUriString = itemUri.toString()
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Silently return what was readable
        }
        result
    }

    fun toFileItem(file: File): FileItem {
        val isDir = file.isDirectory
        val name = file.name.ifEmpty { file.absolutePath }
        val ext = if (isDir) "" else FileTypeClassifier.getExtension(name)
        val mime = FileTypeClassifier.getMimeType(name, isDir)
        val childCount = if (isDir) {
            try {
                file.list()?.size ?: 0
            } catch (_: Exception) {
                0
            }
        } else 0
        return FileItem(
            path = file.absolutePath,
            name = name,
            isDirectory = isDir,
            size = if (isDir) 0L else file.length(),
            lastModified = file.lastModified(),
            extension = ext,
            mimeType = mime,
            category = FileTypeClassifier.classify(file, mime),
            isHidden = name.startsWith("."),
            childCount = childCount,
            parentPath = file.parent ?: ""
        )
    }

    fun cachedToFileItem(entity: CachedFileEntity): FileItem = FileItem(
        path = entity.path,
        name = entity.name,
        isDirectory = entity.isDirectory,
        size = entity.size,
        lastModified = entity.lastModified,
        extension = entity.extension,
        mimeType = entity.mimeType,
        category = FileCategory.entries.find { it.id == entity.categoryId } ?: FileCategory.OTHER,
        isHidden = entity.isHidden,
        parentPath = entity.parentPath
    )

    fun fileItemToCached(item: FileItem): CachedFileEntity = CachedFileEntity(
        path = item.path,
        name = item.name,
        parentPath = item.parentPath,
        isDirectory = item.isDirectory,
        size = item.size,
        lastModified = item.lastModified,
        extension = item.extension,
        mimeType = item.mimeType,
        categoryId = item.category.id,
        isHidden = item.isHidden
    )

    /**
     * Scans accessible files using direct File API when MANAGE_EXTERNAL_STORAGE / legacy access
     * is granted, and gracefully merges/falls back to MediaStore on Android 13 if only media access is granted.
     */
    suspend fun scanAllAccessibleFiles(
        showHidden: Boolean,
        maxFiles: Int = 15000
    ): List<FileItem> = withContext(Dispatchers.IO) {
        val collected = LinkedHashMap<String, FileItem>()

        if (hasAllFilesAccess()) {
            val roots = getStorageVolumes(false).map { File(it.path) }
            val stack = ArrayDeque<Pair<File, Int>>()
            roots.forEach { if (it.exists() && it.canRead()) stack.add(it to 0) }

            while (stack.isNotEmpty() && collected.size < maxFiles) {
                currentCoroutineContext().ensureActive()
                val (current, depth) = stack.removeLast()
                if (depth > 10) continue

                val absPath = current.absolutePath
                // Respect Android security boundaries (do not poke restricted app data folders)
                if (absPath.contains("/Android/data") || absPath.contains("/Android/obb")) continue
                if (!showHidden && current.name.startsWith(".") && depth > 0) continue

                val children = try {
                    current.listFiles()
                } catch (_: Exception) {
                    null
                } ?: continue

                for (child in children) {
                    if (collected.size >= maxFiles) break
                    if (!showHidden && child.name.startsWith(".")) continue
                    if (child.isDirectory) {
                        val childPath = child.absolutePath
                        if (!childPath.contains("/Android/data") && !childPath.contains("/Android/obb")) {
                            stack.add(child to depth + 1)
                        }
                    } else {
                        val item = toFileItem(child)
                        collected[item.path] = item
                    }
                }
            }
        }

        // MediaStore supplement / fallback (works with Android 13 granular media permissions)
        if (hasMediaPermission()) {
            scanMediaStoreCollection(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, collected, maxFiles)
            scanMediaStoreCollection(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, collected, maxFiles)
            scanMediaStoreCollection(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, collected, maxFiles)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                scanMediaStoreCollection(MediaStore.Downloads.EXTERNAL_CONTENT_URI, collected, maxFiles)
            }
        }

        collected.values.sortedByDescending { it.lastModified }
    }

    private fun scanMediaStoreCollection(
        uri: Uri,
        collected: LinkedHashMap<String, FileItem>,
        maxFiles: Int
    ) {
        if (collected.size >= maxFiles) return
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.MIME_TYPE
        )
        try {
            context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                val mimeCol = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)

                while (cursor.moveToNext() && collected.size < maxFiles) {
                    val path = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val id = if (idCol >= 0) cursor.getLong(idCol) else -1L
                    val resolvedPath = path ?: if (id >= 0) ContentUris.withAppendedId(uri, id).toString() else continue
                    if (collected.containsKey(resolvedPath)) continue

                    val name = (if (nameCol >= 0) cursor.getString(nameCol) else null)
                        ?: resolvedPath.substringAfterLast('/')
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    val modifiedSec = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                    val mime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null)
                        ?: FileTypeClassifier.getMimeType(name, false)

                    collected[resolvedPath] = FileItem(
                        path = resolvedPath,
                        name = name,
                        isDirectory = false,
                        size = size,
                        lastModified = modifiedSec * 1000L,
                        extension = FileTypeClassifier.getExtension(name),
                        mimeType = mime,
                        category = FileTypeClassifier.classify(name, resolvedPath, mime),
                        isHidden = name.startsWith("."),
                        parentPath = resolvedPath.substringBeforeLast('/', "")
                    )
                }
            }
        } catch (_: Exception) {
            // Permission restricted or collection unavailable
        }
    }

    suspend fun createFolder(parentPath: String, folderName: String): Result<FileItem> =
        withContext(Dispatchers.IO) {
            try {
                val clean = folderName.trim()
                if (clean.isEmpty() || clean.contains('/') || clean.contains('\\')) {
                    return@withContext Result.failure(IllegalArgumentException("Invalid folder name"))
                }
                val target = File(parentPath, clean)
                if (target.exists()) {
                    return@withContext Result.failure(IOException("Folder already exists"))
                }
                if (target.mkdirs()) {
                    Result.success(toFileItem(target))
                } else {
                    Result.failure(IOException("Unable to create folder"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun renameItem(item: FileItem, newName: String): Result<FileItem> =
        withContext(Dispatchers.IO) {
            try {
                val clean = newName.trim()
                if (clean.isEmpty() || clean.contains('/') || clean.contains('\\')) {
                    return@withContext Result.failure(IllegalArgumentException("Invalid name"))
                }
                val source = File(item.path)
                val dest = File(source.parentFile, clean)
                if (!source.exists()) {
                    return@withContext Result.failure(IOException("Source file not found"))
                }
                if (dest.exists()) {
                    return@withContext Result.failure(IOException("Target name already exists"))
                }
                if (source.renameTo(dest)) {
                    Result.success(toFileItem(dest))
                } else {
                    Result.failure(IOException("Rename failed"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun copyOrMoveItems(
        items: List<FileItem>,
        destinationDir: String,
        isMove: Boolean,
        onProgress: (TransferProgress) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        val destRoot = File(destinationDir)
        if (!destRoot.exists() || !destRoot.isDirectory) {
            return@withContext Result.failure(IOException("Destination folder does not exist"))
        }

        val allFiles = mutableListOf<Pair<File, File>>() // source to target
        var totalBytes = 0L

        for (item in items) {
            val src = File(item.path)
            if (!src.exists()) continue
            // If moving into the exact same folder, skip cleanly instead of creating foo_(1) and deleting foo
            if (isMove && src.parentFile?.canonicalPath == destRoot.canonicalPath) {
                continue
            }
            val target = resolveUniqueDestination(destRoot, src.name)
            // Prevent moving folder inside itself
            if (src.isDirectory && target.canonicalPath.startsWith(src.canonicalPath + File.separator)) {
                return@withContext Result.failure(IOException("Cannot place folder inside itself"))
            }
            if (src.isDirectory) {
                collectFolderPairs(src, target, allFiles) { bytes -> totalBytes += bytes }
            } else {
                allFiles.add(src to target)
                totalBytes += src.length()
            }
        }

        if (allFiles.isEmpty()) {
            return@withContext Result.success(0)
        }

        var processedBytes = 0L
        var processedCount = 0
        val op = if (isMove) TransferOperation.MOVE else TransferOperation.COPY

        try {
            for ((src, dst) in allFiles) {
                currentCoroutineContext().ensureActive()
                onProgress(
                    TransferProgress(
                        isActive = true,
                        operation = op,
                        currentFileName = src.name,
                        processedCount = processedCount,
                        totalCount = allFiles.size,
                        bytesProcessed = processedBytes,
                        totalBytes = totalBytes
                    )
                )

                if (src.isDirectory) {
                    dst.mkdirs()
                } else {
                    dst.parentFile?.mkdirs()
                    if (isMove && src.renameTo(dst)) {
                        processedBytes += dst.length()
                    } else {
                        copyStreamWithProgress(src, dst) { chunkBytes ->
                            processedBytes += chunkBytes
                            onProgress(
                                TransferProgress(
                                    isActive = true,
                                    operation = op,
                                    currentFileName = src.name,
                                    processedCount = processedCount,
                                    totalCount = allFiles.size,
                                    bytesProcessed = processedBytes,
                                    totalBytes = totalBytes
                                )
                            )
                        }
                        if (isMove) {
                            src.delete()
                        }
                    }
                }
                processedCount++
            }

            if (isMove) {
                items.filter { it.isDirectory }.forEach {
                    val dir = File(it.path)
                    if (dir.parentFile?.canonicalPath != destRoot.canonicalPath) {
                        dir.deleteRecursively()
                    }
                }
            }
            Result.success(processedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun collectFolderPairs(
        src: File,
        dst: File,
        out: MutableList<Pair<File, File>>,
        onBytes: (Long) -> Unit
    ) {
        out.add(src to dst)
        src.listFiles()?.forEach { child ->
            val childDst = File(dst, child.name)
            if (child.isDirectory) {
                collectFolderPairs(child, childDst, out, onBytes)
            } else {
                out.add(child to childDst)
                onBytes(child.length())
            }
        }
    }

    private suspend fun copyStreamWithProgress(
        src: File,
        dst: File,
        onChunk: (Long) -> Unit
    ) {
        val buffer = ByteArray(64 * 1024)
        var lastReport = System.currentTimeMillis()
        var pending = 0L
        FileInputStream(src).use { input ->
            FileOutputStream(dst).use { output ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    pending += read
                    val now = System.currentTimeMillis()
                    if (now - lastReport >= 80L) {
                        onChunk(pending)
                        pending = 0L
                        lastReport = now
                    }
                }
            }
        }
        if (pending > 0L) onChunk(pending)
    }

    suspend fun moveToTrash(item: FileItem): Result<TrashEntryEntity> = withContext(Dispatchers.IO) {
        try {
            val src = File(item.path)
            if (!src.exists()) return@withContext Result.failure(IOException("File does not exist"))
            val trashId = UUID.randomUUID().toString()
            val trashTarget = File(trashDirectory, "${trashId}_${src.name}")
            val size = if (src.isDirectory) computeFolderSize(src) else src.length()

            val moved = src.renameTo(trashTarget) || try {
                src.copyRecursively(trashTarget, overwrite = true) && src.deleteRecursively()
            } catch (_: Exception) {
                false
            }
            if (!moved) {
                return@withContext Result.failure(IOException("Cannot move file to recycle bin"))
            }
            Result.success(
                TrashEntryEntity(
                    originalPath = src.absolutePath,
                    trashPath = trashTarget.absolutePath,
                    originalName = src.name,
                    isDirectory = trashTarget.isDirectory,
                    size = size,
                    deletedAt = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromTrash(entry: TrashEntryEntity): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val trashFile = File(entry.trashPath)
            if (!trashFile.exists()) {
                return@withContext Result.failure(IOException("Trash file is missing"))
            }
            val origFile = File(entry.originalPath)
            val parent = origFile.parentFile ?: File(internalStoragePath, "Download")
            parent.mkdirs()
            val target = resolveUniqueDestination(parent, entry.originalName)
            val restored = trashFile.renameTo(target) || try {
                trashFile.copyRecursively(target, overwrite = true) && trashFile.deleteRecursively()
            } catch (_: Exception) {
                false
            }
            if (restored) Result.success(Unit) else Result.failure(IOException("Restore failed"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePermanently(path: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            if (!file.exists()) return@withContext Result.success(Unit)
            val ok = if (file.isDirectory) file.deleteRecursively() else file.delete()
            if (ok) Result.success(Unit) else Result.failure(IOException("Delete failed"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun emptyTrashFiles(): Long = withContext(Dispatchers.IO) {
        var cleared = 0L
        trashDirectory.listFiles()?.forEach {
            cleared += if (it.isDirectory) computeFolderSize(it) else it.length()
            it.deleteRecursively()
        }
        cleared
    }

    fun getTrashFolderBytes(): Long = computeFolderSize(trashDirectory)

    private fun computeFolderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (!dir.isDirectory) return dir.length()
        var total = 0L
        dir.listFiles()?.forEach {
            total += if (it.isDirectory) computeFolderSize(it) else it.length()
        }
        return total
    }

    fun resolveUniqueDestination(destDir: File, fileName: String): File {
        var candidate = File(destDir, fileName)
        if (!candidate.exists()) return candidate
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(destDir, "${base}_($counter)$ext")
            counter++
        }
        return candidate
    }

    fun readTextPreview(path: String, maxBytes: Int = 120_000): Result<String> {
        return try {
            val file = File(path)
            if (!file.exists()) return Result.failure(IOException("File not found"))
            val buffer = ByteArray(maxBytes)
            val read = FileInputStream(file).use { it.read(buffer) }
            if (read <= 0) Result.success("")
            else {
                val text = String(buffer, 0, read, Charsets.UTF_8)
                val truncated = if (file.length() > maxBytes) "$text\n\n…" else text
                Result.success(truncated)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun readApkInfo(path: String): ApkInfo? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(path, 0)
            } ?: return null
            val appInfo = info.applicationInfo
            appInfo?.sourceDir = path
            appInfo?.publicSourceDir = path
            val label = appInfo?.let { pm.getApplicationLabel(it).toString() } ?: file.nameWithoutExtension
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else {
                @Suppress("DEPRECATION") info.versionCode.toLong()
            }
            ApkInfo(
                appName = label,
                packageName = info.packageName ?: "",
                versionName = info.versionName ?: "—",
                versionCode = versionCode,
                fileSize = file.length(),
                minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo?.minSdkVersion else null,
                targetSdk = appInfo?.targetSdkVersion
            )
        } catch (_: Exception) {
            null
        }
    }

    fun openFileWithExternalApp(item: FileItem): Result<Unit> {
        return try {
            val uri = when {
                item.isSafDocument && item.safUriString != null -> Uri.parse(item.safUriString)
                item.path.startsWith("content://") -> Uri.parse(item.path)
                else -> {
                    val file = File(item.path)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
            }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, item.mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, item.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareItems(items: List<FileItem>): Result<Unit> {
        return try {
            val files = items.filter { !it.isDirectory }
            if (files.isEmpty()) return Result.failure(IllegalArgumentException("No files selected"))
            val resolveUri: (FileItem) -> Uri = { item ->
                when {
                    item.isSafDocument && item.safUriString != null -> Uri.parse(item.safUriString)
                    item.path.startsWith("content://") -> Uri.parse(item.path)
                    else -> FileProvider.getUriForFile(
                        context, "${context.packageName}.fileprovider", File(item.path)
                    )
                }
            }
            val intent = if (files.size == 1) {
                val item = files.first()
                Intent(Intent.ACTION_SEND).apply {
                    type = item.mimeType.ifBlank { "*/*" }
                    putExtra(Intent.EXTRA_STREAM, resolveUri(item))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                val uris = ArrayList<Uri>(files.map(resolveUri))
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            context.startActivity(Intent.createChooser(intent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun clearAppTempCache(): Long {
        var cleared = 0L
        context.cacheDir?.listFiles()?.forEach {
            cleared += if (it.isDirectory) computeFolderSize(it) else it.length()
            it.deleteRecursively()
        }
        return cleared
    }
}
