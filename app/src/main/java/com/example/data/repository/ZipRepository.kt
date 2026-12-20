package com.example.data.repository

import android.content.Context
import com.example.data.model.FileItem
import com.example.data.model.TransferOperation
import com.example.data.model.TransferProgress
import com.example.data.model.ZipEntryInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ZipRepository(@Suppress("unused") private val context: Context) {

    suspend fun listEntries(zipPath: String): Result<List<ZipEntryInfo>> = withContext(Dispatchers.IO) {
        try {
            val file = File(zipPath)
            if (!file.exists()) return@withContext Result.failure(IOException("ZIP file not found"))
            val entries = mutableListOf<ZipEntryInfo>()
            ZipFile(file).use { zf ->
                val enumeration = zf.entries()
                while (enumeration.hasMoreElements()) {
                    currentCoroutineContext().ensureActive()
                    val entry = enumeration.nextElement()
                    entries.add(
                        ZipEntryInfo(
                            name = entry.name,
                            displayName = entry.name.trimEnd('/').substringAfterLast('/'),
                            size = entry.size.coerceAtLeast(0L),
                            compressedSize = entry.compressedSize.coerceAtLeast(0L),
                            isDirectory = entry.isDirectory,
                            lastModified = entry.time.coerceAtLeast(0L)
                        )
                    )
                }
            }
            Result.success(entries.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createZip(
        items: List<FileItem>,
        outputZipPath: String,
        onProgress: (TransferProgress) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val outputFile = File(outputZipPath)
        val filePairs = mutableListOf<Pair<File, String>>() // file to zip entry path
        var totalBytes = 0L

        for (item in items) {
            val src = File(item.path)
            if (!src.exists()) continue
            if (src.isDirectory) {
                collectZipEntries(src, src.name, filePairs) { totalBytes += it }
            } else {
                filePairs.add(src to src.name)
                totalBytes += src.length()
            }
        }

        val outputCanonical = try { outputFile.canonicalPath } catch (_: Exception) { outputFile.absolutePath }
        val safePairs = filePairs.filterNot { (f, _) ->
            try { f.canonicalPath == outputCanonical } catch (_: Exception) { false }
        }

        if (safePairs.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("No files to compress"))
        }

        var processedBytes = 0L
        var processedCount = 0
        val buffer = ByteArray(32 * 1024)

        try {
            outputFile.parentFile?.mkdirs()
            ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zos ->
                for ((file, entryName) in safePairs) {
                    currentCoroutineContext().ensureActive()
                    onProgress(
                        TransferProgress(
                            isActive = true,
                            operation = TransferOperation.ZIP_CREATE,
                            currentFileName = file.name,
                            processedCount = processedCount,
                            totalCount = safePairs.size,
                            bytesProcessed = processedBytes,
                            totalBytes = totalBytes
                        )
                    )
                    if (file.isDirectory) {
                        val dirName = if (entryName.endsWith('/')) entryName else "$entryName/"
                        zos.putNextEntry(ZipEntry(dirName))
                        zos.closeEntry()
                    } else {
                        val entry = ZipEntry(entryName).apply { time = file.lastModified() }
                        zos.putNextEntry(entry)
                        BufferedInputStream(FileInputStream(file)).use { bis ->
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = bis.read(buffer)
                                if (read <= 0) break
                                zos.write(buffer, 0, read)
                                processedBytes += read
                            }
                        }
                        zos.closeEntry()
                    }
                    processedCount++
                }
            }
            Result.success(outputFile)
        } catch (e: Exception) {
            if (outputFile.exists()) outputFile.delete()
            Result.failure(e)
        }
    }

    private fun collectZipEntries(
        dir: File,
        prefix: String,
        out: MutableList<Pair<File, String>>,
        onBytes: (Long) -> Unit
    ) {
        val children = dir.listFiles()
        if (children.isNullOrEmpty()) {
            out.add(dir to "$prefix/")
            return
        }
        for (child in children) {
            val entryPath = "$prefix/${child.name}"
            if (child.isDirectory) {
                collectZipEntries(child, entryPath, out, onBytes)
            } else {
                out.add(child to entryPath)
                onBytes(child.length())
            }
        }
    }

    suspend fun extractZip(
        zipPath: String,
        destinationDirPath: String,
        selectedEntryNames: Set<String>? = null, // null extracts everything
        onProgress: (TransferProgress) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        val zipFile = File(zipPath)
        val destDir = File(destinationDirPath)
        if (!zipFile.exists()) return@withContext Result.failure(IOException("ZIP file not found"))
        destDir.mkdirs()

        val canonicalDest = destDir.canonicalPath + File.separator
        val buffer = ByteArray(32 * 1024)
        var extractedCount = 0
        var processedBytes = 0L

        try {
            val totalEntries = ZipFile(zipFile).use { zf ->
                if (selectedEntryNames == null) zf.size() else selectedEntryNames.size
            }.coerceAtLeast(1)

            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val entry = zis.nextEntry ?: break
                    val shouldExtract = selectedEntryNames == null || entry.name in selectedEntryNames
                    if (!shouldExtract) {
                        zis.closeEntry()
                        continue
                    }

                    // Zip-Slip path traversal protection
                    val outFile = File(destDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(canonicalDest)) {
                        throw SecurityException("Blocked unsafe ZIP entry path: ${entry.name}")
                    }

                    onProgress(
                        TransferProgress(
                            isActive = true,
                            operation = TransferOperation.ZIP_EXTRACT,
                            currentFileName = entry.name.substringAfterLast('/'),
                            processedCount = extractedCount,
                            totalCount = totalEntries,
                            bytesProcessed = processedBytes,
                            totalBytes = 0L
                        )
                    )

                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        BufferedOutputStream(FileOutputStream(outFile)).use { bos ->
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val read = zis.read(buffer)
                                if (read <= 0) break
                                bos.write(buffer, 0, read)
                                processedBytes += read
                            }
                        }
                    }
                    extractedCount++
                    zis.closeEntry()
                }
            }
            Result.success(extractedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
