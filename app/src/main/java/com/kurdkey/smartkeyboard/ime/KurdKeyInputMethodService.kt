package com.kurdkey.smartkeyboard.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.kurdkey.smartkeyboard.MainActivity
import com.kurdkey.smartkeyboard.VoiceInputActivity
import com.kurdkey.smartkeyboard.data.AiTone
import com.kurdkey.smartkeyboard.data.AiWritingAssistant
import com.kurdkey.smartkeyboard.data.EmojiData
import com.kurdkey.smartkeyboard.data.KeyboardLanguage
import com.kurdkey.smartkeyboard.data.KeyboardSettings
import com.kurdkey.smartkeyboard.data.KeyboardTheme
import com.kurdkey.smartkeyboard.data.KeyboardThemes
import com.kurdkey.smartkeyboard.data.SmartDictionary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class KurdKeyInputMethodService : InputMethodService(), KeyboardCanvasView.Listener {

    private enum class PanelMode {
        KEYBOARD, EMOJI, CLIPBOARD, AI_TOOLS
    }

    private lateinit var settings: KeyboardSettings
    private lateinit var rootContainer: LinearLayout
    private lateinit var toolbarRow: LinearLayout
    private lateinit var suggestionScroll: HorizontalScrollView
    private lateinit var suggestionRow: LinearLayout
    private lateinit var keyboardCanvas: KeyboardCanvasView
    private lateinit var subPanelContainer: LinearLayout

    private var currentTheme: KeyboardTheme = KeyboardThemes.all.first()
    private var currentMode: KeyboardMode = KeyboardMode.ALPHA
    private var currentPanel: PanelMode = PanelMode.KEYBOARD
    private var isShiftActive = false
    private var isCapsLock = false
    private var lastShiftClickMs = 0L
    private var lastSpaceClickMs = 0L
    private var currentEmojiCategoryIndex = 0
    private var imeActionId = EditorInfo.IME_ACTION_NONE
    private var enterLabel = "↵"
    private var isPasswordField = false
    private var isNumberField = false

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var clipboardManager: ClipboardManager? = null
    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        val clip = clipboardManager?.primaryClip
        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!text.isNullOrBlank()) {
            settings.addClipboardItem(text)
            if (currentPanel == PanelMode.CLIPBOARD) {
                renderSubPanel()
            }
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        currentTheme = KeyboardThemes.byId(settings.themeId)
        applyThemeAndRefresh()
    }

    override fun onCreate() {
        super.onCreate()
        settings = KeyboardSettings(this)
        currentTheme = KeyboardThemes.byId(settings.themeId)
        settings.registerListener(prefListener)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
        VoiceInputActivity.onResultCallback = { recognized ->
            if (!recognized.isNullOrBlank()) {
                currentInputConnection?.commitText("$recognized ", 1)
                updateSuggestions()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        settings.unregisterListener(prefListener)
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        serviceScope.cancel()
        if (VoiceInputActivity.onResultCallback != null) {
            VoiceInputActivity.onResultCallback = null
        }
    }

    override fun onCreateInputView(): View {
        rootContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // Toolbar row (AI, Grammar, Translate, Emoji, Clipboard, Voice, Theme, Settings)
        toolbarRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(2))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(38)
            )
        }
        rootContainer.addView(toolbarRow)

        // Prediction strip
        suggestionScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(34)
            )
        }
        suggestionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), 0, dp(6), 0)
        }
        suggestionScroll.addView(suggestionRow)
        rootContainer.addView(suggestionScroll)

        // Sub-panel container (Emoji / Clipboard / AI)
        subPanelContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(230)
            )
        }
        rootContainer.addView(subPanelContainer)

        // Main keyboard canvas
        keyboardCanvas = KeyboardCanvasView(this).apply {
            listener = this@KurdKeyInputMethodService
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        rootContainer.addView(keyboardCanvas)

        applyThemeAndRefresh()
        return rootContainer
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentTheme = KeyboardThemes.byId(settings.themeId)
        currentPanel = PanelMode.KEYBOARD
        isShiftActive = false
        isCapsLock = false
        isPasswordField = false
        isNumberField = false

        if (info != null) {
            val inputClass = info.inputType and InputType.TYPE_MASK_CLASS
            val variation = info.inputType and InputType.TYPE_MASK_VARIATION
            isPasswordField = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            isNumberField = inputClass == InputType.TYPE_CLASS_NUMBER ||
                inputClass == InputType.TYPE_CLASS_PHONE

            currentMode = if (isNumberField) KeyboardMode.NUMPAD else KeyboardMode.ALPHA

            imeActionId = info.imeOptions and EditorInfo.IME_MASK_ACTION
            enterLabel = when (imeActionId) {
                EditorInfo.IME_ACTION_SEARCH -> "🔍"
                EditorInfo.IME_ACTION_SEND -> "➤"
                EditorInfo.IME_ACTION_GO -> "Go"
                EditorInfo.IME_ACTION_NEXT -> "↦"
                EditorInfo.IME_ACTION_DONE -> "✓"
                else -> "↵"
            }
            if (settings.autoCapitalization && !settings.activeLanguage.isRtl && !isPasswordField && !isNumberField) {
                val before = currentInputConnection?.getTextBeforeCursor(2, 0)?.toString().orEmpty()
                if (before.isEmpty() || before.endsWith(". ") || before.endsWith("\n")) {
                    isShiftActive = true
                }
            }
        } else {
            currentMode = KeyboardMode.ALPHA
            enterLabel = "↵"
        }

        applyThemeAndRefresh()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (currentPanel == PanelMode.KEYBOARD) {
            updateSuggestions()
        }
    }

    private fun applyThemeAndRefresh() {
        if (!::rootContainer.isInitialized) return
        rootContainer.setBackgroundColor(currentTheme.backgroundColor)
        toolbarRow.setBackgroundColor(currentTheme.toolbarColor)
        suggestionScroll.setBackgroundColor(currentTheme.toolbarColor)
        subPanelContainer.setBackgroundColor(currentTheme.backgroundColor)

        val showPred = settings.showPredictions && !isPasswordField && !isNumberField && currentPanel == PanelMode.KEYBOARD
        suggestionScroll.visibility = if (showPred) View.VISIBLE else View.GONE

        renderToolbar()
        renderSubPanel()

        if (currentPanel == PanelMode.KEYBOARD) {
            keyboardCanvas.visibility = View.VISIBLE
            subPanelContainer.visibility = View.GONE
            refreshKeyboardRows()
            if (showPred) updateSuggestions()
        } else {
            keyboardCanvas.visibility = View.GONE
            subPanelContainer.visibility = View.VISIBLE
        }
    }

    private fun refreshKeyboardRows() {
        val rows = KeyboardLayouts.getRows(
            language = settings.activeLanguage,
            mode = currentMode,
            isShifted = isShiftActive || isCapsLock,
            showNumberRow = settings.showNumberRow && !isNumberField,
            kurdishDigits = settings.kurdishDigits,
            enterLabel = enterLabel
        )
        keyboardCanvas.updateState(
            newRows = rows,
            newTheme = currentTheme,
            newCornerRadiusDp = settings.cornerRadiusDp,
            newShowBorders = settings.showKeyBorders,
            newShowPopup = settings.showPopupPreview,
            newFontScale = settings.fontScale,
            newHeightScale = settings.heightScale,
            newShiftActive = isShiftActive,
            newCapsLock = isCapsLock,
            newGestureEnabled = settings.gestureTyping && currentMode == KeyboardMode.ALPHA && !isPasswordField
        )
    }

    private fun renderToolbar() {
        toolbarRow.removeAllViews()
        val items = listOf(
            Triple("✨", PanelMode.AI_TOOLS) { togglePanel(PanelMode.AI_TOOLS) },
            Triple("🌐", null) {
                togglePanel(PanelMode.AI_TOOLS)
                renderAiPanel(focusTranslate = true)
            },
            Triple("😀", PanelMode.EMOJI) { togglePanel(PanelMode.EMOJI) },
            Triple("📋", PanelMode.CLIPBOARD) { togglePanel(PanelMode.CLIPBOARD) },
            Triple("🎙️", null) { launchVoiceInput() },
            Triple("🎨", null) { cycleQuickTheme() },
            Triple("⚙️", null) { openSettingsApp() }
        )

        items.forEach { (icon, panelMatch, action) ->
            val active = panelMatch != null && currentPanel == panelMatch
            val btn = TextView(this).apply {
                text = icon
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                background = roundedDrawable(
                    fillColor = if (active) currentTheme.accentColor else Color.TRANSPARENT,
                    radiusDp = 8f
                )
                layoutParams = LinearLayout.LayoutParams(0, dp(32), 1f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                setOnClickListener {
                    playHapticAndSound()
                    action()
                }
            }
            toolbarRow.addView(btn)
        }
    }

    private fun togglePanel(target: PanelMode) {
        currentPanel = if (currentPanel == target) PanelMode.KEYBOARD else target
        applyThemeAndRefresh()
    }

    private fun renderSubPanel() {
        when (currentPanel) {
            PanelMode.EMOJI -> renderEmojiPanel()
            PanelMode.CLIPBOARD -> renderClipboardPanel()
            PanelMode.AI_TOOLS -> renderAiPanel(focusTranslate = false)
            PanelMode.KEYBOARD -> subPanelContainer.removeAllViews()
        }
    }

    private fun renderEmojiPanel() {
        subPanelContainer.removeAllViews()
        val recent = settings.getRecentEmojis()
        val categories = buildList {
            if (recent.isNotEmpty()) {
                add(Triple("🕘", "Recent", recent))
            }
            EmojiData.categories.forEach { cat ->
                add(Triple(cat.icon, cat.titleKu, cat.emojis))
            }
        }
        val safeIdx = currentEmojiCategoryIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0))
        currentEmojiCategoryIndex = safeIdx

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(currentTheme.toolbarColor)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(38))
        }

        val backBtn = makeChipButton("ABC") {
            currentPanel = PanelMode.KEYBOARD
            applyThemeAndRefresh()
        }
        header.addView(backBtn)

        val tabsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        }
        val tabsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        categories.forEachIndexed { idx, (icon, _, _) ->
            val tv = TextView(this).apply {
                text = icon
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = roundedDrawable(
                    if (idx == safeIdx) currentTheme.accentColor else Color.TRANSPARENT,
                    6f
                )
                setOnClickListener {
                    currentEmojiCategoryIndex = idx
                    renderEmojiPanel()
                }
            }
            tabsRow.addView(tv)
        }
        tabsScroll.addView(tabsRow)
        header.addView(tabsScroll)

        val delBtn = makeChipButton("⌫") { onBackspaceRepeat() }
        header.addView(delBtn)
        subPanelContainer.addView(header)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val grid = GridLayout(this).apply {
            columnCount = 8
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        val emojis = categories[safeIdx].third
        val cellW = (resources.displayMetrics.widthPixels - dp(12)) / 8
        emojis.forEach { em ->
            val tv = TextView(this).apply {
                text = em
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
                layoutParams = GridLayout.LayoutParams().apply {
                    width = cellW
                    height = dp(40)
                }
                setOnClickListener {
                    playHapticAndSound()
                    currentInputConnection?.commitText(em, 1)
                    settings.addRecentEmoji(em)
                }
            }
            grid.addView(tv)
        }
        scroll.addView(grid)
        subPanelContainer.addView(scroll)
    }

    private fun renderClipboardPanel() {
        subPanelContainer.removeAllViews()
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            setBackgroundColor(currentTheme.toolbarColor)
        }
        header.addView(makeChipButton("← کیبۆرد") {
            currentPanel = PanelMode.KEYBOARD
            applyThemeAndRefresh()
        })
        val title = TextView(this).apply {
            text = "کلیپبۆرد / Clipboard"
            setTextColor(currentTheme.keyTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        header.addView(title)
        header.addView(makeChipButton("سڕینەوە") {
            settings.clearClipboardHistory()
            renderClipboardPanel()
        })
        subPanelContainer.addView(header)

        val pinned = settings.getPinnedClips()
        val history = settings.getClipboardHistory()
        val combined = (pinned.map { it to true } + history.filter { !pinned.contains(it) }.map { it to false })

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }

        if (combined.isEmpty()) {
            val empty = TextView(this).apply {
                text = "هیچ دەقێک کۆپی نەکراوە\nCopy any text to see it here"
                setTextColor(currentTheme.hintTextColor)
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(36), dp(16), dp(36))
            }
            listLayout.addView(empty)
        } else {
            combined.forEach { (item, isPinned) ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = roundedDrawable(currentTheme.keyColor, 8f)
                    setPadding(dp(10), dp(8), dp(8), dp(8))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(6) }
                }
                val textTv = TextView(this).apply {
                    text = item.replace("\n", " ").take(100)
                    maxLines = 2
                    setTextColor(currentTheme.keyTextColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    setOnClickListener {
                        playHapticAndSound()
                        currentInputConnection?.commitText(item, 1)
                        currentPanel = PanelMode.KEYBOARD
                        applyThemeAndRefresh()
                    }
                }
                row.addView(textTv)

                val pinBtn = TextView(this).apply {
                    text = if (isPinned) "📌" else "📍"
                    setPadding(dp(8), dp(4), dp(8), dp(4))
                    setOnClickListener {
                        settings.togglePinClip(item)
                        renderClipboardPanel()
                    }
                }
                row.addView(pinBtn)

                val delBtn = TextView(this).apply {
                    text = "✕"
                    setTextColor(currentTheme.hintTextColor)
                    setPadding(dp(6), dp(4), dp(6), dp(4))
                    setOnClickListener {
                        settings.removeClipboardItem(item)
                        renderClipboardPanel()
                    }
                }
                row.addView(delBtn)
                listLayout.addView(row)
            }
        }
        scroll.addView(listLayout)
        subPanelContainer.addView(scroll)
    }

    private fun renderAiPanel(focusTranslate: Boolean) {
        subPanelContainer.removeAllViews()
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            setBackgroundColor(currentTheme.toolbarColor)
        }
        header.addView(makeChipButton("← کیبۆرد") {
            currentPanel = PanelMode.KEYBOARD
            applyThemeAndRefresh()
        })
        val title = TextView(this).apply {
            text = if (focusTranslate) "وەرگێڕی خێرا / AI Translator" else "✨ KurdKey AI"
            setTextColor(currentTheme.keyTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        header.addView(title)
        header.addView(makeChipButton("⚙️") { openSettingsApp() })
        subPanelContainer.addView(header)

        val statusTv = TextView(this).apply {
            val modeInfo = if (settings.aiApiKey.isNotBlank()) {
                "AI API چالاکە • Online AI ready"
            } else {
                "دەقەکە هەڵبژێرە یان بنووسە و کرتە لە ئامرازێک بکە"
            }
            text = modeInfo
            setTextColor(currentTheme.hintTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setPadding(dp(10), dp(4), dp(10), dp(4))
        }
        subPanelContainer.addView(statusTv)

        val bodyScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(8))
        }

        // Row 1: Grammar & Paraphrase
        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
        }
        row1.addView(makeAiActionCard("✓ ڕاستکردنەوەی ڕێزمان\nGrammar Fix") {
            runAiTransform(statusTv) { text ->
                AiWritingAssistant.fixGrammar(text, settings.activeLanguage, settings)
            }
        })
        row1.addView(makeAiActionCard("🔄 داڕشتنەوەی دەق\nParaphrase") {
            runAiTransform(statusTv) { text ->
                AiWritingAssistant.paraphrase(text, settings.activeLanguage, settings)
            }
        })
        body.addView(row1)

        // Row 2: Tone Changer
        val toneLabel = TextView(this).apply {
            text = "گۆڕینی تۆنی نووسین / Tone Changer:"
            setTextColor(currentTheme.specialTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dp(2), dp(2), dp(2), dp(4))
        }
        body.addView(toneLabel)

        val toneRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        AiTone.entries.forEach { tone ->
            toneRow.addView(makeChipButton(tone.labelKu) {
                runAiTransform(statusTv) { text ->
                    AiWritingAssistant.changeTone(text, tone, settings.activeLanguage, settings)
                }
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
            })
        }
        body.addView(toneRow)

        // Row 3: Quick Translator
        val trLabel = TextView(this).apply {
            text = "وەرگێڕی خێرا / Instant Translate:"
            setTextColor(currentTheme.specialTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dp(2), dp(2), dp(2), dp(4))
        }
        body.addView(trLabel)

        val targetLangs = listOf("en" to "ئینگلیزی", "ckb" to "کوردی", "ar" to "عەرەبی", "fa" to "فارسی", "tr" to "تورکی")
        val trRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        targetLangs.forEach { (code, label) ->
            trRow.addView(makeChipButton(label) {
                runAiTransform(statusTv) { text ->
                    val src = if (text.any { it in '\u0600'..'\u06FF' }) {
                        if (settings.activeLanguage == KeyboardLanguage.ARABIC) "ar"
                        else if (settings.activeLanguage == KeyboardLanguage.PERSIAN) "fa"
                        else "ckb"
                    } else "en"
                    AiWritingAssistant.translate(text, src, code, settings)
                }
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(34), 1f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
            })
        }
        body.addView(trRow)

        bodyScroll.addView(body)
        subPanelContainer.addView(bodyScroll)
    }

    private fun runAiTransform(statusTv: TextView, transform: suspend (String) -> String) {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        val useSelection = selected.isNotEmpty()
        val targetText = if (useSelection) {
            selected
        } else {
            ic.getTextBeforeCursor(400, 0)?.toString().orEmpty()
        }
        if (targetText.isBlank()) {
            statusTv.text = "سەرەتا هەندێک دەق بنووسە!"
            return
        }
        statusTv.text = "چاوەڕوانبە... Processing..."
        serviceScope.launch {
            val result = transform(targetText)
            if (result.isBlank()) {
                statusTv.text = "پەیوەندی ئینتەرنێت نییە یان وەڵام نەبوو"
                return@launch
            }
            if (useSelection) {
                ic.commitText(result, 1)
            } else {
                ic.deleteSurroundingText(targetText.length, 0)
                ic.commitText(result, 1)
            }
            statusTv.text = "✓ تەواو بوو! Applied!"
        }
    }

    private fun makeAiActionCard(text: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextColor(currentTheme.keyTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            background = roundedDrawable(currentTheme.keyColor, 10f, currentTheme.borderColor)
            setPadding(dp(8), dp(10), dp(8), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            }
            setOnClickListener {
                playHapticAndSound()
                onClick()
            }
        }
    }

    private fun makeChipButton(label: String, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(currentTheme.keyTextColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            background = roundedDrawable(currentTheme.specialKeyColor, 7f, currentTheme.borderColor)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(30)
            ).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            }
            setOnClickListener {
                playHapticAndSound()
                onClick()
            }
        }
    }

    private fun updateSuggestions() {
        if (!::suggestionRow.isInitialized || !settings.showPredictions || isPasswordField || isNumberField) return
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        val lastWord = extractCurrentWord(before)
        val prevWord = extractPreviousWord(before)

        val userDict = settings.getUserDictionary(settings.activeLanguage.code)
        val preds = SmartDictionary.suggestions(
            lang = settings.activeLanguage,
            currentWord = lastWord,
            previousWord = prevWord,
            userWords = userDict,
            limit = 6
        )

        suggestionRow.removeAllViews()
        preds.forEachIndexed { idx, word ->
            val tv = TextView(this).apply {
                text = word
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                setTextColor(if (idx == 0) currentTheme.accentColor else currentTheme.keyTextColor)
                if (idx == 0) typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(14), dp(4), dp(14), dp(4))
                background = roundedDrawable(
                    if (idx == 0) currentTheme.keyColor else Color.TRANSPARENT,
                    14f
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(28)
                ).apply {
                    marginEnd = dp(6)
                }
                setOnClickListener {
                    playHapticAndSound()
                    applySuggestion(lastWord, word)
                }
            }
            suggestionRow.addView(tv)
        }
    }

    private fun applySuggestion(currentWord: String, chosen: String) {
        val ic = currentInputConnection ?: return
        if (currentWord.isNotEmpty()) {
            ic.deleteSurroundingText(currentWord.length, 0)
        }
        ic.commitText("$chosen ", 1)
        if (!isPasswordField) {
            settings.recordUserWord(settings.activeLanguage.code, chosen)
        }
        updateSuggestions()
    }

    override fun onKeyPressed(key: KeySpec) {
        val ic = currentInputConnection ?: return
        when (key.type) {
            KeyType.CHAR -> {
                ic.commitText(key.output, 1)
                if (isShiftActive && !isCapsLock && currentMode == KeyboardMode.ALPHA && !settings.activeLanguage.isRtl) {
                    isShiftActive = false
                    refreshKeyboardRows()
                }
                updateSuggestions()
            }
            KeyType.SPACE -> {
                val now = System.currentTimeMillis()
                val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
                val wordJustTyped = extractCurrentWord(before)

                if (settings.doubleSpacePeriod && now - lastSpaceClickMs < 350L && before.endsWith(" ") && before.length >= 2 && before[before.length - 2].isLetterOrDigit()) {
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(". ", 1)
                    if (settings.autoCapitalization && !settings.activeLanguage.isRtl && !isPasswordField) {
                        isShiftActive = true
                        refreshKeyboardRows()
                    }
                    lastSpaceClickMs = 0L
                } else {
                    if (wordJustTyped.isNotEmpty() && !isPasswordField) {
                        settings.recordUserWord(settings.activeLanguage.code, wordJustTyped)
                    }
                    ic.commitText(" ", 1)
                    if (settings.autoGrammarCheck && wordJustTyped.isNotEmpty() && !isPasswordField) {
                        val fixed = AiWritingAssistant.fixGrammarOffline(wordJustTyped, settings.activeLanguage)
                        if (fixed != wordJustTyped && fixed.isNotEmpty()) {
                            ic.deleteSurroundingText(wordJustTyped.length + 1, 0)
                            ic.commitText("$fixed ", 1)
                        }
                    }
                    lastSpaceClickMs = now
                }
                updateSuggestions()
            }
            KeyType.BACKSPACE -> onBackspaceRepeat()
            KeyType.SHIFT -> {
                val now = System.currentTimeMillis()
                if (!settings.activeLanguage.isRtl && now - lastShiftClickMs < 320L) {
                    isCapsLock = !isCapsLock
                    isShiftActive = isCapsLock
                } else {
                    if (isCapsLock) {
                        isCapsLock = false
                        isShiftActive = false
                    } else {
                        isShiftActive = !isShiftActive
                    }
                }
                lastShiftClickMs = now
                refreshKeyboardRows()
            }
            KeyType.ENTER -> {
                when (imeActionId) {
                    EditorInfo.IME_ACTION_SEARCH,
                    EditorInfo.IME_ACTION_SEND,
                    EditorInfo.IME_ACTION_GO,
                    EditorInfo.IME_ACTION_NEXT,
                    EditorInfo.IME_ACTION_DONE -> {
                        if (!ic.performEditorAction(imeActionId)) {
                            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
                        }
                    }
                    else -> ic.commitText("\n", 1)
                }
                if (settings.autoCapitalization && !settings.activeLanguage.isRtl && !isPasswordField) {
                    isShiftActive = true
                    refreshKeyboardRows()
                }
                updateSuggestions()
            }
            KeyType.MODE_SYMBOLS -> {
                currentMode = KeyboardMode.SYMBOLS_1
                refreshKeyboardRows()
            }
            KeyType.MODE_SYMBOLS_2 -> {
                currentMode = KeyboardMode.SYMBOLS_2
                refreshKeyboardRows()
            }
            KeyType.MODE_ALPHA -> {
                currentMode = KeyboardMode.ALPHA
                refreshKeyboardRows()
            }
            KeyType.LANGUAGE -> {
                val next = settings.nextEnabledLanguage()
                currentMode = KeyboardMode.ALPHA
                isShiftActive = false
                isCapsLock = false
                refreshKeyboardRows()
                updateSuggestions()
                Toast.makeText(this, next.displayName, Toast.LENGTH_SHORT).show()
            }
            KeyType.EMOJI -> togglePanel(PanelMode.EMOJI)
        }
    }

    override fun onKeyTextSelected(text: String) {
        currentInputConnection?.commitText(text, 1)
        playHapticAndSound()
        updateSuggestions()
    }

    override fun onBackspaceRepeat() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
        updateSuggestions()
    }

    override fun onSpaceCursorMove(deltaSteps: Int) {
        if (deltaSteps == 0) return
        val keyCode = if (deltaSteps > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        repeat(kotlin.math.abs(deltaSteps).coerceAtMost(6)) {
            sendDownUpKeyEvents(keyCode)
        }
    }

    override fun onGestureWord(swipedChars: String) {
        val userDict = settings.getUserDictionary(settings.activeLanguage.code)
        val matched = SmartDictionary.matchGesture(settings.activeLanguage, swipedChars, userDict)
        if (!matched.isNullOrEmpty()) {
            currentInputConnection?.commitText("$matched ", 1)
            settings.recordUserWord(settings.activeLanguage.code, matched)
            playHapticAndSound()
            updateSuggestions()
        }
    }

    override fun onLanguageSwipe(forward: Boolean) {
        val next = settings.nextEnabledLanguage()
        refreshKeyboardRows()
        Toast.makeText(this, next.displayName, Toast.LENGTH_SHORT).show()
    }

    override fun onKeyTouchFeedback(key: KeySpec) {
        playHapticAndSound()
    }

    private fun cycleQuickTheme() {
        val list = KeyboardThemes.all
        val idx = list.indexOfFirst { it.id == currentTheme.id }
        val next = list[(idx + 1) % list.size]
        settings.themeId = next.id
        currentTheme = next
        applyThemeAndRefresh()
        Toast.makeText(this, "${next.nameKu} (${next.nameEn})", Toast.LENGTH_SHORT).show()
    }

    private fun launchVoiceInput() {
        val intent = Intent(this, VoiceInputActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(VoiceInputActivity.EXTRA_LOCALE, settings.activeLanguage.speechLocale)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "گۆڕینی دەنگ بۆ دەق لەم ئامێرە بەردەست نییە", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSettingsApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun playHapticAndSound() {
        if (settings.vibrateOnKey) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                val ms = settings.vibrateDurationMs.toLong()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(ms)
                }
            } catch (_: Exception) {
            }
        }
        if (settings.soundOnKey) {
            try {
                val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.5f)
            } catch (_: Exception) {
            }
        }
    }

    private fun extractCurrentWord(before: String): String {
        val sb = StringBuilder()
        for (i in before.length - 1 downTo 0) {
            val ch = before[i]
            if (ch.isLetterOrDigit() || ch == '\'' || ch == '\u200C') {
                sb.append(ch)
            } else break
        }
        return sb.reverse().toString()
    }

    private fun extractPreviousWord(before: String): String {
        val trimmed = before.trimEnd()
        val lastSpace = trimmed.lastIndexOf(' ')
        val withoutCurrent = if (lastSpace >= 0) trimmed.substring(0, lastSpace).trimEnd() else return ""
        return extractCurrentWord(withoutCurrent)
    }

    private fun roundedDrawable(fillColor: Int, radiusDp: Float, strokeColor: Int? = null): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * resources.displayMetrics.density
            setColor(fillColor)
            if (strokeColor != null) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
