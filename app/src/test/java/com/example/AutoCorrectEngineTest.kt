package com.example

import com.example.keyboard.autocorrect.AutoCorrectEngine
import com.example.keyboard.model.KeyboardLanguage
import com.example.keyboard.model.PersonalDictionaryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoCorrectEngineTest {

    private val engine = AutoCorrectEngine()

    @Test
    fun correctsPersianCommonTypos() {
        val (resolved, record) = engine.resolveCommitWord(
            currentWord = "سلم",
            previousWord = "",
            language = KeyboardLanguage.PERSIAN,
            autoCorrectEnabled = true,
            autoZwnjEnabled = true,
            personalEntries = emptyList()
        )
        assertEquals("سلام", resolved)
        assertNotNull(record)
        assertEquals("سلم", record?.original)
    }

    @Test
    fun appliesSmartPersianZwnjToVerbsAndPlurals() {
        val (verb, _) = engine.resolveCommitWord(
            currentWord = "میخوام",
            previousWord = "",
            language = KeyboardLanguage.PERSIAN,
            autoCorrectEnabled = true,
            autoZwnjEnabled = true,
            personalEntries = emptyList()
        )
        assertEquals("می\u200Cخوام", verb)

        val (plural, _) = engine.resolveCommitWord(
            currentWord = "کتابها",
            previousWord = "",
            language = KeyboardLanguage.PERSIAN,
            autoCorrectEnabled = true,
            autoZwnjEnabled = true,
            personalEntries = emptyList()
        )
        assertEquals("کتاب\u200Cها", plural)
    }

    @Test
    fun correctsEnglishTyposAndPreservesCase() {
        val (resolved, _) = engine.resolveCommitWord(
            currentWord = "Helo",
            previousWord = "",
            language = KeyboardLanguage.ENGLISH,
            autoCorrectEnabled = true,
            autoZwnjEnabled = true,
            personalEntries = emptyList()
        )
        assertEquals("Hello", resolved)
    }

    @Test
    fun expandsPersonalDictionaryShortcuts() {
        val personal = listOf(PersonalDictionaryEntry(word = "سلام و درود فراوان", shortcut = "سدر"))
        val (resolved, _) = engine.resolveCommitWord(
            currentWord = "سدر",
            previousWord = "",
            language = KeyboardLanguage.PERSIAN,
            autoCorrectEnabled = true,
            autoZwnjEnabled = true,
            personalEntries = personal
        )
        assertEquals("سلام و درود فراوان", resolved)
    }

    @Test
    fun predictsNextPersianWordsAfterGreeting() {
        val result = engine.suggest(
            currentWord = "",
            previousWord = "سلام",
            language = KeyboardLanguage.PERSIAN,
            autoCorrectEnabled = true,
            autoZwnjEnabled = true,
            personalEntries = emptyList()
        )
        assertTrue(result.suggestions.any { it.text == "عزیزم" || it.text == "خوبی؟" })
    }
}
