package com.kurdkey.smartkeyboard.data

import kotlin.math.abs

object SmartDictionary {
    private val soraniWords: List<String> = listOf(
        "سڵاو", "چۆنیت", "چۆنی", "باشم", "سوپاس", "زۆر", "کوردستان", "کوردی", "کورد",
        "سۆرانی", "بادینی", "هەولێر", "سلێمانی", "دهۆک", "کەرکووک", "هەڵەبجە", "ئەمڕۆ",
        "سبەی", "دوێنێ", "ئێستا", "کەی", "کوێ", "بۆچی", "چییە", "چی", "کێ", "کام",
        "ئەم", "ئەو", "ئەمە", "ئەوە", "من", "تۆ", "ئێمە", "ئێوە", "ئەوان", "خۆم",
        "خۆت", "خۆی", "خۆمان", "لە", "بۆ", "بە", "لەگەڵ", "تا", "یان", "بەڵام",
        "چونکە", "ئەگەر", "کاتێک", "هەموو", "هەندێک", "هیچ", "هەر", "هەم", "و", "کە",
        "بەخێر", "بەیانی", "باش", "شەو", "شاد", "ئێوارە", "ڕۆژ", "مانگ", "ساڵ", "کات",
        "کار", "ماڵ", "قوتابخانە", "زانکۆ", "کتێب", "قەڵەم", "مۆبایل", "کۆمپیوتەر", "ئینتەرنێت",
        "تەلەفۆن", "نامە", "هاوڕێ", "خێزان", "دایک", "باوک", "برا", "خوشک", "منداڵ", "کچ",
        "کوڕ", "خۆشەویست", "دڵ", "ژیان", "خۆشی", "ناخۆشی", "تەندروستی", "ئاو", "نان", "چا",
        "قاوە", "خواردن", "ئوتۆمبێل", "شەقام", "بازاڕ", "شار", "گوند", "چیا", "ئاسمان", "خۆر",
        "ئاگر", "باران", "بەفر", "گەرم", "سارد", "جوان", "گەورە", "بچووک", "نوێ", "کۆن",
        "ڕاست", "چەپ", "سەرەوە", "خوارەوە", "پێش", "دوا", "زوو", "درەنگ", "خێرا", "هێواش",
        "دەتوانم", "دەتوانیت", "دەمەوێت", "دەتەوێت", "دەزانم", "نازانم", "هەیە", "نییە",
        "بوو", "بێت", "دەبێت", "دەکەم", "دەکات", "بکە", "بکەین", "کرد", "کردووە",
        "بچین", "بڕۆ", "وەرە", "بمێنە", "بڵێ", "بپرسە", "ببینە", "بنووسە", "بخوێنە",
        "پێویستە", "گرنگە", "ئاساییە", "دڵنیا", "دڵنیام", "ببوورە", "بێزەحمەت", "تکایە",
        "خواحافیز", "بەخوا", "ماشاءالله", "إنشاءالله", "ئەلهام", "پیرۆز", "بەخت", "سەرکەوتوو",
        "سەرکەوتن", "ئامانج", "فێربوون", "پرسیار", "وەڵام", "هەواڵ", "زانیاری", "پرۆگرام",
        "کیبۆرد", "ئەپ", "نووسین", "وەرگێڕان", "ڕێزمان", "ڕستە", "وشە", "دەق", "فایل",
        "پارە", "نرخ", "هەرزان", "گران", "یەک", "دوو", "سێ", "چوار", "پێنج", "شەش",
        "حەوت", "هەشت", "نۆ", "دە", "سەد", "هەزار", "ملیۆن", "یەکەم", "دووەم", "سێیەم",
        "بەڵێ", "نەخێر", "لەوانەیە", "بێگومان", "هەروەها", "دواتر", "ئەنجام", "کێشە",
        "چارەسەر", "یارمەتی", "سوپاسگوزارم", "ئاگادار", "تەواو", "دەستپێکردن", "پشوودان"
    )

    private val soraniBigrams: Map<String, List<String>> = mapOf(
        "سڵاو" to listOf("چۆنیت", "هاوڕێ", "ئازیز", "بەیانی", "بەڕێز"),
        "بەیانی" to listOf("باش", "خێر", "بەخێر"),
        "شەو" to listOf("شاد", "باش", "خێر"),
        "زۆر" to listOf("سوپاس", "باش", "جوان", "گرنگ", "خۆش"),
        "چۆنیت" to listOf("باشیت", "ئازیز", "هاوڕێ", "ئەمڕۆ"),
        "سوپاس" to listOf("بۆ", "زۆر", "هاوڕێ", "بەڕێز"),
        "من" to listOf("باشم", "دەمەوێت", "لە", "دەزانم", "زۆر"),
        "تۆ" to listOf("چۆنیت", "باشیت", "دەتەوێت", "دەزانیت"),
        "ئەمڕۆ" to listOf("چۆنیت", "دەبێت", "کار", "زۆر"),
        "بێ" to listOf("زەحمەت", "کێشە", "گومان")
    )

    private val englishWords: List<String> = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "I",
        "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
        "this", "but", "his", "by", "from", "they", "we", "say", "her", "she",
        "or", "an", "will", "my", "one", "all", "would", "there", "their", "what",
        "so", "up", "out", "if", "about", "who", "get", "which", "go", "me",
        "when", "make", "can", "like", "time", "no", "just", "him", "know", "take",
        "people", "into", "year", "your", "good", "some", "could", "them", "see", "other",
        "than", "then", "now", "look", "only", "come", "its", "over", "think", "also",
        "back", "after", "use", "two", "how", "our", "work", "first", "well", "way",
        "even", "new", "want", "because", "any", "these", "give", "day", "most", "us",
        "hello", "hi", "hey", "thanks", "thank", "please", "sorry", "yes", "great", "awesome",
        "morning", "evening", "night", "today", "tomorrow", "yesterday", "always", "never", "maybe", "sure",
        "friend", "family", "love", "happy", "life", "world", "home", "phone", "message", "app",
        "keyboard", "kurdish", "kurdistan", "english", "arabic", "persian", "translate", "smart", "write", "text",
        "check", "grammar", "help", "need", "send", "call", "wait", "here", "where", "why",
        "really", "very", "much", "more", "better", "best", "right", "left", "nice", "cool",
        "fast", "easy", "open", "close", "start", "stop", "done", "ready", "busy", "free",
        "email", "address", "number", "name", "place", "water", "food", "coffee", "tea", "music",
        "photo", "video", "game", "book", "study", "learn", "school", "office", "meeting", "project"
    )

    private val englishBigrams: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "will", "have", "want", "think", "can"),
        "thank" to listOf("you", "god"),
        "how" to listOf("are", "is", "about", "to"),
        "good" to listOf("morning", "night", "evening", "afternoon", "job"),
        "see" to listOf("you", "it", "what"),
        "i'm" to listOf("good", "here", "ready", "sorry"),
        "hello" to listOf("how", "friend", "there", "everyone"),
        "let" to listOf("me", "us", "know"),
        "can" to listOf("you", "i", "we")
    )

    private val arabicWords: List<String> = listOf(
        "مرحبا", "السلام", "عليكم", "كيف", "حالك", "بخير", "شكرا", "جزيلا", "عفوا", "من",
        "فضلك", "نعم", "لا", "اليوم", "غدا", "أمس", "الآن", "هنا", "هناك", "أنا",
        "أنت", "نحن", "هم", "هذا", "هذه", "ذلك", "في", "على", "إلى", "مع",
        "أو", "لكن", "لأن", "إذا", "كل", "بعض", "جدا", "جميل", "جيد", "ممتاز",
        "كبير", "صغير", "جديد", "قديم", "سريع", "بيت", "عمل", "مدرسة", "جامعة", "كتاب",
        "صديق", "عائلة", "حب", "حياة", "ماء", "طعام", "قهوة", "شاي", "صباح", "الخير",
        "مساء", "ليلة", "سعيدة", "إن", "شاء", "الله", "ماشاء", "الحمد", "لله", "آسف",
        "أريد", "أستطيع", "أعرف", "يوجد", "ليس", "هل", "ماذا", "لماذا", "متى", "أين",
        "كردستان", "العراق", "بغداد", "أربيل", "السليمانية", "دهوك", "ترجمة", "رسالة", "هاتف", "تطبيق"
    )

    private val persianWords: List<String> = listOf(
        "سلام", "خوبی", "چطوری", "ممنون", "مرسی", "خیلی", "خوب", "بد", "عالی", "بله",
        "نه", "امروز", "فردا", "دیروز", "الان", "اینجا", "آنجا", "من", "تو", "او",
        "ما", "شما", "آنها", "این", "آن", "در", "به", "از", "با", "برای",
        "اما", "ولی", "چون", "اگر", "همه", "بعضی", "زیبا", "بزرگ", "کوچک", "جدید",
        "قدیمی", "سریع", "خانه", "کار", "مدرسه", "دانشگاه", "کتاب", "دوست", "خانواده", "عشق",
        "زندگی", "آب", "غذا", "چای", "قهوه", "صبح", "بخیر", "شب", "خوش", "لطفا",
        "ببخشید", "می‌خواهم", "می‌توانم", "می‌دانم", "هست", "نیست", "چی", "چرا", "کی", "کجا",
        "ایران", "تهران", "کردستان", "سنندج", "تلفن", "پیام", "برنامه", "کیبورد", "نوشتن", "ترجمه"
    )

    private val kurmanjiWords: List<String> = listOf(
        "silav", "çawa", "yî", "baş", "im", "spas", "gelek", "kurdistan", "kurdî", "kurd",
        "îro", "sibe", "duh", "niha", "kengî", "ku", "çima", "çi", "kî", "ev",
        "ew", "ez", "tu", "em", "hûn", "ew", "di", "ji", "bo", "bi",
        "yan", "lê", "ji ber", "heger", "hemû", "hin", "tu tişt", "roj", "baş", "şev",
        "xweş", "êvar", "mal", "kar", "dibistan", "zanîngeh", "pirtûk", "heval", "malbat", "dil",
        "jiyan", "av", "nan", "çay", "qehwe", "xwarin", "bajar", "gund", "çiya", "xweşik",
        "mezin", "piçûk", "nû", "kevn", "rast", "çep", "zû", "dereng", "erê", "na",
        "bibore", "kerem", "ke", "dixwazim", "dizanim", "heye", "tune", "alîkarî", "nivîs", "peyv"
    )

    fun baseWords(lang: KeyboardLanguage): List<String> = when (lang) {
        KeyboardLanguage.KURDISH_SORANI -> soraniWords
        KeyboardLanguage.ENGLISH -> englishWords
        KeyboardLanguage.ARABIC -> arabicWords
        KeyboardLanguage.PERSIAN -> persianWords
        KeyboardLanguage.KURDISH_LATIN -> kurmanjiWords
    }

    fun suggestions(
        lang: KeyboardLanguage,
        currentWord: String,
        previousWord: String,
        userWords: Map<String, Int>,
        limit: Int = 5
    ): List<String> {
        val cleanCurrent = currentWord.trim()
        val cleanPrev = previousWord.trim().lowercase()

        if (cleanCurrent.isEmpty()) {
            val bigramHits = when (lang) {
                KeyboardLanguage.KURDISH_SORANI -> soraniBigrams[previousWord.trim()].orEmpty()
                KeyboardLanguage.ENGLISH -> englishBigrams[cleanPrev].orEmpty()
                KeyboardLanguage.ARABIC -> if (previousWord.trim() == "السلام") listOf("عليكم") else emptyList()
                KeyboardLanguage.PERSIAN -> if (previousWord.trim() == "صبح") listOf("بخیر") else emptyList()
                KeyboardLanguage.KURDISH_LATIN -> if (cleanPrev == "silav") listOf("çawa", "heval", "roj") else emptyList()
            }
            val topUser = userWords.entries.sortedByDescending { it.value }.map { it.key }
            val fallback = baseWords(lang).take(10)
            return (bigramHits + topUser + fallback).distinct().take(limit)
        }

        val lower = cleanCurrent.lowercase()
        val pool = LinkedHashMap<String, Int>()

        // Highest priority: user-learned prefix matches
        userWords.forEach { (w, freq) ->
            if (w.lowercase().startsWith(lower)) {
                pool[w] = 1000 + freq * 10
            }
        }

        // Next: built-in dictionary prefix matches
        baseWords(lang).forEachIndexed { idx, w ->
            if (w.lowercase().startsWith(lower) && !pool.containsKey(w)) {
                pool[w] = 600 - idx
            }
        }

        // Next: fuzzy typo matches if we still have room
        if (pool.size < limit && cleanCurrent.length >= 2) {
            baseWords(lang).forEachIndexed { idx, w ->
                if (!pool.containsKey(w) && abs(w.length - cleanCurrent.length) <= 2) {
                    val dist = editDistance(lower, w.lowercase())
                    if (dist in 1..2 && w.lowercase().firstOrNull() == lower.firstOrNull()) {
                        pool[w] = 200 - dist * 60 - (idx / 5)
                    }
                }
            }
        }

        val matchCase = lang == KeyboardLanguage.ENGLISH || lang == KeyboardLanguage.KURDISH_LATIN
        return pool.entries
            .sortedByDescending { it.value }
            .map { (w, _) ->
                if (matchCase && cleanCurrent.first().isUpperCase() && w.isNotEmpty()) {
                    w.replaceFirstChar { it.uppercaseChar() }
                } else {
                    w
                }
            }
            .distinct()
            .take(limit)
    }

    fun matchGesture(
        lang: KeyboardLanguage,
        swipedChars: String,
        userWords: Map<String, Int>
    ): String? {
        val clean = swipedChars.lowercase()
        if (clean.length < 2) return null
        val first = clean.first()
        val last = clean.last()
        val allCandidates = (userWords.keys + baseWords(lang)).distinct()

        var bestWord: String? = null
        var bestScore = Int.MIN_VALUE

        for (candidate in allCandidates) {
            val w = candidate.lowercase()
            if (w.length < 2) continue
            if (w.first() != first) continue

            var score = 0
            if (w.last() == last) score += 40
            // Check subsequence coverage
            var ci = 0
            var matched = 0
            for (ch in clean) {
                while (ci < w.length && w[ci] != ch) ci++
                if (ci < w.length) {
                    matched++
                    ci++
                }
            }
            if (matched < (w.length * 0.65).toInt().coerceAtLeast(2)) continue
            score += matched * 15
            score -= abs(w.length - clean.length) * 4
            score += (userWords[candidate] ?: 0) * 5

            if (score > bestScore) {
                bestScore = score
                bestWord = candidate
            }
        }
        return bestWord
    }

    private fun editDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in a.indices) {
            curr[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                curr[j + 1] = minOf(curr[j] + 1, prev[j + 1] + 1, prev[j] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }
}
