package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.scale
import com.example.data.model.FileCategory
import com.example.data.model.FileItem
import com.example.data.repository.FileTypeClassifier
import com.example.ui.theme.FolderAmber
import com.example.ui.theme.categoryColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ThumbnailMemoryCache {
    // Low-RAM budget (~8 MB) ideal for mid-range devices like Samsung Galaxy A32
    private val maxKb = (8 * 1024)
    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) {
        if (cache.get(key) == null) cache.put(key, bitmap)
    }

    fun clear() = cache.evictAll()
}

fun iconForFile(item: FileItem): ImageVector {
    if (item.isDirectory) return Icons.Rounded.Folder
    return when (item.category) {
        FileCategory.IMAGES -> Icons.Rounded.Image
        FileCategory.VIDEOS -> Icons.Rounded.VideoFile
        FileCategory.AUDIO -> Icons.Rounded.AudioFile
        FileCategory.DOCUMENTS -> Icons.Rounded.Description
        FileCategory.PDF -> Icons.Rounded.PictureAsPdf
        FileCategory.ARCHIVES -> Icons.Rounded.FolderZip
        FileCategory.APKS -> Icons.Rounded.Android
        else -> Icons.Rounded.InsertDriveFile
    }
}

fun tintForFile(item: FileItem): Color {
    if (item.isDirectory) return FolderAmber
    return categoryColor(item.category)
}

@Composable
fun FileThumbnailBox(
    item: FileItem,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    cornerRadius: Dp = 12.dp
) {
    val canThumb = !item.isDirectory && !item.isSafDocument &&
        (FileTypeClassifier.isPreviewableImage(item.extension) || FileTypeClassifier.isPreviewableVideo(item.extension))
    val cacheKey = "${item.path}_${item.lastModified}"
    var bitmap by remember(cacheKey) { mutableStateOf(if (canThumb) ThumbnailMemoryCache.get(cacheKey) else null) }

    LaunchedEffect(cacheKey, canThumb) {
        if (!canThumb || bitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            loadLocalThumbnail(item.path, item.extension, 160)
        }
        if (loaded != null) {
            ThumbnailMemoryCache.put(cacheKey, loaded)
            bitmap = loaded
        }
    }

    val tint = tintForFile(item)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(tint.copy(alpha = if (bitmap != null) 0.08f else 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = iconForFile(item),
                contentDescription = item.name,
                tint = tint,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

private fun loadLocalThumbnail(path: String, ext: String, targetPx: Int): Bitmap? {
    return try {
        val file = File(path)
        if (!file.exists() || !file.canRead()) return null
        if (FileTypeClassifier.isPreviewableImage(ext)) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (maxDim / sample > targetPx * 2) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565 // Half the RAM usage
            }
            BitmapFactory.decodeFile(path, opts)
        } else if (FileTypeClassifier.isPreviewableVideo(ext)) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(path)
                val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                frame?.scale(targetPx, targetPx, true)
            } finally {
                retriever.release()
            }
        } else null
    } catch (_: Throwable) {
        null
    }
}
