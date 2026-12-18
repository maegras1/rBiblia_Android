package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.room.BookReadingProgressEntity
import com.example.data.local.room.ChapterReadingProgressEntity
import com.example.data.local.room.PartialHighlightEntity
import com.example.data.local.room.ReadingHistoryEntity
import com.example.data.model.BookCatalog
import com.example.data.model.BookInfo
import com.example.data.model.DarkVariant
import com.example.data.model.ErrorReport
import com.example.data.model.SearchResult
import com.example.BuildConfig
import com.example.data.model.SearchScope
import com.example.data.model.TextFontFamily
import com.example.data.model.TextSize
import com.example.data.model.ThemeMode
import com.example.data.model.Translation
import com.example.data.model.Verse
import com.example.data.model.VerseNote
import com.example.data.repository.BibleRepository
import com.example.service.GitHubUpdateService
import com.example.service.UpdateStatus
import com.example.ui.util.DiffMode
import com.example.ui.util.Strings
import com.example.util.AppUpdateManager
import com.example.util.UpdateCheckResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

data class BibleUiState(
    val appLanguage: String = "pl",
    val selectedBook: BookInfo = BookCatalog.getBook("gen", "pl"),
    val selectedChapter: Int = 1,
    val availableChapters: List<Int> = (1..50).toList(),
    val selectedTranslation: Translation? = null,
    val translations: List<Translation> = emptyList(),
    val verses: List<Verse> = emptyList(),
    val isLoading: Boolean = false,
    val isParallelReading: Boolean = false,
    val parallelTranslation: Translation? = null,
    val parallelVerses: List<Verse> = emptyList(),
    val isParallelLoading: Boolean = false,
    val parallelLayoutColumns: Boolean = true,
    val parallelShowDifferences: Boolean = false,
    val textSize: TextSize = TextSize.MEDIUM,
    val fontFamily: TextFontFamily = TextFontFamily.SERIF,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val darkVariant: DarkVariant = DarkVariant.GOLD,
    val zenMode: Boolean = false,
    val continuousText: Boolean = true,
    val hideVerseNumbers: Boolean = false,
    val highlightedVerse: Int? = null,
    val verseHighlights: Map<Int, String> = emptyMap(),
    val partialHighlights: Map<Int, List<PartialHighlightEntity>> = emptyMap(),
    val parallelVerseHighlights: Map<Int, String> = emptyMap(),
    val parallelPartialHighlights: Map<Int, List<PartialHighlightEntity>> = emptyMap(),
    val chapterVerseHighlightsByTranslation: Map<String, Map<Int, String>> = emptyMap(),
    val chapterPartialHighlightsByTranslation: Map<String, Map<Int, List<PartialHighlightEntity>>> = emptyMap(),
    val activeVerseForActions: Verse? = null,
    val activeFragmentVerse: Verse? = null,
    val compareVerseNumber: Int? = null,
    val comparedVerses: Map<String, String> = emptyMap(),
    val comparisonTargetTranslations: List<String> = emptyList(),
    val showDifferences: Boolean = true,
    val diffMode: DiffMode = DiffMode.LOOSE,
    val comparisonLimit: Int = 4,
    val isComparingVerse: Boolean = false,
    val chapterCompTranslations: List<String> = emptyList(),
    val chapterCompVerses: Map<String, List<Verse>> = emptyMap(),
    val isChapterCompLoading: Boolean = false,
    val editingNote: VerseNote? = null,
    val allNotes: List<VerseNote> = emptyList(),
    val reportingVerse: Verse? = null,
    val isReportSubmitting: Boolean = false,
    val searchQuery: String = "",
    val searchScope: SearchScope = SearchScope.ALL,
    val searchResults: List<SearchResult> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val isSearching: Boolean = false,
    val toastMessage: String? = null,
    val cachedVersesCount: Int = 0,
    val isDownloadingBookOffline: Boolean = false,
    val offlineDownloadProgress: Pair<Int, Int>? = null,
    val isCheckingUpdate: Boolean = false,
    val updateCheckResult: UpdateCheckResult? = null,
    val readingHistory: List<ReadingHistoryEntity> = emptyList(),
    val latestReadingSession: ReadingHistoryEntity? = null,
    val allBooksProgress: Map<String, BookReadingProgressEntity> = emptyMap(),
    val currentBookChaptersProgress: Map<Int, ChapterReadingProgressEntity> = emptyMap(),
    val showReadingHistoryDialog: Boolean = false,
    val bookSelectorViewMode: String = "CARDS"
)

class BibleViewModel(
    private val repository: BibleRepository,
    private val updateService: GitHubUpdateService? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        BibleUiState(
            appLanguage = repository.preferences.appLanguage,
            textSize = repository.preferences.textSize,
            fontFamily = repository.preferences.fontFamily,
            themeMode = repository.preferences.themeMode,
            darkVariant = repository.preferences.darkVariant,
            zenMode = repository.preferences.zenMode,
            continuousText = repository.preferences.continuousText,
            hideVerseNumbers = repository.preferences.hideVerseNumbers,
            selectedChapter = repository.preferences.selectedChapter,
            isParallelReading = repository.preferences.isParallelReading,
            parallelLayoutColumns = repository.preferences.parallelLayoutColumns,
            parallelShowDifferences = repository.preferences.parallelShowDifferences,
            diffMode = try { DiffMode.valueOf(repository.preferences.diffMode) } catch (e: Exception) { DiffMode.LOOSE },
            comparisonLimit = repository.preferences.comparisonLimit,
            bookSelectorViewMode = repository.preferences.bookSelectorViewMode
        )
    )
    val uiState: StateFlow<BibleUiState> = _uiState.asStateFlow()

    init {
        val initialLang = repository.preferences.appLanguage
        val bookId = repository.preferences.selectedBook
        val initialBook = repository.getBook(bookId, initialLang)
        val initialDiffMode = try { DiffMode.valueOf(repository.preferences.diffMode) } catch (e: Exception) { DiffMode.LOOSE }
        val initialCompLimit = repository.preferences.comparisonLimit
        _uiState.update {
            it.copy(
                selectedBook = initialBook,
                availableChapters = (1..initialBook.chapterCount).toList(),
                isParallelReading = repository.preferences.isParallelReading,
                parallelLayoutColumns = repository.preferences.parallelLayoutColumns,
                parallelShowDifferences = repository.preferences.parallelShowDifferences,
                diffMode = initialDiffMode,
                comparisonLimit = initialCompLimit
            )
        }

        // Collect Room Database cache statistics
        viewModelScope.launch {
            repository.getCachedVersesCountFlow().collect { count ->
                _uiState.update { it.copy(cachedVersesCount = count) }
            }
        }

        // Collect Room Database search history
        viewModelScope.launch {
            repository.getRecentSearchesFlow().collect { recent ->
                _uiState.update { it.copy(recentSearches = recent) }
            }
        }

        // Collect Room Database reading history
        viewModelScope.launch {
            repository.getReadingHistoryFlow(50).collect { history ->
                _uiState.update { it.copy(readingHistory = history) }
            }
        }

        // Collect latest reading session
        viewModelScope.launch {
            repository.getLatestReadingSessionFlow().collect { latest ->
                _uiState.update { it.copy(latestReadingSession = latest) }
            }
        }

        // Collect all books reading progress
        viewModelScope.launch {
            repository.getAllBookProgressFlow().collect { list ->
                val map = list.associateBy { it.bookId }
                _uiState.update { it.copy(allBooksProgress = map) }
            }
        }

        // Collect all user notes reactively from Room
        viewModelScope.launch {
            repository.getAllNotesFlow().collect { notes ->
                _uiState.update { it.copy(allNotes = notes) }
            }
        }

        loadInitialData()
    }

    private suspend fun resolveBookForTranslation(
        translationId: String,
        preferredBookId: String = "",
        forceDefault: Boolean = false
    ): Pair<String, Int> {
        val lang = _uiState.value.appLanguage
        val structure = repository.getTranslationStructure(lang, translationId)
        val otBookIds = BookCatalog.getOldTestamentBookIds()
        val ntBookIds = BookCatalog.getNewTestamentBookIds()

        // Helper to determine default book when not forcing a specific valid book
        fun getDefaultBook(): Pair<String, Int> {
            if (structure.isEmpty()) {
                val isNtOnly = translationId.contains("nt", ignoreCase = true)
                return if (isNtOnly) Pair("mat", 1) else Pair("gen", 1)
            }

            val hasOldTestament = structure.keys.any { it in otBookIds }
            val hasNewTestament = structure.keys.any { it in ntBookIds }

            return when {
                // Rule 1: Genesis (gen) 1 if translation contains Old Testament (from beginning of Bible)
                hasOldTestament && structure.containsKey("gen") -> {
                    val ch = structure["gen"]?.firstOrNull() ?: 1
                    Pair("gen", ch)
                }
                hasOldTestament -> {
                    val firstOt = structure.keys.firstOrNull { it in otBookIds } ?: "gen"
                    val ch = structure[firstOt]?.firstOrNull() ?: 1
                    Pair(firstOt, ch)
                }
                // Rule 2: If translation does NOT contain Old Testament -> beginning of New Testament (Matthew 1)
                hasNewTestament && structure.containsKey("mat") -> {
                    val ch = structure["mat"]?.firstOrNull() ?: 1
                    Pair("mat", ch)
                }
                hasNewTestament -> {
                    val firstNt = structure.keys.firstOrNull { it in ntBookIds } ?: "mat"
                    val ch = structure[firstNt]?.firstOrNull() ?: 1
                    Pair(firstNt, ch)
                }
                // Rule 3: In other cases -> first available page (book & chapter) from the translation
                else -> {
                    val firstBook = structure.keys.firstOrNull() ?: "gen"
                    val ch = structure[firstBook]?.firstOrNull() ?: 1
                    Pair(firstBook, ch)
                }
            }
        }

        if (forceDefault || preferredBookId.isBlank()) {
            return getDefaultBook()
        }

        // If preferredBookId is valid and exists in this translation, keep it
        if (structure.isNotEmpty()) {
            if (structure.containsKey(preferredBookId)) {
                val validChapters = structure[preferredBookId] ?: listOf(1)
                val currentCh = _uiState.value.selectedChapter
                val ch = if (validChapters.contains(currentCh)) currentCh else (validChapters.firstOrNull() ?: 1)
                return Pair(preferredBookId, ch)
            } else {
                // Requested book not found in this translation -> apply default book rule
                return getDefaultBook()
            }
        } else {
            val isNtOnly = translationId.contains("nt", ignoreCase = true)
            val isOtBook = BookCatalog.getBook(preferredBookId, lang).group == com.example.data.model.BookGroup.OT
            if (isNtOnly && isOtBook) {
                return Pair("mat", 1)
            }
            return Pair(preferredBookId, 1)
        }
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val lang = _uiState.value.appLanguage
            try {
                repository.syncBooksFromApi(lang)
                val translationsList = repository.getTranslations(lang)
                val prefTransId = repository.preferences.selectedTranslation
                val chosenTrans = translationsList.find { it.id == prefTransId }
                    ?: translationsList.find { it.language == lang }
                    ?: translationsList.firstOrNull()

                val prefParallelId = repository.preferences.parallelTranslation
                val chosenParallel = translationsList.find { it.id == prefParallelId }
                    ?: translationsList.firstOrNull { it.language == lang && it.id != chosenTrans?.id }
                    ?: translationsList.firstOrNull { it.id != chosenTrans?.id }

                // Apply initial book resolution
                val (resolvedBookId, resolvedChapter) = if (chosenTrans != null) {
                    resolveBookForTranslation(chosenTrans.id, repository.preferences.selectedBook)
                } else {
                    Pair(repository.preferences.selectedBook, repository.preferences.selectedChapter)
                }
                val resolvedBook = repository.getBook(resolvedBookId, lang)

                _uiState.update {
                    it.copy(
                        translations = translationsList,
                        selectedTranslation = chosenTrans,
                        parallelTranslation = chosenParallel,
                        selectedBook = resolvedBook,
                        selectedChapter = resolvedChapter,
                        availableChapters = (1..resolvedBook.chapterCount).toList(),
                        chapterCompTranslations = repository.preferences.comparisonTranslations.toList()
                    )
                }

                loadVerses()
                loadNotes()
                loadRecentSearches()
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "Błąd wczytywania tłumaczeń: ${e.message}") }
            }
        }
    }

    private var highlightsJob: Job? = null
    private var partialHighlightsJob: Job? = null
    private var chaptersProgressJob: Job? = null
    private var versesLoadJob: Job? = null
    private var parallelLoadJob: Job? = null
    private var comparisonJob: Job? = null

    private fun resolveVerseHighlightsForTranslation(
        byTranslation: Map<String, Map<Int, String>>,
        translationId: String?
    ): Map<Int, String> {
        val key = translationId?.trim()?.lowercase().orEmpty()
        val legacy = byTranslation[""].orEmpty()
        val specific = if (key.isNotEmpty()) byTranslation[key].orEmpty() else emptyMap()
        return if (legacy.isEmpty()) specific else legacy + specific
    }

    private fun resolvePartialHighlightsForTranslation(
        byTranslation: Map<String, Map<Int, List<PartialHighlightEntity>>>,
        translationId: String?
    ): Map<Int, List<PartialHighlightEntity>> {
        val key = translationId?.trim()?.lowercase().orEmpty()
        val legacy = byTranslation[""].orEmpty()
        val specific = if (key.isNotEmpty()) byTranslation[key].orEmpty() else emptyMap()
        if (legacy.isEmpty()) return specific
        if (specific.isEmpty()) return legacy
        val merged = legacy.toMutableMap()
        for ((verseNum, items) in specific) {
            merged[verseNum] = (merged[verseNum].orEmpty() + items).sortedBy { it.startIndex }
        }
        return merged
    }

    private fun BibleUiState.withResolvedHighlights(): BibleUiState {
        return copy(
            verseHighlights = resolveVerseHighlightsForTranslation(
                chapterVerseHighlightsByTranslation,
                selectedTranslation?.id
            ),
            partialHighlights = resolvePartialHighlightsForTranslation(
                chapterPartialHighlightsByTranslation,
                selectedTranslation?.id
            ),
            parallelVerseHighlights = resolveVerseHighlightsForTranslation(
                chapterVerseHighlightsByTranslation,
                parallelTranslation?.id
            ),
            parallelPartialHighlights = resolvePartialHighlightsForTranslation(
                chapterPartialHighlightsByTranslation,
                parallelTranslation?.id
            )
        )
    }

    private fun observeVerseHighlights(bookId: String, chapter: Int) {
        highlightsJob?.cancel()
        highlightsJob = viewModelScope.launch {
            repository.getVerseHighlightsFlow(bookId, chapter).collect { list ->
                val byTranslation = list
                    .groupBy { it.translationId.trim().lowercase() }
                    .mapValues { (_, items) -> items.associate { it.verseNumber to it.colorHex } }
                _uiState.update {
                    it.copy(chapterVerseHighlightsByTranslation = byTranslation)
                        .withResolvedHighlights()
                }
            }
        }
        partialHighlightsJob?.cancel()
        partialHighlightsJob = viewModelScope.launch {
            repository.getPartialHighlightsFlow(bookId, chapter).collect { list ->
                val byTranslation = list
                    .groupBy { it.translationId.trim().lowercase() }
                    .mapValues { (_, items) -> items.groupBy { it.verseNumber } }
                _uiState.update {
                    it.copy(chapterPartialHighlightsByTranslation = byTranslation)
                        .withResolvedHighlights()
                }
            }
        }
    }

    private fun observeBookProgress(bookId: String) {
        chaptersProgressJob?.cancel()
        chaptersProgressJob = viewModelScope.launch {
            repository.getChaptersProgressForBookFlow(bookId).collect { list ->
                val map = list.associateBy { it.chapter }
                _uiState.update { it.copy(currentBookChaptersProgress = map) }
            }
        }
    }

    fun loadVerses() {
        val state = _uiState.value
        observeVerseHighlights(state.selectedBook.id, state.selectedChapter)
        observeBookProgress(state.selectedBook.id)
        val trans = state.selectedTranslation ?: return
        viewModelScope.launch {
            // Record reading session & progress in Room Database
            repository.recordReadingSession(
                bookId = state.selectedBook.id,
                bookName = state.selectedBook.name,
                chapter = state.selectedChapter,
                verseNumber = 1,
                translationId = trans.id
            )
        }
        versesLoadJob?.cancel()
        versesLoadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val versesList = repository.getVerses(
                    language = state.appLanguage,
                    translationId = trans.id,
                    bookId = state.selectedBook.id,
                    chapterId = state.selectedChapter
                )
                _uiState.update { it.copy(verses = versesList, isLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, toastMessage = "Błąd wczytywania wersetów: ${e.message}") }
            }
        }

        if (_uiState.value.isParallelReading) {
            loadParallelVerses()
        }
    }

    fun loadParallelVerses() {
        val state = _uiState.value
        val parallelTrans = state.parallelTranslation ?: return
        parallelLoadJob?.cancel()
        parallelLoadJob = viewModelScope.launch {
            _uiState.update { it.copy(isParallelLoading = true) }
            try {
                val pVerses = repository.getVerses(
                    language = state.appLanguage,
                    translationId = parallelTrans.id,
                    bookId = state.selectedBook.id,
                    chapterId = state.selectedChapter
                )
                _uiState.update { it.copy(parallelVerses = pVerses, isParallelLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isParallelLoading = false) }
            }
        }
    }

    fun toggleParallelReading(enabled: Boolean? = null) {
        val current = _uiState.value.isParallelReading
        val next = enabled ?: !current
        repository.preferences.isParallelReading = next
        _uiState.update { it.copy(isParallelReading = next) }
        if (next) {
            if (_uiState.value.parallelTranslation == null) {
                val currentTransId = _uiState.value.selectedTranslation?.id
                val parallel = _uiState.value.translations.find {
                    it.language == _uiState.value.appLanguage && it.id != currentTransId
                } ?: _uiState.value.translations.firstOrNull { it.id != currentTransId }
                _uiState.update { it.copy(parallelTranslation = parallel).withResolvedHighlights() }
                if (parallel != null) {
                    repository.preferences.parallelTranslation = parallel.id
                }
            }
            loadParallelVerses()
        }
    }

    fun selectParallelTranslation(translation: Translation) {
        repository.preferences.parallelTranslation = translation.id
        _uiState.update { it.copy(parallelTranslation = translation).withResolvedHighlights() }
        loadParallelVerses()
    }

    fun swapParallelTranslations() {
        val state = _uiState.value
        val t1 = state.selectedTranslation ?: return
        val t2 = state.parallelTranslation ?: return
        val v1 = state.verses
        val v2 = state.parallelVerses

        repository.preferences.selectedTranslation = t2.id
        repository.preferences.parallelTranslation = t1.id

        _uiState.update {
            it.copy(
                selectedTranslation = t2,
                parallelTranslation = t1,
                verses = v2,
                parallelVerses = v1
            ).withResolvedHighlights()
        }
    }

    fun toggleParallelLayout(columns: Boolean? = null) {
        val current = _uiState.value.parallelLayoutColumns
        val next = columns ?: !current
        repository.preferences.parallelLayoutColumns = next
        _uiState.update { it.copy(parallelLayoutColumns = next) }
    }

    fun toggleParallelDifferences(show: Boolean? = null) {
        val current = _uiState.value.parallelShowDifferences
        val next = show ?: !current
        repository.preferences.parallelShowDifferences = next
        _uiState.update { it.copy(parallelShowDifferences = next) }
    }

    fun selectBook(book: BookInfo) {
        repository.preferences.selectedBook = book.id
        val chapters = (1..book.chapterCount).toList()
        _uiState.update {
            it.copy(
                selectedBook = book,
                availableChapters = chapters,
                selectedChapter = 1,
                highlightedVerse = null
            )
        }
        repository.preferences.selectedChapter = 1
        loadVerses()
    }

    fun selectChapter(chapter: Int) {
        repository.preferences.selectedChapter = chapter
        _uiState.update { it.copy(selectedChapter = chapter, highlightedVerse = null) }
        loadVerses()
    }

    fun selectTranslation(translation: Translation) {
        repository.preferences.selectedTranslation = translation.id
        _uiState.update { it.copy(selectedTranslation = translation).withResolvedHighlights() }
        viewModelScope.launch {
            val currentBookId = _uiState.value.selectedBook.id
            val (resolvedBookId, resolvedChapter) = resolveBookForTranslation(translation.id, currentBookId)
            if (resolvedBookId != currentBookId) {
                val lang = _uiState.value.appLanguage
                val newBook = repository.getBook(resolvedBookId, lang)
                repository.preferences.selectedBook = resolvedBookId
                repository.preferences.selectedChapter = resolvedChapter
                _uiState.update {
                    it.copy(
                        selectedBook = newBook,
                        availableChapters = (1..newBook.chapterCount).toList(),
                        selectedChapter = resolvedChapter,
                        highlightedVerse = null
                    )
                }
            }
            loadVerses()
        }
    }

    fun toggleFavorite(translationId: String) {
        viewModelScope.launch {
            val list = _uiState.value.translations
            val item = list.find { it.id == translationId } ?: return@launch
            val newFav = !item.isFavorite
            repository.toggleFavorite(translationId, newFav)
            _uiState.update { state ->
                state.copy(
                    translations = state.translations.map {
                        if (it.id == translationId) it.copy(isFavorite = newFav) else it
                    }
                )
            }
        }
    }

    fun nextChapter() {
        val current = _uiState.value.selectedChapter
        val max = _uiState.value.selectedBook.chapterCount
        if (current < max) {
            selectChapter(current + 1)
        }
    }

    fun prevChapter() {
        val current = _uiState.value.selectedChapter
        if (current > 1) {
            selectChapter(current - 1)
        }
    }

    fun navigateTo(bookId: String, chapterId: Int, verseId: Int) {
        val lang = _uiState.value.appLanguage
        val book = repository.getBook(bookId, lang)
        repository.preferences.selectedBook = bookId
        repository.preferences.selectedChapter = chapterId
        _uiState.update {
            it.copy(
                selectedBook = book,
                availableChapters = (1..book.chapterCount).toList(),
                selectedChapter = chapterId,
                highlightedVerse = verseId
            )
        }
        loadVerses()
    }

    fun openVerseActions(verse: Verse) {
        _uiState.update { it.copy(activeVerseForActions = verse, activeFragmentVerse = null) }
    }

    fun closeVerseActions() {
        _uiState.update { it.copy(activeVerseForActions = null) }
    }

    fun openFragmentHighlighter(verse: Verse) {
        _uiState.update { it.copy(activeFragmentVerse = verse, activeVerseForActions = null) }
    }

    fun closeFragmentHighlighter() {
        _uiState.update { it.copy(activeFragmentVerse = null) }
    }

    fun setVerseHighlight(verseNumber: Int, colorHex: String, colorName: String = "yellow") {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveVerseHighlight(
                bookId = state.selectedBook.id,
                chapter = state.selectedChapter,
                verseNumber = verseNumber,
                colorHex = colorHex,
                colorName = colorName,
                translationId = state.selectedTranslation?.id
            )
        }
    }

    fun removeVerseHighlight(verseNumber: Int) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.removeVerseHighlight(
                bookId = state.selectedBook.id,
                chapter = state.selectedChapter,
                verseNumber = verseNumber,
                translationId = state.selectedTranslation?.id
            )
        }
    }

    fun setPartialVerseHighlight(
        verseNumber: Int,
        startIndex: Int,
        endIndex: Int,
        colorHex: String,
        colorName: String = "yellow"
    ) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.savePartialHighlight(
                bookId = state.selectedBook.id,
                chapter = state.selectedChapter,
                verseNumber = verseNumber,
                startIndex = startIndex,
                endIndex = endIndex,
                colorHex = colorHex,
                colorName = colorName,
                translationId = state.selectedTranslation?.id
            )
        }
    }

    fun removePartialVerseHighlightRange(
        verseNumber: Int,
        startIndex: Int,
        endIndex: Int
    ) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.removePartialHighlightRange(
                bookId = state.selectedBook.id,
                chapter = state.selectedChapter,
                verseNumber = verseNumber,
                startIndex = startIndex,
                endIndex = endIndex,
                translationId = state.selectedTranslation?.id
            )
        }
    }

    fun setPartialVerseHighlightsBatch(
        slices: List<Triple<Int, Int, Int>>,
        colorHex: String,
        colorName: String = "yellow"
    ) {
        if (slices.isEmpty()) return
        val state = _uiState.value
        viewModelScope.launch {
            for ((verseNumber, startIndex, endIndex) in slices) {
                repository.savePartialHighlight(
                    bookId = state.selectedBook.id,
                    chapter = state.selectedChapter,
                    verseNumber = verseNumber,
                    startIndex = startIndex,
                    endIndex = endIndex,
                    colorHex = colorHex,
                    colorName = colorName,
                    translationId = state.selectedTranslation?.id
                )
            }
        }
    }

    fun removePartialVerseHighlightRangesBatch(
        slices: List<Triple<Int, Int, Int>>
    ) {
        if (slices.isEmpty()) return
        val state = _uiState.value
        viewModelScope.launch {
            for ((verseNumber, startIndex, endIndex) in slices) {
                repository.removePartialHighlightRange(
                    bookId = state.selectedBook.id,
                    chapter = state.selectedChapter,
                    verseNumber = verseNumber,
                    startIndex = startIndex,
                    endIndex = endIndex,
                    translationId = state.selectedTranslation?.id
                )
            }
        }
    }

    fun deletePartialHighlightById(id: Long) {
        viewModelScope.launch {
            repository.deletePartialHighlightById(id)
        }
    }

    fun clearVersePartialHighlights(verseNumber: Int) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.clearVersePartialHighlights(
                bookId = state.selectedBook.id,
                chapter = state.selectedChapter,
                verseNumber = verseNumber,
                translationId = state.selectedTranslation?.id
            )
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun toggleChapterCompleted(bookId: String = _uiState.value.selectedBook.id, chapter: Int = _uiState.value.selectedChapter) {
        viewModelScope.launch {
            val isCurrentCompleted = _uiState.value.currentBookChaptersProgress[chapter]?.isCompleted ?: false
            val newCompleted = !isCurrentCompleted
            repository.setChapterCompleted(
                bookId = bookId,
                chapter = chapter,
                isCompleted = newCompleted,
                translationId = _uiState.value.selectedTranslation?.id ?: ""
            )
            val msg = if (newCompleted) "Rozdział $chapter oznaczony jako przeczytany" else "Cofnięto oznaczenie przeczytania"
            _uiState.update { it.copy(toastMessage = msg) }
        }
    }

    fun openReadingHistory() {
        _uiState.update { it.copy(showReadingHistoryDialog = true) }
    }

    fun closeReadingHistory() {
        _uiState.update { it.copy(showReadingHistoryDialog = false) }
    }

    fun clearReadingHistory() {
        viewModelScope.launch {
            repository.clearReadingHistory()
            _uiState.update { it.copy(toastMessage = "Wyczyszczono historię czytania") }
        }
    }

    fun deleteReadingHistoryEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteReadingHistoryEntry(id)
        }
    }

    fun clearAllReadingProgress() {
        viewModelScope.launch {
            repository.clearReadingProgress()
            _uiState.update { it.copy(toastMessage = "Zresetowano postępy czytania") }
        }
    }

    fun resumeLastReadingSession() {
        val last = _uiState.value.latestReadingSession ?: return
        navigateTo(last.bookId, last.chapter, last.verseNumber)
    }

    fun openVerseComparison(verse: Verse) {
        val state = _uiState.value
        val baseTrans = state.selectedTranslation
        val parallelTrans = state.parallelTranslation

        // Immediately seed base verse so dialog opens instantly with content!
        val initialMap = mutableMapOf<String, String>()
        val baseVerseText = if (verse.text.isNotBlank()) {
            verse.text
        } else {
            state.verses.find { it.number == verse.number }?.text ?: ""
        }

        if (baseTrans != null && baseVerseText.isNotBlank()) {
            initialMap[baseTrans.id] = baseVerseText
        }
        if (state.isParallelReading && parallelTrans != null) {
            val pVerse = state.parallelVerses.find { it.number == verse.number }
            if (pVerse != null && pVerse.text.isNotBlank()) {
                initialMap[parallelTrans.id] = pVerse.text
            }
        }

        // Determine targets: preferences or favorites or top translations in current language
        val prefTargets = repository.preferences.comparisonTranslations.filter { it != baseTrans?.id }
        val targetList = mutableListOf<String>()
        if (prefTargets.isNotEmpty()) {
            targetList.addAll(prefTargets)
        } else {
            val favs = state.translations.filter { it.isFavorite && it.id != baseTrans?.id }.map { it.id }
            if (favs.isNotEmpty()) {
                targetList.addAll(favs.take(state.comparisonLimit))
            } else {
                val sameLang = state.translations.filter {
                    it.language.equals(state.appLanguage, ignoreCase = true) && it.id != baseTrans?.id
                }.map { it.id }
                targetList.addAll(sameLang.take(3))
            }
        }
        if (parallelTrans != null && parallelTrans.id != baseTrans?.id && !targetList.contains(parallelTrans.id)) {
            targetList.add(parallelTrans.id)
        }

        val finalTargets = targetList.distinct().take(state.comparisonLimit.coerceAtLeast(3))

        _uiState.update {
            it.copy(
                compareVerseNumber = verse.number,
                comparedVerses = initialMap,
                comparisonTargetTranslations = finalTargets,
                activeVerseForActions = null,
                isComparingVerse = true
            )
        }

        loadComparisonForVerse(verse.number, finalTargets, initialMap)
    }

    private fun loadComparisonForVerse(
        verseNum: Int,
        targets: List<String>,
        existingMap: Map<String, String>
    ) {
        val state = _uiState.value
        val baseTrans = state.selectedTranslation

        comparisonJob?.cancel()
        comparisonJob = viewModelScope.launch {
            _uiState.update { it.copy(isComparingVerse = true) }
            val map = java.util.concurrent.ConcurrentHashMap(existingMap)

            // Ensure base translation is present
            if (baseTrans != null && !map.containsKey(baseTrans.id)) {
                val baseText = state.verses.find { it.number == verseNum }?.text ?: ""
                if (baseText.isNotBlank()) {
                    map[baseTrans.id] = baseText
                }
            }

            val missingTargets = targets.filter { !map.containsKey(it) || map[it] == "[NOT_FOUND]" }
            val deferredList = missingTargets.map { tid ->
                async(Dispatchers.IO) {
                    val text = try {
                        val verses = repository.getVerses(
                            language = state.appLanguage,
                            translationId = tid,
                            bookId = state.selectedBook.id,
                            chapterId = state.selectedChapter
                        )
                        val found = verses.find { it.number == verseNum }
                        if (found != null && found.text.isNotBlank()) found.text else "[NOT_FOUND]"
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        "[NOT_FOUND]"
                    }
                    map[tid] = text
                    _uiState.update { curr ->
                        curr.copy(comparedVerses = map.toMap())
                    }
                }
            }
            deferredList.awaitAll()
            _uiState.update { it.copy(isComparingVerse = false) }
        }
    }

    fun comparePreviousVerse() {
        val currentVerse = _uiState.value.compareVerseNumber ?: return
        if (currentVerse > 1) {
            val newNum = currentVerse - 1
            val baseTrans = _uiState.value.selectedTranslation
            val initialMap = mutableMapOf<String, String>()
            val baseText = _uiState.value.verses.find { it.number == newNum }?.text ?: ""
            if (baseTrans != null && baseText.isNotBlank()) {
                initialMap[baseTrans.id] = baseText
            }
            if (_uiState.value.isParallelReading && _uiState.value.parallelTranslation != null) {
                val pText = _uiState.value.parallelVerses.find { it.number == newNum }?.text ?: ""
                if (pText.isNotBlank()) {
                    initialMap[_uiState.value.parallelTranslation!!.id] = pText
                }
            }
            val targets = _uiState.value.comparisonTargetTranslations
            _uiState.update { it.copy(compareVerseNumber = newNum, comparedVerses = initialMap) }
            loadComparisonForVerse(newNum, targets, initialMap)
        }
    }

    fun compareNextVerse() {
        val currentVerse = _uiState.value.compareVerseNumber ?: return
        val maxVerse = _uiState.value.verses.maxOfOrNull { it.number } ?: 999
        if (currentVerse < maxVerse) {
            val newNum = currentVerse + 1
            val baseTrans = _uiState.value.selectedTranslation
            val initialMap = mutableMapOf<String, String>()
            val baseText = _uiState.value.verses.find { it.number == newNum }?.text ?: ""
            if (baseTrans != null && baseText.isNotBlank()) {
                initialMap[baseTrans.id] = baseText
            }
            if (_uiState.value.isParallelReading && _uiState.value.parallelTranslation != null) {
                val pText = _uiState.value.parallelVerses.find { it.number == newNum }?.text ?: ""
                if (pText.isNotBlank()) {
                    initialMap[_uiState.value.parallelTranslation!!.id] = pText
                }
            }
            val targets = _uiState.value.comparisonTargetTranslations
            _uiState.update { it.copy(compareVerseNumber = newNum, comparedVerses = initialMap) }
            loadComparisonForVerse(newNum, targets, initialMap)
        }
    }

    fun addComparisonTranslation(translationId: String) {
        val currentVerse = _uiState.value.compareVerseNumber ?: return
        val targets = (_uiState.value.comparisonTargetTranslations + translationId).distinct()
        val set = repository.preferences.comparisonTranslations.toMutableSet()
        set.add(translationId)
        repository.preferences.comparisonTranslations = set
        _uiState.update { it.copy(comparisonTargetTranslations = targets) }
        loadComparisonForVerse(currentVerse, listOf(translationId), _uiState.value.comparedVerses)
    }

    fun removeComparisonTranslation(translationId: String) {
        val targets = _uiState.value.comparisonTargetTranslations.filter { it != translationId }
        val set = repository.preferences.comparisonTranslations.toMutableSet()
        set.remove(translationId)
        repository.preferences.comparisonTranslations = set
        _uiState.update { curr ->
            curr.copy(
                comparisonTargetTranslations = targets,
                comparedVerses = curr.comparedVerses.filterKeys { it != translationId }
            )
        }
    }

    fun closeVerseComparison() {
        _uiState.update {
            it.copy(
                compareVerseNumber = null,
                comparedVerses = emptyMap(),
                comparisonTargetTranslations = emptyList(),
                isComparingVerse = false
            )
        }
    }

    fun toggleShowDifferences() {
        _uiState.update { it.copy(showDifferences = !it.showDifferences) }
    }

    fun setDiffMode(mode: DiffMode) {
        repository.preferences.diffMode = mode.name
        _uiState.update { it.copy(diffMode = mode) }
    }

    fun setComparisonLimit(limit: Int) {
        val clamped = limit.coerceIn(2, 6)
        repository.preferences.comparisonLimit = clamped
        _uiState.update { it.copy(comparisonLimit = clamped) }
    }

    fun loadChapterComparison(translationIds: List<String>) {
        val state = _uiState.value
        repository.preferences.comparisonTranslations = translationIds.toSet()
        _uiState.update {
            it.copy(
                chapterCompTranslations = translationIds,
                isChapterCompLoading = true,
                chapterCompVerses = emptyMap()
            )
        }
        viewModelScope.launch {
            try {
                val map = mutableMapOf<String, List<Verse>>()
                for (tid in translationIds) {
                    val vList = repository.getVerses(
                        language = state.appLanguage,
                        translationId = tid,
                        bookId = state.selectedBook.id,
                        chapterId = state.selectedChapter
                    )
                    map[tid] = vList
                }
                _uiState.update { it.copy(chapterCompVerses = map, isChapterCompLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isChapterCompLoading = false, toastMessage = "Comparison failed: ${e.message}")
                }
            }
        }
    }

    fun startEditingNote(verse: Verse) {
        val state = _uiState.value
        val transId = state.selectedTranslation?.id
        viewModelScope.launch {
            val existing = repository.getNotesForChapter(
                bookId = state.selectedBook.id,
                chapterId = state.selectedChapter,
                translationId = transId ?: ""
            ).find { it.verseId == verse.number }

            val note = existing ?: VerseNote(
                translationId = transId,
                bookId = state.selectedBook.id,
                chapterId = state.selectedChapter,
                verseId = verse.number,
                content = "",
                isGlobal = true
            )
            _uiState.update { it.copy(editingNote = note, activeVerseForActions = null) }
        }
    }

    fun closeNoteEditor() {
        _uiState.update { it.copy(editingNote = null) }
    }

    fun saveNote(content: String, isGlobal: Boolean) {
        val note = _uiState.value.editingNote ?: return
        viewModelScope.launch {
            val updated = note.copy(
                content = content,
                isGlobal = isGlobal,
                translationId = if (isGlobal) null else _uiState.value.selectedTranslation?.id,
                timestamp = System.currentTimeMillis()
            )
            repository.saveNote(updated)
            _uiState.update { it.copy(editingNote = null, toastMessage = "Note saved") }
            loadVerses()
            loadNotes()
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
            _uiState.update { it.copy(editingNote = null, toastMessage = "Note deleted") }
            loadVerses()
            loadNotes()
        }
    }

    private fun loadNotes() {
        viewModelScope.launch {
            val notes = repository.getAllNotes()
            _uiState.update { it.copy(allNotes = notes) }
        }
    }

    private fun escapeXml(str: String): String {
        return str
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    fun exportNotesXml(): String {
        val notes = _uiState.value.allNotes
        val sb = StringBuilder()
        sb.append("<notes>\n")
        val grouped = notes.groupBy { if (it.isGlobal || it.translationId.isNullOrBlank()) "_global" else it.translationId }
        for ((transId, nList) in grouped) {
            val safeTransId = escapeXml(transId)
            sb.append("  <translation id=\"$safeTransId\">\n")
            for (note in nList) {
                val safeBookId = escapeXml(note.bookId)
                val escaped = escapeXml(note.content)
                sb.append("    <note book=\"$safeBookId\" chapter=\"${note.chapterId}\" verse=\"${note.verseId}\">$escaped</note>\n")
            }
            sb.append("  </translation>\n")
        }
        sb.append("</notes>\n")
        return sb.toString()
    }

    fun importNotesXml(xml: String): Int {
        if (xml.isBlank()) return 0
        if (xml.length > 2_000_000) {
            _uiState.update { it.copy(toastMessage = "Plik XML jest zbyt duży (maks. 2 MB)") }
            return 0
        }

        val parsedNotes = parseNotesXmlSafely(xml)
        if (parsedNotes.isEmpty()) {
            _uiState.update { it.copy(toastMessage = "Brak poprawnych notatek w pliku XML") }
            return 0
        }

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    for (note in parsedNotes) {
                        repository.saveNote(note)
                    }
                }
                loadNotes()
                loadVerses()
                _uiState.update { it.copy(toastMessage = "Zaimportowano ${parsedNotes.size} notatek") }
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "Błąd zapisu notatek: ${e.message}") }
            }
        }
        return parsedNotes.size
    }

    private fun parseNotesXmlSafely(xml: String): List<VerseNote> {
        val result = mutableListOf<VerseNote>()
        // Reject DOCTYPE / ENTITY declarations upfront to block XXE and entity expansion attacks
        if (xml.contains("<!DOCTYPE", ignoreCase = true) || xml.contains("<!ENTITY", ignoreCase = true)) {
            return emptyList()
        }
        val validBookIds = BookCatalog.getAllBooks("pl").map { it.id }.toSet()
        val idRegex = Regex("^[a-zA-Z0-9_\\-]{1,32}$")
        try {
            val factory = XmlPullParserFactory.newInstance().apply {
                isNamespaceAware = false
                try {
                    setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
                } catch (_: Exception) {}
                try {
                    setFeature(XmlPullParser.FEATURE_VALIDATION, false)
                } catch (_: Exception) {}
            }
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))

            var currentTranslationId: String? = null
            var inLegacyNote = false
            var legacyBook = ""
            var legacyChapter = 1
            var legacyVerse = 1
            var legacyTrans = ""
            var legacyIsGlobal = true
            var legacyTimestamp = System.currentTimeMillis()
            var legacyContent = ""
            var currentTag = ""

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT && result.size < 2000) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name ?: ""
                        when (currentTag) {
                            "translation" -> {
                                if (inLegacyNote) {
                                    val rawLegacyTrans = parser.nextText().trim()
                                    legacyTrans = if (idRegex.matches(rawLegacyTrans)) rawLegacyTrans else ""
                                } else {
                                    val idAttr = parser.getAttributeValue(null, "id")?.trim().orEmpty()
                                    currentTranslationId = if (idAttr == "_global" || idAttr.isBlank() || !idRegex.matches(idAttr)) null else idAttr
                                }
                            }
                            "note" -> {
                                val bookAttr = parser.getAttributeValue(null, "book")?.trim()
                                val chapterAttr = parser.getAttributeValue(null, "chapter")?.toIntOrNull()
                                val verseAttr = parser.getAttributeValue(null, "verse")?.toIntOrNull()
                                if (bookAttr != null && chapterAttr != null && verseAttr != null) {
                                    // Format 1: <note book="gen" chapter="1" verse="1">text</note>
                                    val content = parser.nextText().trim().take(10_000)
                                    val cleanBook = bookAttr.lowercase().replace(Regex("[^a-z0-9]"), "")
                                    if (content.isNotBlank() && (validBookIds.contains(cleanBook) || cleanBook.length in 2..6)) {
                                        result.add(
                                            VerseNote(
                                                bookId = cleanBook,
                                                chapterId = chapterAttr.coerceIn(1, 200),
                                                verseId = verseAttr.coerceIn(1, 250),
                                                translationId = currentTranslationId,
                                                content = content,
                                                isGlobal = currentTranslationId == null,
                                                timestamp = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                } else {
                                    // Format 2: <rbiblia_notes><note><book>...</book>...
                                    inLegacyNote = true
                                    legacyBook = ""
                                    legacyChapter = 1
                                    legacyVerse = 1
                                    legacyTrans = ""
                                    legacyIsGlobal = true
                                    legacyTimestamp = System.currentTimeMillis()
                                    legacyContent = ""
                                }
                            }
                            "book" -> if (inLegacyNote) {
                                legacyBook = parser.nextText().trim().lowercase().replace(Regex("[^a-z0-9]"), "")
                            }
                            "chapter" -> if (inLegacyNote) legacyChapter = parser.nextText().trim().toIntOrNull() ?: 1
                            "verse" -> if (inLegacyNote) legacyVerse = parser.nextText().trim().toIntOrNull() ?: 1
                            "translation_id" -> if (inLegacyNote) {
                                val rawLegacyTrans = parser.nextText().trim()
                                legacyTrans = if (idRegex.matches(rawLegacyTrans)) rawLegacyTrans else ""
                            }
                            "is_global" -> if (inLegacyNote) legacyIsGlobal = parser.nextText().trim().toBooleanStrictOrNull() ?: true
                            "timestamp" -> if (inLegacyNote) legacyTimestamp = parser.nextText().trim().toLongOrNull() ?: System.currentTimeMillis()
                            "content" -> if (inLegacyNote) legacyContent = parser.nextText().trim().take(10_000)
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val endName = parser.name ?: ""
                        if (endName == "translation" && !inLegacyNote) {
                            currentTranslationId = null
                        } else if (endName == "note" && inLegacyNote) {
                            inLegacyNote = false
                            if (legacyContent.isNotBlank() && (validBookIds.contains(legacyBook) || legacyBook.length in 2..6)) {
                                result.add(
                                    VerseNote(
                                        bookId = legacyBook,
                                        chapterId = legacyChapter.coerceIn(1, 200),
                                        verseId = legacyVerse.coerceIn(1, 250),
                                        translationId = if (legacyIsGlobal || legacyTrans.isBlank()) null else legacyTrans,
                                        content = legacyContent,
                                        isGlobal = legacyIsGlobal || legacyTrans.isBlank(),
                                        timestamp = legacyTimestamp
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
            // Return any valid notes parsed so far
        }
        return result
    }

    fun startErrorReport(verse: Verse) {
        _uiState.update { it.copy(reportingVerse = verse, activeVerseForActions = null) }
    }

    fun closeErrorReport() {
        _uiState.update { it.copy(reportingVerse = verseOrNull()) }
    }

    private fun verseOrNull(): Verse? = null

    fun submitErrorReport(
        name: String,
        email: String,
        notes: String,
        content: String,
        errorType: String
    ) {
        val state = _uiState.value
        val verse = state.reportingVerse ?: return
        val trans = state.selectedTranslation?.id ?: ""
        _uiState.update { it.copy(isReportSubmitting = true) }
        viewModelScope.launch {
            val report = ErrorReport(
                name = name,
                email = email,
                notes = notes,
                content = content,
                originalContent = verse.text,
                translation = trans,
                book = state.selectedBook.id,
                chapter = state.selectedChapter,
                verse = verse.number,
                errorType = errorType
            )
            val success = repository.submitReport(state.appLanguage, report)
            _uiState.update {
                it.copy(
                    isReportSubmitting = false,
                    reportingVerse = null,
                    toastMessage = if (success) "Report submitted successfully!" else "Report failed to send"
                )
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onSearchScopeChanged(scope: SearchScope) {
        _uiState.update { it.copy(searchScope = scope) }
    }

    fun executeSearch(customQuery: String? = null) {
        val state = _uiState.value
        val q = (customQuery ?: state.searchQuery).trim()
        if (q.isBlank()) return
        val trans = state.selectedTranslation?.id ?: return
        _uiState.update { it.copy(searchQuery = q, isSearching = true) }
        viewModelScope.launch {
            try {
                val results = repository.search(state.appLanguage, trans, q)
                val filtered = when (state.searchScope) {
                    SearchScope.ALL -> results
                    SearchScope.OT -> results.filter { sr ->
                        val b = repository.getBook(sr.book, state.appLanguage)
                        b.group == com.example.data.model.BookGroup.OT
                    }
                    SearchScope.NT -> results.filter { sr ->
                        val b = repository.getBook(sr.book, state.appLanguage)
                        b.group == com.example.data.model.BookGroup.NT
                    }
                }
                _uiState.update { it.copy(searchResults = filtered, isSearching = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSearching = false, toastMessage = "Search error: ${e.message}") }
            }
        }
    }

    fun deleteSearchItem(query: String) {
        viewModelScope.launch {
            repository.deleteRecentSearch(query)
        }
    }

    fun loadRecentSearches() {
        viewModelScope.launch {
            val list = repository.getRecentSearches()
            _uiState.update { it.copy(recentSearches = list) }
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
        }
    }

    fun setTextSize(size: TextSize) {
        repository.preferences.textSize = size
        _uiState.update { it.copy(textSize = size) }
    }

    fun setFontFamily(family: TextFontFamily) {
        repository.preferences.fontFamily = family
        _uiState.update { it.copy(fontFamily = family) }
    }

    fun setThemeMode(mode: ThemeMode) {
        repository.preferences.themeMode = mode
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setDarkVariant(variant: DarkVariant) {
        repository.preferences.darkVariant = variant
        _uiState.update { it.copy(darkVariant = variant) }
    }

    fun setZenMode(enabled: Boolean) {
        repository.preferences.zenMode = enabled
        _uiState.update { it.copy(zenMode = enabled) }
    }

    fun setContinuousText(enabled: Boolean) {
        repository.preferences.continuousText = enabled
        _uiState.update { it.copy(continuousText = enabled) }
    }

    fun setHideVerseNumbers(enabled: Boolean) {
        repository.preferences.hideVerseNumbers = enabled
        _uiState.update { it.copy(hideVerseNumbers = enabled) }
    }

    fun setAppLanguage(lang: String) {
        repository.preferences.appLanguage = lang
        viewModelScope.launch {
            repository.syncBooksFromApi(lang)
            val currentBookId = _uiState.value.selectedBook.id
            val updatedBook = repository.getBook(currentBookId, lang)
            _uiState.update {
                it.copy(
                    appLanguage = lang,
                    selectedBook = updatedBook
                )
            }
            loadInitialData()
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    // --- Offline Cache Management (Room Database) ---

    fun clearOfflineCache() {
        viewModelScope.launch {
            try {
                repository.clearRoomCache()
                val lang = _uiState.value.appLanguage
                _uiState.update { it.copy(toastMessage = Strings.get("cache_cleared", lang)) }
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "Błąd czyszczenia cache: ${e.message}") }
            }
        }
    }

    fun downloadCurrentBookOffline() {
        val state = _uiState.value
        val trans = state.selectedTranslation ?: return
        val book = state.selectedBook
        val lang = state.appLanguage

        _uiState.update {
            it.copy(
                isDownloadingBookOffline = true,
                offlineDownloadProgress = 0 to book.chapterCount
            )
        }

        viewModelScope.launch {
            try {
                repository.downloadBookToCache(
                    language = lang,
                    translationId = trans.id,
                    bookId = book.id,
                    totalChapters = book.chapterCount
                ) { current, total ->
                    _uiState.update { it.copy(offlineDownloadProgress = current to total) }
                }
                _uiState.update {
                    it.copy(
                        toastMessage = "${book.name} (${trans.name}) - ${Strings.get("book_downloaded", lang)}"
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(toastMessage = "Błąd pobierania offline: ${e.message}") }
            } finally {
                _uiState.update {
                    it.copy(
                        isDownloadingBookOffline = false,
                        offlineDownloadProgress = null
                    )
                }
            }
        }
    }

    // --- GitHub Updates Check ---

    fun checkForAppUpdates() {
        _uiState.update { it.copy(isCheckingUpdate = true) }
        viewModelScope.launch {
            if (updateService != null) {
                val status = updateService.checkLatestRelease()
                val result = when (status) {
                    is UpdateStatus.UpdateAvailable -> {
                        updateService.showUpdateNotification(status.release)
                        UpdateCheckResult.UpdateAvailable(
                            latestVersion = status.release.tagName,
                            releaseName = status.release.releaseName,
                            releaseNotes = status.release.releaseNotes,
                            apkDownloadUrl = status.release.apkDownloadUrl,
                            releaseUrl = status.release.releasePageUrl
                        )
                    }
                    is UpdateStatus.UpToDate -> UpdateCheckResult.UpToDate
                    is UpdateStatus.Error -> UpdateCheckResult.Error(status.message)
                    else -> UpdateCheckResult.UpToDate
                }
                _uiState.update {
                    it.copy(
                        isCheckingUpdate = false,
                        updateCheckResult = result
                    )
                }
            } else {
                val result = AppUpdateManager.checkForUpdates(
                    currentVersion = BuildConfig.VERSION_NAME,
                    repoOwnerAndName = AppUpdateManager.GITHUB_REPO
                )
                _uiState.update {
                    it.copy(
                        isCheckingUpdate = false,
                        updateCheckResult = result
                    )
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(updateCheckResult = null) }
    }

    fun setBookSelectorViewMode(mode: String) {
        val safeMode = if (mode == "LIST") "LIST" else "CARDS"
        repository.preferences.bookSelectorViewMode = safeMode
        _uiState.update { it.copy(bookSelectorViewMode = safeMode) }
    }

    companion object {
        fun provideFactory(
            repository: BibleRepository,
            updateService: GitHubUpdateService
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BibleViewModel(repository, updateService) as T
            }
        }
    }
}
