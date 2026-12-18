package com.example.ui.components

import android.content.Context
import android.graphics.BlendMode
import android.graphics.BlendModeColorFilter
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.os.Build
import android.text.Selection
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.room.PartialHighlightEntity
import com.example.data.model.TextFontFamily
import com.example.data.model.Verse
import com.example.ui.theme.HighlightNoteColor

data class VerseCharSpan(
    val verse: Verse,
    val blockStart: Int,
    val blockEnd: Int,
    val textStart: Int,
    val textEnd: Int
)

data class NativeSelectionResult(
    val primaryVerse: Verse,
    val slices: List<Triple<Int, Int, Int>>, // (verseNumber, startIndexInVerse, endIndexInVerse)
    val selectedText: String,
    val verseRangeLabel: String
)

class BibleSelectableTextView(context: Context) : TextView(context) {

    var onSingleTapAtOffset: ((Int) -> Unit)? = null
    var onSelectionRangeChanged: ((start: Int?, end: Int?) -> Unit)? = null

    private var hadSelectionAtDown: Boolean = false
    private var lastContentSignature: Any? = null
    private var lastClearTrigger: Int = 0
    private var lastHandleTint: Int? = null

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (!hadSelectionAtDown && !hasSelection()) {
                    val offset = resolveTouchOffset(e.x, e.y)
                    if (offset >= 0) {
                        onSingleTapAtOffset?.invoke(offset)
                        return true
                    }
                }
                return false
            }
        }
    )

    init {
        setTextIsSelectable(true)
        isFocusable = true
        isFocusableInTouchMode = true
        isLongClickable = true
        includeFontPadding = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            justificationMode = android.text.Layout.JUSTIFICATION_MODE_NONE
        }
    }

    private fun resolveTouchOffset(x: Float, y: Float): Int {
        val currentLayout = layout ?: return -1
        return runCatching {
            val adjustedX = (x - totalPaddingLeft + scrollX).coerceAtLeast(0f)
            val adjustedY = (y - totalPaddingTop + scrollY).coerceAtLeast(0f)
            val line = currentLayout.getLineForVertical(adjustedY.toInt())
            currentLayout.getOffsetForHorizontal(line, adjustedX)
        }.getOrDefault(-1)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            hadSelectionAtDown = hasSelection()
        }
        val superResult = super.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)
        return superResult
    }

    override fun requestRectangleOnScreen(rectangle: android.graphics.Rect?, immediate: Boolean): Boolean {
        // Prevent parent ScrollView / LazyColumn from jumping to the top of long chapters when TextView gains focus
        return false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w != oldw && w > 0) {
            post { requestLayout() }
        }
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        if (selStart >= 0 && selEnd >= 0 && selStart != selEnd) {
            val s = minOf(selStart, selEnd)
            val e = maxOf(selStart, selEnd)
            onSelectionRangeChanged?.invoke(s, e)
        } else {
            onSelectionRangeChanged?.invoke(null, null)
        }
    }

    fun applyHandleTint(colorInt: Int) {
        if (lastHandleTint == colorInt) return
        lastHandleTint = colorInt
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val filter = BlendModeColorFilter(colorInt, BlendMode.SRC_IN)
            textSelectHandleLeft?.mutate()?.colorFilter = filter
            textSelectHandleRight?.mutate()?.colorFilter = filter
            textSelectHandle?.mutate()?.colorFilter = filter
        } else {
            runCatching {
                @Suppress("DEPRECATION")
                val mode = PorterDuff.Mode.SRC_IN
                compoundDrawables.forEach { it?.setColorFilter(colorInt, mode) }
            }
        }
    }

    fun clearActiveSelection() {
        val current = text
        if (current is Spannable) {
            Selection.removeSelection(current)
        }
        if (hasFocus()) {
            clearFocus()
        }
    }

    fun syncContent(
        signature: Any,
        clearTrigger: Int,
        forceClear: Boolean = false,
        buildText: () -> SpannableStringBuilder
    ) {
        if (clearTrigger != lastClearTrigger) {
            lastClearTrigger = clearTrigger
            clearActiveSelection()
        } else if (forceClear && hasSelection()) {
            clearActiveSelection()
        }
        if (lastContentSignature != signature && !hasSelection()) {
            lastContentSignature = signature
            setText(buildText(), BufferType.SPANNABLE)
        }
    }
}

private fun toAndroidTypeface(fontFamily: TextFontFamily): Typeface = when (fontFamily) {
    TextFontFamily.SERIF -> Typeface.SERIF
    TextFontFamily.SANS -> Typeface.SANS_SERIF
    TextFontFamily.MONO -> Typeface.MONOSPACE
}

@Composable
fun ContinuousSelectableBibleText(
    verses: List<Verse>,
    hideVerseNumbers: Boolean,
    verseHighlights: Map<Int, String>,
    partialHighlights: Map<Int, List<PartialHighlightEntity>>,
    highlightedVerse: Int?,
    fontFamily: TextFontFamily,
    fontSize: TextUnit,
    lineHeightMultiplier: Float,
    textColor: Color,
    primaryColor: Color,
    primaryContainerColor: Color,
    clearSelectionTrigger: Int,
    onVerseTap: (Verse) -> Unit,
    onSelectionChanged: (NativeSelectionResult?) -> Unit,
    modifier: Modifier = Modifier
) {
    val textColorArgb = textColor.toArgb()
    val primaryArgb = primaryColor.toArgb()
    val primaryContainerArgb = primaryContainerColor.copy(alpha = 0.55f).toArgb()
    val selectionBgArgb = primaryColor.copy(alpha = 0.28f).toArgb()
    val noteBgArgb = HighlightNoteColor.toArgb()
    val fontSizeSp = fontSize.value

    val (spannableBuilder, verseSpans) = remember(
        verses,
        hideVerseNumbers,
        verseHighlights,
        partialHighlights,
        highlightedVerse,
        primaryArgb,
        primaryContainerArgb,
        noteBgArgb
    ) {
        val sb = SpannableStringBuilder()
        val spans = mutableListOf<VerseCharSpan>()

        for (v in verses) {
            val blockStart = sb.length
            val persistentHex = verseHighlights[v.number]
            val customHighlightArgb = persistentHex?.let {
                runCatching {
                    Color(android.graphics.Color.parseColor(it)).copy(alpha = 0.32f).toArgb()
                }.getOrNull()
            }
            val isHighlighted = v.number == highlightedVerse

            if (!hideVerseNumbers) {
                val numStart = sb.length
                sb.append("${v.number}")
                if (v.hasNote) {
                    sb.append("•")
                }
                sb.append(" ")
                val numEnd = sb.length
                sb.setSpan(ForegroundColorSpan(primaryArgb), numStart, numEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(StyleSpan(Typeface.BOLD), numStart, numEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(RelativeSizeSpan(0.72f), numStart, numEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }

            val textStart = sb.length
            sb.append(v.text)
            val textEnd = sb.length

            val baseBgArgb: Int? = when {
                isHighlighted -> primaryContainerArgb
                customHighlightArgb != null -> customHighlightArgb
                v.hasNote -> noteBgArgb
                else -> null
            }
            if (baseBgArgb != null && textStart < textEnd) {
                sb.setSpan(BackgroundColorSpan(baseBgArgb), textStart, textEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }

            val versePartials = partialHighlights[v.number] ?: emptyList()
            for (ph in versePartials) {
                val s = textStart + ph.startIndex.coerceIn(0, v.text.length)
                val e = textStart + ph.endIndex.coerceIn(0, v.text.length)
                if (s < e) {
                    val phArgb = runCatching {
                        Color(android.graphics.Color.parseColor(ph.colorHex)).copy(alpha = 0.50f).toArgb()
                    }.getOrNull()
                    if (phArgb != null) {
                        sb.setSpan(BackgroundColorSpan(phArgb), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }
            }

            sb.append(" ")
            val blockEnd = sb.length

            spans.add(
                VerseCharSpan(
                    verse = v,
                    blockStart = blockStart,
                    blockEnd = blockEnd,
                    textStart = textStart,
                    textEnd = textEnd
                )
            )
        }
        sb to spans
    }

    val contentSignature = remember(
        verses,
        hideVerseNumbers,
        verseHighlights,
        partialHighlights,
        highlightedVerse,
        primaryArgb,
        primaryContainerArgb
    ) {
        listOf(verses, hideVerseNumbers, verseHighlights, partialHighlights, highlightedVerse, primaryArgb, primaryContainerArgb)
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            BibleSelectableTextView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setTextColor(textColorArgb)
                setHighlightColor(selectionBgArgb)
                applyHandleTint(primaryArgb)
                typeface = toAndroidTypeface(fontFamily)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
                setLineSpacing(0f, lineHeightMultiplier)
            }
        },
        update = { tv ->
            tv.setTextColor(textColorArgb)
            tv.setHighlightColor(selectionBgArgb)
            tv.applyHandleTint(primaryArgb)
            tv.typeface = toAndroidTypeface(fontFamily)
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
            tv.setLineSpacing(0f, lineHeightMultiplier)

            tv.onSingleTapAtOffset = { offset ->
                val hit = verseSpans.firstOrNull { offset in it.blockStart until it.blockEnd }
                    ?: verseSpans.lastOrNull()
                if (hit != null) {
                    onVerseTap(hit.verse)
                }
            }

            tv.onSelectionRangeChanged = { selStart, selEnd ->
                if (selStart == null || selEnd == null || selStart >= selEnd) {
                    onSelectionChanged(null)
                } else {
                    val slices = mutableListOf<Triple<Int, Int, Int>>()
                    val matchedVerses = mutableListOf<Verse>()
                    val selectedParts = mutableListOf<String>()

                    for (span in verseSpans) {
                        val overlapStart = maxOf(selStart, span.textStart)
                        val overlapEnd = minOf(selEnd, span.textEnd)
                        if (overlapStart < overlapEnd) {
                            val localStart = (overlapStart - span.textStart).coerceIn(0, span.verse.text.length)
                            val localEnd = (overlapEnd - span.textStart).coerceIn(0, span.verse.text.length)
                            if (localStart < localEnd) {
                                slices.add(Triple(span.verse.number, localStart, localEnd))
                                matchedVerses.add(span.verse)
                                selectedParts.add(span.verse.text.substring(localStart, localEnd))
                            }
                        }
                    }

                    if (slices.isNotEmpty() && matchedVerses.isNotEmpty()) {
                        val firstNum = matchedVerses.first().number
                        val lastNum = matchedVerses.last().number
                        val label = if (firstNum == lastNum) "$firstNum" else "$firstNum–$lastNum"
                        onSelectionChanged(
                            NativeSelectionResult(
                                primaryVerse = matchedVerses.first(),
                                slices = slices,
                                selectedText = selectedParts.joinToString(" ").trim(),
                                verseRangeLabel = label
                            )
                        )
                    } else {
                        onSelectionChanged(null)
                    }
                }
            }

            tv.syncContent(
                signature = contentSignature,
                clearTrigger = clearSelectionTrigger,
                buildText = { SpannableStringBuilder(spannableBuilder) }
            )
        }
    )
}

@Composable
fun SingleVerseSelectableText(
    verse: Verse,
    partialHighlights: List<PartialHighlightEntity>,
    fontFamily: TextFontFamily,
    fontSize: TextUnit,
    lineHeightMultiplier: Float,
    textColor: Color,
    primaryColor: Color,
    clearSelectionTrigger: Int,
    forceClearSelection: Boolean = false,
    onVerseTap: () -> Unit,
    onSelectionChanged: (NativeSelectionResult?) -> Unit,
    modifier: Modifier = Modifier
) {
    val textColorArgb = textColor.toArgb()
    val primaryArgb = primaryColor.toArgb()
    val selectionBgArgb = primaryColor.copy(alpha = 0.28f).toArgb()
    val fontSizeSp = fontSize.value

    val spannableBuilder = remember(verse.text, partialHighlights) {
        val sb = SpannableStringBuilder(verse.text)
        for (ph in partialHighlights) {
            val s = ph.startIndex.coerceIn(0, verse.text.length)
            val e = ph.endIndex.coerceIn(0, verse.text.length)
            if (s < e) {
                val phArgb = runCatching {
                    Color(android.graphics.Color.parseColor(ph.colorHex)).copy(alpha = 0.50f).toArgb()
                }.getOrNull()
                if (phArgb != null) {
                    sb.setSpan(BackgroundColorSpan(phArgb), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
        sb
    }

    val contentSignature = remember(verse.number, verse.text, partialHighlights) {
        listOf(verse.number, verse.text, partialHighlights)
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            BibleSelectableTextView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setTextColor(textColorArgb)
                setHighlightColor(selectionBgArgb)
                applyHandleTint(primaryArgb)
                typeface = toAndroidTypeface(fontFamily)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
                setLineSpacing(0f, lineHeightMultiplier)
            }
        },
        update = { tv ->
            tv.setTextColor(textColorArgb)
            tv.setHighlightColor(selectionBgArgb)
            tv.applyHandleTint(primaryArgb)
            tv.typeface = toAndroidTypeface(fontFamily)
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
            tv.setLineSpacing(0f, lineHeightMultiplier)

            tv.onSingleTapAtOffset = { _ ->
                onVerseTap()
            }

            tv.onSelectionRangeChanged = { selStart, selEnd ->
                if (selStart == null || selEnd == null || selStart >= selEnd) {
                    onSelectionChanged(null)
                } else {
                    val s = selStart.coerceIn(0, verse.text.length)
                    val e = selEnd.coerceIn(0, verse.text.length)
                    if (s < e) {
                        onSelectionChanged(
                            NativeSelectionResult(
                                primaryVerse = verse,
                                slices = listOf(Triple(verse.number, s, e)),
                                selectedText = verse.text.substring(s, e).trim(),
                                verseRangeLabel = "${verse.number}"
                            )
                        )
                    } else {
                        onSelectionChanged(null)
                    }
                }
            }

            tv.syncContent(
                signature = contentSignature,
                clearTrigger = clearSelectionTrigger,
                forceClear = forceClearSelection,
                buildText = { SpannableStringBuilder(spannableBuilder) }
            )
        }
    )
}
