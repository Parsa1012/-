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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.SortDirection
import com.example.data.model.SortOption
import com.example.data.model.ThemeMode
import com.example.data.model.ViewMode
import com.example.ui.components.SortDialog
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.OfflineEmerald
import com.example.ui.theme.sortLabel
import com.example.ui.theme.themeLabel

@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasAllFilesAccess: Boolean,
    hasMediaAccess: Boolean,
    onSetLanguage: (String) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetViewMode: (ViewMode) -> Unit,
    onSetDefaultSort: (SortOption, SortDirection) -> Unit,
    onSetShowHidden: (Boolean) -> Unit,
    onSetUseRecycleBin: (Boolean) -> Unit,
    onManagePermissions: () -> Unit,
    onClearCache: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onResetSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showSortDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // Offline Privacy Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = OfflineEmerald.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(OfflineEmerald, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.privacyCardTitle}  •  v${com.example.BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium,
                            color = OfflineEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.privacyCardDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Appearance & Language
        item { SettingsSectionTitle(strings.sectionAppearance) }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Language
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.language == "fa",
                                onClick = { onSetLanguage("fa") },
                                label = { Text("فارسی (RTL)") },
                                modifier = Modifier.testTag("lang_fa_chip")
                            )
                            FilterChip(
                                selected = settings.language == "en",
                                onClick = { onSetLanguage("en") },
                                label = { Text("English (LTR)") },
                                modifier = Modifier.testTag("lang_en_chip")
                            )
                        }
                    }

                    // Theme
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSetTheme(mode) },
                                    label = { Text(strings.themeLabel(mode)) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Files
        item { SettingsSectionTitle(strings.sectionFiles) }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(strings.defaultViewLabel, style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.viewMode == ViewMode.LIST,
                                onClick = { onSetViewMode(ViewMode.LIST) },
                                label = { Text(strings.listView) }
                            )
                            FilterChip(
                                selected = settings.viewMode == ViewMode.GRID,
                                onClick = { onSetViewMode(ViewMode.GRID) },
                                label = { Text(strings.gridView) }
                            )
                        }
                    }

                    SettingsClickableRow(
                        icon = Icons.AutoMirrored.Rounded.Sort,
                        title = strings.defaultSortLabel,
                        subtitle = "${strings.sortLabel(settings.defaultSortOption)} • ${if (settings.defaultSortDirection == SortDirection.ASC) strings.sortAsc else strings.sortDesc}",
                        onClick = { showSortDialog = true }
                    )

                    SettingsSwitchRow(
                        icon = Icons.Rounded.Visibility,
                        title = strings.hiddenFilesLabel,
                        subtitle = strings.hiddenFilesDesc,
                        checked = settings.showHiddenFiles,
                        onCheckedChange = onSetShowHidden
                    )

                    SettingsSwitchRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = strings.useRecycleBinLabel,
                        subtitle = strings.useRecycleBinDesc,
                        checked = settings.useRecycleBin,
                        onCheckedChange = onSetUseRecycleBin
                    )
                }
            }
        }

        // Storage & Permissions
        item { SettingsSectionTitle(strings.sectionStoragePerm) }
        item {
            val statusText = when {
                hasAllFilesAccess -> strings.permFullAccess
                hasMediaAccess -> strings.permMediaOnly
                else -> strings.permNoAccess
            }
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                SettingsClickableRow(
                    icon = Icons.Rounded.Security,
                    title = strings.managePermissionsLabel,
                    subtitle = statusText,
                    onClick = onManagePermissions
                )
            }
        }

        // Data & Reset
        item { SettingsSectionTitle(strings.sectionDataPrivacy) }
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    SettingsClickableRow(
                        icon = Icons.Rounded.CleaningServices,
                        title = strings.clearCacheLabel,
                        subtitle = strings.clearCacheDesc,
                        onClick = onClearCache
                    )
                    SettingsClickableRow(
                        icon = Icons.Rounded.History,
                        title = strings.clearSearchHistoryLabel,
                        subtitle = strings.searchHistory,
                        onClick = onClearSearchHistory
                    )
                    SettingsClickableRow(
                        icon = Icons.Rounded.RestartAlt,
                        title = strings.resetSettingsLabel,
                        subtitle = strings.resetConfirmDesc,
                        onClick = { showResetConfirm = true },
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    if (showSortDialog) {
        SortDialog(
            currentOption = settings.defaultSortOption,
            currentDirection = settings.defaultSortDirection,
            onApply = onSetDefaultSort,
            onDismiss = { showSortDialog = false }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(strings.resetConfirmTitle) },
            text = { Text(strings.resetConfirmDesc) },
            confirmButton = {
                Button(
                    onClick = { onResetSettings(); showResetConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
