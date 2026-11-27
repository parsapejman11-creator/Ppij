package com.example.keyboard.model

sealed class KeyAction {
    data class Character(val primary: String, val secondary: String? = null) : KeyAction()
    data object Backspace : KeyAction()
    data object Enter : KeyAction()
    data object Shift : KeyAction()
    data object Space : KeyAction()
    data object Zwnj : KeyAction()
    data object ToggleSymbols : KeyAction()
    data object ToggleExtendedSymbols : KeyAction()
    data object ToggleLetters : KeyAction()
    data object SwitchLanguage : KeyAction()
    data object ToggleEmoji : KeyAction()
}

data class KeySpec(
    val label: String,
    val action: KeyAction,
    val weight: Float = 1f,
    val subLabel: String? = null,
    val isModifier: Boolean = false,
    val isAction: Boolean = false
)

data class EmojiCategory(
    val id: String,
    val icon: String,
    val titleFa: String,
    val emojis: List<String>
)

object KeyboardLayoutData {

    val persianNumbers = listOf("۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹", "۰")
    val englishNumbers = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    fun letterRows(language: KeyboardLanguage, shiftState: ShiftState): List<List<KeySpec>> {
        return when (language) {
            KeyboardLanguage.PERSIAN -> persianLetterRows(shiftState != ShiftState.OFF)
            KeyboardLanguage.ENGLISH -> englishLetterRows(shiftState != ShiftState.OFF)
        }
    }

    private fun persianLetterRows(shifted: Boolean): List<List<KeySpec>> {
        val row1Chars = if (!shifted) {
            listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "چ")
        } else {
            listOf("ْ", "ٌ", "ٍ", "ً", "ُ", "ِ", "َ", "ّ", "]", "[", "}", "{")
        }

        val row2Chars = if (!shifted) {
            listOf("ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک", "گ")
        } else {
            listOf("ؤ", "ئ", "ي", "إ", "أ", "آ", "ة", "»", "«", ":", "؛")
        }

        val row3Chars = if (!shifted) {
            listOf("ظ", "ط", "ژ", "ز", "ر", "ذ", "د", "پ", "و")
        } else {
            listOf("ك", "ٓ", "ژ", "ٰ", "‌", "ٔ", "ء", "؟", "!")
        }

        val row1 = row1Chars.map { ch ->
            KeySpec(label = ch, action = KeyAction.Character(ch), weight = 1f)
        }

        val row2 = row2Chars.map { ch ->
            KeySpec(label = ch, action = KeyAction.Character(ch), weight = 1f)
        }

        val row3 = buildList {
            add(KeySpec(label = if (shifted) "آ" else "⇧", action = KeyAction.Shift, weight = 1.35f, isModifier = true))
            row3Chars.forEach { ch ->
                add(KeySpec(label = ch, action = KeyAction.Character(ch), weight = 1f))
            }
            add(KeySpec(label = "⌫", action = KeyAction.Backspace, weight = 1.45f, isModifier = true))
        }

        val row4 = listOf(
            KeySpec(label = "۱۲۳", action = KeyAction.ToggleSymbols, weight = 1.45f, isModifier = true),
            KeySpec(label = "🌐", action = KeyAction.SwitchLanguage, weight = 1.05f, isModifier = true),
            KeySpec(label = "😊", action = KeyAction.ToggleEmoji, weight = 1.0f, isModifier = true),
            KeySpec(label = "،", action = KeyAction.Character("،"), weight = 0.9f),
            KeySpec(label = "فارسی", action = KeyAction.Space, weight = 3.2f),
            KeySpec(label = "‌", subLabel = "نیم", action = KeyAction.Zwnj, weight = 1.15f, isModifier = true),
            KeySpec(label = ".", action = KeyAction.Character("."), weight = 0.9f),
            KeySpec(label = "↵", action = KeyAction.Enter, weight = 1.55f, isAction = true)
        )

        return listOf(row1, row2, row3, row4)
    }

    private fun englishLetterRows(shifted: Boolean): List<List<KeySpec>> {
        val r1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
        val r2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
        val r3 = listOf("z", "x", "c", "v", "b", "n", "m")

        fun String.cased() = if (shifted) uppercase() else this

        val row1 = r1.map { ch ->
            val v = ch.cased()
            KeySpec(label = v, action = KeyAction.Character(v), weight = 1f)
        }

        val row2 = r2.map { ch ->
            val v = ch.cased()
            KeySpec(label = v, action = KeyAction.Character(v), weight = 1f)
        }

        val row3 = buildList {
            add(KeySpec(label = "⇧", action = KeyAction.Shift, weight = 1.45f, isModifier = true))
            r3.forEach { ch ->
                val v = ch.cased()
                add(KeySpec(label = v, action = KeyAction.Character(v), weight = 1f))
            }
            add(KeySpec(label = "⌫", action = KeyAction.Backspace, weight = 1.45f, isModifier = true))
        }

        val row4 = listOf(
            KeySpec(label = "?123", action = KeyAction.ToggleSymbols, weight = 1.45f, isModifier = true),
            KeySpec(label = "🌐", action = KeyAction.SwitchLanguage, weight = 1.05f, isModifier = true),
            KeySpec(label = "😊", action = KeyAction.ToggleEmoji, weight = 1.0f, isModifier = true),
            KeySpec(label = ",", action = KeyAction.Character(","), weight = 0.95f),
            KeySpec(label = "English", action = KeyAction.Space, weight = 3.8f),
            KeySpec(label = ".", action = KeyAction.Character("."), weight = 0.95f),
            KeySpec(label = "↵", action = KeyAction.Enter, weight = 1.6f, isAction = true)
        )

        return listOf(row1, row2, row3, row4)
    }

    fun symbolRows(language: KeyboardLanguage, extended: Boolean): List<List<KeySpec>> {
        val nums = if (language == KeyboardLanguage.PERSIAN && !extended) persianNumbers else englishNumbers
        val row1 = if (!extended) {
            nums.map { KeySpec(label = it, action = KeyAction.Character(it)) }
        } else {
            listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ").map {
                KeySpec(label = it, action = KeyAction.Character(it))
            }
        }

        val row2Chars = if (!extended) {
            listOf("@", "#", "﷼", "%", "&", "-", "+", "(", ")", "/")
        } else {
            listOf("€", "$", "£", "¥", "^", "°", "=", "{", "}", "\\")
        }
        val row2 = row2Chars.map { KeySpec(label = it, action = KeyAction.Character(it)) }

        val row3Chars = if (!extended) {
            if (language == KeyboardLanguage.PERSIAN) {
                listOf("*", "\"", "'", ":", "؛", "!", "؟")
            } else {
                listOf("*", "\"", "'", ":", ";", "!", "?")
            }
        } else {
            listOf("«", "»", "[", "]", "<", ">", "_")
        }

        val row3 = buildList {
            add(
                KeySpec(
                    label = if (extended) "۱۲۳" else "=\\<",
                    action = if (extended) KeyAction.ToggleSymbols else KeyAction.ToggleExtendedSymbols,
                    weight = 1.45f,
                    isModifier = true
                )
            )
            row3Chars.forEach { add(KeySpec(label = it, action = KeyAction.Character(it))) }
            add(KeySpec(label = "⌫", action = KeyAction.Backspace, weight = 1.45f, isModifier = true))
        }

        val row4 = listOf(
            KeySpec(
                label = if (language == KeyboardLanguage.PERSIAN) "اب‌ج" else "ABC",
                action = KeyAction.ToggleLetters,
                weight = 1.5f,
                isModifier = true
            ),
            KeySpec(label = "🌐", action = KeyAction.SwitchLanguage, weight = 1.05f, isModifier = true),
            KeySpec(label = "😊", action = KeyAction.ToggleEmoji, weight = 1.0f, isModifier = true),
            KeySpec(
                label = if (language == KeyboardLanguage.PERSIAN) "،" else ",",
                action = KeyAction.Character(if (language == KeyboardLanguage.PERSIAN) "،" else ","),
                weight = 0.9f
            ),
            KeySpec(
                label = language.displayName,
                action = KeyAction.Space,
                weight = 3.5f
            ),
            KeySpec(label = ".", action = KeyAction.Character("."), weight = 0.9f),
            KeySpec(label = "↵", action = KeyAction.Enter, weight = 1.55f, isAction = true)
        )

        return listOf(row1, row2, row3, row4)
    }

    val emojiCategories: List<EmojiCategory> = listOf(
        EmojiCategory(
            id = "smileys",
            icon = "😊",
            titleFa = "لبخند",
            emojis = listOf(
                "😀", "😃", "😄", "😁", "😆", "🥹", "😂", "🤣",
                "😊", "😇", "🙂", "😉", "😌", "😍", "🥰", "😘",
                "😋", "😛", "😜", "🤪", "🤨", "🧐", "🤓", "😎",
                "🤩", "🥳", "😏", "😒", "😞", "😔", "😟", "😢",
                "😭", "😤", "😠", "🤯", "😳", "🥺", "🤗", "🤔"
            )
        ),
        EmojiCategory(
            id = "hearts",
            icon = "❤️",
            titleFa = "عشق",
            emojis = listOf(
                "❤️", "🩷", "🧡", "💛", "💚", "🩵", "💙", "💜",
                "🖤", "🤍", "🤎", "💔", "❤️‍🔥", "💕", "💞", "💓",
                "💗", "💖", "💘", "💝", "✨", "⭐", "🌟", "💫",
                "🔥", "🎉", "🎊", "🎈", "🎁", "💐", "🌹", "🌷"
            )
        ),
        EmojiCategory(
            id = "hands",
            icon = "🙏",
            titleFa = "دست‌ها",
            emojis = listOf(
                "👍", "👎", "👏", "🙌", "🫶", "🤝", "🙏", "✌️",
                "🤞", "🤟", "🤘", "👌", "🤌", "🤏", "👈", "👉",
                "👆", "👇", "✋", "🤚", "👋", "💪", "✍️", "💅"
            )
        ),
        EmojiCategory(
            id = "nature",
            icon = "🌿",
            titleFa = "طبیعت",
            emojis = listOf(
                "🌸", "🌺", "🌻", "🌼", "🌿", "🍀", "🍁", "🍂",
                "🌲", "🌴", "🌵", "☀️", "🌤️", "🌙", "⭐", "🌈",
                "☁️", "🌧️", "❄️", "🌊", "🦋", "🐝", "🕊️", "🐈"
            )
        ),
        EmojiCategory(
            id = "food",
            icon = "☕",
            titleFa = "خوراکی",
            emojis = listOf(
                "☕", "🍵", "🧃", "🥤", "🍉", "🍓", "🍒", "🍑",
                "🍎", "🍊", "🍋", "🍌", "🍇", "🥐", "🍕", "🍔",
                "🍟", "🌮", "🍣", "🍰", "🧁", "🍩", "🍪", "🍫"
            )
        ),
        EmojiCategory(
            id = "objects",
            icon = "⌨️",
            titleFa = "اشیا",
            emojis = listOf(
                "⌨️", "📱", "💻", "⌚", "🎧", "📷", "🎨", "📚",
                "✏️", "📌", "🔑", "💡", "⏰", "✈️", "🚗", "🏠",
                "⚽", "🏀", "🎮", "🎵", "🎸", "🏆", "💎", "🚀"
            )
        )
    )
}
