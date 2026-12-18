package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Subject
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DarkVariant
import com.example.data.model.TextFontFamily
import com.example.data.model.TextSize
import com.example.data.model.ThemeMode
import com.example.ui.theme.DarkBlueBackground
import com.example.ui.theme.DarkBluePrimary
import com.example.ui.theme.DarkBlueSurface
import com.example.ui.theme.DarkGoldBackground
import com.example.ui.theme.DarkGoldPrimary
import com.example.ui.theme.DarkGoldSurface
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightPrimary
import com.example.ui.theme.LightSurface
import com.example.ui.theme.getFontFamily
import com.example.ui.util.DiffMode
import com.example.ui.util.Strings

@Composable
internal fun SettingsGroupCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    badge: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f))
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .heightIn(min = 54.dp)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadingSettingsSection(
    currentLanguage: String,
    textSize: TextSize,
    fontFamily: TextFontFamily,
    continuousText: Boolean,
    hideVerseNumbers: Boolean,
    zenMode: Boolean,
    onTextSizeChanged: (TextSize) -> Unit,
    onFontFamilyChanged: (TextFontFamily) -> Unit,
    onContinuousTextChanged: (Boolean) -> Unit,
    onHideVerseNumbersChanged: (Boolean) -> Unit,
    onZenModeChanged: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live Editorial Preview Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = Strings.get("settings_preview", currentLanguage),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "${fontFamily.label} • ${textSize.getLabel(currentLanguage)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                val sampleVerseText = when (currentLanguage) {
                    "pl" -> "Bóg jest naszą ucieczką i siłą, bardzo sprawdzoną pomocą w kłopotach."
                    "de" -> "Gott ist unsre Zuversicht und Stärke, eine Hilfe in den großen Nöten."
                    else -> "God is our refuge and strength, a very present help in trouble."
                }
                val primaryColor = MaterialTheme.colorScheme.primary
                val previewAnnotated = buildAnnotatedString {
                    if (!hideVerseNumbers) {
                        withStyle(
                            SpanStyle(
                                color = primaryColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp * textSize.scale
                            )
                        ) {
                            append("1 ")
                        }
                    }
                    append(sampleVerseText)
                }

                Text(
                    text = previewAnnotated,
                    fontFamily = getFontFamily(fontFamily),
                    fontSize = 16.sp * textSize.scale,
                    lineHeight = ((16.sp * textSize.scale).value * 1.48f).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Typography Card
        SettingsGroupCard(
            title = Strings.get("settings_typography", currentLanguage),
            icon = Icons.Default.FormatSize,
            badge = textSize.getLabel(currentLanguage)
        ) {
            Text(
                text = Strings.get("text_size", currentLanguage),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            val sizes = TextSize.values()
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                sizes.forEachIndexed { index, size ->
                    val glyph = when (size) {
                        TextSize.SMALL -> "A-"
                        TextSize.MEDIUM -> "A"
                        TextSize.LARGE -> "A+"
                        TextSize.XLARGE -> "A++"
                    }
                    val previewSp = when (size) {
                        TextSize.SMALL -> 12.sp
                        TextSize.MEDIUM -> 14.sp
                        TextSize.LARGE -> 16.sp
                        TextSize.XLARGE -> 18.sp
                    }
                    SegmentedButton(
                        selected = textSize == size,
                        onClick = { onTextSizeChanged(size) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = sizes.size),
                        icon = {},
                        modifier = Modifier.testTag("settings_text_size_${size.name.lowercase()}")
                    ) {
                        Text(
                            text = glyph,
                            fontSize = previewSp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = Strings.get("font_family", currentLanguage),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            val fonts = TextFontFamily.values()
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                fonts.forEachIndexed { index, ff ->
                    val shortLabel = when (ff) {
                        TextFontFamily.SERIF -> if (currentLanguage == "pl") "Szeryf" else "Serif"
                        TextFontFamily.SANS -> if (currentLanguage == "pl") "Bezszeryf" else "Sans"
                        TextFontFamily.MONO -> "Mono"
                    }
                    SegmentedButton(
                        selected = fontFamily == ff,
                        onClick = { onFontFamilyChanged(ff) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = fonts.size),
                        icon = {},
                        modifier = Modifier.testTag("settings_font_${ff.name.lowercase()}")
                    ) {
                        Text(
                            text = shortLabel,
                            fontFamily = getFontFamily(ff),
                            fontWeight = if (fontFamily == ff) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Reading Layout & Toggles Card
        SettingsGroupCard(
            title = Strings.get("settings_reading_layout", currentLanguage),
            icon = Icons.Default.Tune
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = continuousText,
                    onClick = { onContinuousTextChanged(true) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Subject,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("settings_layout_continuous")
                ) {
                    Text(
                        text = Strings.get("layout_continuous", currentLanguage),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SegmentedButton(
                    selected = !continuousText,
                    onClick = { onContinuousTextChanged(false) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.FormatListNumbered,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("settings_layout_split")
                ) {
                    Text(
                        text = Strings.get("layout_split", currentLanguage),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(4.dp))

            SettingsToggleRow(
                icon = Icons.Default.FormatListNumbered,
                title = Strings.get("verse_numbers", currentLanguage),
                subtitle = if (hideVerseNumbers) Strings.get("hide", currentLanguage) else Strings.get("show", currentLanguage),
                checked = !hideVerseNumbers,
                onCheckedChange = { onHideVerseNumbersChanged(!it) },
                testTag = "settings_toggle_verse_numbers"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            SettingsToggleRow(
                icon = Icons.Default.Fullscreen,
                title = Strings.get("zen_mode", currentLanguage),
                subtitle = Strings.get("zen_mode_hint", currentLanguage),
                checked = zenMode,
                onCheckedChange = onZenModeChanged,
                testTag = "settings_toggle_zen_mode"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppearanceSettingsSection(
    currentLanguage: String,
    themeMode: ThemeMode,
    darkVariant: DarkVariant,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onDarkVariantChanged: (DarkVariant) -> Unit,
    onLanguageChanged: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Color Theme Visual Selector
        SettingsGroupCard(
            title = Strings.get("theme", currentLanguage),
            icon = Icons.Default.Palette,
            badge = themeMode.getLabel(currentLanguage)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ThemeMode.values().forEach { mode ->
                    val selected = themeMode == mode
                    val icon = when (mode) {
                        ThemeMode.SYSTEM -> Icons.Default.Contrast
                        ThemeMode.LIGHT -> Icons.Default.LightMode
                        ThemeMode.DARK -> Icons.Default.DarkMode
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.RadioButton) { onThemeModeChanged(mode) }
                            .testTag("settings_theme_${mode.name.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        ) {
                            ThemePreviewSwatch(mode = mode, darkVariant = darkVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = mode.getLabel(currentLanguage),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dark Variant Swatch Cards
        SettingsGroupCard(
            title = Strings.get("dark_variant", currentLanguage),
            icon = Icons.Default.DarkMode,
            badge = darkVariant.getLabel(currentLanguage)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DarkVariant.values().forEach { variant ->
                    val selected = darkVariant == variant
                    val bg = if (variant == DarkVariant.GOLD) DarkGoldBackground else DarkBlueBackground
                    val surface = if (variant == DarkVariant.GOLD) DarkGoldSurface else DarkBlueSurface
                    val accent = if (variant == DarkVariant.GOLD) DarkGoldPrimary else DarkBluePrimary

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.RadioButton) { onDarkVariantChanged(variant) }
                            .testTag("settings_dark_variant_${variant.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            // Mini Dark Palette Pill
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .border(1.5.dp, accent, CircleShape)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(surface)
                                        .border(2.dp, accent, CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = variant.getLabel(currentLanguage),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // App Language Segmented Selector
        SettingsGroupCard(
            title = Strings.get("language", currentLanguage),
            icon = Icons.Default.Language
        ) {
            val languages = listOf(
                "pl" to "Polski",
                "en" to "English",
                "de" to "Deutsch"
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                languages.forEachIndexed { index, (code, label) ->
                    SegmentedButton(
                        selected = currentLanguage == code,
                        onClick = { onLanguageChanged(code) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = languages.size),
                        modifier = Modifier.testTag("settings_lang_$code")
                    ) {
                        Text(
                            text = label,
                            fontWeight = if (currentLanguage == code) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewSwatch(
    mode: ThemeMode,
    darkVariant: DarkVariant
) {
    val darkBg = if (darkVariant == DarkVariant.GOLD) DarkGoldBackground else DarkBlueBackground
    val darkAccent = if (darkVariant == DarkVariant.GOLD) DarkGoldPrimary else DarkBluePrimary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = Modifier
            .size(width = 48.dp, height = 32.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, outlineColor, RoundedCornerShape(8.dp))
    ) {
        when (mode) {
            ThemeMode.LIGHT -> {
                drawRect(LightBackground)
                drawRect(LightSurface, topLeft = Offset(0f, 0f), size = size.copy(height = size.height * 0.34f))
                drawLine(
                    color = LightPrimary,
                    start = Offset(size.width * 0.16f, size.height * 0.58f),
                    end = Offset(size.width * 0.84f, size.height * 0.58f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = LightPrimary.copy(alpha = 0.45f),
                    start = Offset(size.width * 0.16f, size.height * 0.78f),
                    end = Offset(size.width * 0.62f, size.height * 0.78f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
            ThemeMode.DARK -> {
                drawRect(darkBg)
                drawLine(
                    color = darkAccent,
                    start = Offset(size.width * 0.16f, size.height * 0.42f),
                    end = Offset(size.width * 0.84f, size.height * 0.42f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = darkAccent.copy(alpha = 0.45f),
                    start = Offset(size.width * 0.16f, size.height * 0.68f),
                    end = Offset(size.width * 0.62f, size.height * 0.68f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
            ThemeMode.SYSTEM -> {
                val half = size.width / 2f
                drawRect(LightBackground, size = size.copy(width = half))
                drawRect(darkBg, topLeft = Offset(half, 0f), size = size.copy(width = half))
                drawLine(
                    color = LightPrimary,
                    start = Offset(size.width * 0.12f, size.height * 0.52f),
                    end = Offset(half - 6f, size.height * 0.52f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = darkAccent,
                    start = Offset(half + 6f, size.height * 0.52f),
                    end = Offset(size.width * 0.88f, size.height * 0.52f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ComparisonSettingsSection(
    currentLanguage: String,
    comparisonLimit: Int,
    diffMode: DiffMode,
    onComparisonLimitChanged: (Int) -> Unit,
    onDiffModeChanged: (DiffMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Number of compared translations
        SettingsGroupCard(
            title = Strings.get("chapter_comparison", currentLanguage),
            icon = Icons.Default.CompareArrows,
            badge = "$comparisonLimit"
        ) {
            Text(
                text = Strings.get("comparison_count", currentLanguage),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            val limits = listOf(2, 3, 4, 5, 6)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                limits.forEachIndexed { index, limit ->
                    SegmentedButton(
                        selected = comparisonLimit == limit,
                        onClick = { onComparisonLimitChanged(limit) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = limits.size),
                        icon = {},
                        modifier = Modifier.testTag("settings_comp_limit_$limit")
                    ) {
                        Text(
                            text = limit.toString(),
                            fontWeight = if (comparisonLimit == limit) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Diff Mode Option Cards
        SettingsGroupCard(
            title = Strings.get("diff_mode", currentLanguage),
            icon = Icons.Default.Tune
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiffOptionCard(
                    title = Strings.get("diff_mode_loose", currentLanguage),
                    description = Strings.get("settings_diff_loose_desc", currentLanguage),
                    selected = diffMode == DiffMode.LOOSE,
                    onClick = { onDiffModeChanged(DiffMode.LOOSE) },
                    testTag = "settings_diff_mode_loose"
                )
                DiffOptionCard(
                    title = Strings.get("diff_mode_strict", currentLanguage),
                    description = Strings.get("settings_diff_strict_desc", currentLanguage),
                    selected = diffMode == DiffMode.STRICT,
                    onClick = { onDiffModeChanged(DiffMode.STRICT) },
                    testTag = "settings_diff_mode_strict"
                )
            }
        }
    }
}

@Composable
private fun DiffOptionCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = null
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun DataSettingsSection(
    currentLanguage: String,
    cachedVersesCount: Int,
    isDownloadingOffline: Boolean,
    offlineDownloadProgress: Pair<Int, Int>?,
    showNotesExported: Boolean,
    onDownloadBookOffline: () -> Unit,
    onClearCache: () -> Unit,
    onExportNotesClick: () -> Unit,
    onImportNotesClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Offline Cache Card
        SettingsGroupCard(
            title = Strings.get("offline_cache", currentLanguage),
            icon = Icons.Default.Storage,
            badge = "$cachedVersesCount"
        ) {
            Text(
                text = "${Strings.get("cached_verses_count", currentLanguage)}: $cachedVersesCount",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isDownloadingOffline && offlineDownloadProgress != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Strings.get("downloading_offline", currentLanguage),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${offlineDownloadProgress.first}/${offlineDownloadProgress.second}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                val progress = if (offlineDownloadProgress.second > 0) {
                    (offlineDownloadProgress.first.toFloat() / offlineDownloadProgress.second.toFloat()).coerceIn(0f, 1f)
                } else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onDownloadBookOffline,
                enabled = !isDownloadingOffline,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_download_offline_button")
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.get("download_book_offline", currentLanguage),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onClearCache,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_clear_cache_button")
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.get("clear_cache", currentLanguage),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Notes Backup (XML) Card
        SettingsGroupCard(
            title = Strings.get("notes_backup", currentLanguage),
            icon = Icons.Default.Backup
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = onExportNotesClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_export_notes_button")
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Strings.get("export_notes_xml", currentLanguage),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onImportNotesClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_import_notes_button")
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Strings.get("import_notes_xml", currentLanguage),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            AnimatedVisibility(
                visible = showNotesExported,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = Strings.get("notes_exported", currentLanguage),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}
