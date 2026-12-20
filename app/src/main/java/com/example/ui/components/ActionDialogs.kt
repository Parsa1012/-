package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.FileItem
import com.example.data.model.SortDirection
import com.example.data.model.SortOption
import com.example.data.model.TransferProgress
import com.example.ui.theme.FolderAmber
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsPersian
import com.example.ui.theme.formatExactBytes
import com.example.ui.theme.formatFileSize
import com.example.ui.theme.formatTimestamp
import com.example.ui.theme.localizeDigits
import com.example.ui.theme.operationLabel
import com.example.ui.theme.sortLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun TransferProgressDialog(
    progress: TransferProgress,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current
    val show = progress.isActive || progress.errorMessage != null || progress.completedMessage != null
    if (!show) return

    AlertDialog(
        onDismissRequest = { if (!progress.isActive) onDismiss() },
        icon = {
            when {
                progress.errorMessage != null -> Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                progress.completedMessage != null -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                else -> null
            }
        },
        title = {
            Text(
                when {
                    progress.errorMessage != null -> strings.error
                    progress.completedMessage != null -> strings.success
                    else -> strings.operationLabel(progress.operation)
                }
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                when {
                    progress.errorMessage != null -> {
                        Text(progress.errorMessage, color = MaterialTheme.colorScheme.error)
                    }
                    progress.completedMessage != null -> {
                        Text(progress.completedMessage)
                    }
                    else -> {
                        if (progress.currentFileName.isNotEmpty()) {
                            Text(
                                text = progress.currentFileName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        if (progress.totalBytes > 0L || progress.totalCount > 0) {
                            LinearProgressIndicator(
                                progress = { progress.percent / 100f },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${localizeDigits(progress.percent.toString(), isFa)}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                val countText = if (progress.totalBytes > 0L) {
                                    "${formatFileSize(progress.bytesProcessed, isFa)} / ${formatFileSize(progress.totalBytes, isFa)}"
                                } else {
                                    "${localizeDigits(progress.processedCount.toString(), isFa)} / ${localizeDigits(progress.totalCount.toString(), isFa)}"
                                }
                                Text(text = countText, style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (progress.isActive) {
                TextButton(onClick = onCancel) { Text(strings.cancel) }
            } else {
                Button(onClick = onDismiss) { Text(strings.ok) }
            }
        }
    )
}

@Composable
fun TextInputDialog(
    title: String,
    hint: String,
    initialValue: String = "",
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var value by remember(initialValue) { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(hint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("dialog_text_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { if (value.trim().isNotEmpty()) { onConfirm(value.trim()); onDismiss() } },
                enabled = value.trim().isNotEmpty(),
                modifier = Modifier.testTag("dialog_confirm_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun ConfirmDeleteDialog(
    count: Int,
    useRecycleBin: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.deleteConfirmTitle) },
        text = {
            Text(
                if (useRecycleBin) strings.deleteConfirmTrash(count)
                else strings.deleteConfirmPerm(count)
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(strings.delete)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun FileDetailsDialog(
    item: FileItem,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isFa = LocalIsPersian.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.details) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow(strings.detailName, item.name, forceLtr = false)
                DetailRow(strings.detailType, if (item.isDirectory) strings.detailFolder else strings.detailFile, forceLtr = false)
                if (!item.isDirectory) {
                    DetailRow(strings.detailSize, formatExactBytes(item.size, isFa), forceLtr = false)
                    DetailRow(strings.detailExtension, item.extension.ifEmpty { "—" }, forceLtr = true)
                    DetailRow(strings.detailMime, item.mimeType, forceLtr = true)
                } else {
                    DetailRow(strings.detailSize, strings.itemsCount(item.childCount), forceLtr = false)
                }
                DetailRow(strings.detailModified, formatTimestamp(item.lastModified, isFa), forceLtr = false)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DetailRow(strings.detailPath, item.path, forceLtr = true)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(strings.close) }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String, forceLtr: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (forceLtr) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        } else {
            Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun SortDialog(
    currentOption: SortOption,
    currentDirection: SortDirection,
    onApply: (SortOption, SortDirection) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var option by remember { mutableStateOf(currentOption) }
    var direction by remember { mutableStateOf(currentDirection) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.sortBy) },
        text = {
            Column {
                SortOption.entries.forEach { opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { option = opt }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = option == opt, onClick = { option = opt })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.sortLabel(opt), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SortDirection.entries.forEach { dir ->
                        val selected = direction == dir
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { direction = dir }
                        ) {
                            Text(
                                text = if (dir == SortDirection.ASC) strings.sortAsc else strings.sortDesc,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(option, direction); onDismiss() }) { Text(strings.confirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun FolderDestinationDialog(
    initialPath: String,
    rootPath: String,
    confirmLabel: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var currentPath by remember { mutableStateOf(initialPath.ifEmpty { rootPath }) }
    var folders by remember { mutableStateOf<List<File>>(emptyList()) }

    LaunchedEffect(currentPath) {
        folders = withContext(Dispatchers.IO) {
            val dir = File(currentPath)
            try {
                dir.listFiles()
                    ?.filter { it.isDirectory && !it.name.startsWith(".") }
                    ?.sortedBy { it.name.lowercase() }
                    ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (currentPath != rootPath) {
                    IconButton(onClick = {
                        File(currentPath).parent?.let { currentPath = it }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                }
                Text(strings.pickDestination, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = currentPath,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)) {
                    items(folders, key = { it.absolutePath }) { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { currentPath = folder.absolutePath }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = FolderAmber, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(folder.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSelect(currentPath); onDismiss() }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
