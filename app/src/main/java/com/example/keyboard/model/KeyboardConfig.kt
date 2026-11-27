package com.example.keyboard.model

enum class KeyboardLanguage(val code: String, val displayName: String) {
    PERSIAN("fa", "فارسی"),
    ENGLISH("en", "English");

    fun toggle(): KeyboardLanguage = if (this == PERSIAN) ENGLISH else PERSIAN

    companion object {
        fun fromCode(code: String): KeyboardLanguage =
            entries.firstOrNull { it.code == code } ?: PERSIAN
    }
}

enum class KeyboardMode {
    LETTERS,
    SYMBOLS,
    SYMBOLS_EXTENDED,
    EMOJI
}

enum class ShiftState {
    OFF,
    ONCE,
    CAPS_LOCK
}

data class KeyboardSettings(
    val themeId: String = ParnianKeyboardThemes.PersianAzure.id,
    val autoCorrectEnabled: Boolean = true,
    val autoZwnjEnabled: Boolean = true,
    val showSuggestions: Boolean = true,
    val showNumberRow: Boolean = true,
    val keyPopupEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val keyHeightScale: Float = 1.0f,
    val keyRoundnessDp: Float = 10f,
    val activeLanguage: KeyboardLanguage = KeyboardLanguage.PERSIAN
)

data class PersonalDictionaryEntry(
    val word: String,
    val shortcut: String = ""
)
