package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DarkVariant
import com.example.data.model.TextFontFamily
import com.example.data.model.TextSize
import com.example.data.model.ThemeMode
import com.example.ui.util.DiffMode
import com.example.ui.util.Strings

private enum class SettingsTab(
    val stringKey: String,
    val icon: ImageVector,
    val tag: String
) {
    READING("settings_tab_reading", Icons.Default.MenuBook, "settings_tab_reading"),
    APPEARANCE("settings_tab_appearance", Icons.Default.Palette, "settings_tab_appearance"),
    COMPARE("settings_tab_compare", Icons.Default.CompareArrows, "settings_tab_compare"),
    DATA("settings_tab_data", Icons.Default.Storage, "settings_tab_data")
}

@Composable
fun SettingsDialog(
    currentLanguage: String,
    textSize: TextSize,
    fontFamily: TextFontFamily,
    themeMode: ThemeMode,
    darkVariant: DarkVariant,
    zenMode: Boolean,
    continuousText: Boolean,
    hideVerseNumbers: Boolean,
    diffMode: DiffMode = DiffMode.LOOSE,
    comparisonLimit: Int = 4,
    cachedVersesCount: Int = 0,
    isDownloadingOffline: Boolean = false,
    offlineDownloadProgress: Pair<Int, Int>? = null,
    onTextSizeChanged: (TextSize) -> Unit,
    onFontFamilyChanged: (TextFontFamily) -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onDarkVariantChanged: (DarkVariant) -> Unit,
    onZenModeChanged: (Boolean) -> Unit,
    onContinuousTextChanged: (Boolean) -> Unit,
    onHideVerseNumbersChanged: (Boolean) -> Unit,
    onLanguageChanged: (String) -> Unit,
    onDiffModeChanged: (DiffMode) -> Unit = {},
    onComparisonLimitChanged: (Int) -> Unit = {},
    onClearCache: () -> Unit = {},
    onDownloadBookOffline: () -> Unit = {},
    onExportNotesXml: () -> String = { "" },
    onImportNotesXml: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val clipboardManager: ClipboardManager = LocalClipboardManager.current
    var selectedTab by rememberSaveable { mutableStateOf(SettingsTab.READING) }
    var showNotesExported by remember { mutableStateOf(false) }
    var showNotesImportDialog by remember { mutableStateOf(false) }
    var importNotesText by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.get("settings", currentLanguage),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = Strings.get("cancel", currentLanguage)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val isWideLayout = maxWidth >= 600.dp

                    val activePaneContent: @Composable () -> Unit = {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "settings_tab_content"
                        ) { tab ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 12.dp)
                            ) {
                                when (tab) {
                                    SettingsTab.READING -> ReadingSettingsSection(
                                        currentLanguage = currentLanguage,
                                        textSize = textSize,
                                        fontFamily = fontFamily,
                                        continuousText = continuousText,
                                        hideVerseNumbers = hideVerseNumbers,
                                        zenMode = zenMode,
                                        onTextSizeChanged = onTextSizeChanged,
                                        onFontFamilyChanged = onFontFamilyChanged,
                                        onContinuousTextChanged = onContinuousTextChanged,
                                        onHideVerseNumbersChanged = onHideVerseNumbersChanged,
                                        onZenModeChanged = onZenModeChanged
                                    )
                                    SettingsTab.APPEARANCE -> AppearanceSettingsSection(
                                        currentLanguage = currentLanguage,
                                        themeMode = themeMode,
                                        darkVariant = darkVariant,
                                        onThemeModeChanged = onThemeModeChanged,
                                        onDarkVariantChanged = onDarkVariantChanged,
                                        onLanguageChanged = onLanguageChanged
                                    )
                                    SettingsTab.COMPARE -> ComparisonSettingsSection(
                                        currentLanguage = currentLanguage,
                                        comparisonLimit = comparisonLimit,
                                        diffMode = diffMode,
                                        onComparisonLimitChanged = onComparisonLimitChanged,
                                        onDiffModeChanged = onDiffModeChanged
                                    )
                                    SettingsTab.DATA -> DataSettingsSection(
                                        currentLanguage = currentLanguage,
                                        cachedVersesCount = cachedVersesCount,
                                        isDownloadingOffline = isDownloadingOffline,
                                        offlineDownloadProgress = offlineDownloadProgress,
                                        showNotesExported = showNotesExported,
                                        onDownloadBookOffline = onDownloadBookOffline,
                                        onClearCache = onClearCache,
                                        onExportNotesClick = {
                                            val xml = onExportNotesXml()
                                            clipboardManager.setText(AnnotatedString(xml))
                                            showNotesExported = true
                                        },
                                        onImportNotesClick = {
                                            val clip = clipboardManager.getText()?.text.orEmpty()
                                            importNotesText = if (
                                                clip.length <= 200_000 &&
                                                (clip.contains("<notes>") || clip.contains("<rbiblia_notes"))
                                            ) {
                                                clip
                                            } else {
                                                ""
                                            }
                                            showNotesImportDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (isWideLayout) {
                        // Canonical 2-Pane Landscape / Tablet Settings Layout
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .width(190.dp)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                SettingsTab.values().forEach { tab ->
                                    val selected = selectedTab == tab
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            Color.Transparent
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(role = Role.Tab) { selectedTab = tab }
                                            .testTag(tab.tag)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = Strings.get(tab.stringKey, currentLanguage),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            VerticalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                activePaneContent()
                            }
                        }
                    } else {
                        // Compact Portrait 4-Tab Pill Bar + Active Category Pane
                        Column(modifier = Modifier.fillMaxSize()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    SettingsTab.values().forEach { tab ->
                                        val selected = selectedTab == tab
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                Color.Transparent
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(role = Role.Tab) { selectedTab = tab }
                                                .testTag(tab.tag)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = null,
                                                    tint = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(19.dp)
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = Strings.get(tab.stringKey, currentLanguage),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                activePaneContent()
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotesImportDialog) {
        AlertDialog(
            onDismissRequest = { showNotesImportDialog = false },
            title = { Text(Strings.get("import_notes_xml", currentLanguage)) },
            text = {
                Column {
                    Text(
                        text = when (currentLanguage) {
                            "pl" -> "Wklej XML z wyeksportowanymi notatkami:"
                            "de" -> "Fügen Sie das XML mit den exportierten Notizen ein:"
                            else -> "Paste the exported notes XML:"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = importNotesText,
                        onValueChange = { importNotesText = it.take(200_000) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        placeholder = { Text("<notes><note>...</note></notes>") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (importNotesText.isNotBlank()) {
                            onImportNotesXml(importNotesText)
                        }
                        showNotesImportDialog = false
                    },
                    enabled = importNotesText.isNotBlank()
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotesImportDialog = false }) {
                    Text(Strings.get("cancel", currentLanguage))
                }
            }
        )
    }
}
