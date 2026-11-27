package com.example.ime

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.KeyboardPreferencesRepository
import com.example.keyboard.autocorrect.AutoCorrectEngine
import com.example.keyboard.autocorrect.AutoCorrectRecord
import com.example.keyboard.autocorrect.WordSuggestion
import com.example.keyboard.model.KeyAction
import com.example.keyboard.model.KeyboardSettings
import com.example.keyboard.model.ParnianKeyboardThemes
import com.example.keyboard.model.PersonalDictionaryEntry
import com.example.keyboard.ui.ParnianKeyboardView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class ParnianInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var repository: KeyboardPreferencesRepository
    private val autoCorrectEngine = AutoCorrectEngine()

    private val settingsState = MutableStateFlow(KeyboardSettings())
    private val dictionaryState = MutableStateFlow<List<PersonalDictionaryEntry>>(emptyList())
    private val suggestionsState = MutableStateFlow<List<WordSuggestion>>(emptyList())
    private val lastAutoCorrectState = MutableStateFlow<AutoCorrectRecord?>(null)

    private var composingBuffer = StringBuilder()
    private var previousWord = ""
    private var lastSeparator = " "

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        repository = KeyboardPreferencesRepository.getInstance(applicationContext)

        serviceScope.launch {
            repository.settingsFlow.collect { settings ->
                settingsState.value = settings
                refreshSuggestions()
            }
        }
        serviceScope.launch {
            repository.personalDictionaryFlow.collect { entries ->
                dictionaryState.value = entries
                refreshSuggestions()
            }
        }
    }

    override fun onCreateInputView(): View {
        val decorView = window?.window?.decorView
        decorView?.setViewTreeLifecycleOwner(this)
        decorView?.setViewTreeViewModelStoreOwner(this)
        decorView?.setViewTreeSavedStateRegistryOwner(this)

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(this@ParnianInputMethodService)
            setViewTreeViewModelStoreOwner(this@ParnianInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@ParnianInputMethodService)

            setContent {
                val settings by settingsState.collectAsState()
                val suggestions by suggestionsState.collectAsState()
                val lastAutoCorrect by lastAutoCorrectState.collectAsState()

                ParnianKeyboardView(
                    settings = settings,
                    suggestions = suggestions,
                    lastAutoCorrect = lastAutoCorrect,
                    onKeyAction = ::handleKeyAction,
                    onSuggestionClick = ::handleSuggestionClick,
                    onUndoAutoCorrect = ::handleUndoAutoCorrect,
                    onCycleTheme = ::cycleTheme
                )
            }
        }
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        composingBuffer.clear()
        lastAutoCorrectState.value = null
        refreshSuggestions()
    }

    override fun onFinishInput() {
        super.onFinishInput()
        composingBuffer.clear()
        lastAutoCorrectState.value = null
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleKeyAction(action: KeyAction) {
        val ic = currentInputConnection ?: return
        val settings = settingsState.value

        when (action) {
            is KeyAction.Character -> {
                val text = action.primary
                if (isWordBreakPunctuation(text)) {
                    commitComposingWithAutoCorrect(separator = text)
                } else if (isWordCharacter(text)) {
                    lastAutoCorrectState.value = null
                    composingBuffer.append(text)
                    ic.setComposingText(composingBuffer.toString(), 1)
                    refreshSuggestions()
                } else {
                    if (composingBuffer.isNotEmpty()) {
                        ic.finishComposingText()
                        previousWord = composingBuffer.toString()
                        composingBuffer.clear()
                    }
                    lastAutoCorrectState.value = null
                    ic.commitText(text, 1)
                    refreshSuggestions()
                }
            }
            is KeyAction.Zwnj -> {
                lastAutoCorrectState.value = null
                composingBuffer.append("\u200C")
                ic.setComposingText(composingBuffer.toString(), 1)
                refreshSuggestions()
            }
            is KeyAction.Space -> {
                commitComposingWithAutoCorrect(separator = " ")
            }
            is KeyAction.Backspace -> {
                val undoRecord = lastAutoCorrectState.value
                if (composingBuffer.isEmpty() && undoRecord != null) {
                    handleUndoAutoCorrect()
                    return
                }
                lastAutoCorrectState.value = null
                if (composingBuffer.isNotEmpty()) {
                    composingBuffer.deleteCharAt(composingBuffer.length - 1)
                    if (composingBuffer.isEmpty()) {
                        ic.commitText("", 1)
                    } else {
                        ic.setComposingText(composingBuffer.toString(), 1)
                    }
                } else {
                    ic.deleteSurroundingText(1, 0)
                }
                refreshSuggestions()
            }
            is KeyAction.Enter -> {
                if (composingBuffer.isNotEmpty()) {
                    commitComposingWithAutoCorrect(separator = "")
                }
                val actionId = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                    ?: EditorInfo.IME_ACTION_NONE
                val handled = when (actionId) {
                    EditorInfo.IME_ACTION_SEARCH,
                    EditorInfo.IME_ACTION_SEND,
                    EditorInfo.IME_ACTION_GO,
                    EditorInfo.IME_ACTION_DONE,
                    EditorInfo.IME_ACTION_NEXT -> ic.performEditorAction(actionId)
                    else -> false
                }
                if (!handled) {
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                }
            }
            is KeyAction.SwitchLanguage -> {
                if (composingBuffer.isNotEmpty()) {
                    ic.finishComposingText()
                    previousWord = composingBuffer.toString()
                    composingBuffer.clear()
                }
                val nextLang = settings.activeLanguage.toggle()
                serviceScope.launch { repository.setLanguage(nextLang) }
            }
            else -> Unit
        }
    }

    private fun commitComposingWithAutoCorrect(separator: String) {
        val ic = currentInputConnection ?: return
        val settings = settingsState.value

        if (composingBuffer.isEmpty()) {
            lastAutoCorrectState.value = null
            if (separator.isNotEmpty()) {
                ic.commitText(separator, 1)
            }
            refreshSuggestions()
            return
        }

        val rawWord = composingBuffer.toString()
        val (committedWord, record) = autoCorrectEngine.resolveCommitWord(
            currentWord = rawWord,
            previousWord = previousWord,
            language = settings.activeLanguage,
            autoCorrectEnabled = settings.autoCorrectEnabled,
            autoZwnjEnabled = settings.autoZwnjEnabled,
            personalEntries = dictionaryState.value
        )

        ic.commitText(committedWord + separator, 1)
        previousWord = committedWord
        lastSeparator = separator
        lastAutoCorrectState.value = record
        composingBuffer.clear()
        refreshSuggestions()
    }

    private fun handleSuggestionClick(suggestion: WordSuggestion) {
        val ic = currentInputConnection ?: return
        val word = suggestion.text
        if (composingBuffer.isNotEmpty()) {
            ic.commitText("$word ", 1)
            composingBuffer.clear()
        } else {
            ic.commitText("$word ", 1)
        }
        previousWord = word
        lastAutoCorrectState.value = null
        refreshSuggestions()
    }

    private fun handleUndoAutoCorrect() {
        val ic = currentInputConnection ?: return
        val record = lastAutoCorrectState.value ?: return
        val expectedLength = record.corrected.length + lastSeparator.length
        ic.deleteSurroundingText(expectedLength, 0)
        ic.commitText(record.original + lastSeparator, 1)
        previousWord = record.original
        lastAutoCorrectState.value = null
        refreshSuggestions()
    }

    private fun cycleTheme() {
        val all = ParnianKeyboardThemes.all
        val currentIdx = all.indexOfFirst { it.id == settingsState.value.themeId }.coerceAtLeast(0)
        val nextTheme = all[(currentIdx + 1) % all.size]
        serviceScope.launch { repository.setTheme(nextTheme.id) }
    }

    private fun refreshSuggestions() {
        val settings = settingsState.value
        val result = autoCorrectEngine.suggest(
            currentWord = composingBuffer.toString(),
            previousWord = previousWord,
            language = settings.activeLanguage,
            autoCorrectEnabled = settings.autoCorrectEnabled,
            autoZwnjEnabled = settings.autoZwnjEnabled,
            personalEntries = dictionaryState.value
        )
        suggestionsState.value = result.suggestions
    }

    private fun isWordBreakPunctuation(text: String): Boolean {
        return text in setOf(".", ",", "،", "!", "?", "؟", "؛", ":", ";")
    }

    private fun isWordCharacter(text: String): Boolean {
        if (text.length != 1) return false
        val ch = text[0]
        return ch.isLetter() || ch == '\u200C' || ch == '\'' || ch in '\u0600'..'\u06FF'
    }
}
