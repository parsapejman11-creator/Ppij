package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.keyboard.model.KeyboardLanguage
import com.example.keyboard.model.KeyboardSettings
import com.example.keyboard.model.ParnianKeyboardThemes
import com.example.keyboard.model.PersonalDictionaryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.parnianDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "parnian_keyboard_prefs"
)

class KeyboardPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val AUTO_CORRECT = booleanPreferencesKey("auto_correct_enabled")
        val AUTO_ZWNJ = booleanPreferencesKey("auto_zwnj_enabled")
        val SHOW_SUGGESTIONS = booleanPreferencesKey("show_suggestions")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val KEY_POPUP = booleanPreferencesKey("key_popup_enabled")
        val HAPTIC = booleanPreferencesKey("haptic_enabled")
        val KEY_HEIGHT_SCALE = floatPreferencesKey("key_height_scale")
        val KEY_ROUNDNESS_DP = floatPreferencesKey("key_roundness_dp")
        val LANGUAGE = stringPreferencesKey("active_language")
        val PERSONAL_DICT = stringPreferencesKey("personal_dictionary_v1")
    }

    val settingsFlow: Flow<KeyboardSettings> = context.parnianDataStore.data.map { prefs ->
        KeyboardSettings(
            themeId = prefs[Keys.THEME_ID] ?: ParnianKeyboardThemes.PersianAzure.id,
            autoCorrectEnabled = prefs[Keys.AUTO_CORRECT] ?: true,
            autoZwnjEnabled = prefs[Keys.AUTO_ZWNJ] ?: true,
            showSuggestions = prefs[Keys.SHOW_SUGGESTIONS] ?: true,
            showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: true,
            keyPopupEnabled = prefs[Keys.KEY_POPUP] ?: true,
            hapticEnabled = prefs[Keys.HAPTIC] ?: true,
            keyHeightScale = (prefs[Keys.KEY_HEIGHT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            keyRoundnessDp = (prefs[Keys.KEY_ROUNDNESS_DP] ?: 10f).coerceIn(4f, 18f),
            activeLanguage = KeyboardLanguage.fromCode(prefs[Keys.LANGUAGE] ?: KeyboardLanguage.PERSIAN.code)
        )
    }

    val personalDictionaryFlow: Flow<List<PersonalDictionaryEntry>> =
        context.parnianDataStore.data.map { prefs ->
            decodeDictionary(prefs[Keys.PERSONAL_DICT].orEmpty())
        }

    suspend fun setTheme(themeId: String) {
        context.parnianDataStore.edit { it[Keys.THEME_ID] = themeId }
    }

    suspend fun setAutoCorrect(enabled: Boolean) {
        context.parnianDataStore.edit { it[Keys.AUTO_CORRECT] = enabled }
    }

    suspend fun setAutoZwnj(enabled: Boolean) {
        context.parnianDataStore.edit { it[Keys.AUTO_ZWNJ] = enabled }
    }

    suspend fun setShowSuggestions(enabled: Boolean) {
        context.parnianDataStore.edit { it[Keys.SHOW_SUGGESTIONS] = enabled }
    }

    suspend fun setShowNumberRow(enabled: Boolean) {
        context.parnianDataStore.edit { it[Keys.SHOW_NUMBER_ROW] = enabled }
    }

    suspend fun setKeyPopup(enabled: Boolean) {
        context.parnianDataStore.edit { it[Keys.KEY_POPUP] = enabled }
    }

    suspend fun setHaptic(enabled: Boolean) {
        context.parnianDataStore.edit { it[Keys.HAPTIC] = enabled }
    }

    suspend fun setKeyHeightScale(scale: Float) {
        context.parnianDataStore.edit { it[Keys.KEY_HEIGHT_SCALE] = scale.coerceIn(0.85f, 1.25f) }
    }

    suspend fun setKeyRoundnessDp(roundness: Float) {
        context.parnianDataStore.edit { it[Keys.KEY_ROUNDNESS_DP] = roundness.coerceIn(4f, 18f) }
    }

    suspend fun setLanguage(language: KeyboardLanguage) {
        context.parnianDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun addDictionaryEntry(word: String, shortcut: String) {
        val cleanWord = word.trim().replace("|", "").replace("\n", "")
        val cleanShortcut = shortcut.trim().replace("|", "").replace("\n", "")
        if (cleanWord.isEmpty()) return

        context.parnianDataStore.edit { prefs ->
            val current = decodeDictionary(prefs[Keys.PERSONAL_DICT].orEmpty()).toMutableList()
            current.removeAll { it.word.equals(cleanWord, ignoreCase = true) }
            current.add(0, PersonalDictionaryEntry(word = cleanWord, shortcut = cleanShortcut))
            prefs[Keys.PERSONAL_DICT] = encodeDictionary(current)
        }
    }

    suspend fun removeDictionaryEntry(word: String) {
        context.parnianDataStore.edit { prefs ->
            val current = decodeDictionary(prefs[Keys.PERSONAL_DICT].orEmpty())
                .filterNot { it.word == word }
            prefs[Keys.PERSONAL_DICT] = encodeDictionary(current)
        }
    }

    private fun encodeDictionary(entries: List<PersonalDictionaryEntry>): String {
        return entries.joinToString("\n") { "${it.word}|${it.shortcut}" }
    }

    private fun decodeDictionary(raw: String): List<PersonalDictionaryEntry> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|")
                val word = parts.getOrNull(0)?.trim().orEmpty()
                if (word.isEmpty()) null
                else PersonalDictionaryEntry(word = word, shortcut = parts.getOrNull(1)?.trim().orEmpty())
            }
            .toList()
    }

    companion object {
        @Volatile
        private var instance: KeyboardPreferencesRepository? = null

        fun getInstance(context: Context): KeyboardPreferencesRepository {
            return instance ?: synchronized(this) {
                instance ?: KeyboardPreferencesRepository(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
