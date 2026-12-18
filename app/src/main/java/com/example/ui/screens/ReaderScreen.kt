package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.room.PartialHighlightEntity
import com.example.data.model.BookInfo
import com.example.data.model.TextFontFamily
import com.example.data.model.TextSize
import com.example.data.model.Translation
import com.example.data.model.Verse
import com.example.ui.components.ContinuousSelectableBibleText
import com.example.ui.components.NativeSelectionResult
import com.example.ui.components.SingleVerseSelectableText
import com.example.ui.theme.HighlightColors
import com.example.ui.theme.HighlightNoteColor
import com.example.ui.theme.getFontFamily
import com.example.ui.util.DiffUtil
import com.example.ui.util.Strings
import kotlin.math.abs

private fun buildParallelAnnotatedVerse(
    verseText: String,
    wholeVerseColorHex: String? = null,
    partialHighlights: List<PartialHighlightEntity> = emptyList(),
    diffAnnotated: AnnotatedString? = null
): AnnotatedString = buildAnnotatedString {
    append(verseText)
    if (!wholeVerseColorHex.isNullOrBlank() && verseText.isNotEmpty()) {
        val wholeColor = runCatching { Color(android.graphics.Color.parseColor(wholeVerseColorHex)) }.getOrNull()
        if (wholeColor != null) {
            addStyle(
                SpanStyle(background = wholeColor.copy(alpha = 0.34f)),
                start = 0,
                end = verseText.length
            )
        }
    }
    for (ph in partialHighlights) {
        val s = ph.startIndex.coerceIn(0, verseText.length)
        val e = ph.endIndex.coerceIn(0, verseText.length)
        if (s < e) {
            val phColor = runCatching { Color(android.graphics.Color.parseColor(ph.colorHex)) }.getOrNull()
            if (phColor != null) {
                addStyle(
                    SpanStyle(background = phColor.copy(alpha = 0.46f)),
                    start = s,
                    end = e
                )
            }
        }
    }
    if (diffAnnotated != null && diffAnnotated.text == verseText) {
        for (span in diffAnnotated.spanStyles) {
            val s = span.start.coerceIn(0, verseText.length)
            val e = span.end.coerceIn(0, verseText.length)
            if (s < e) {
                addStyle(span.item, s, e)
            }
        }
    }
}

@Composable
fun ReaderScreen(
    currentLanguage: String,
    book: BookInfo,
    chapter: Int,
    translation: Translation?,
    verses: List<Verse>,
    isLoading: Boolean,
    isParallelReading: Boolean = false,
    parallelTranslation: Translation? = null,
    parallelVerses: List<Verse> = emptyList(),
    isParallelLoading: Boolean = false,
    parallelLayoutColumns: Boolean = true,
    parallelShowDifferences: Boolean = false,
    onSelectPrimaryTranslation: () -> Unit = {},
    onSelectParallelTranslation: () -> Unit = {},
    onSwapParallelTranslations: () -> Unit = {},
    onToggleParallelLayout: () -> Unit = {},
    onToggleParallelDifferences: () -> Unit = {},
    onCloseParallelReading: () -> Unit = {},
    onOpenBookSelector: () -> Unit = {},
    onOpenNotes: () -> Unit = {},
    onToggleParallelReading: () -> Unit = {},
    textSize: TextSize,
    fontFamily: TextFontFamily,
    continuousText: Boolean,
    hideVerseNumbers: Boolean,
    zenMode: Boolean,
    highlightedVerse: Int?,
    verseHighlights: Map<Int, String> = emptyMap(),
    partialHighlights: Map<Int, List<PartialHighlightEntity>> = emptyMap(),
    parallelVerseHighlights: Map<Int, String> = emptyMap(),
    parallelPartialHighlights: Map<Int, List<PartialHighlightEntity>> = emptyMap(),
    onSetPartialHighlightsBatch: (slices: List<Triple<Int, Int, Int>>, colorHex: String, colorName: String) -> Unit = { _, _, _ -> },
    onRemovePartialHighlightRangesBatch: (slices: List<Triple<Int, Int, Int>>) -> Unit = {},
    isChapterCompleted: Boolean = false,
    onToggleChapterCompleted: () -> Unit = {},
    onVerseClick: (Verse) -> Unit,
    onNextChapter: () -> Unit,
    onPrevChapter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val continuousScrollState = rememberScrollState()
    val baseFontSize = 17.sp * textSize.scale
    val numberFontSize = 12.sp * textSize.scale
    val font = getFontFamily(fontFamily)
    val haptic = LocalHapticFeedback.current
    val clipboardManager = LocalClipboardManager.current

    var activeNativeSelection by remember { mutableStateOf<NativeSelectionResult?>(null) }
    var clearSelectionTrigger by remember { mutableIntStateOf(0) }

    fun dismissNativeSelection() {
        activeNativeSelection = null
        clearSelectionTrigger += 1
    }

    // Clear native text selection when book, chapter, translation, or reading mode changes
    LaunchedEffect(book.id, chapter, translation?.id, continuousText, isParallelReading) {
        activeNativeSelection = null
        clearSelectionTrigger += 1
    }

    BackHandler(enabled = activeNativeSelection != null) {
        dismissNativeSelection()
    }

    // Scroll to highlighted verse or top of chapter when verses change
    LaunchedEffect(highlightedVerse, verses, continuousText) {
        if (verses.isNotEmpty()) {
            if (continuousText) {
                continuousScrollState.scrollTo(0)
            } else if (highlightedVerse != null) {
                val index = verses.indexOfFirst { it.number == highlightedVerse }
                if (index != -1) {
                    listState.animateScrollToItem(index)
                }
            } else {
                listState.scrollToItem(0)
            }
        }
    }

    var totalDrag by remember { mutableFloatStateOf(0f) }
    var touchPosition by remember { mutableStateOf<Offset?>(null) }
    var hasHapticTriggered by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(activeNativeSelection != null) {
                if (activeNativeSelection != null) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        totalDrag = 0f
                        touchPosition = offset
                        hasHapticTriggered = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        totalDrag += dragAmount
                        touchPosition = change.position
                        if (!hasHapticTriggered && abs(totalDrag) >= 100f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            hasHapticTriggered = true
                        }
                    },
                    onDragEnd = {
                        if (totalDrag < -100f) {
                            onNextChapter()
                        } else if (totalDrag > 100f) {
                            onPrevChapter()
                        }
                        totalDrag = 0f
                        touchPosition = null
                        hasHapticTriggered = false
                    },
                    onDragCancel = {
                        totalDrag = 0f
                        touchPosition = null
                        hasHapticTriggered = false
                    }
                )
            }
            .testTag("reader_screen_container")
    ) {
        if (isLoading && verses.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Chapter Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${book.name} $chapter",
                        style = MaterialTheme.typography.headlineLarge,
                        fontFamily = font,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (isParallelReading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            IconButton(
                                onClick = onSwapParallelTranslations,
                                modifier = Modifier.testTag("swap_parallel_translations_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = Strings.get("swap_translations", currentLanguage),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (parallelLayoutColumns) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleParallelLayout() }
                                    .testTag("toggle_parallel_layout_button")
                            ) {
                                Text(
                                    text = if (parallelLayoutColumns) "‖‖ Kolumny" else "≡ Wiersze",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (parallelLayoutColumns) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (parallelShowDifferences) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleParallelDifferences() }
                                    .testTag("toggle_parallel_diff_button")
                            ) {
                                Text(
                                    text = Strings.get("highlight_diff", currentLanguage),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (parallelShowDifferences) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            IconButton(
                                onClick = onCloseParallelReading
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close parallel reading",
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else if (translation != null) {
                        Text(
                            text = translation.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Verses View: Parallel Reading Mode OR Continuous Text Mode OR Verse-by-Verse Mode
                if (isParallelReading) {
                    val allVerseNumbers = remember(verses, parallelVerses) {
                        (verses.map { it.number } + parallelVerses.map { it.number }).distinct().sorted()
                    }
                    val versesMap = remember(verses) { verses.associateBy { it.number } }
                    val parallelMap = remember(parallelVerses) { parallelVerses.associateBy { it.number } }

                    if (parallelVerses.isEmpty() && !isParallelLoading && verses.isNotEmpty() && parallelTranslation != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clickable { onSelectParallelTranslation() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "ℹ ${Strings.get("parallel_missing_book", currentLanguage)} (${parallelTranslation.name}). Dotknij, aby zmienić.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("parallel_verses_list_view")
                    ) {
                        items(allVerseNumbers, key = { it }) { verseNum ->
                            val v1 = versesMap[verseNum]
                            val v2 = parallelMap[verseNum]
                            val isHighlighted = verseNum == highlightedVerse
                            val hasNote = v1?.hasNote == true || v2?.hasNote == true
                            val v1WholeHighlightHex = if (v1 != null) verseHighlights[verseNum] else null
                            val v1Partials = if (v1 != null) partialHighlights[verseNum].orEmpty() else emptyList()
                            val v2WholeHighlightHex = if (v2 != null) parallelVerseHighlights[verseNum] else null
                            val v2Partials = if (v2 != null) parallelPartialHighlights[verseNum].orEmpty() else emptyList()

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = when {
                                        isHighlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        hasNote -> HighlightNoteColor
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    }
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("parallel_verse_card_$verseNum")
                                    .clickable {
                                        val activeVerse = v1 ?: v2 ?: Verse(number = verseNum, text = "")
                                        onVerseClick(activeVerse)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        ) {
                                            Text(
                                                text = "${Strings.get("verse", currentLanguage)} $verseNum",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        if (hasNote) {
                                            Icon(
                                                imageVector = Icons.Default.Bookmark,
                                                contentDescription = "Has note",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    val v1DisplayText = v1?.text ?: if (isLoading) "..." else "—"
                                    val v1Annotated = buildParallelAnnotatedVerse(
                                        verseText = v1DisplayText,
                                        wholeVerseColorHex = v1WholeHighlightHex,
                                        partialHighlights = v1Partials
                                    )

                                    val v2RawText = v2?.text
                                    val v2DisplayText = v2RawText ?: if (isParallelLoading) "..." else "—"
                                    val v2Diff = if (v2RawText != null && parallelShowDifferences && v1?.text != null) {
                                        DiffUtil.highlightDifferences(v1.text, v2RawText)
                                    } else {
                                        null
                                    }
                                    val v2Annotated = buildParallelAnnotatedVerse(
                                        verseText = v2DisplayText,
                                        wholeVerseColorHex = v2WholeHighlightHex,
                                        partialHighlights = v2Partials,
                                        diffAnnotated = v2Diff
                                    )

                                    val primaryTitle = translation?.name ?: (translation?.id?.uppercase() ?: "T1")
                                    val parallelTitle = parallelTranslation?.name ?: (parallelTranslation?.id?.uppercase() ?: "T2")

                                    if (parallelLayoutColumns) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = primaryTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = v1Annotated,
                                                    fontFamily = font,
                                                    fontSize = baseFontSize,
                                                    lineHeight = (baseFontSize.value * 1.45f).sp,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            }

                                            VerticalDivider(
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .align(Alignment.CenterVertically),
                                                color = MaterialTheme.colorScheme.outlineVariant
                                            )

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = parallelTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = v2Annotated,
                                                    fontFamily = font,
                                                    fontSize = baseFontSize,
                                                    lineHeight = (baseFontSize.value * 1.45f).sp,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    text = primaryTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = v1Annotated,
                                                    fontFamily = font,
                                                    fontSize = baseFontSize,
                                                    lineHeight = (baseFontSize.value * 1.45f).sp,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            }

                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    text = parallelTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = v2Annotated,
                                                    fontFamily = font,
                                                    fontSize = baseFontSize,
                                                    lineHeight = (baseFontSize.value * 1.45f).sp,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (continuousText) {
                    // Continuous Text Mode with native Android TextView selection (teardrop handles + magnifier)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(continuousScrollState)
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .testTag("continuous_verses_view")
                    ) {
                        ContinuousSelectableBibleText(
                            verses = verses,
                            hideVerseNumbers = hideVerseNumbers,
                            verseHighlights = verseHighlights,
                            partialHighlights = partialHighlights,
                            highlightedVerse = highlightedVerse,
                            fontFamily = fontFamily,
                            fontSize = baseFontSize,
                            lineHeightMultiplier = 1.45f,
                            textColor = MaterialTheme.colorScheme.onBackground,
                            primaryColor = MaterialTheme.colorScheme.primary,
                            primaryContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            clearSelectionTrigger = clearSelectionTrigger,
                            onVerseTap = { tappedVerse -> onVerseClick(tappedVerse) },
                            onSelectionChanged = { selectionResult ->
                                activeNativeSelection = selectionResult
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("continuous_text_content")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        ChapterCompletionFooter(
                            isChapterCompleted = isChapterCompleted,
                            currentLanguage = currentLanguage,
                            onToggleChapterCompleted = onToggleChapterCompleted
                        )
                    }
                } else {
                    // Verse by Verse Mode with native Android TextView selection per verse
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("verses_list_view")
                    ) {
                        items(verses, key = { it.number }) { verse ->
                            val isHighlighted = verse.number == highlightedVerse
                            val persistentHex = verseHighlights[verse.number]
                            val customHighlightColor = persistentHex?.let {
                                runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
                            }
                            val versePartials = partialHighlights[verse.number] ?: emptyList()
                            val shouldForceClear = activeNativeSelection != null &&
                                activeNativeSelection?.primaryVerse?.number != verse.number

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when {
                                    isHighlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    customHighlightColor != null -> customHighlightColor.copy(alpha = 0.28f)
                                    verse.hasNote -> HighlightNoteColor
                                    else -> Color.Transparent
                                },
                                border = if (customHighlightColor != null) {
                                    BorderStroke(1.dp, customHighlightColor.copy(alpha = 0.65f))
                                } else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verse_item_${verse.number}")
                                    .clickable {
                                        if (activeNativeSelection != null) {
                                            dismissNativeSelection()
                                        }
                                        onVerseClick(verse)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    if (!hideVerseNumbers) {
                                        Text(
                                            text = verse.number.toString(),
                                            fontFamily = font,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = numberFontSize,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .width(32.dp)
                                                .padding(top = 2.dp)
                                        )
                                    }

                                    SingleVerseSelectableText(
                                        verse = verse,
                                        partialHighlights = versePartials,
                                        fontFamily = fontFamily,
                                        fontSize = baseFontSize,
                                        lineHeightMultiplier = 1.4f,
                                        textColor = MaterialTheme.colorScheme.onBackground,
                                        primaryColor = MaterialTheme.colorScheme.primary,
                                        clearSelectionTrigger = clearSelectionTrigger,
                                        forceClearSelection = shouldForceClear,
                                        onVerseTap = { onVerseClick(verse) },
                                        onSelectionChanged = { selectionResult ->
                                            if (selectionResult != null) {
                                                activeNativeSelection = selectionResult
                                            } else if (activeNativeSelection?.primaryVerse?.number == verse.number) {
                                                activeNativeSelection = null
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (verse.hasNote) {
                                        Icon(
                                            imageVector = Icons.Default.Bookmark,
                                            contentDescription = "Has note",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .padding(start = 4.dp, top = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "chapter_completion_footer") {
                            ChapterCompletionFooter(
                                isChapterCompleted = isChapterCompleted,
                                currentLanguage = currentLanguage,
                                onToggleChapterCompleted = onToggleChapterCompleted
                            )
                        }
                    }
                }

                // Compact Highlighter Color Bar — appears only AFTER text is selected with native Android handles
                AnimatedVisibility(
                    visible = activeNativeSelection != null,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    activeNativeSelection?.let { sel ->
                        NativeSelectionColorBar(
                            currentLanguage = currentLanguage,
                            book = book,
                            chapter = chapter,
                            selection = sel,
                            onApplyColor = { hex, name ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSetPartialHighlightsBatch(sel.slices, hex, name)
                                dismissNativeSelection()
                            },
                            onRemoveRangeHighlight = {
                                onRemovePartialHighlightRangesBatch(sel.slices)
                                dismissNativeSelection()
                            },
                            onCopySelected = {
                                if (sel.selectedText.isNotBlank()) {
                                    clipboardManager.setText(
                                        AnnotatedString("„${sel.selectedText}” (${book.sigla.uppercase()} $chapter:${sel.verseRangeLabel})")
                                    )
                                }
                                dismissNativeSelection()
                            },
                            onOpenVerseMenu = {
                                val targetVerse = sel.primaryVerse
                                dismissNativeSelection()
                                onVerseClick(targetVerse)
                            },
                            onDismiss = {
                                dismissNativeSelection()
                            }
                        )
                    }
                }

                // Bottom Navigation Bar (Chapter Flip)
                AnimatedVisibility(
                    visible = !zenMode && activeNativeSelection == null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        tonalElevation = 4.dp,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .testTag("bottom_chapter_nav")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onPrevChapter,
                                modifier = Modifier.testTag("prev_chapter_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = Strings.get("prev_chapter", currentLanguage)
                                )
                            }

                            IconButton(
                                onClick = onOpenNotes,
                                modifier = Modifier.testTag("bottom_nav_notes_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = Strings.get("notes", currentLanguage),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .testTag("bottom_book_chapter_selector")
                                    .clickable { onOpenBookSelector() }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "${book.sigla} $chapter",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = Strings.get("select_book", currentLanguage),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = onToggleParallelReading,
                                modifier = Modifier.testTag("bottom_nav_parallel_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerticalSplit,
                                    contentDescription = Strings.get("parallel_reading", currentLanguage),
                                    tint = if (isParallelReading) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = onNextChapter,
                                modifier = Modifier.testTag("next_chapter_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = Strings.get("next_chapter", currentLanguage)
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- Swipe Feedback Glow under finger ---
        val currentTouch = touchPosition
        val primaryColor = MaterialTheme.colorScheme.primary
        val primaryContainer = MaterialTheme.colorScheme.primaryContainer

        if (currentTouch != null && abs(totalDrag) > 10f && activeNativeSelection == null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dragIntensity = (abs(totalDrag) / 160f).coerceIn(0f, 1f)
                val glowRadius = 90.dp.toPx() * (0.85f + 0.35f * dragIntensity)
                val glowAlpha = (0.22f + 0.28f * dragIntensity)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = glowAlpha),
                            primaryContainer.copy(alpha = glowAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = currentTouch,
                        radius = glowRadius
                    ),
                    center = currentTouch,
                    radius = glowRadius
                )

                if (totalDrag < -30f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, primaryColor.copy(alpha = 0.18f * dragIntensity)),
                            startX = size.width - 70.dp.toPx(),
                            endX = size.width
                        ),
                        topLeft = Offset(size.width - 70.dp.toPx(), 0f),
                        size = Size(70.dp.toPx(), size.height)
                    )
                } else if (totalDrag > 30f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.18f * dragIntensity), Color.Transparent),
                            startX = 0f,
                            endX = 70.dp.toPx()
                        ),
                        topLeft = Offset.Zero,
                        size = Size(70.dp.toPx(), size.height)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterCompletionFooter(
    isChapterCompleted: Boolean,
    currentLanguage: String,
    onToggleChapterCompleted: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        OutlinedButton(
            onClick = onToggleChapterCompleted,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.testTag("toggle_chapter_completed_button")
        ) {
            Text(
                text = when {
                    isChapterCompleted && currentLanguage == "pl" -> "✓ Rozdział przeczytany"
                    isChapterCompleted && currentLanguage == "de" -> "✓ Kapitel gelesen"
                    isChapterCompleted -> "✓ Chapter completed"
                    currentLanguage == "pl" -> "Oznacz rozdział jako przeczytany"
                    currentLanguage == "de" -> "Kapitel als gelesen markieren"
                    else -> "Mark chapter as read"
                },
                fontWeight = if (isChapterCompleted) FontWeight.Bold else FontWeight.Medium,
                color = if (isChapterCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NativeSelectionColorBar(
    currentLanguage: String,
    book: BookInfo,
    chapter: Int,
    selection: NativeSelectionResult,
    onApplyColor: (colorHex: String, colorName: String) -> Unit,
    onRemoveRangeHighlight: () -> Unit,
    onCopySelected: () -> Unit,
    onOpenVerseMenu: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("native_selection_color_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Compact Top Row: Verse Ref + Snippet Preview + Verse Menu + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${book.sigla} $chapter:${selection.verseRangeLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "„${selection.selectedText}”",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                TextButton(
                    onClick = onOpenVerseMenu,
                    modifier = Modifier.testTag("selection_open_verse_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (currentLanguage) {
                            "pl" -> "Werset"
                            "de" -> "Vers"
                            else -> "Verse"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("selection_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = when (currentLanguage) {
                            "pl" -> "Anuluj zaznaczenie"
                            "de" -> "Auswahl aufheben"
                            else -> "Clear selection"
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Color Palette + Erase + Copy Row (all controls meet 48.dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HighlightColors.forEach { option ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .semantics { contentDescription = option.name }
                                .testTag("selection_color_${option.id}")
                                .clickable(role = Role.Button) {
                                    onApplyColor(option.hex, option.id)
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(option.color)
                                    .border(
                                        width = 1.5.dp,
                                        color = Color.Black.copy(alpha = 0.28f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRemoveRangeHighlight,
                        modifier = Modifier.testTag("selection_remove_highlight_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = Strings.get("remove_highlight", currentLanguage),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onCopySelected,
                        modifier = Modifier.testTag("selection_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = Strings.get("copied", currentLanguage),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
