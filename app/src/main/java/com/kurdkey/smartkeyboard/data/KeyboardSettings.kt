package com.kurdkey.smartkeyboard.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

enum class KeyboardLanguage(
    val code: String,
    val displayName: String,
    val shortLabel: String,
    val speechLocale: String,
    val isRtl: Boolean
) {
    KURDISH_SORANI("ckb", "کوردی (سۆرانی)", "کوردی", "ckb-IQ", true),
    ENGLISH("en", "English (US)", "EN", "en-US", false),
    ARABIC("ar", "العربية", "عربي", "ar-IQ", true),
    PERSIAN("fa", "فارسی", "فارسی", "fa-IR", true),
    KURDISH_LATIN("kmr", "Kurdî (Kurmancî)", "KM", "ku-TR", false);

    companion object {
        fun fromCode(code: String): KeyboardLanguage =
            entries.firstOrNull { it.code == code } ?: KURDISH_SORANI
    }
}

class KeyboardSettings(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var activeLanguage: KeyboardLanguage
        get() = KeyboardLanguage.fromCode(
            prefs.getString(KEY_ACTIVE_LANG, KeyboardLanguage.KURDISH_SORANI.code)
                ?: KeyboardLanguage.KURDISH_SORANI.code
        )
        set(value) = prefs.edit().putString(KEY_ACTIVE_LANG, value.code).apply()

    var enabledLanguages: List<KeyboardLanguage>
        get() {
            val raw = prefs.getString(KEY_ENABLED_LANGS, null)
            if (raw.isNullOrBlank()) {
                return listOf(
                    KeyboardLanguage.KURDISH_SORANI,
                    KeyboardLanguage.ENGLISH,
                    KeyboardLanguage.ARABIC,
                    KeyboardLanguage.PERSIAN
                )
            }
            val parsed = raw.split(",").mapNotNull { code ->
                KeyboardLanguage.entries.firstOrNull { it.code == code.trim() }
            }
            return parsed.ifEmpty { listOf(KeyboardLanguage.KURDISH_SORANI, KeyboardLanguage.ENGLISH) }
        }
        set(value) {
            val list = value.distinct().ifEmpty { listOf(KeyboardLanguage.KURDISH_SORANI) }
            prefs.edit().putString(KEY_ENABLED_LANGS, list.joinToString(",") { it.code }).apply()
        }

    var themeId: String
        get() = prefs.getString(KEY_THEME_ID, "kurdistan_night") ?: "kurdistan_night"
        set(value) = prefs.edit().putString(KEY_THEME_ID, value).apply()

    var heightScale: Float
        get() = prefs.getFloat(KEY_HEIGHT_SCALE, 1.0f).coerceIn(0.80f, 1.35f)
        set(value) = prefs.edit().putFloat(KEY_HEIGHT_SCALE, value.coerceIn(0.80f, 1.35f)).apply()

    var fontScale: Float
        get() = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.80f, 1.35f)
        set(value) = prefs.edit().putFloat(KEY_FONT_SCALE, value.coerceIn(0.80f, 1.35f)).apply()

    var cornerRadiusDp: Float
        get() = prefs.getFloat(KEY_CORNER_RADIUS, 8f).coerceIn(0f, 20f)
        set(value) = prefs.edit().putFloat(KEY_CORNER_RADIUS, value.coerceIn(0f, 20f)).apply()

    var showKeyBorders: Boolean
        get() = prefs.getBoolean(KEY_KEY_BORDERS, true)
        set(value) = prefs.edit().putBoolean(KEY_KEY_BORDERS, value).apply()

    var showNumberRow: Boolean
        get() = prefs.getBoolean(KEY_NUMBER_ROW, true)
        set(value) = prefs.edit().putBoolean(KEY_NUMBER_ROW, value).apply()

    var showPopupPreview: Boolean
        get() = prefs.getBoolean(KEY_POPUP_PREVIEW, true)
        set(value) = prefs.edit().putBoolean(KEY_POPUP_PREVIEW, value).apply()

    var vibrateOnKey: Boolean
        get() = prefs.getBoolean(KEY_VIBRATE, true)
        set(value) = prefs.edit().putBoolean(KEY_VIBRATE, value).apply()

    var vibrateDurationMs: Int
        get() = prefs.getInt(KEY_VIBRATE_MS, 18).coerceIn(5, 60)
        set(value) = prefs.edit().putInt(KEY_VIBRATE_MS, value.coerceIn(5, 60)).apply()

    var soundOnKey: Boolean
        get() = prefs.getBoolean(KEY_SOUND, false)
        set(value) = prefs.edit().putBoolean(KEY_SOUND, value).apply()

    var autoCapitalization: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CAPS, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_CAPS, value).apply()

    var gestureTyping: Boolean
        get() = prefs.getBoolean(KEY_GESTURE_TYPING, true)
        set(value) = prefs.edit().putBoolean(KEY_GESTURE_TYPING, value).apply()

    var showPredictions: Boolean
        get() = prefs.getBoolean(KEY_PREDICTIONS, true)
        set(value) = prefs.edit().putBoolean(KEY_PREDICTIONS, value).apply()

    // OFF by default for fastest typing experience
    var autoGrammarCheck: Boolean
        get() = prefs.getBoolean(KEY_AUTO_GRAMMAR, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_GRAMMAR, value).apply()

    var doubleSpacePeriod: Boolean
        get() = prefs.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true)
        set(value) = prefs.edit().putBoolean(KEY_DOUBLE_SPACE_PERIOD, value).apply()

    var kurdishDigits: Boolean
        get() = prefs.getBoolean(KEY_KURDISH_DIGITS, false)
        set(value) = prefs.edit().putBoolean(KEY_KURDISH_DIGITS, value).apply()

    var aiApiEndpoint: String
        get() = prefs.getString(KEY_AI_ENDPOINT, "https://api.openai.com/v1/chat/completions")
            ?: "https://api.openai.com/v1/chat/completions"
        set(value) = prefs.edit().putString(KEY_AI_ENDPOINT, value.trim()).apply()

    var aiApiKey: String
        get() = prefs.getString(KEY_AI_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_AI_KEY, value.trim()).apply()

    var aiModel: String
        get() = prefs.getString(KEY_AI_MODEL, "gpt-4o-mini") ?: "gpt-4o-mini"
        set(value) = prefs.edit().putString(KEY_AI_MODEL, value.trim()).apply()

    var uiLanguageIsKurdish: Boolean
        get() = prefs.getBoolean(KEY_UI_KURDISH, true)
        set(value) = prefs.edit().putBoolean(KEY_UI_KURDISH, value).apply()

    var translateTargetLang: String
        get() = prefs.getString(KEY_TRANSLATE_TARGET, "en") ?: "en"
        set(value) = prefs.edit().putString(KEY_TRANSLATE_TARGET, value).apply()

    fun getUserDictionary(langCode: String): Map<String, Int> {
        val raw = prefs.getString("user_dict_$langCode", null) ?: return emptyMap()
        val result = LinkedHashMap<String, Int>()
        try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                result[k] = obj.optInt(k, 1)
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun recordUserWord(langCode: String, word: String) {
        val trimmed = word.trim()
        if (trimmed.length < 2 || trimmed.length > 40) return
        val current = getUserDictionary(langCode).toMutableMap()
        current[trimmed] = (current[trimmed] ?: 0) + 1
        // Keep most frequent 400 words per language
        val trimmedMap = current.entries
            .sortedByDescending { it.value }
            .take(400)
            .associate { it.key to it.value }
        val obj = JSONObject()
        trimmedMap.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("user_dict_$langCode", obj.toString()).apply()
    }

    fun getClipboardHistory(): List<String> {
        val raw = prefs.getString(KEY_CLIPBOARD_HISTORY, null) ?: return emptyList()
        return parseJsonStringList(raw)
    }

    fun addClipboardItem(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 1000) return
        val list = getClipboardHistory().toMutableList()
        list.remove(clean)
        list.add(0, clean)
        val trimmed = list.take(25)
        prefs.edit().putString(KEY_CLIPBOARD_HISTORY, JSONArray(trimmed).toString()).apply()
    }

    fun removeClipboardItem(text: String) {
        val list = getClipboardHistory().toMutableList()
        list.remove(text)
        prefs.edit().putString(KEY_CLIPBOARD_HISTORY, JSONArray(list).toString()).apply()
    }

    fun clearClipboardHistory() {
        prefs.edit().remove(KEY_CLIPBOARD_HISTORY).apply()
    }

    fun getPinnedClips(): List<String> {
        val raw = prefs.getString(KEY_PINNED_CLIPS, null) ?: return emptyList()
        return parseJsonStringList(raw)
    }

    fun togglePinClip(text: String) {
        val list = getPinnedClips().toMutableList()
        if (list.contains(text)) {
            list.remove(text)
        } else {
            list.add(0, text)
        }
        prefs.edit().putString(KEY_PINNED_CLIPS, JSONArray(list.take(20)).toString()).apply()
    }

    fun getRecentEmojis(): List<String> {
        val raw = prefs.getString(KEY_RECENT_EMOJIS, null) ?: return emptyList()
        return parseJsonStringList(raw)
    }

    fun addRecentEmoji(emoji: String) {
        val list = getRecentEmojis().toMutableList()
        list.remove(emoji)
        list.add(0, emoji)
        prefs.edit().putString(KEY_RECENT_EMOJIS, JSONArray(list.take(36)).toString()).apply()
    }

    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("activeLanguage", activeLanguage.code)
        root.put("enabledLanguages", JSONArray(enabledLanguages.map { it.code }))
        root.put("themeId", themeId)
        root.put("heightScale", heightScale.toDouble())
        root.put("fontScale", fontScale.toDouble())
        root.put("cornerRadiusDp", cornerRadiusDp.toDouble())
        root.put("showKeyBorders", showKeyBorders)
        root.put("showNumberRow", showNumberRow)
        root.put("showPopupPreview", showPopupPreview)
        root.put("vibrateOnKey", vibrateOnKey)
        root.put("vibrateDurationMs", vibrateDurationMs)
        root.put("soundOnKey", soundOnKey)
        root.put("autoCapitalization", autoCapitalization)
        root.put("gestureTyping", gestureTyping)
        root.put("showPredictions", showPredictions)
        root.put("autoGrammarCheck", autoGrammarCheck)
        root.put("doubleSpacePeriod", doubleSpacePeriod)
        root.put("kurdishDigits", kurdishDigits)
        root.put("uiLanguageIsKurdish", uiLanguageIsKurdish)
        root.put("pinnedClips", JSONArray(getPinnedClips()))
        root.put("recentEmojis", JSONArray(getRecentEmojis()))

        val dicts = JSONObject()
        KeyboardLanguage.entries.forEach { lang ->
            val langObj = JSONObject()
            getUserDictionary(lang.code).forEach { (w, c) -> langObj.put(w, c) }
            dicts.put(lang.code, langObj)
        }
        root.put("userDictionaries", dicts)
        return root.toString(2)
    }

    fun importBackupJson(json: String): Boolean {
        return try {
            val root = JSONObject(json)
            if (root.has("activeLanguage")) {
                activeLanguage = KeyboardLanguage.fromCode(root.getString("activeLanguage"))
            }
            if (root.has("enabledLanguages")) {
                val arr = root.getJSONArray("enabledLanguages")
                val list = mutableListOf<KeyboardLanguage>()
                for (i in 0 until arr.length()) {
                    list.add(KeyboardLanguage.fromCode(arr.getString(i)))
                }
                enabledLanguages = list
            }
            if (root.has("themeId")) themeId = root.getString("themeId")
            if (root.has("heightScale")) heightScale = root.getDouble("heightScale").toFloat()
            if (root.has("fontScale")) fontScale = root.getDouble("fontScale").toFloat()
            if (root.has("cornerRadiusDp")) cornerRadiusDp = root.getDouble("cornerRadiusDp").toFloat()
            if (root.has("showKeyBorders")) showKeyBorders = root.getBoolean("showKeyBorders")
            if (root.has("showNumberRow")) showNumberRow = root.getBoolean("showNumberRow")
            if (root.has("showPopupPreview")) showPopupPreview = root.getBoolean("showPopupPreview")
            if (root.has("vibrateOnKey")) vibrateOnKey = root.getBoolean("vibrateOnKey")
            if (root.has("vibrateDurationMs")) vibrateDurationMs = root.getInt("vibrateDurationMs")
            if (root.has("soundOnKey")) soundOnKey = root.getBoolean("soundOnKey")
            if (root.has("autoCapitalization")) autoCapitalization = root.getBoolean("autoCapitalization")
            if (root.has("gestureTyping")) gestureTyping = root.getBoolean("gestureTyping")
            if (root.has("showPredictions")) showPredictions = root.getBoolean("showPredictions")
            if (root.has("autoGrammarCheck")) autoGrammarCheck = root.getBoolean("autoGrammarCheck")
            if (root.has("doubleSpacePeriod")) doubleSpacePeriod = root.getBoolean("doubleSpacePeriod")
            if (root.has("kurdishDigits")) kurdishDigits = root.getBoolean("kurdishDigits")
            if (root.has("uiLanguageIsKurdish")) uiLanguageIsKurdish = root.getBoolean("uiLanguageIsKurdish")
            if (root.has("pinnedClips")) {
                prefs.edit().putString(KEY_PINNED_CLIPS, root.getJSONArray("pinnedClips").toString()).apply()
            }
            if (root.has("recentEmojis")) {
                prefs.edit().putString(KEY_RECENT_EMOJIS, root.getJSONArray("recentEmojis").toString()).apply()
            }
            if (root.has("userDictionaries")) {
                val dicts = root.getJSONObject("userDictionaries")
                KeyboardLanguage.entries.forEach { lang ->
                    if (dicts.has(lang.code)) {
                        prefs.edit().putString(
                            "user_dict_${lang.code}",
                            dicts.getJSONObject(lang.code).toString()
                        ).apply()
                    }
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun nextEnabledLanguage(): KeyboardLanguage {
        val list = enabledLanguages
        if (list.isEmpty()) return KeyboardLanguage.KURDISH_SORANI
        val idx = list.indexOf(activeLanguage)
        val next = list[(idx + 1) % list.size]
        activeLanguage = next
        return next
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    private fun parseJsonStringList(raw: String): List<String> {
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i)
                    if (s.isNotEmpty()) add(s)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        const val PREFS_NAME = "kurdkey_prefs"
        private const val KEY_ACTIVE_LANG = "active_lang"
        private const val KEY_ENABLED_LANGS = "enabled_langs"
        private const val KEY_THEME_ID = "theme_id"
        private const val KEY_HEIGHT_SCALE = "height_scale"
        private const val KEY_FONT_SCALE = "font_scale"
        private const val KEY_CORNER_RADIUS = "corner_radius"
        private const val KEY_KEY_BORDERS = "key_borders"
        private const val KEY_NUMBER_ROW = "number_row"
        private const val KEY_POPUP_PREVIEW = "popup_preview"
        private const val KEY_VIBRATE = "vibrate_on_key"
        private const val KEY_VIBRATE_MS = "vibrate_ms"
        private const val KEY_SOUND = "sound_on_key"
        private const val KEY_AUTO_CAPS = "auto_caps"
        private const val KEY_GESTURE_TYPING = "gesture_typing"
        private const val KEY_PREDICTIONS = "predictions"
        private const val KEY_AUTO_GRAMMAR = "auto_grammar"
        private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period"
        private const val KEY_KURDISH_DIGITS = "kurdish_digits"
        private const val KEY_AI_ENDPOINT = "ai_endpoint"
        private const val KEY_AI_KEY = "ai_api_key"
        private const val KEY_AI_MODEL = "ai_model"
        private const val KEY_UI_KURDISH = "ui_kurdish"
        private const val KEY_TRANSLATE_TARGET = "translate_target"
        private const val KEY_CLIPBOARD_HISTORY = "clipboard_history"
        private const val KEY_PINNED_CLIPS = "pinned_clips"
        private const val KEY_RECENT_EMOJIS = "recent_emojis"
    }
}
