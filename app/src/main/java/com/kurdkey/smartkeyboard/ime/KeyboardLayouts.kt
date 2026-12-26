package com.kurdkey.smartkeyboard.ime

import com.kurdkey.smartkeyboard.data.KeyboardLanguage

enum class KeyType {
    CHAR,
    SHIFT,
    BACKSPACE,
    ENTER,
    SPACE,
    MODE_SYMBOLS,
    MODE_SYMBOLS_2,
    MODE_ALPHA,
    LANGUAGE,
    EMOJI
}

enum class KeyboardMode {
    ALPHA,
    SYMBOLS_1,
    SYMBOLS_2,
    NUMPAD
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val type: KeyType = KeyType.CHAR,
    val weight: Float = 1f,
    val hint: String? = null,
    val popupChars: List<String> = emptyList()
)

object KeyboardLayouts {

    private fun digitsRow(kurdishDigits: Boolean): List<KeySpec> {
        val western = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        val eastern = listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠")
        return if (kurdishDigits) {
            eastern.mapIndexed { i, d -> KeySpec(label = d, output = d, popupChars = listOf(western[i])) }
        } else {
            western.mapIndexed { i, d -> KeySpec(label = d, output = d, popupChars = listOf(eastern[i])) }
        }
    }

    fun getRows(
        language: KeyboardLanguage,
        mode: KeyboardMode,
        isShifted: Boolean,
        showNumberRow: Boolean,
        kurdishDigits: Boolean,
        enterLabel: String
    ): List<List<KeySpec>> {
        if (mode == KeyboardMode.NUMPAD) {
            return numpadRows(enterLabel)
        }
        if (mode == KeyboardMode.SYMBOLS_1) {
            return symbols1Rows(language, kurdishDigits, enterLabel)
        }
        if (mode == KeyboardMode.SYMBOLS_2) {
            return symbols2Rows(language, enterLabel)
        }

        val rows = mutableListOf<List<KeySpec>>()
        if (showNumberRow) {
            rows.add(digitsRow(kurdishDigits && language.isRtl))
        }

        when (language) {
            KeyboardLanguage.KURDISH_SORANI -> rows.addAll(soraniAlphaRows(isShifted, enterLabel))
            KeyboardLanguage.ENGLISH -> rows.addAll(englishAlphaRows(isShifted, enterLabel))
            KeyboardLanguage.ARABIC -> rows.addAll(arabicAlphaRows(isShifted, enterLabel))
            KeyboardLanguage.PERSIAN -> rows.addAll(persianAlphaRows(isShifted, enterLabel))
            KeyboardLanguage.KURDISH_LATIN -> rows.addAll(kurmanjiAlphaRows(isShifted, enterLabel))
        }
        return rows
    }

    private fun soraniAlphaRows(extraLayer: Boolean, enterLabel: String): List<List<KeySpec>> {
        return if (!extraLayer) {
            listOf(
                listOf(
                    KeySpec("ض", popupChars = listOf("ظ", "ذ")),
                    KeySpec("ص", popupChars = listOf("ث")),
                    KeySpec("ق"),
                    KeySpec("ف", popupChars = listOf("ڤ")),
                    KeySpec("غ", popupChars = listOf("ع")),
                    KeySpec("ع", popupChars = listOf("غ")),
                    KeySpec("ه", popupChars = listOf("ە", "ة", "ھ")),
                    KeySpec("خ", popupChars = listOf("ح")),
                    KeySpec("ح", popupChars = listOf("خ")),
                    KeySpec("ج", popupChars = listOf("چ")),
                    KeySpec("چ", popupChars = listOf("ج"))
                ),
                listOf(
                    KeySpec("ش", popupChars = listOf("س")),
                    KeySpec("س", popupChars = listOf("ش", "ص")),
                    KeySpec("ی", popupChars = listOf("ێ", "ي", "ى", "ئ")),
                    KeySpec("ب", popupChars = listOf("پ")),
                    KeySpec("ل", popupChars = listOf("ڵ")),
                    KeySpec("ا", popupChars = listOf("ئ", "آ", "أ", "إ")),
                    KeySpec("ت", popupChars = listOf("ط", "ة")),
                    KeySpec("ن"),
                    KeySpec("م"),
                    KeySpec("ک", popupChars = listOf("ك", "گ")),
                    KeySpec("گ", popupChars = listOf("ک"))
                ),
                listOf(
                    KeySpec("⇧", type = KeyType.SHIFT, weight = 1.35f),
                    KeySpec("پ"),
                    KeySpec("ز", popupChars = listOf("ژ", "ذ", "ظ")),
                    KeySpec("ژ", popupChars = listOf("ز")),
                    KeySpec("ر", popupChars = listOf("ڕ")),
                    KeySpec("ڕ", popupChars = listOf("ر")),
                    KeySpec("د", popupChars = listOf("ذ")),
                    KeySpec("و", popupChars = listOf("ۆ", "وو", "ؤ")),
                    KeySpec("ۆ", popupChars = listOf("و")),
                    KeySpec("ە", popupChars = listOf("ێ", "ه", "ئ")),
                    KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.35f)
                ),
                bottomRow(KeyboardLanguage.KURDISH_SORANI, "،", ".", enterLabel)
            )
        } else {
            listOf(
                listOf(
                    KeySpec("ئ"),
                    KeySpec("آ"),
                    KeySpec("أ"),
                    KeySpec("إ"),
                    KeySpec("ؤ"),
                    KeySpec("ة"),
                    KeySpec("ث"),
                    KeySpec("ذ"),
                    KeySpec("ط"),
                    KeySpec("ظ"),
                    KeySpec("ێ")
                ),
                listOf(
                    KeySpec("ڤ"),
                    KeySpec("ڵ"),
                    KeySpec("ڕ"),
                    KeySpec("ۆ"),
                    KeySpec("ژ"),
                    KeySpec("چ"),
                    KeySpec("پ"),
                    KeySpec("گ"),
                    KeySpec("ھ"),
                    KeySpec("وو"),
                    KeySpec("«")
                ),
                listOf(
                    KeySpec("⇧", type = KeyType.SHIFT, weight = 1.35f),
                    KeySpec("»"),
                    KeySpec("؟"),
                    KeySpec("؛"),
                    KeySpec("،"),
                    KeySpec("ـ"),
                    KeySpec("َ"),
                    KeySpec("ُ"),
                    KeySpec("ِ"),
                    KeySpec("ّ"),
                    KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.35f)
                ),
                bottomRow(KeyboardLanguage.KURDISH_SORANI, "،", "؟", enterLabel)
            )
        }
    }

    private fun englishAlphaRows(isShifted: Boolean, enterLabel: String): List<List<KeySpec>> {
        fun k(ch: String, hint: String? = null, popups: List<String> = emptyList()): KeySpec {
            val out = if (isShifted) ch.uppercase() else ch
            return KeySpec(label = out, output = out, hint = hint, popupChars = popups.map { if (isShifted) it.uppercase() else it })
        }
        return listOf(
            listOf(
                k("q", "1", listOf("1")),
                k("w", "2", listOf("2")),
                k("e", "3", listOf("3", "é", "è", "ê", "ë")),
                k("r", "4", listOf("4")),
                k("t", "5", listOf("5")),
                k("y", "6", listOf("6")),
                k("u", "7", listOf("7", "ú", "ù", "û", "ü")),
                k("i", "8", listOf("8", "í", "ì", "î", "ï")),
                k("o", "9", listOf("9", "ó", "ò", "ô", "ö")),
                k("p", "0", listOf("0"))
            ),
            listOf(
                k("a", popups = listOf("@", "á", "à", "â", "ä")),
                k("s", popups = listOf("ş", "ß")),
                k("d"),
                k("f"),
                k("g"),
                k("h"),
                k("j"),
                k("k"),
                k("l")
            ),
            listOf(
                KeySpec("⇧", type = KeyType.SHIFT, weight = 1.45f),
                k("z"),
                k("x"),
                k("c", popups = listOf("ç")),
                k("v"),
                k("b"),
                k("n", popups = listOf("ñ")),
                k("m"),
                KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.45f)
            ),
            bottomRow(KeyboardLanguage.ENGLISH, ",", ".", enterLabel)
        )
    }

    private fun kurmanjiAlphaRows(isShifted: Boolean, enterLabel: String): List<List<KeySpec>> {
        fun k(ch: String, popups: List<String> = emptyList()): KeySpec {
            val out = if (isShifted) ch.uppercase() else ch
            return KeySpec(label = out, output = out, popupChars = popups.map { if (isShifted) it.uppercase() else it })
        }
        return listOf(
            listOf(
                k("q"), k("w"), k("e", listOf("ê", "é")), k("r"), k("t"),
                k("y"), k("u", listOf("û", "ü")), k("i", listOf("î", "ı")), k("o"), k("p")
            ),
            listOf(
                k("a"), k("s", listOf("ş")), k("d"), k("f"), k("g"),
                k("h"), k("j"), k("k"), k("l"), k("ê")
            ),
            listOf(
                KeySpec("⇧", type = KeyType.SHIFT, weight = 1.35f),
                k("z"), k("x"), k("c", listOf("ç")), k("v"), k("b"),
                k("n"), k("m"), k("ş"), k("ç"),
                KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.35f)
            ),
            bottomRow(KeyboardLanguage.KURDISH_LATIN, ",", ".", enterLabel)
        )
    }

    private fun arabicAlphaRows(tashkeel: Boolean, enterLabel: String): List<List<KeySpec>> {
        return if (!tashkeel) {
            listOf(
                listOf(
                    KeySpec("ض"), KeySpec("ص"), KeySpec("ث"), KeySpec("ق"), KeySpec("ف"),
                    KeySpec("غ"), KeySpec("ع"), KeySpec("ه", popupChars = listOf("ة")), KeySpec("خ"), KeySpec("ح"), KeySpec("ج")
                ),
                listOf(
                    KeySpec("ش"), KeySpec("س"), KeySpec("ي", popupChars = listOf("ى", "ئ")), KeySpec("ب"),
                    KeySpec("ل"), KeySpec("ا", popupChars = listOf("أ", "إ", "آ")), KeySpec("ت", popupChars = listOf("ة")),
                    KeySpec("ن"), KeySpec("م"), KeySpec("ك"), KeySpec("ط")
                ),
                listOf(
                    KeySpec("⇧", type = KeyType.SHIFT, weight = 1.35f),
                    KeySpec("ذ"), KeySpec("ء"), KeySpec("ؤ"), KeySpec("ر"), KeySpec("لا"),
                    KeySpec("ى"), KeySpec("ة"), KeySpec("و"), KeySpec("ز"), KeySpec("ظ"),
                    KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.35f)
                ),
                bottomRow(KeyboardLanguage.ARABIC, "،", ".", enterLabel)
            )
        } else {
            listOf(
                listOf(
                    KeySpec("َ"), KeySpec("ً"), KeySpec("ُ"), KeySpec("ٌ"), KeySpec("ِ"),
                    KeySpec("ٍ"), KeySpec("ْ"), KeySpec("ّ"), KeySpec("ـ"), KeySpec("أ"), KeySpec("إ")
                ),
                listOf(
                    KeySpec("آ"), KeySpec("ئ"), KeySpec("ؤ"), KeySpec("ء"), KeySpec("ة"),
                    KeySpec("ى"), KeySpec("لا"), KeySpec("لأ"), KeySpec("لإ"), KeySpec("لآ"), KeySpec("د")
                ),
                listOf(
                    KeySpec("⇧", type = KeyType.SHIFT, weight = 1.35f),
                    KeySpec("پ"), KeySpec("چ"), KeySpec("ژ"), KeySpec("گ"), KeySpec("ڤ"),
                    KeySpec("؟"), KeySpec("؛"), KeySpec("،"), KeySpec("«"), KeySpec("»"),
                    KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.35f)
                ),
                bottomRow(KeyboardLanguage.ARABIC, "،", "؟", enterLabel)
            )
        }
    }

    private fun persianAlphaRows(extra: Boolean, enterLabel: String): List<List<KeySpec>> {
        return if (!extra) {
            listOf(
                listOf(
                    KeySpec("ض"), KeySpec("ص"), KeySpec("ث"), KeySpec("ق"), KeySpec("ف"),
                    KeySpec("غ"), KeySpec("ع"), KeySpec("ه"), KeySpec("خ"), KeySpec("ح"), KeySpec("ج")
                ),
                listOf(
                    KeySpec("ش"), KeySpec("س"), KeySpec("ی"), KeySpec("ب"), KeySpec("ل"),
                    KeySpec("ا", popupChars = listOf("آ", "أ", "إ")), KeySpec("ت"), KeySpec("ن"), KeySpec("م"), KeySpec("ک"), KeySpec("گ")
                ),
                listOf(
                    KeySpec("⇧", type = KeyType.SHIFT, weight = 1.3f),
                    KeySpec("ظ"), KeySpec("ط"), KeySpec("ز"), KeySpec("ر"), KeySpec("ذ"),
                    KeySpec("د"), KeySpec("پ"), KeySpec("و"), KeySpec("چ"), KeySpec("ژ"),
                    KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.3f)
                ),
                bottomRow(KeyboardLanguage.PERSIAN, "،", ".", enterLabel)
            )
        } else {
            soraniAlphaRows(extraLayer = true, enterLabel = enterLabel)
        }
    }

    private fun symbols1Rows(language: KeyboardLanguage, kurdishDigits: Boolean, enterLabel: String): List<List<KeySpec>> {
        val comma = if (language.isRtl) "،" else ","
        val qmark = if (language.isRtl) "؟" else "?"
        val semi = if (language.isRtl) "؛" else ";"
        return listOf(
            digitsRow(kurdishDigits && language.isRtl),
            listOf(
                KeySpec("@"), KeySpec("#"), KeySpec("$"), KeySpec("%", popupChars = listOf("٪")),
                KeySpec("&"), KeySpec("-"), KeySpec("+"), KeySpec("("), KeySpec(")"), KeySpec("/")
            ),
            listOf(
                KeySpec("=\\<", type = KeyType.MODE_SYMBOLS_2, weight = 1.4f),
                KeySpec("*"), KeySpec("\""), KeySpec("'"), KeySpec(":"),
                KeySpec(semi), KeySpec("!"), KeySpec(qmark), KeySpec("_"),
                KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.4f)
            ),
            listOf(
                KeySpec(if (language.isRtl) "ابج" else "ABC", type = KeyType.MODE_ALPHA, weight = 1.4f),
                KeySpec(comma, weight = 0.9f),
                KeySpec(" ", output = " ", type = KeyType.SPACE, weight = 4.2f),
                KeySpec(".", weight = 0.9f),
                KeySpec(enterLabel, type = KeyType.ENTER, weight = 1.6f)
            )
        )
    }

    private fun symbols2Rows(language: KeyboardLanguage, enterLabel: String): List<List<KeySpec>> {
        return listOf(
            listOf(
                KeySpec("~"), KeySpec("`"), KeySpec("|"), KeySpec("•"), KeySpec("√"),
                KeySpec("π"), KeySpec("÷"), KeySpec("×"), KeySpec("§"), KeySpec("∆")
            ),
            listOf(
                KeySpec("£"), KeySpec("¢"), KeySpec("€"), KeySpec("¥"), KeySpec("^"),
                KeySpec("°"), KeySpec("="), KeySpec("{"), KeySpec("}"), KeySpec("\\")
            ),
            listOf(
                KeySpec("?123", type = KeyType.MODE_SYMBOLS, weight = 1.4f),
                KeySpec("["), KeySpec("]"), KeySpec("<"), KeySpec(">"),
                KeySpec("«"), KeySpec("»"), KeySpec("©"), KeySpec("®"),
                KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1.4f)
            ),
            listOf(
                KeySpec(if (language.isRtl) "ابج" else "ABC", type = KeyType.MODE_ALPHA, weight = 1.4f),
                KeySpec("٪", weight = 0.9f),
                KeySpec(" ", output = " ", type = KeyType.SPACE, weight = 4.2f),
                KeySpec("…", weight = 0.9f),
                KeySpec(enterLabel, type = KeyType.ENTER, weight = 1.6f)
            )
        )
    }

    private fun numpadRows(enterLabel: String): List<List<KeySpec>> = listOf(
        listOf(KeySpec("1", weight = 1f), KeySpec("2", weight = 1f), KeySpec("3", weight = 1f), KeySpec("⌫", type = KeyType.BACKSPACE, weight = 1f)),
        listOf(KeySpec("4", weight = 1f), KeySpec("5", weight = 1f), KeySpec("6", weight = 1f), KeySpec("-", weight = 1f)),
        listOf(KeySpec("7", weight = 1f), KeySpec("8", weight = 1f), KeySpec("9", weight = 1f), KeySpec("+", weight = 1f)),
        listOf(KeySpec("*", weight = 1f), KeySpec("0", weight = 1f), KeySpec(".", weight = 1f), KeySpec(enterLabel, type = KeyType.ENTER, weight = 1f))
    )

    private fun bottomRow(
        language: KeyboardLanguage,
        comma: String,
        period: String,
        enterLabel: String
    ): List<KeySpec> = listOf(
        KeySpec("?123", type = KeyType.MODE_SYMBOLS, weight = 1.35f),
        KeySpec("🌐", type = KeyType.LANGUAGE, weight = 0.95f),
        KeySpec(comma, popupChars = listOf("؛", ":", "!", "؟"), weight = 0.85f),
        KeySpec(
            label = language.displayName,
            output = " ",
            type = KeyType.SPACE,
            weight = 3.9f
        ),
        KeySpec(period, popupChars = listOf("،", "؟", "!", ":", "…", "@", ".com"), weight = 0.85f),
        KeySpec(enterLabel, type = KeyType.ENTER, weight = 1.55f)
    )
}
