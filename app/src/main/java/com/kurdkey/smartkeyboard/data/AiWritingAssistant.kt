package com.kurdkey.smartkeyboard.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class AiTone(val labelEn: String, val labelKu: String) {
    FORMAL("Formal", "فەرمی"),
    FRIENDLY("Friendly", "هاوڕێیانە"),
    PROFESSIONAL("Professional", "پرۆفیشناڵ"),
    CONCISE("Short", "کورت")
}

data class TranslateLang(
    val code: String,
    val labelEn: String,
    val labelKu: String
)

object AiWritingAssistant {
    val supportedTranslateLangs: List<TranslateLang> = listOf(
        TranslateLang("ckb", "Kurdish (Sorani)", "کوردی (سۆرانی)"),
        TranslateLang("en", "English", "ئینگلیزی"),
        TranslateLang("ar", "Arabic", "عەرەبی"),
        TranslateLang("fa", "Persian", "فارسی"),
        TranslateLang("tr", "Turkish", "تورکی"),
        TranslateLang("fr", "French", "فەڕەنسی"),
        TranslateLang("de", "German", "ئەڵمانی"),
        TranslateLang("es", "Spanish", "ئیسپانی"),
        TranslateLang("it", "Italian", "ئیتاڵی"),
        TranslateLang("ru", "Russian", "ڕووسی"),
        TranslateLang("sv", "Swedish", "سویدی"),
        TranslateLang("nl", "Dutch", "هۆڵەندی"),
        TranslateLang("zh-CN", "Chinese", "چینی"),
        TranslateLang("ja", "Japanese", "ژاپۆنی"),
        TranslateLang("ko", "Korean", "کۆری"),
        TranslateLang("hi", "Hindi", "هیندی"),
        TranslateLang("ur", "Urdu", "ئوردو"),
        TranslateLang("ku", "Kurdish (Kurmanji)", "کوردی (کرمانجی)")
    )

    // Common offline Kurdish <-> English phrasebook for instant zero-network translation
    private val offlineKuToEn: Map<String, String> = mapOf(
        "سڵاو" to "Hello",
        "سڵاو چۆنیت" to "Hello, how are you?",
        "چۆنیت" to "How are you?",
        "باشم" to "I am fine",
        "باشم سوپاس" to "I am fine, thank you",
        "سوپاس" to "Thank you",
        "زۆر سوپاس" to "Thank you very much",
        "بەیانی باش" to "Good morning",
        "ئێوارە باش" to "Good evening",
        "شەو شاد" to "Good night",
        "ببوورە" to "Excuse me / Sorry",
        "تکایە" to "Please",
        "بێزەحمەت" to "Excuse me, please",
        "بەخێر بێیت" to "Welcome",
        "خواحافیز" to "Goodbye",
        "بەڵێ" to "Yes",
        "نەخێر" to "No",
        "نازانم" to "I don't know",
        "کوردستان" to "Kurdistan",
        "هەولێر" to "Erbil",
        "سلێمانی" to "Sulaymaniyah",
        "دهۆک" to "Duhok",
        "خۆشم دەوێیت" to "I love you",
        "يارمەتی" to "Help",
        "یارمەتی" to "Help",
        "ئەمڕۆ" to "Today",
        "سبەی" to "Tomorrow"
    )

    private val offlineEnToKu: Map<String, String> = mapOf(
        "hello" to "سڵاو",
        "hi" to "سڵاو",
        "how are you" to "چۆنیت؟",
        "how are you?" to "چۆنیت؟",
        "i am fine" to "باشم",
        "thank you" to "سوپاس",
        "thanks" to "سوپاس",
        "thank you very much" to "زۆر سوپاس",
        "good morning" to "بەیانی باش",
        "good evening" to "ئێوارە باش",
        "good night" to "شەو شاد",
        "sorry" to "ببوورە",
        "please" to "تکایە",
        "welcome" to "بەخێر بێیت",
        "goodbye" to "خواحافیز",
        "yes" to "بەڵێ",
        "no" to "نەخێر",
        "i love you" to "خۆشم دەوێیت",
        "help" to "یارمەتی",
        "today" to "ئەمڕۆ",
        "tomorrow" to "سبەی",
        "friend" to "هاوڕێ",
        "kurdistan" to "کوردستان"
    )

    private val englishTypos: Map<String, String> = mapOf(
        "teh" to "the",
        "recieve" to "receive",
        "definately" to "definitely",
        "seperate" to "separate",
        "occured" to "occurred",
        "untill" to "until",
        "alot" to "a lot",
        "becuase" to "because",
        "beacuse" to "because",
        "wich" to "which",
        "thier" to "their",
        "freind" to "friend",
        "tommorow" to "tomorrow",
        "beleive" to "believe",
        "im" to "I'm",
        "dont" to "don't",
        "cant" to "can't",
        "wont" to "won't",
        "didnt" to "didn't",
        "doesnt" to "doesn't",
        "isnt" to "isn't",
        "havent" to "haven't",
        "ive" to "I've",
        "thats" to "that's",
        "whats" to "what's",
        "youre" to "you're",
        "lkie" to "like",
        "waht" to "what",
        "tahnk" to "thank",
        "helo" to "hello"
    )

    private val kurdishCommonFixes: Map<String, String> = mapOf(
        "سلام" to "سڵاو",
        "سلاو" to "سڵاو",
        "سوباس" to "سوپاس",
        "سپاس" to "سوپاس",
        "زور" to "زۆر",
        "چونیت" to "چۆنیت",
        "باشم" to "باشم",
        "ئەمرو" to "ئەمڕۆ",
        "ئه مرو" to "ئەمڕۆ",
        "ئه مرۆ" to "ئەمڕۆ",
        "كوردستان" to "کوردستان",
        "كوردى" to "کوردی",
        "كوردی" to "کوردی",
        "هه ولیر" to "هەولێر",
        "سلیمانی" to "سلێمانی",
        "دهوك" to "دهۆک",
        "پيويست" to "پێویست",
        "بيويست" to "پێویست",
        "شه و" to "شەو",
        "روژ" to "ڕۆژ",
        "ڕوژ" to "ڕۆژ"
    )

    fun normalizeKurdishScript(input: String): String {
        return input
            .replace('ي', 'ی')
            .replace('ى', 'ی')
            .replace('ك', 'ک')
            .replace("ه\u200C", "ە")
            .replace("ە\u200C", "ە")
    }

    suspend fun fixGrammar(
        text: String,
        lang: KeyboardLanguage,
        settings: KeyboardSettings
    ): String {
        val clean = text.trim()
        if (clean.isEmpty()) return clean

        if (settings.aiApiKey.isNotBlank()) {
            val remote = callChatApi(
                settings = settings,
                systemPrompt = "You are KurdKey AI editor. Fix spelling, grammar, and punctuation. Preserve the original language (especially Kurdish Sorani Unicode letters ی ک ە ڵ ڕ ۆ ێ). Return ONLY the corrected text.",
                userPrompt = clean
            )
            if (!remote.isNullOrBlank()) return remote
        }

        return fixGrammarOffline(clean, lang)
    }

    fun fixGrammarOffline(text: String, lang: KeyboardLanguage): String {
        var result = text.trim()
        if (result.isEmpty()) return result

        // Collapse duplicate spaces
        result = result.replace(Regex("[ \\t]{2,}"), " ")

        if (lang == KeyboardLanguage.KURDISH_SORANI) {
            result = normalizeKurdishScript(result)
            kurdishCommonFixes.forEach { (bad, good) ->
                result = result.replace(bad, good)
            }
            // Fix spacing around Kurdish punctuation
            result = result
                .replace(Regex("\\s+([،؛؟!.])"), "$1")
                .replace(Regex("([،؛؟!.])([^\\s\\d])"), "$1 $2")
                .replace(',', '،')
                .replace('?', '؟')
                .replace(';', '؛')
        } else {
            // English/Latin smart spell & punctuation fixes
            result = result
                .replace(Regex("\\s+([,.;!?])"), "$1")
                .replace(Regex("([,.;!?])([A-Za-z])"), "$1 $2")

            val tokens = result.split(" ").map { token ->
                val prefix = token.takeWhile { !it.isLetter() }
                val suffix = token.takeLastWhile { !it.isLetter() }
                val core = if (prefix.length + suffix.length < token.length) {
                    token.substring(prefix.length, token.length - suffix.length)
                } else {
                    ""
                }
                if (core.isEmpty()) {
                    token
                } else {
                    val lower = core.lowercase()
                    val fixed = when {
                        lower == "i" -> "I"
                        englishTypos.containsKey(lower) -> {
                            val rep = englishTypos.getValue(lower)
                            if (core.first().isUpperCase()) rep.replaceFirstChar { it.uppercaseChar() } else rep
                        }
                        else -> core
                    }
                    prefix + fixed + suffix
                }
            }
            result = tokens.joinToString(" ")
            // Capitalize first letter and letters after sentence endings
            val sb = StringBuilder(result)
            var capNext = true
            for (i in sb.indices) {
                val ch = sb[i]
                if (capNext && ch.isLetter()) {
                    sb.setCharAt(i, ch.uppercaseChar())
                    capNext = false
                } else if (ch == '.' || ch == '!' || ch == '?') {
                    capNext = true
                }
            }
            result = sb.toString()
        }

        return result
    }

    suspend fun paraphrase(
        text: String,
        lang: KeyboardLanguage,
        settings: KeyboardSettings
    ): String {
        val clean = text.trim()
        if (clean.isEmpty()) return clean

        if (settings.aiApiKey.isNotBlank()) {
            val remote = callChatApi(
                settings = settings,
                systemPrompt = "You are KurdKey AI writing assistant. Rewrite and paraphrase the user's text to sound clearer, richer, and more natural in the same language. Return ONLY the rewritten text.",
                userPrompt = clean
            )
            if (!remote.isNullOrBlank()) return remote
        }

        val base = fixGrammarOffline(clean, lang)
        return if (lang == KeyboardLanguage.KURDISH_SORANI) {
            base
                .replace("زۆر باش", "زۆر نایاب و سەرکەوتوو")
                .replace("بۆ ئەوەی", "بەمەبەستی ئەوەی")
                .replace("بەڵام", "بەڵام لەگەڵ ئەوەشدا")
                .replace("کێشە", "گرفت")
                .replace("یارمەتی", "هاوکاری")
                .replace("پێویستە", "گرنگ و پێویستە")
                .replace("چۆنیت", "حاڵ و گوزەرانت چۆنە")
                .let { if (it == base) "دەمەوێت بە ڕوونی بڵێم: $base" else it }
        } else {
            base
                .replace(Regex("\\bvery good\\b", RegexOption.IGNORE_CASE), "excellent")
                .replace(Regex("\\bhelp\\b", RegexOption.IGNORE_CASE), "assist")
                .replace(Regex("\\bimportant\\b", RegexOption.IGNORE_CASE), "essential")
                .replace(Regex("\\bfast\\b", RegexOption.IGNORE_CASE), "quick")
                .replace(Regex("\\bbig\\b", RegexOption.IGNORE_CASE), "significant")
                .replace(Regex("\\bbad\\b", RegexOption.IGNORE_CASE), "unfavorable")
                .replace(Regex("\\bget\\b", RegexOption.IGNORE_CASE), "obtain")
                .replace(Regex("\\buse\\b", RegexOption.IGNORE_CASE), "utilize")
                .let { if (it == base) "To put it clearly, $base" else it }
        }
    }

    suspend fun changeTone(
        text: String,
        tone: AiTone,
        lang: KeyboardLanguage,
        settings: KeyboardSettings
    ): String {
        val clean = text.trim()
        if (clean.isEmpty()) return clean

        if (settings.aiApiKey.isNotBlank()) {
            val remote = callChatApi(
                settings = settings,
                systemPrompt = "You are KurdKey AI writing assistant. Rewrite the text in a ${tone.labelEn} tone while keeping the exact original meaning and language. Return ONLY the rewritten text.",
                userPrompt = clean
            )
            if (!remote.isNullOrBlank()) return remote
        }

        val base = fixGrammarOffline(clean, lang)
        val isKurdish = lang == KeyboardLanguage.KURDISH_SORANI ||
            base.any { it in '\u0600'..'\u06FF' }

        return if (isKurdish) {
            when (tone) {
                AiTone.FORMAL -> "بەڕێز، $base. لەگەڵ ڕێز و سڵاودا."
                AiTone.FRIENDLY -> "سڵاو هاوڕێی ئازیز! $base 😊"
                AiTone.PROFESSIONAL -> "سڵاو و ڕێز، $base. سوپاس بۆ کات و هاوکاریتان."
                AiTone.CONCISE -> base
                    .replace("بەڕێز،", "")
                    .replace("تکایە", "")
                    .replace("بێزەحمەت", "")
                    .replace(Regex("\\s{2,}"), " ")
                    .trim()
            }
        } else {
            when (tone) {
                AiTone.FORMAL -> "Dear Sir/Madam, $base. Best regards."
                AiTone.FRIENDLY -> "Hey there! $base 😊"
                AiTone.PROFESSIONAL -> "Hello, $base. Thank you for your time and consideration."
                AiTone.CONCISE -> base
                    .replace(Regex("\\b(just|really|very|actually|basically)\\s+", RegexOption.IGNORE_CASE), "")
                    .trim()
            }
        }
    }

    suspend fun translate(
        text: String,
        sourceLang: String,
        targetLang: String,
        settings: KeyboardSettings
    ): String {
        val clean = text.trim()
        if (clean.isEmpty()) return ""

        // Check offline quick phrasebook first for instant results
        val lower = clean.lowercase()
        if (sourceLang == "ckb" && targetLang == "en") {
            offlineKuToEn[normalizeKurdishScript(clean)]?.let { return it }
        } else if (sourceLang == "en" && targetLang == "ckb") {
            offlineEnToKu[lower]?.let { return it }
        }

        // If user provided a custom AI API key, use it for highest quality Kurdish translation
        if (settings.aiApiKey.isNotBlank()) {
            val remote = callChatApi(
                settings = settings,
                systemPrompt = "Translate the user text from language code '$sourceLang' to '$targetLang'. Return ONLY the translated text.",
                userPrompt = clean
            )
            if (!remote.isNullOrBlank()) return remote
        }

        // Free MyMemory Translation API (no key required!)
        return withContext(Dispatchers.IO) {
            try {
                val src = if (sourceLang == "ckb") "ckb" else sourceLang
                val tgt = if (targetLang == "ckb") "ckb" else targetLang
                val encodedText = URLEncoder.encode(clean, "UTF-8")
                val urlStr = "https://api.mymemory.translated.net/get?q=$encodedText&langpair=$src|$tgt"
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 7000
                    setRequestProperty("User-Agent", "KurdKeyAndroid/1.0")
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val translated = json.optJSONObject("responseData")?.optString("translatedText")
                    if (!translated.isNullOrBlank()) {
                        return@withContext if (targetLang == "ckb") normalizeKurdishScript(translated) else translated
                    }
                }
                ""
            } catch (_: Exception) {
                ""
            }
        }
    }

    private suspend fun callChatApi(
        settings: KeyboardSettings,
        systemPrompt: String,
        userPrompt: String
    ): String? = withContext(Dispatchers.IO) {
        try {
            val endpoint = settings.aiApiEndpoint.ifBlank { return@withContext null }
            val key = settings.aiApiKey.ifBlank { return@withContext null }
            val model = settings.aiModel.ifBlank { "gpt-4o-mini" }

            val payload = JSONObject().apply {
                put("model", model)
                put("temperature", 0.3)
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userPrompt))
                })
            }

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10000
                readTimeout = 15000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $key")
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
            }

            if (conn.responseCode in 200..299) {
                val response = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8))
                    .use { it.readText() }
                val root = JSONObject(response)
                root.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.trim()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
