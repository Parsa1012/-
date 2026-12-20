package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.local.SearchHistoryEntity
import com.example.data.model.AppSettings
import com.example.data.model.DateFilter
import com.example.data.model.FileCategory
import com.example.data.model.FileItem
import com.example.data.model.SearchFilter
import com.example.data.model.SizeFilter
import com.example.data.model.SortOption
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FileRowItem
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.categoryLabel
import com.example.ui.theme.dateFilterLabel
import com.example.ui.theme.sizeFilterLabel
import com.example.ui.theme.sortLabel

@Composable
fun SearchScreen(
    filter: SearchFilter,
    results: List<FileItem>,
    history: List<SearchHistoryEntity>,
    favoritePaths: Set<String>,
    settings: AppSettings,
    onUpdateFilter: ((SearchFilter) -> SearchFilter) -> Unit,
    onCommitQuery: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenItem: (FileItem) -> Unit,
    onToggleFavorite: (FileItem) -> Unit,
    onShare: (List<FileItem>) -> Unit,
    onDelete: (List<FileItem>) -> Unit,
    onShowDetails: (FileItem) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val focusRequester = remember { FocusRequester() }
    var showExtField by remember { mutableStateOf(filter.extensionFilter.isNotEmpty()) }

    BackHandler { onBack() }

    LaunchedEffect(Unit) {
        try { focusRequester.requestFocus() } catch (_: Exception) {}
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
            }
            OutlinedTextField(
                value = filter.query,
                onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                placeholder = { Text(strings.searchHint) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                        }
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onCommitQuery(filter.query) }),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .testTag("search_query_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        // Extension filter input (optional)
        if (showExtField) {
            OutlinedTextField(
                value = filter.extensionFilter,
                onValueChange = { ext -> onUpdateFilter { it.copy(extensionFilter = ext) } },
                label = { Text(strings.filterExtension) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Category chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filter.categoryFilter == null,
                onClick = { onUpdateFilter { it.copy(categoryFilter = null) } },
                label = { Text(strings.allTypes) }
            )
            FilterChip(
                selected = showExtField,
                onClick = { showExtField = !showExtField },
                label = { Text(".ext") }
            )
            listOf(
                FileCategory.IMAGES, FileCategory.VIDEOS, FileCategory.AUDIO,
                FileCategory.DOCUMENTS, FileCategory.PDF, FileCategory.ARCHIVES, FileCategory.APKS
            ).forEach { cat ->
                FilterChip(
                    selected = filter.categoryFilter == cat,
                    onClick = {
                        onUpdateFilter { it.copy(categoryFilter = if (it.categoryFilter == cat) null else cat) }
                    },
                    label = { Text(strings.categoryLabel(cat)) }
                )
            }
        }

        // Date & Size & Sort chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DateFilter.entries.forEach { df ->
                FilterChip(
                    selected = filter.dateFilter == df,
                    onClick = { onUpdateFilter { it.copy(dateFilter = df) } },
                    label = { Text(strings.dateFilterLabel(df)) }
                )
            }
            SizeFilter.entries.forEach { sf ->
                if (sf != SizeFilter.ANY) {
                    FilterChip(
                        selected = filter.sizeFilter == sf,
                        onClick = {
                            onUpdateFilter { it.copy(sizeFilter = if (it.sizeFilter == sf) SizeFilter.ANY else sf) }
                        },
                        label = { Text(strings.sizeFilterLabel(sf)) }
                    )
                }
            }
            SortOption.entries.forEach { so ->
                FilterChip(
                    selected = filter.sortOption == so,
                    onClick = { onUpdateFilter { it.copy(sortOption = so) } },
                    label = { Text(strings.sortLabel(so)) }
                )
            }
        }

        // History when query empty
        if (filter.query.isBlank() && filter.extensionFilter.isBlank() && filter.categoryFilter == null && history.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.searchHistory, style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = onClearHistory) { Text(strings.clearHistory) }
            }
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                items(history, key = { it.query }) { entry ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateFilter { it.copy(query = entry.query) } }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(entry.query, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onRemoveHistory(entry.query) }) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        } else {
            Text(
                text = strings.resultsCount(results.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            if (results.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Search,
                    title = strings.noSearchResults,
                    description = strings.searchHint
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results.take(300), key = { it.path }) { item ->
                        FileRowItem(
                            item = item,
                            isSelected = false,
                            selectionMode = false,
                            isFavorite = item.path in favoritePaths,
                            onClick = {
                                if (filter.query.isNotBlank()) onCommitQuery(filter.query)
                                onOpenItem(item)
                            },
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
        Spacer(modifier = Modifier.height(8.dp))
    }
}
