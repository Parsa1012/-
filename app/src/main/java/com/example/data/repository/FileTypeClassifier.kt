package com.example.data.repository

import android.webkit.MimeTypeMap
import com.example.data.model.FileCategory
import java.io.File
import java.util.Locale

object FileTypeClassifier {

    private val imageExt = setOf(
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg", "raw", "dng", "tiff", "ico"
    )
    private val videoExt = setOf(
        "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "3gp", "m4v", "ts", "mpg", "mpeg"
    )
    private val audioExt = setOf(
        "mp3", "wav", "aac", "flac", "ogg", "m4a", "wma", "opus", "amr", "mid", "midi"
    )
    private val docExt = setOf(
        "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt", "ods", "odp",
        "csv", "md", "json", "xml", "html", "htm", "log", "ini", "cfg", "kt", "java",
        "py", "js", "ts", "css", "sql", "yaml", "yml", "epub", "mobi"
    )
    private val pdfExt = setOf("pdf")
    private val archiveExt = setOf(
        "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "tgz", "iso", "cab"
    )
    private val apkExt = setOf("apk", "apks", "xapk", "aab")

    val textPreviewExtensions = setOf(
        "txt", "md", "json", "xml", "html", "htm", "log", "csv", "ini", "cfg",
        "kt", "java", "py", "js", "ts", "css", "sql", "yaml", "yml", "properties", "sh", "rtf"
    )

    fun getExtension(name: String): String {
        val dot = name.lastIndexOf('.')
        if (dot <= 0 || dot == name.length - 1) return ""
        return name.substring(dot + 1).lowercase(Locale.ROOT)
    }

    fun getMimeType(name: String, isDirectory: Boolean): String {
        if (isDirectory) return "vnd.android.document/directory"
        val ext = getExtension(name)
        if (ext.isEmpty()) return "application/octet-stream"
        val systemMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        if (!systemMime.isNullOrBlank()) return systemMime
        return when (ext) {
            "apk" -> "application/vnd.android.package-archive"
            "mkv" -> "video/x-matroska"
            "md" -> "text/markdown"
            "json" -> "application/json"
            "7z" -> "application/x-7z-compressed"
            "rar" -> "application/x-rar-compressed"
            "webp" -> "image/webp"
            "opus" -> "audio/opus"
            else -> "application/octet-stream"
        }
    }

    fun classify(file: File, mimeType: String? = null): FileCategory {
        if (file.isDirectory) return FileCategory.OTHER
        return classify(file.name, file.absolutePath, mimeType)
    }

    fun classify(name: String, path: String = "", mimeType: String? = null): FileCategory {
        val ext = getExtension(name)
        val mime = (mimeType ?: getMimeType(name, false)).lowercase(Locale.ROOT)
        return when {
            ext in pdfExt || mime == "application/pdf" -> FileCategory.PDF
            ext in apkExt || mime == "application/vnd.android.package-archive" -> FileCategory.APKS
            ext in imageExt || mime.startsWith("image/") -> FileCategory.IMAGES
            ext in videoExt || mime.startsWith("video/") -> FileCategory.VIDEOS
            ext in audioExt || mime.startsWith("audio/") -> FileCategory.AUDIO
            ext in archiveExt || mime.contains("zip") || mime.contains("compressed") || mime.contains("tar") -> FileCategory.ARCHIVES
            ext in docExt || mime.startsWith("text/") || mime.contains("document") || mime.contains("msword") ||
                mime.contains("spreadsheet") || mime.contains("presentation") || mime.contains("excel") || mime.contains("powerpoint") -> FileCategory.DOCUMENTS
            else -> FileCategory.OTHER
        }
    }

    fun isPreviewableImage(ext: String): Boolean = ext.lowercase(Locale.ROOT) in setOf("jpg", "jpeg", "png", "webp", "bmp", "gif")
    fun isPreviewableVideo(ext: String): Boolean = ext.lowercase(Locale.ROOT) in setOf("mp4", "3gp", "mkv", "webm", "mov", "m4v")
    fun isPreviewableAudio(ext: String): Boolean = ext.lowercase(Locale.ROOT) in setOf("mp3", "wav", "aac", "m4a", "ogg", "flac", "opus", "amr")
    fun isPreviewableText(ext: String): Boolean = ext.lowercase(Locale.ROOT) in textPreviewExtensions
    fun isPdf(ext: String): Boolean = ext.lowercase(Locale.ROOT) == "pdf"
    fun isZip(ext: String): Boolean = ext.lowercase(Locale.ROOT) == "zip"
    fun isApk(ext: String): Boolean = ext.lowercase(Locale.ROOT) == "apk"

    fun normalizeForSearch(text: String): String {
        return text
            .lowercase(Locale.ROOT)
            .replace('ي', 'ی')
            .replace('ى', 'ی')
            .replace('ك', 'ک')
            .replace('ة', 'ه')
            .replace('\u200c', ' ') // Persian ZWNJ
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .trim()
    }
}
