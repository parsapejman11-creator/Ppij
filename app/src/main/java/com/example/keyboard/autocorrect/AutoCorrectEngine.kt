package com.example.keyboard.autocorrect

import com.example.keyboard.model.KeyboardLanguage
import com.example.keyboard.model.PersonalDictionaryEntry
import kotlin.math.abs
import kotlin.math.min

data class WordSuggestion(
    val text: String,
    val isAutoCorrect: Boolean = false,
    val isZwnjFix: Boolean = false
)

data class SuggestionResult(
    val suggestions: List<WordSuggestion>,
    val autoCorrectTarget: String?
)

data class AutoCorrectRecord(
    val original: String,
    val corrected: String
)

class AutoCorrectEngine {

    private val zwnj = "\u200C"
    private val nonJoiningPersianChars = setOf('ا', 'آ', 'أ', 'إ', 'د', 'ذ', 'ر', 'ز', 'ژ', 'و', 'ؤ', '\u200C')

    fun suggest(
        currentWord: String,
        previousWord: String,
        language: KeyboardLanguage,
        autoCorrectEnabled: Boolean,
        autoZwnjEnabled: Boolean,
        personalEntries: List<PersonalDictionaryEntry>
    ): SuggestionResult {
        val raw = currentWord.trim()
        if (raw.isEmpty()) {
            val nextWords = predictNextWords(previousWord.trim(), language)
            return SuggestionResult(
                suggestions = nextWords.map { WordSuggestion(it, isAutoCorrect = false) },
                autoCorrectTarget = null
            )
        }

        val normalized = normalizePersianChars(raw)
        val lower = normalized.lowercase()

        // 1. Personal dictionary exact shortcut match
        val shortcutMatch = personalEntries.firstOrNull {
            it.shortcut.isNotBlank() && normalizePersianChars(it.shortcut).equals(normalized, ignoreCase = true)
        }
        if (shortcutMatch != null) {
            return SuggestionResult(
                suggestions = listOf(
                    WordSuggestion(shortcutMatch.word, isAutoCorrect = autoCorrectEnabled),
                    WordSuggestion(raw, isAutoCorrect = false)
                ),
                autoCorrectTarget = if (autoCorrectEnabled) shortcutMatch.word else null
            )
        }

        val isPersianInput = language == KeyboardLanguage.PERSIAN || containsPersian(normalized)
        val personalWords = personalEntries.map { it.word }

        // 2. Smart Persian ZWNJ (نیم‌فاصله) detection
        if (isPersianInput && autoZwnjEnabled) {
            val zwnjFixed = applyPersianZwnj(normalized)
            if (zwnjFixed != null && zwnjFixed != raw) {
                val extras = findPrefixMatches(zwnjFixed, persianDictionary + personalWords, limit = 2)
                    .filter { it != zwnjFixed && it != raw }
                val list = buildList {
                    add(WordSuggestion(zwnjFixed, isAutoCorrect = autoCorrectEnabled, isZwnjFix = true))
                    add(WordSuggestion(raw, isAutoCorrect = false))
                    extras.forEach { add(WordSuggestion(it, isAutoCorrect = false)) }
                }.take(4)
                return SuggestionResult(
                    suggestions = list,
                    autoCorrectTarget = if (autoCorrectEnabled) zwnjFixed else null
                )
            }
        }

        // 3. Direct curated typo map (instant high-confidence correction)
        val typoMap = if (isPersianInput) persianTypoMap else englishTypoMap
        val directCorrection = typoMap[lower]
        if (directCorrection != null) {
            val casedCorrection = preserveEnglishCase(raw, directCorrection, isPersianInput)
            val related = findPrefixMatches(
                casedCorrection,
                if (isPersianInput) persianDictionary else englishDictionary,
                limit = 2
            ).filter { it != casedCorrection && it != raw }

            val list = buildList {
                add(WordSuggestion(casedCorrection, isAutoCorrect = autoCorrectEnabled))
                add(WordSuggestion(raw, isAutoCorrect = false))
                related.forEach { add(WordSuggestion(it, isAutoCorrect = false)) }
            }.take(4)

            return SuggestionResult(
                suggestions = list,
                autoCorrectTarget = if (autoCorrectEnabled) casedCorrection else null
            )
        }

        val dict = if (isPersianInput) {
            personalWords + persianDictionary
        } else {
            personalWords + englishDictionary
        }

        // 4. Repeated character collapse (e.g., سلاااام -> سلام, helllo -> hello)
        val collapsed = collapseRepeatedChars(normalized)
        if (collapsed != normalized) {
            val match = dict.firstOrNull { it.equals(collapsed, ignoreCase = !isPersianInput) }
            if (match != null) {
                val cased = preserveEnglishCase(raw, match, isPersianInput)
                return SuggestionResult(
                    suggestions = listOf(
                        WordSuggestion(cased, isAutoCorrect = autoCorrectEnabled),
                        WordSuggestion(raw, isAutoCorrect = false)
                    ),
                    autoCorrectTarget = if (autoCorrectEnabled) cased else null
                )
            }
        }

        // 5. Check exact dictionary membership (already valid word -> show prefix completions)
        val exactMatch = dict.firstOrNull { it.equals(normalized, ignoreCase = !isPersianInput) }
        val prefixMatches = findPrefixMatches(normalized, dict, limit = 4)
            .filter { !it.equals(normalized, ignoreCase = !isPersianInput) }

        if (exactMatch != null) {
            // If raw had Arabic yeh/kaf, still gently correct to standard Persian
            val needsCharNormalization = isPersianInput && exactMatch != raw
            val list = buildList {
                add(WordSuggestion(exactMatch, isAutoCorrect = needsCharNormalization && autoCorrectEnabled))
                prefixMatches.take(3).forEach { add(WordSuggestion(it, isAutoCorrect = false)) }
            }
            return SuggestionResult(
                suggestions = list,
                autoCorrectTarget = if (needsCharNormalization && autoCorrectEnabled) exactMatch else null
            )
        }

        // 6. Fuzzy Damerau-Levenshtein matching for typos (length >= 2)
        val fuzzyMatches = if (normalized.length >= 2) {
            findFuzzyMatches(normalized, dict, isPersianInput, limit = 3)
        } else {
            emptyList()
        }

        val bestFuzzy = fuzzyMatches.firstOrNull()
        val shouldAutoCorrect = autoCorrectEnabled && bestFuzzy != null &&
            (bestFuzzy.distance == 1 || (normalized.length >= 5 && bestFuzzy.distance <= 2)) &&
            prefixMatches.isEmpty()

        val suggestions = buildList {
            if (shouldAutoCorrect && bestFuzzy != null) {
                val cased = preserveEnglishCase(raw, bestFuzzy.word, isPersianInput)
                add(WordSuggestion(cased, isAutoCorrect = true))
                add(WordSuggestion(raw, isAutoCorrect = false))
                fuzzyMatches.drop(1).forEach {
                    add(WordSuggestion(preserveEnglishCase(raw, it.word, isPersianInput), isAutoCorrect = false))
                }
            } else {
                prefixMatches.take(2).forEach {
                    add(WordSuggestion(preserveEnglishCase(raw, it, isPersianInput), isAutoCorrect = false))
                }
                fuzzyMatches.forEach { candidate ->
                    val cased = preserveEnglishCase(raw, candidate.word, isPersianInput)
                    if (none { it.text.equals(cased, ignoreCase = !isPersianInput) }) {
                        val markAuto = autoCorrectEnabled && isEmpty() && candidate.distance == 1 && normalized.length >= 3
                        add(WordSuggestion(cased, isAutoCorrect = markAuto))
                    }
                }
                if (none { it.text == raw }) {
                    add(WordSuggestion(raw, isAutoCorrect = false))
                }
            }
        }.distinctBy { it.text }.take(4)

        val autoTarget = suggestions.firstOrNull { it.isAutoCorrect }?.text
        return SuggestionResult(suggestions = suggestions, autoCorrectTarget = autoTarget)
    }

    fun resolveCommitWord(
        currentWord: String,
        previousWord: String,
        language: KeyboardLanguage,
        autoCorrectEnabled: Boolean,
        autoZwnjEnabled: Boolean,
        personalEntries: List<PersonalDictionaryEntry>
    ): Pair<String, AutoCorrectRecord?> {
        if (currentWord.isBlank()) return currentWord to null
        val result = suggest(
            currentWord = currentWord,
            previousWord = previousWord,
            language = language,
            autoCorrectEnabled = autoCorrectEnabled,
            autoZwnjEnabled = autoZwnjEnabled,
            personalEntries = personalEntries
        )
        val target = result.autoCorrectTarget
        return if (target != null && target != currentWord) {
            target to AutoCorrectRecord(original = currentWord, corrected = target)
        } else {
            currentWord to null
        }
    }

    private fun applyPersianZwnj(word: String): String? {
        if (word.contains(zwnj) || word.length < 4) return null

        // Direct ZWNJ common verb/compound table
        persianZwnjDirectMap[word]?.let { return it }

        // Prefix: نمی + verb stem
        if (word.startsWith("نمی") && word.length >= 5) {
            val stem = word.removePrefix("نمی")
            if (persianVerbStems.any { stem.startsWith(it) }) {
                return "نمی$zwnj$stem"
            }
        }

        // Prefix: می + verb stem
        if (word.startsWith("می") && word.length >= 4 && word !in persianMiExceptions) {
            val stem = word.removePrefix("می")
            if (persianVerbStems.any { stem.startsWith(it) }) {
                return "می$zwnj$stem"
            }
        }

        // Suffix: plural ها / های / هایم / هایت / هایش
        val pluralSuffixes = listOf("هایشان", "هایتان", "هایمان", "هایش", "هایت", "هایم", "هایی", "های", "ها")
        for (suffix in pluralSuffixes) {
            if (word.endsWith(suffix) && word.length > suffix.length + 1) {
                val base = word.removeSuffix(suffix)
                val lastChar = base.lastOrNull() ?: continue
                if (lastChar !in nonJoiningPersianChars && (base in persianPluralNouns || base in persianDictionary)) {
                    return "$base$zwnj$suffix"
                }
            }
        }

        return null
    }

    private fun predictNextWords(previousWord: String, language: KeyboardLanguage): List<String> {
        val norm = normalizePersianChars(previousWord).lowercase()
        if (norm.isEmpty()) {
            return if (language == KeyboardLanguage.PERSIAN) {
                listOf("سلام", "خوبی؟", "ممنونم", "امروز")
            } else {
                listOf("Hello", "Thanks", "How", "Good")
            }
        }

        val isPersian = language == KeyboardLanguage.PERSIAN || containsPersian(norm)
        val map = if (isPersian) persianBigrams else englishBigrams
        return map[norm] ?: if (isPersian) {
            listOf("و", "که", "به", "از")
        } else {
            listOf("the", "to", "and", "is")
        }
    }

    private fun normalizePersianChars(input: String): String {
        return input
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('ة', 'ه')
            .replace('ى', 'ی')
    }

    private fun containsPersian(text: String): Boolean {
        return text.any { ch -> ch in '\u0600'..'\u06FF' }
    }

    private fun collapseRepeatedChars(word: String): String {
        if (word.length < 3) return word
        val sb = StringBuilder()
        var runCount = 0
        var prev = '\u0000'
        for (ch in word) {
            if (ch == prev) {
                runCount++
                if (runCount < 2) sb.append(ch)
            } else {
                prev = ch
                runCount = 1
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun preserveEnglishCase(original: String, candidate: String, isPersian: Boolean): String {
        if (isPersian || original.isEmpty()) return candidate
        return when {
            original.all { it.isUpperCase() } && original.length > 1 -> candidate.uppercase()
            original.first().isUpperCase() -> candidate.replaceFirstChar { it.uppercase() }
            else -> candidate
        }
    }

    private fun findPrefixMatches(query: String, dictionary: List<String>, limit: Int): List<String> {
        val results = mutableListOf<String>()
        for (word in dictionary) {
            if (word.startsWith(query, ignoreCase = true) && !word.equals(query, ignoreCase = true)) {
                results.add(word)
                if (results.size >= limit) break
            }
        }
        return results
    }

    private data class ScoredCandidate(val word: String, val distance: Int, val rank: Int)

    private fun findFuzzyMatches(
        query: String,
        dictionary: List<String>,
        isPersian: Boolean,
        limit: Int
    ): List<ScoredCandidate> {
        val maxDist = if (query.length <= 4) 1 else 2
        val qLower = query.lowercase()
        val matches = mutableListOf<ScoredCandidate>()

        dictionary.forEachIndexed { index, candidate ->
            if (abs(candidate.length - query.length) > maxDist) return@forEachIndexed
            val cLower = candidate.lowercase()
            if (cLower == qLower) return@forEachIndexed
            val dist = damerauLevenshtein(qLower, cLower, maxDist)
            if (dist <= maxDist) {
                // Prefer candidates that share the first character
                val firstCharPenalty = if (cLower.firstOrNull() == qLower.firstOrNull()) 0 else 150
                matches.add(ScoredCandidate(candidate, dist, index + firstCharPenalty))
            }
        }

        return matches
            .sortedWith(compareBy<ScoredCandidate> { it.distance }.thenBy { it.rank })
            .distinctBy { if (isPersian) it.word else it.word.lowercase() }
            .take(limit)
    }

    private fun damerauLevenshtein(a: String, b: String, maxAllowed: Int): Int {
        val lenA = a.length
        val lenB = b.length
        if (abs(lenA - lenB) > maxAllowed) return maxAllowed + 1

        val dp = Array(lenA + 1) { IntArray(lenB + 1) }
        for (i in 0..lenA) dp[i][0] = i
        for (j in 0..lenB) dp[0][j] = j

        for (i in 1..lenA) {
            var rowMin = Int.MAX_VALUE
            for (j in 1..lenB) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = best
                if (best < rowMin) rowMin = best
            }
            if (rowMin > maxAllowed) return maxAllowed + 1
        }
        return dp[lenA][lenB]
    }

    companion object {
        val sampleCorrectionsShowcase = listOf(
            "سلم" to "سلام",
            "چطری" to "چطوری",
            "میخوام" to "می‌خوام",
            "میتونم" to "می‌تونم",
            "کتابها" to "کتاب‌ها",
            "خدافظ" to "خداحافظ",
            "برنمه" to "برنامه",
            "keybaord" to "keyboard",
            "teh" to "the",
            "definately" to "definitely"
        )

        private val persianMiExceptions = setOf(
            "میز", "میوه", "میان", "میلاد", "میدان", "میزان", "میراث", "مهمان", "میهمان", "میلیون", "میلیارد", "میل"
        )

        private val persianVerbStems = listOf(
            "خوام", "خوای", "خواد", "خوایم", "خواین", "خوان", "خواهم", "خواهی", "خواهد", "خواهیم", "خواهند",
            "کنم", "کنی", "کنه", "کنیم", "کنید", "کنن", "کند", "کنند",
            "تونم", "تونی", "تونه", "تونیم", "تونید", "تونن", "توانم", "توانی", "تواند", "توانیم", "توانند",
            "دونم", "دونی", "دونه", "دونیم", "دونید", "دونن", "دانم", "دانی", "داند", "دانیم", "دانند",
            "رم", "ری", "ره", "ریم", "رید", "رن", "روم", "روی", "رود", "رویم", "روند",
            "بینم", "بینی", "بینه", "بینیم", "بینید", "بینن", "بیند", "بینند",
            "گم", "گی", "گه", "گیم", "گید", "گن", "گویم", "گویی", "گوید", "گوییم", "گویند",
            "شه", "شم", "شی", "شیم", "شید", "شن", "شود", "شوم", "شوی", "شویم", "شوند",
            "دم", "دی", "ده", "دیم", "دید", "دن", "دهم", "دهی", "دهد", "دهیم", "دهند",
            "خورم", "خوری", "خوره", "خوریم", "خورید", "خورن", "خورد",
            "گیرم", "گیری", "گیره", "گیریم", "گیرید", "گیرن", "گیرد",
            "نویسم", "نویسی", "نویسه", "نویسیم", "نویسید", "نویسن", "نویسد",
            "خونم", "خونی", "خونه", "خونیم", "خونید", "خونن", "خوانم", "خواند",
            "برم", "بری", "بره", "بریم", "برید", "برن", "برد",
            "ذارم", "ذاری", "ذاره", "ذاریم", "ذارید", "ذارن", "گذارم", "گذارد",
            "شینم", "شینی", "شینه", "شینیم", "شینید", "نشینم",
            "سازم", "سازی", "سازه", "سازیم", "سازد",
            "فهمم", "فهمی", "فهمه", "فهمیم", "فهمد",
            "شناسم", "شناسی", "شناسه", "شناسیم", "شناسد",
            "مونم", "مونی", "مونه", "مونیم", "ماند",
            "آیم", "آید", "آییم", "آیند", "آم", "یاد", "یام", "یای", "یایم", "یاید", "یان",
            "فرستم", "فرستی", "فرسته", "فرستیم", "فرستد",
            "خواستم", "کردم", "رفتم", "گفتم", "دیدم", "دادم", "داشتم", "شدم"
        )

        private val persianZwnjDirectMap = mapOf(
            "میخوام" to "می‌خوام",
            "میخواهم" to "می‌خواهم",
            "نمیخوام" to "نمی‌خوام",
            "میکنم" to "می‌کنم",
            "نمیکنم" to "نمی‌کنم",
            "میتونم" to "می‌تونم",
            "نمیتونم" to "نمی‌تونم",
            "میدونم" to "می‌دونم",
            "نمیدونم" to "نمی‌دونم",
            "میشه" to "می‌شه",
            "نمیشه" to "نمی‌شه",
            "میرم" to "می‌رم",
            "میام" to "می‌آم",
            "میاد" to "می‌یاد",
            "میگم" to "می‌گم",
            "میگه" to "می‌گه",
            "میبینم" to "می‌بینم",
            "مینویسم" to "می‌نویسم",
            "کتابها" to "کتاب‌ها",
            "بچهها" to "بچه‌ها",
            "خانهها" to "خانه‌ها",
            "درختها" to "درخت‌ها",
            "دوستها" to "دوست‌ها",
            "کلمهها" to "کلمه‌ها",
            "تمها" to "تم‌ها",
            "برنامهها" to "برنامه‌ها",
            "عکسها" to "عکس‌ها",
            "فیلمها" to "فیلم‌ها",
            "کلیدها" to "کلیدها",
            "صبحبخیر" to "صبح‌بخیر",
            "شببخیر" to "شب‌بخیر",
            "خوشآمدید" to "خوش‌آمدید",
            "خواهشمیکنم" to "خواهش می‌کنم",
            "چطوری" to "چطوری"
        )

        private val persianPluralNouns = setOf(
            "کتاب", "بچه", "خانه", "درخت", "دوست", "کلمه", "تم", "برنامه", "عکس", "فیلم",
            "گوشی", "موبایل", "صفحه", "پیام", "نامه", "واژه", "رنگ", "نقشه", "جمله", "نکته",
            "فایل", "لینک", "سایت", "تلفن", "ماشین", "خیابان", "میدان", "باغ", "گل", "ستاره",
            "ابر", "کوه", "دریا", "پرنده", "ساعت", "روزنامه", "مجله", "دانشجو", "معلم", "همکار"
        )

        private val persianTypoMap = mapOf(
            "سلم" to "سلام",
            "سلان" to "سلام",
            "سلامم" to "سلام",
            "چطری" to "چطوری",
            "چطوریی" to "چطوری",
            "چتوری" to "چطوری",
            "خبی" to "خوبی",
            "خوبیی" to "خوبی",
            "خدافظ" to "خداحافظ",
            "خداحافض" to "خداحافظ",
            "ممنونن" to "ممنونم",
            "ممنن" to "ممنون",
            "ممنوم" to "ممنونم",
            "مرسیی" to "مرسی",
            "ببشخید" to "ببخشید",
            "ببخشد" to "ببخشید",
            "برنمه" to "برنامه",
            "برنامع" to "برنامه",
            "کیبرد" to "کیبورد",
            "کیبوردد" to "کیبورد",
            "دانشگه" to "دانشگاه",
            "انترنت" to "اینترنت",
            "مبایل" to "موبایل",
            "تلگرم" to "تلگرام",
            "وتساپ" to "واتساپ",
            "امرز" to "امروز",
            "دیرز" to "دیروز",
            "صب" to "صبح",
            "عزیرم" to "عزیزم",
            "عزیزمم" to "عزیزم",
            "تشکرر" to "تشکر",
            "خشگل" to "خوشگل",
            "خوشحال" to "خوشحال",
            "خشحال" to "خوشحال",
            "تهرن" to "تهران",
            "ایرنان" to "ایران",
            "اصفهانن" to "اصفهان",
            "شیرز" to "شیراز",
            "مشهذ" to "مشهد",
            "همش" to "همش",
            "هستن" to "هستم",
            "نسیت" to "نیست",
            "باشه" to "باشه",
            "بشه" to "باشه",
            "خاهش" to "خواهش",
            "لطفا" to "لطفاً",
            "حتما" to "حتماً",
            "واقعا" to "واقعاً",
            "فعلا" to "فعلاً",
            "قبلا" to "قبلاً",
            "بعدا" to "بعداً",
            "دقیقا" to "دقیقاً",
            "کاملا" to "کاملاً",
            "اصلا" to "اصلاً",
            "مثلا" to "مثلاً",
            "انشالله" to "انشاءالله",
            "انشالا" to "انشاءالله",
            "ماشالا" to "ماشاءالله",
            "چخبر" to "چه‌خبر",
            "چهخبر" to "چه‌خبر",
            "خسته" to "خسته",
            "خستع" to "خسته",
            "نباشید" to "نباشید",
            "نباشیذ" to "نباشید",
            "قربنت" to "قربانت",
            "فدات" to "فدات",
            "موفق" to "موفق",
            "موفغ" to "موفق",
            "پیشنهد" to "پیشنهاد",
            "تنظیمت" to "تنظیمات",
            "تصحیج" to "تصحیح",
            "خودکر" to "خودکار",
            "گرافکی" to "گرافیکی"
        )

        private val englishTypoMap = mapOf(
            "teh" to "the",
            "hte" to "the",
            "taht" to "that",
            "adn" to "and",
            "nad" to "and",
            "helo" to "hello",
            "hllo" to "hello",
            "wrold" to "world",
            "wrld" to "world",
            "thnaks" to "thanks",
            "thansk" to "thanks",
            "thx" to "thanks",
            "plz" to "please",
            "pls" to "please",
            "recieve" to "receive",
            "beleive" to "believe",
            "definately" to "definitely",
            "definitly" to "definitely",
            "becuase" to "because",
            "beacuse" to "because",
            "keybaord" to "keyboard",
            "keybord" to "keyboard",
            "persain" to "Persian",
            "farsi" to "Farsi",
            "tomorow" to "tomorrow",
            "tommorow" to "tomorrow",
            "freind" to "friend",
            "beautful" to "beautiful",
            "beutiful" to "beautiful",
            "wrok" to "work",
            "wrk" to "work",
            "msg" to "message",
            "mesage" to "message",
            "im" to "I'm",
            "dont" to "don't",
            "cant" to "can't",
            "wont" to "won't",
            "didnt" to "didn't",
            "doesnt" to "doesn't",
            "isnt" to "isn't",
            "youre" to "you're",
            "theyre" to "they're",
            "ive" to "I've",
            "id" to "I'd",
            "gonna" to "going to",
            "wanna" to "want to",
            "alot" to "a lot",
            "seperate" to "separate",
            "occured" to "occurred",
            "untill" to "until",
            "wich" to "which",
            "whcih" to "which",
            "thier" to "their",
            "wierd" to "weird",
            "awesoem" to "awesome",
            "awsome" to "awesome",
            "amzing" to "amazing",
            "grate" to "great",
            "godo" to "good",
            "mornign" to "morning",
            "evning" to "evening",
            "nigth" to "night",
            "sory" to "sorry",
            "srry" to "sorry",
            "probelm" to "problem",
            "sucess" to "success",
            "langauge" to "language",
            "thems" to "themes",
            "autocorect" to "autocorrect"
        )

        private val persianBigrams = mapOf(
            "سلام" to listOf("خوبی؟", "عزیزم", "وقت بخیر", "دوست من"),
            "صبح" to listOf("بخیر", "زیبا", "زود", "امروز"),
            "شب" to listOf("بخیر", "خوش", "آرام", "جمعه"),
            "وقت" to listOf("بخیر", "آزاد", "خوش", "کافی"),
            "خسته" to listOf("نباشید", "نباشی", "شدم", "هستم"),
            "ممنون" to listOf("عزیزم", "از لطفت", "هستم", "دوست عزیز"),
            "ممنونم" to listOf("از شما", "عزیزم", "خیلی لطف کردید", "واقعاً"),
            "خیلی" to listOf("خوب", "ممنون", "زیبا", "عالی"),
            "چطوری" to listOf("عزیزم؟", "خوبی؟", "چه‌خبر؟", "رفیق؟"),
            "می‌خوام" to listOf("برم", "بگم", "ببینم", "شروع کنم"),
            "می‌تونم" to listOf("کمک کنم", "بیام", "انجام بدم", "بپرسم"),
            "دوست" to listOf("دارم", "عزیز", "خوب", "من"),
            "کیبورد" to listOf("پرنیان", "فارسی", "هوشمند", "زیبا"),
            "امروز" to listOf("هوا", "قراره", "خیلی", "صبح"),
            "فردا" to listOf("صبح", "عصر", "می‌بینمت", "قرار"),
            "لطفاً" to listOf("صبر کنید", "بفرمایید", "ارسال کنید", "بررسی کنید"),
            "خواهش" to listOf("می‌کنم", "عزیزم", "قابل نداره", "خوشحالم")
        )

        private val englishBigrams = mapOf(
            "hello" to listOf("there", "friend", "everyone", "world"),
            "hi" to listOf("there", "everyone", "how", "friend"),
            "good" to listOf("morning", "evening", "night", "luck"),
            "thank" to listOf("you", "god", "goodness", "everyone"),
            "thanks" to listOf("so much", "a lot", "for", "everyone"),
            "how" to listOf("are", "is", "about", "many"),
            "are" to listOf("you", "we", "they", "there"),
            "see" to listOf("you", "soon", "tomorrow", "what"),
            "i'm" to listOf("doing", "here", "ready", "glad"),
            "let's" to listOf("go", "start", "meet", "try"),
            "nice" to listOf("to", "work", "job", "day")
        )

        private val persianDictionary = listOf(
            "سلام", "خوبی", "چطوری", "ممنون", "ممنونم", "مرسی", "سپاس", "سپاسگزارم", "تشکر",
            "خداحافظ", "ببخشید", "لطفاً", "خواهش", "عزیزم", "دوست", "رفیق", "همراه", "عشق",
            "صبح", "ظهر", "عصر", "شب", "امروز", "فردا", "دیروز", "امشب", "همیشه", "الان", "اکنون",
            "خیلی", "زیاد", "کم", "خوب", "عالی", "فوق‌العاده", "زیبا", "قشنگ", "خوشگل", "جالب",
            "کیبورد", "پرنیان", "فارسی", "انگلیسی", "تایپ", "تصحیح", "خودکار", "هوشمند", "نیم‌فاصله",
            "تم", "تم‌ها", "رنگ", "طراحی", "گرافیکی", "تنظیمات", "واژه‌نامه", "پیشنهاد", "ایموجی",
            "برنامه", "اپلیکیشن", "گوشی", "موبایل", "اندروید", "اینترنت", "پیام", "متن", "کلمه", "واژه",
            "جمله", "نوشتن", "خواندن", "فرستادن", "ارسال", "دریافت", "ذخیره", "حذف", "ویرایش", "کپی",
            "می‌خوام", "می‌خواهم", "نمی‌خوام", "می‌کنم", "نمی‌کنم", "می‌تونم", "نمی‌تونم",
            "می‌دونم", "نمی‌دونم", "می‌شه", "نمی‌شه", "می‌رم", "می‌روم", "می‌آم", "می‌یاد",
            "می‌گم", "می‌گه", "می‌بینم", "می‌نویسم", "می‌خونم", "می‌گیرم", "می‌دم", "می‌ذارم",
            "هستم", "هستی", "هست", "هستیم", "هستید", "هستند", "نیست", "نیستم", "بود", "بودم", "شد", "شدم",
            "دارم", "داری", "دارد", "داریم", "دارید", "دارند", "ندارم", "ندارد", "داشت", "داشتم",
            "باشه", "باش", "بله", "آره", "نه", "خیر", "حتماً", "واقعاً", "دقیقاً", "کاملاً", "اصلاً",
            "مثلاً", "فعلاً", "قبلاً", "بعداً", "احتمالاً", "طبیعتاً", "تقریباً", "خصوصاً", "عموماً",
            "چرا", "چطور", "چگونه", "کجا", "کی", "چه", "چی", "کدام", "چند", "چقدر", "چه‌خبر",
            "ایران", "تهران", "اصفهان", "شیراز", "مشهد", "تبریز", "رشت", "کرج", "یزد", "کیش",
            "دانشگاه", "مدرسه", "کلاس", "درس", "کتاب", "کتاب‌ها", "دفتر", "قلم", "آزمون", "پروژه",
            "کار", "شغل", "شرکت", "جلسه", "همکار", "مدیر", "مشتری", "قرارداد", "حقوق", "پاداش",
            "خانه", "خانه‌ها", "اتاق", "آشپزخانه", "حیاط", "باغ", "درخت", "درخت‌ها", "گل", "آسمان",
            "خورشید", "ماه", "ستاره", "باران", "برف", "آفتاب", "هوا", "بهار", "تابستان", "پاییز", "زمستان",
            "غذا", "ناهار", "شام", "صبحانه", "چای", "قهوه", "آب", "میوه", "شیرینی", "کیک", "رستوران",
            "کافه", "سفر", "مسافرت", "پرواز", "هواپیما", "قطار", "ماشین", "جاده", "خیابان", "میدان",
            "خوشحال", "ناراحت", "خسته", "نباشید", "موفق", "موفقیت", "سلامتی", "تندرستی", "شادی", "آرامش",
            "امید", "آرزو", "رویا", "تلاش", "هدف", "آینده", "گذشته", "خاطره", "لحظه", "زمان", "ساعت",
            "دقیقه", "ثانیه", "هفته", "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه",
            "عکس", "عکس‌ها", "فیلم", "فیلم‌ها", "موسیقی", "آهنگ", "صدا", "تصویر", "ویدیو", "پست",
            "کانال", "گروه", "چت", "تماس", "شماره", "آدرس", "ایمیل", "رمز", "حساب", "کاربری",
            "خرید", "فروش", "قیمت", "تومان", "ریال", "تخفیف", "سفارش", "ارسال", "بسته", "بانک",
            "ورزش", "فوتبال", "شنا", "کوهنوردی", "دویدن", "سلامت", "پزشک", "دارو", "بیمارستان",
            "پدر", "مادر", "برادر", "خواهر", "فرزند", "بچه", "بچه‌ها", "خانواده", "فامیل", "مهمان",
            "قربانت", "فدات", "زنده", "باشید", "درود", "ارادت", "مخلصم", "چاکرم", "خوش‌آمدید",
            "صبح‌بخیر", "شب‌بخیر", "تولدت", "مبارک", "عید", "نوروز", "یلدا", "جشن", "هدیه",
            "لذت", "تجربه", "کیفیت", "سرعت", "دقت", "امنیت", "حریم", "خصوصی", "رایگان", "جدید",
            "قدیمی", "بزرگ", "کوچک", "سریع", "آسان", "ساده", "حرفه‌ای", "مدرن", "کلاسیک", "تاریک", "روشن"
        )

        private val englishDictionary = listOf(
            "the", "be", "to", "of", "and", "a", "in", "that", "have", "I", "it", "for", "not", "on",
            "with", "he", "as", "you", "do", "at", "this", "but", "his", "by", "from", "they", "we",
            "say", "her", "she", "or", "an", "will", "my", "one", "all", "would", "there", "their",
            "what", "so", "up", "out", "if", "about", "who", "get", "which", "go", "me", "when",
            "make", "can", "like", "time", "no", "just", "him", "know", "take", "people", "into",
            "year", "your", "good", "some", "could", "them", "see", "other", "than", "then", "now",
            "look", "only", "come", "its", "over", "think", "also", "back", "after", "use", "two",
            "how", "our", "work", "first", "well", "way", "even", "new", "want", "because", "any",
            "these", "give", "day", "most", "us", "hello", "world", "thanks", "thank", "please",
            "sorry", "great", "awesome", "amazing", "beautiful", "wonderful", "perfect", "happy",
            "morning", "afternoon", "evening", "night", "today", "tomorrow", "yesterday", "always",
            "never", "sometimes", "really", "actually", "definitely", "probably", "certainly",
            "keyboard", "Parnian", "Persian", "Farsi", "English", "theme", "themes", "color", "design",
            "autocorrect", "typing", "smart", "fast", "smooth", "clean", "modern", "dark", "light",
            "neon", "minimal", "retro", "gold", "emerald", "sakura", "desert", "azure", "custom",
            "settings", "dictionary", "suggestion", "language", "emoji", "message", "friend", "family",
            "love", "life", "music", "coffee", "tea", "book", "books", "phone", "Android", "app",
            "code", "project", "meeting", "schedule", "email", "address", "number", "password",
            "receive", "believe", "achieve", "separate", "remember", "understand", "important",
            "different", "possible", "available", "together", "everyone", "everything", "something",
            "anything", "nothing", "somewhere", "welcome", "congratulations", "birthday", "weekend",
            "holiday", "travel", "flight", "weather", "sunny", "rainy", "spring", "summer", "autumn",
            "winter", "nature", "mountain", "ocean", "garden", "flower", "sunset", "sunrise",
            "problem", "solution", "question", "answer", "success", "future", "dream", "peace",
            "I'm", "don't", "can't", "won't", "didn't", "doesn't", "isn't", "you're", "they're", "let's"
        )
    }
}
