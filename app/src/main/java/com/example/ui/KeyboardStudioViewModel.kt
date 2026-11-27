package com.example.ui

import android.app.Application
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KeyboardPreferencesRepository
import com.example.keyboard.autocorrect.AutoCorrectEngine
import com.example.keyboard.autocorrect.AutoCorrectRecord
import com.example.keyboard.autocorrect.WordSuggestion
import com.example.keyboard.model.KeyAction
import com.example.keyboard.model.KeyboardLanguage
import com.example.keyboard.model.KeyboardSettings
import com.example.keyboard.model.ParnianKeyboardThemes
import com.example.keyboard.model.PersonalDictionaryEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination {
    PLAYGROUND,
    THEMES,
    DICTIONARY,
    SETTINGS
}

enum class ImeSetupStatus {
    DISABLED,
    ENABLED_NOT_SELECTED,
    ACTIVE
}

data class PlaygroundState(
    val committedText: String = "",
    val composingWord: String = "",
    val suggestions: List<WordSuggestion> = emptyList(),
    val lastAutoCorrect: AutoCorrectRecord? = null,
    val lastSeparator: String = " ",
    val correctionsCount: Int = 0
) {
    val fullText: String
        get() = committedText + composingWord
}

data class KeyboardStudioUiState(
    val selectedTab: AppDestination = AppDestination.PLAYGROUND,
    val imeStatus: ImeSetupStatus = ImeSetupStatus.DISABLED,
    val settings: KeyboardSettings = KeyboardSettings(),
    val personalDictionary: List<PersonalDictionaryEntry> = emptyList(),
    val playground: PlaygroundState = PlaygroundState()
)

class KeyboardStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KeyboardPreferencesRepository.getInstance(application)
    private val autoCorrectEngine = AutoCorrectEngine()

    private val selectedTab = MutableStateFlow(AppDestination.PLAYGROUND)
    private val imeStatus = MutableStateFlow(ImeSetupStatus.DISABLED)
    private val playground = MutableStateFlow(PlaygroundState())

    private var latestSettings = KeyboardSettings()
    private var latestDictionary = emptyList<PersonalDictionaryEntry>()

    val uiState: StateFlow<KeyboardStudioUiState> = combine(
        selectedTab,
        imeStatus,
        repository.settingsFlow,
        repository.personalDictionaryFlow,
        playground
    ) { tab, status, settings, dict, play ->
        latestSettings = settings
        latestDictionary = dict
        KeyboardStudioUiState(
            selectedTab = tab,
            imeStatus = status,
            settings = settings,
            personalDictionary = dict,
            playground = play
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KeyboardStudioUiState()
    )

    init {
        refreshImeStatus()
        viewModelScope.launch {
            combine(repository.settingsFlow, repository.personalDictionaryFlow) { s, d -> s to d }
                .collect { (settings, dict) ->
                    latestSettings = settings
                    latestDictionary = dict
                    recomputePlaygroundSuggestions()
                }
        }
    }

    fun selectTab(tab: AppDestination) {
        selectedTab.value = tab
    }

    fun refreshImeStatus() {
        val context = getApplication<Application>()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val packageName = context.packageName
        val isEnabled = imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
        val defaultIme = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull().orEmpty()
        val isActive = defaultIme.startsWith("$packageName/")

        imeStatus.value = when {
            isActive -> ImeSetupStatus.ACTIVE
            isEnabled -> ImeSetupStatus.ENABLED_NOT_SELECTED
            else -> ImeSetupStatus.DISABLED
        }
    }

    fun handlePlaygroundKeyAction(action: KeyAction) {
        when (action) {
            is KeyAction.Character -> {
                val text = action.primary
                if (text in setOf(".", ",", "،", "!", "?", "؟", "؛", ":", ";")) {
                    commitPlaygroundWord(separator = text)
                } else if (text.length == 1 && (text[0].isLetter() || text[0] == '\'' || text[0] in '\u0600'..'\u06FF')) {
                    playground.update { state ->
                        state.copy(
                            composingWord = state.composingWord + text,
                            lastAutoCorrect = null
                        )
                    }
                    recomputePlaygroundSuggestions()
                } else {
                    playground.update { state ->
                        state.copy(
                            committedText = state.committedText + state.composingWord + text,
                            composingWord = "",
                            lastAutoCorrect = null
                        )
                    }
                    recomputePlaygroundSuggestions()
                }
            }
            is KeyAction.Zwnj -> {
                playground.update { state ->
                    state.copy(
                        composingWord = state.composingWord + "\u200C",
                        lastAutoCorrect = null
                    )
                }
                recomputePlaygroundSuggestions()
            }
            is KeyAction.Space -> {
                commitPlaygroundWord(separator = " ")
            }
            is KeyAction.Enter -> {
                commitPlaygroundWord(separator = "\n")
            }
            is KeyAction.Backspace -> {
                val current = playground.value
                if (current.composingWord.isEmpty() && current.lastAutoCorrect != null) {
                    undoPlaygroundAutoCorrect()
                    return
                }
                playground.update { state ->
                    when {
                        state.composingWord.isNotEmpty() -> state.copy(
                            composingWord = state.composingWord.dropLast(1),
                            lastAutoCorrect = null
                        )
                        state.committedText.isNotEmpty() -> state.copy(
                            committedText = state.committedText.dropLast(1),
                            lastAutoCorrect = null
                        )
                        else -> state
                    }
                }
                recomputePlaygroundSuggestions()
            }
            is KeyAction.SwitchLanguage -> {
                if (playground.value.composingWord.isNotEmpty()) {
                    commitPlaygroundWord(separator = " ")
                }
                val nextLang = latestSettings.activeLanguage.toggle()
                viewModelScope.launch { repository.setLanguage(nextLang) }
            }
            else -> Unit
        }
    }

    fun handlePlaygroundSuggestionClick(suggestion: WordSuggestion) {
        playground.update { state ->
            val needsLeadingSpace = state.composingWord.isEmpty() &&
                state.committedText.isNotEmpty() &&
                !state.committedText.endsWith(" ") &&
                !state.committedText.endsWith("\n")
            val prefix = if (needsLeadingSpace) " " else ""
            val wasCorrected = state.composingWord.isNotEmpty() && state.composingWord != suggestion.text
            state.copy(
                committedText = state.committedText + prefix + suggestion.text + " ",
                composingWord = "",
                lastAutoCorrect = if (wasCorrected) AutoCorrectRecord(state.composingWord, suggestion.text) else null,
                lastSeparator = " ",
                correctionsCount = state.correctionsCount + if (wasCorrected) 1 else 0
            )
        }
        recomputePlaygroundSuggestions()
    }

    fun undoPlaygroundAutoCorrect() {
        playground.update { state ->
            val record = state.lastAutoCorrect ?: return@update state
            val suffix = record.corrected + state.lastSeparator
            if (state.committedText.endsWith(suffix)) {
                state.copy(
                    committedText = state.committedText.removeSuffix(suffix) + record.original + state.lastSeparator,
                    lastAutoCorrect = null,
                    correctionsCount = (state.correctionsCount - 1).coerceAtLeast(0)
                )
            } else {
                state.copy(lastAutoCorrect = null)
            }
        }
        recomputePlaygroundSuggestions()
    }

    fun clearPlayground() {
        playground.value = PlaygroundState()
        recomputePlaygroundSuggestions()
    }

    fun runAutoCorrectDemo(demoType: String) {
        viewModelScope.launch {
            when (demoType) {
                "typo_fa" -> {
                    repository.setLanguage(KeyboardLanguage.PERSIAN)
                    repository.setAutoCorrect(true)
                    typeDemoPhrase(listOf("سلم", "چطری", "برنمه", "کیبرد", "عالیه"))
                }
                "zwnj_fa" -> {
                    repository.setLanguage(KeyboardLanguage.PERSIAN)
                    repository.setAutoCorrect(true)
                    repository.setAutoZwnj(true)
                    typeDemoPhrase(listOf("میخوام", "کتابها", "رو", "بخونم", "میتونم"))
                }
                "typo_en" -> {
                    repository.setLanguage(KeyboardLanguage.ENGLISH)
                    repository.setAutoCorrect(true)
                    typeDemoPhrase(listOf("helo", "teh", "keybaord", "is", "awesoem"))
                }
            }
        }
    }

    private suspend fun typeDemoPhrase(words: List<String>) {
        clearPlayground()
        delay(80)
        for (word in words) {
            for (ch in word) {
                handlePlaygroundKeyAction(KeyAction.Character(ch.toString()))
                delay(45)
            }
            delay(140)
            handlePlaygroundKeyAction(KeyAction.Space)
            delay(180)
        }
    }

    private fun commitPlaygroundWord(separator: String) {
        val current = playground.value
        if (current.composingWord.isEmpty()) {
            playground.update { state ->
                state.copy(
                    committedText = state.committedText + separator,
                    lastAutoCorrect = null,
                    lastSeparator = separator
                )
            }
            recomputePlaygroundSuggestions()
            return
        }

        val prevWord = extractLastCommittedWord(current.committedText)
        val (resolvedWord, record) = autoCorrectEngine.resolveCommitWord(
            currentWord = current.composingWord,
            previousWord = prevWord,
            language = latestSettings.activeLanguage,
            autoCorrectEnabled = latestSettings.autoCorrectEnabled,
            autoZwnjEnabled = latestSettings.autoZwnjEnabled,
            personalEntries = latestDictionary
        )

        playground.update { state ->
            state.copy(
                committedText = state.committedText + resolvedWord + separator,
                composingWord = "",
                lastAutoCorrect = record,
                lastSeparator = separator,
                correctionsCount = state.correctionsCount + if (record != null) 1 else 0
            )
        }
        recomputePlaygroundSuggestions()
    }

    private fun recomputePlaygroundSuggestions() {
        val state = playground.value
        val prevWord = extractLastCommittedWord(state.committedText)
        val result = autoCorrectEngine.suggest(
            currentWord = state.composingWord,
            previousWord = prevWord,
            language = latestSettings.activeLanguage,
            autoCorrectEnabled = latestSettings.autoCorrectEnabled,
            autoZwnjEnabled = latestSettings.autoZwnjEnabled,
            personalEntries = latestDictionary
        )
        playground.update { it.copy(suggestions = result.suggestions) }
    }

    private fun extractLastCommittedWord(text: String): String {
        return text.trimEnd()
            .split(" ", "\n", "،", ".", "!", "؟", "?")
            .lastOrNull { it.isNotBlank() }
            .orEmpty()
    }

    // Settings & Theme actions
    fun selectTheme(themeId: String) {
        viewModelScope.launch { repository.setTheme(themeId) }
    }

    fun cycleTheme() {
        val all = ParnianKeyboardThemes.all
        val currentIdx = all.indexOfFirst { it.id == latestSettings.themeId }.coerceAtLeast(0)
        val next = all[(currentIdx + 1) % all.size]
        selectTheme(next.id)
    }

    fun setAutoCorrect(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoCorrect(enabled) }
    }

    fun setAutoZwnj(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoZwnj(enabled) }
    }

    fun setShowSuggestions(enabled: Boolean) {
        viewModelScope.launch { repository.setShowSuggestions(enabled) }
    }

    fun setShowNumberRow(enabled: Boolean) {
        viewModelScope.launch { repository.setShowNumberRow(enabled) }
    }

    fun setKeyPopup(enabled: Boolean) {
        viewModelScope.launch { repository.setKeyPopup(enabled) }
    }

    fun setHaptic(enabled: Boolean) {
        viewModelScope.launch { repository.setHaptic(enabled) }
    }

    fun setKeyHeightScale(scale: Float) {
        viewModelScope.launch { repository.setKeyHeightScale(scale) }
    }

    fun setKeyRoundnessDp(roundness: Float) {
        viewModelScope.launch { repository.setKeyRoundnessDp(roundness) }
    }

    fun addPersonalWord(word: String, shortcut: String) {
        viewModelScope.launch { repository.addDictionaryEntry(word, shortcut) }
    }

    fun removePersonalWord(word: String) {
        viewModelScope.launch { repository.removeDictionaryEntry(word) }
    }
}
