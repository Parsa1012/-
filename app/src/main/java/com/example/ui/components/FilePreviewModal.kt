package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.createBitmap
import com.example.data.model.ApkInfo
import com.example.data.model.FileItem
import com.example.data.model.ZipEntryInfo
import com.example.data.repository.FileTypeClassifier
import com.example.ui.theme.CatApks
import com.example.ui.theme.CatArchives
import com.example.ui.theme.CatAudio
import com.example.ui.theme.FolderAmber
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsPersian
import com.example.ui.theme.formatExactBytes
import com.example.ui.theme.formatFileSize
import com.example.ui.theme.localizeDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilePreviewModal(
    item: FileItem,
    isLoading: Boolean,
    textContent: String?,
    apkInfo: ApkInfo?,
    zipEntries: List<ZipEntryInfo>,
    rootStoragePath: String,
    onDismiss: () -> Unit,
    onOpenExternal: () -> Unit,
    onShare: () -> Unit,
    onExtractZip: (destDir: String, selectedEntries: Set<String>?) -> Unit
) {
    val strings = LocalAppStrings.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = item.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close)
                        }
                    },
                    actions = {
                        IconButton(onClick = onShare) {
                            Icon(Icons.Rounded.Share, contentDescription = strings.share)
                        }
                        IconButton(onClick = onOpenExternal) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = strings.openWith)
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                val ext = item.extension
                when {
                    isLoading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    FileTypeClassifier.isPreviewableImage(ext) -> {
                        ImagePreviewPane(item.path)
                    }
                    FileTypeClassifier.isPreviewableVideo(ext) -> {
                        VideoPreviewPane(item.path)
                    }
                    FileTypeClassifier.isPreviewableAudio(ext) -> {
                        AudioPreviewPane(item)
                    }
                    FileTypeClassifier.isPdf(ext) -> {
                        PdfPreviewPane(item.path)
                    }
                    FileTypeClassifier.isPreviewableText(ext) -> {
                        TextPreviewPane(textContent ?: "")
                    }
                    FileTypeClassifier.isApk(ext) -> {
                        ApkPreviewPane(item, apkInfo, onOpenExternal)
                    }
                    FileTypeClassifier.isZip(ext) -> {
                        ZipPreviewPane(
                            item = item,
                            entries = zipEntries,
                            rootStoragePath = rootStoragePath,
                            onExtract = onExtractZip
                        )
                    }
                    else -> {
                        UnsupportedPreviewPane(item, onOpenExternal)
                    }
                }
            }
        }
    }
}

@Composable
private fun ImagePreviewPane(path: String) {
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(path) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                var sample = 1
                while (maxDim / sample > 1600) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            } catch (_: Throwable) {
                null
            }
        }
    }

    val state = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset = if (scale > 1f) offset + panChange else Offset.Zero
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
                    .transformable(state)
            )
        } else {
            CircularProgressIndicator(color = Color.White)
        }
    }
}

@Composable
private fun VideoPreviewPane(path: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    val controller = MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setVideoURI(Uri.fromFile(File(path)))
                    setOnPreparedListener { start() }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AudioPreviewPane(item: FileItem) {
    val isFa = LocalIsPersian.current
    var isPlaying by remember { mutableStateOf(false) }
    var isPrepared by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(1) }
    var positionMs by remember { mutableIntStateOf(0) }
    val player = remember(item.path) { MediaPlayer() }

    DisposableEffect(player, item.path) {
        player.setOnPreparedListener { mp ->
            durationMs = mp.duration.coerceAtLeast(1)
            isPrepared = true
        }
        player.setOnCompletionListener {
            isPlaying = false
            positionMs = 0
        }
        player.setOnErrorListener { _, _, _ ->
            hasError = true
            isPlaying = false
            true
        }
        try {
            player.setDataSource(item.path)
            player.prepareAsync()
        } catch (_: Exception) {
            hasError = true
        }
        onDispose {
            try {
                if (player.isPlaying) player.stop()
                player.release()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            positionMs = try { player.currentPosition } catch (_: Exception) { 0 }
            delay(250)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(140.dp)
                .background(CatAudio.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = CatAudio, modifier = Modifier.size(68.dp))
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = formatFileSize(item.size, isFa),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(28.dp))
        Slider(
            value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
            onValueChange = {
                positionMs = it.toInt()
                try { player.seekTo(it.toInt()) } catch (_: Exception) {}
            },
            valueRange = 0f..durationMs.toFloat(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatDuration(positionMs, isFa), style = MaterialTheme.typography.labelMedium)
            Text(formatDuration(durationMs, isFa), style = MaterialTheme.typography.labelMedium)
        }
        Spacer(modifier = Modifier.height(20.dp))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .clickable(enabled = isPrepared && !hasError) {
                    try {
                        if (isPlaying) {
                            player.pause()
                            isPlaying = false
                        } else {
                            player.start()
                            isPlaying = true
                        }
                    } catch (_: Exception) {}
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

private fun formatDuration(ms: Int, isFa: Boolean): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return localizeDigits("%02d:%02d".format(min, sec), isFa)
}

@Composable
private fun TextPreviewPane(content: String) {
    val scroll = rememberScrollState()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = content,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(16.dp)
        )
    }
}

@Composable
private fun PdfPreviewPane(path: String) {
    val strings = LocalAppStrings.current
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val rendererHolder = remember(path) {
        try {
            val file = File(path)
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            Triple(pfd, renderer, renderer.pageCount)
        } catch (_: Exception) {
            null
        }
    }
    val pageCount = rendererHolder?.third ?: 0

    DisposableEffect(rendererHolder) {
        onDispose {
            try {
                rendererHolder?.second?.close()
                rendererHolder?.first?.close()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(rendererHolder, pageIndex) {
        val renderer = rendererHolder?.second ?: return@LaunchedEffect
        pageBitmap = withContext(Dispatchers.IO) {
            try {
                renderer.openPage(pageIndex).use { page ->
                    val w = (page.width * 2).coerceAtMost(1400)
                    val h = (w * page.height / page.width.coerceAtLeast(1)).coerceAtMost(2000)
                    val bmp = createBitmap(w, h)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            } catch (_: Throwable) {
                null
            }
        }
    }

    if (rendererHolder == null || pageCount == 0) {
        EmptyStateView(title = strings.error, description = strings.previewUnsupported)
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            val bmp = pageBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(12.dp)
                )
            } else {
                CircularProgressIndicator()
            }
        }
        Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { if (pageIndex > 0) pageIndex-- },
                    enabled = pageIndex > 0
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                }
                Text(
                    text = strings.previewPage(pageIndex + 1, pageCount),
                    style = MaterialTheme.typography.titleSmall
                )
                IconButton(
                    onClick = { if (pageIndex < pageCount - 1) pageIndex++ },
                    enabled = pageIndex < pageCount - 1
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun ApkPreviewPane(item: FileItem, apkInfo: ApkInfo?, onOpenExternal: () -> Unit) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .background(CatApks.copy(alpha = 0.14f), RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Android, contentDescription = null, tint = CatApks, modifier = Modifier.size(48.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = apkInfo?.appName ?: item.name,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ApkInfoLine(strings.apkAppName, apkInfo?.appName ?: "—")
                ApkInfoLine(strings.apkPackage, apkInfo?.packageName ?: "—")
                ApkInfoLine(strings.apkVersion, "${apkInfo?.versionName ?: "—"} (${apkInfo?.versionCode ?: 0})")
                ApkInfoLine(strings.apkSize, formatExactBytes(item.size, isFa))
                ApkInfoLine(
                    strings.apkSdk,
                    "${apkInfo?.minSdk ?: "—"} / ${apkInfo?.targetSdk ?: "—"}"
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = onOpenExternal, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.openWith)
        }
    }
}

@Composable
private fun ApkInfoLine(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ZipPreviewPane(
    item: FileItem,
    entries: List<ZipEntryInfo>,
    rootStoragePath: String,
    onExtract: (destDir: String, selectedEntries: Set<String>?) -> Unit
) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current
    var selected by remember { mutableStateOf(setOf<String>()) }
    var showDestPicker by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = CatArchives.copy(alpha = 0.08f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = CatArchives)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.zipContents, style = MaterialTheme.typography.titleMedium)
                        Text(strings.zipEntriesCount(entries.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { showDestPicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (selected.isEmpty()) strings.extractAll else strings.extractSelected)
                    }
                    if (selected.isNotEmpty()) {
                        OutlinedButton(onClick = { selected = emptySet() }) {
                            Text(strings.deselectAll)
                        }
                    }
                }
            }
        }
        HorizontalDivider()
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(entries, key = { it.name }) { entry ->
                val isChecked = entry.name in selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selected = if (isChecked) selected - entry.name else selected + entry.name
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = {
                            selected = if (isChecked) selected - entry.name else selected + entry.name
                        }
                    )
                    Icon(
                        imageVector = if (entry.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
                        contentDescription = null,
                        tint = if (entry.isDirectory) FolderAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = entry.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!entry.isDirectory) {
                            Text(
                                text = formatFileSize(entry.size, isFa),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDestPicker) {
        val defaultDest = item.parentPath.ifEmpty { rootStoragePath }
        FolderDestinationDialog(
            initialPath = defaultDest,
            rootPath = rootStoragePath,
            confirmLabel = strings.extractZip,
            onSelect = { dest ->
                val folderName = item.name.removeSuffix(".zip").ifEmpty { "extracted" }
                val finalDest = "$dest/$folderName"
                onExtract(finalDest, if (selected.isEmpty()) null else selected)
            },
            onDismiss = { showDestPicker = false }
        )
    }
}

@Composable
private fun UnsupportedPreviewPane(item: FileItem, onOpenExternal: () -> Unit) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current
    EmptyStateView(
        icon = iconForFile(item),
        title = item.name,
        description = "${strings.previewUnsupported}\n${formatFileSize(item.size, isFa)} • ${item.mimeType}",
        actionLabel = strings.openWith,
        onAction = onOpenExternal
    )
}
