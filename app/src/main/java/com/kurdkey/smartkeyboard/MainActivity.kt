package com.kurdkey.smartkeyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kurdkey.smartkeyboard.data.AiTone
import com.kurdkey.smartkeyboard.data.AiWritingAssistant
import com.kurdkey.smartkeyboard.data.KeyboardLanguage
import com.kurdkey.smartkeyboard.data.KeyboardSettings
import com.kurdkey.smartkeyboard.data.KeyboardTheme
import com.kurdkey.smartkeyboard.data.KeyboardThemes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = KeyboardSettings(this)
        setContent {
            val colors = darkColorScheme(
                primary = Color(0xFF10B981),
                secondary = Color(0xFFF59E0B),
                tertiary = Color(0xFF38BDF8),
                background = Color(0xFF0B1120),
                surface = Color(0xFF111827),
                surfaceVariant = Color(0xFF1E293B)
            )
            MaterialTheme(colorScheme = colors) {
                KurdKeyApp(settings)
            }
        }
    }
}

private enum class AppTab(val icon: androidx.compose.ui.graphics.vector.ImageVector, val ku: String, val en: String) {
    HOME(Icons.Rounded.Home, "سەرەکی", "Home"),
    THEMES(Icons.Rounded.Palette, "ڕووکارەکان", "Themes"),
    AI_STUDIO(Icons.Rounded.AutoAwesome, "زیرەکی AI", "AI Studio"),
    SETTINGS(Icons.Rounded.Settings, "ڕێکخستن", "Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KurdKeyApp(settings: KeyboardSettings) {
    val context = LocalContext.current
    var isKu by remember { mutableStateOf(settings.uiLanguageIsKurdish) }
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var selectedThemeId by remember { mutableStateOf(settings.themeId) }

    var isImeEnabled by remember { mutableStateOf(isKurdKeyEnabled(context)) }
    var isImeSelected by remember { mutableStateOf(isKurdKeySelected(context)) }

    // Poll keyboard activation status smoothly while on Home tab
    LaunchedEffect(currentTab) {
        while (true) {
            isImeEnabled = isKurdKeyEnabled(context)
            isImeSelected = isKurdKeySelected(context)
            delay(1000L)
        }
    }

    val direction = if (isKu) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF10B981), Color(0xFFF59E0B))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Keyboard,
                                    contentDescription = null,
                                    tint = Color(0xFF0B1120),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isKu) "کوردکی • KurdKey" else "KurdKey Smart Keyboard",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                Text(
                                    text = if (isKu) "تەختەکلیلی زیرەکی کوردی بە AI" else "AI-Powered Kurdish Keyboard",
                                    fontSize = 11.sp,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                    },
                    actions = {
                        TextButton(onClick = {
                            isKu = !isKu
                            settings.uiLanguageIsKurdish = isKu
                        }) {
                            Text(
                                text = if (isKu) "EN" else "کوردی",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF59E0B)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF0F172A)
                    )
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0F172A)) {
                    AppTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(if (isKu) tab.ku else tab.en, maxLines = 1) }
                        )
                    }
                }
            },
            containerColor = Color(0xFF0B1120)
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    AppTab.HOME -> HomeTab(
                        isKu = isKu,
                        isImeEnabled = isImeEnabled,
                        isImeSelected = isImeSelected,
                        selectedTheme = KeyboardThemes.byId(selectedThemeId),
                        settings = settings,
                        onOpenThemes = { currentTab = AppTab.THEMES },
                        onOpenAi = { currentTab = AppTab.AI_STUDIO }
                    )
                    AppTab.THEMES -> ThemesTab(
                        isKu = isKu,
                        selectedThemeId = selectedThemeId,
                        onSelectTheme = { id ->
                            selectedThemeId = id
                            settings.themeId = id
                            Toast.makeText(
                                context,
                                if (isKu) "ڕووکارەکە گۆڕدرا!" else "Theme applied!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                    AppTab.AI_STUDIO -> AiStudioTab(
                        isKu = isKu,
                        settings = settings
                    )
                    AppTab.SETTINGS -> SettingsTab(
                        isKu = isKu,
                        settings = settings,
                        onThemeChanged = { selectedThemeId = settings.themeId }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTab(
    isKu: Boolean,
    isImeEnabled: Boolean,
    isImeSelected: Boolean,
    selectedTheme: KeyboardTheme,
    settings: KeyboardSettings,
    onOpenThemes: () -> Unit,
    onOpenAi: () -> Unit
) {
    val context = LocalContext.current
    var testText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF065F46), Color(0xFF0F172A), Color(0xFF78350F))
                        ),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (isKu) "بەخێربێیت بۆ کوردکی ✨" else "Welcome to KurdKey ✨",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isKu)
                            "خێراترین کیبۆردی کوردی (سۆرانی، کرمانجی، ئینگلیزی، عەرەبی، فارسی) لەگەڵ AI و ${KeyboardThemes.all.size} ڕووکاری جوان."
                        else
                            "Fast multilingual Kurdish keyboard with built-in AI tools, gesture typing, voice input, and ${KeyboardThemes.all.size} themes.",
                        fontSize = 13.sp,
                        color = Color(0xFFE2E8F0)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenThemes,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B))
                        ) {
                            Text(
                                text = if (isKu) "ڕووکارەکان" else "Themes",
                                color = Color(0xFF0B1120),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(onClick = onOpenAi) {
                            Text(
                                text = if (isKu) "ئامرازەکانی AI" else "AI Studio",
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Step 1: Enable Keyboard
        item {
            SetupStepCard(
                stepNumber = "1",
                title = if (isKu) "چالاککردنی کوردکی لە ڕێکخستنەکان" else "Enable KurdKey in Settings",
                subtitle = if (isKu)
                    "لە لیستی کیبۆردەکاندا KurdKey چالاک بکە"
                else
                    "Toggle on KurdKey in your Android Keyboard settings",
                done = isImeEnabled,
                buttonLabel = if (isImeEnabled) {
                    if (isKu) "چالاککراوە" else "Enabled"
                } else {
                    if (isKu) "چالاکی بکە" else "Enable Now"
                },
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(context, "Open Settings → Languages & Input", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        // Step 2: Select Keyboard
        item {
            SetupStepCard(
                stepNumber = "2",
                title = if (isKu) "هەڵبژاردنی کوردکی وەک کیبۆردی سەرەکی" else "Select KurdKey as Active Keyboard",
                subtitle = if (isKu)
                    "کلیک بکە و KurdKey لە لیستەکەدا هەڵبژێرە"
                else
                    "Tap to switch your active keyboard to KurdKey",
                done = isImeSelected,
                buttonLabel = if (isImeSelected) {
                    if (isKu) "هەڵبژێردراوە" else "Selected"
                } else {
                    if (isKu) "هەڵیبژێرە" else "Select Now"
                },
                onClick = {
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.showInputMethodPicker()
                }
            )
        }

        // Step 3: Test Typing Box
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                border = BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isKu) "تاقیکردنەوەی کیبۆردەکە" else "Try KurdKey Live",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = testText,
                        onValueChange = { testText = it },
                        placeholder = {
                            Text(if (isKu) "لێرە بنووسە بۆ تاقیکردنەوە... سڵاو کوردستان!" else "Tap here to test typing...")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            }
        }

        // Quick Stats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChipCard(
                    modifier = Modifier.weight(1f),
                    value = "${KeyboardThemes.all.size}",
                    label = if (isKu) "ڕووکار" else "Themes"
                )
                StatChipCard(
                    modifier = Modifier.weight(1f),
                    value = "${settings.enabledLanguages.size}",
                    label = if (isKu) "زمان" else "Languages"
                )
                StatChipCard(
                    modifier = Modifier.weight(1f),
                    value = "${settings.getClipboardHistory().size}",
                    label = if (isKu) "کلیپبۆرد" else "Clips"
                )
            }
        }

        // Active Theme Preview
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenThemes() }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isKu) "ڕووکاری ئێستا: ${selectedTheme.nameKu}" else "Active Theme: ${selectedTheme.nameEn}",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = if (isKu) "گۆڕین ←" else "Change →",
                            color = Color(0xFF10B981),
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    MiniKeyboardPreview(selectedTheme, modifier = Modifier.height(68.dp))
                }
            }
        }
    }
}

@Composable
private fun SetupStepCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    done: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        border = BorderStroke(1.dp, if (done) Color(0xFF10B981) else Color(0xFF1E293B))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (done) Color(0xFF10B981) else Color(0xFF1E293B)),
                contentAlignment = Alignment.Center
            ) {
                if (done) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF0B1120))
                } else {
                    Text(stepNumber, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                Text(subtitle, fontSize = 12.sp, color = Color(0xFF94A3B8))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (done) Color(0xFF1E293B) else Color(0xFF10B981)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    buttonLabel,
                    color = if (done) Color(0xFF10B981) else Color(0xFF0B1120),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun StatChipCard(modifier: Modifier, value: String, label: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        border = BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B))
            Text(label, fontSize = 11.sp, color = Color(0xFF94A3B8))
        }
    }
}

@Composable
private fun ThemesTab(
    isKu: Boolean,
    selectedThemeId: String,
    onSelectTheme: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") KeyboardThemes.all
        else KeyboardThemes.all.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KeyboardThemes.categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat, fontSize = 12.sp) }
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { theme ->
                val isSelected = theme.id == selectedThemeId
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                    border = BorderStroke(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) Color(0xFF10B981) else Color(0xFF1E293B)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTheme(theme.id) }
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        MiniKeyboardPreview(theme, modifier = Modifier.height(62.dp))
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isKu) theme.nameKu else theme.nameEn,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniKeyboardPreview(theme: KeyboardTheme, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(theme.backgroundColor), Color(theme.backgroundEndColor))
                )
            )
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        val rowCounts = listOf(8, 7, 6)
        rowCounts.forEach { count ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                repeat(count) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(theme.keyColor))
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(theme.specialKeyColor))
            )
            Box(
                modifier = Modifier
                    .weight(3.6f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(theme.keyColor))
            )
            Box(
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(theme.accentColor))
            )
        }
    }
}

@Composable
private fun AiStudioTab(isKu: Boolean, settings: KeyboardSettings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var outputText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var targetLang by remember { mutableStateOf(settings.translateTargetLang) }
    var apiEndpoint by remember { mutableStateOf(settings.aiApiEndpoint) }
    var apiKey by remember { mutableStateOf(settings.aiApiKey) }
    var apiModel by remember { mutableStateOf(settings.aiModel) }

    fun runTask(block: suspend () -> String) {
        if (inputText.isBlank()) return
        isLoading = true
        scope.launch {
            outputText = block()
            isLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isKu) "ستۆدیۆی زیرەکی دەستکرد (AI Studio)" else "KurdKey AI Writing Studio",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White
            )
            Text(
                text = if (isKu)
                    "ڕاستکردنەوەی ڕێزمان، داڕشتنەوە، گۆڕینی تۆن و وەرگێڕانی خێرا"
                else
                    "Grammar check, paraphrasing, tone changing, and instant translation",
                fontSize = 12.sp,
                color = Color(0xFF94A3B8)
            )
        }

        item {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text(if (isKu) "دەقەکەت لێرە بنووسە" else "Enter your text") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        runTask { AiWritingAssistant.fixGrammar(inputText, detectLang(inputText), settings) }
                    }
                ) {
                    Text(if (isKu) "ڕێزمان ✓" else "Fix Grammar", maxLines = 1)
                }
                Button(
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                    onClick = {
                        runTask { AiWritingAssistant.paraphrase(inputText, detectLang(inputText), settings) }
                    }
                ) {
                    Text(if (isKu) "داڕشتنەوە" else "Paraphrase", color = Color(0xFF0B1120), maxLines = 1)
                }
            }
        }

        item {
            Text(
                text = if (isKu) "گۆڕینی تۆنی نووسین:" else "Tone Changer:",
                color = Color(0xFFCBD5E1),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiTone.entries.forEach { tone ->
                    OutlinedButton(onClick = {
                        runTask {
                            AiWritingAssistant.changeTone(inputText, tone, detectLang(inputText), settings)
                        }
                    }) {
                        Text(if (isKu) tone.labelKu else tone.labelEn)
                    }
                }
            }
        }

        item {
            Text(
                text = if (isKu) "وەرگێڕانی خێرا بۆ:" else "Instant Translate to:",
                color = Color(0xFFCBD5E1),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiWritingAssistant.supportedTranslateLangs.forEach { lang ->
                    FilterChip(
                        selected = targetLang == lang.code,
                        onClick = {
                            targetLang = lang.code
                            settings.translateTargetLang = lang.code
                        },
                        label = { Text(if (isKu) lang.labelKu else lang.labelEn, fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                onClick = {
                    runTask {
                        val src = detectLang(inputText).code
                        AiWritingAssistant.translate(inputText, src, targetLang, settings)
                    }
                }
            ) {
                Icon(Icons.Rounded.Translate, contentDescription = null, tint = Color(0xFF0B1120))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isKu) "وەرگێڕان بکە" else "Translate Now",
                    color = Color(0xFF0B1120),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (isLoading || outputText.isNotBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isKu) "ئەنجام" else "Result",
                                color = Color(0xFF10B981),
                                fontWeight = FontWeight.Bold
                            )
                            if (outputText.isNotBlank()) {
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("KurdKey AI", outputText))
                                    Toast.makeText(context, if (isKu) "کۆپی کرا!" else "Copied!", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp))
                        } else {
                            Text(outputText, color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
            }
        }

        // Optional Custom LLM API
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
                border = BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isKu) "بەستنەوەی APIـی AI (ئارەزوومەندانە)" else "Custom AI API (Optional)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isKu)
                            "بەبێ کلیل هەموو ئامرازەکان بە شێوەی ناوخۆیی و وەرگێڕی خۆڕایی کاردەکەن. بۆ AIـی بەهێزتر دەتوانیت کلیلی OpenAI-compatible دابنێیت."
                        else
                            "Offline tools & free translation work without a key. Add any OpenAI-compatible key for advanced AI rewriting.",
                        fontSize = 11.5.sp,
                        color = Color(0xFF94A3B8)
                    )
                    OutlinedTextField(
                        value = apiEndpoint,
                        onValueChange = { apiEndpoint = it },
                        label = { Text("Endpoint URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = apiModel,
                        onValueChange = { apiModel = it },
                        label = { Text("Model") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            settings.aiApiEndpoint = apiEndpoint
                            settings.aiModel = apiModel
                            settings.aiApiKey = apiKey
                            Toast.makeText(context, if (isKu) "پاشەکەوت کرا!" else "Saved!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isKu) "پاشەکەوتکردن" else "Save AI Settings")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    isKu: Boolean,
    settings: KeyboardSettings,
    onThemeChanged: () -> Unit
) {
    val context = LocalContext.current
    var enabledLangs by remember { mutableStateOf(settings.enabledLanguages.toSet()) }
    var showNumberRow by remember { mutableStateOf(settings.showNumberRow) }
    var showBorders by remember { mutableStateOf(settings.showKeyBorders) }
    var showPopup by remember { mutableStateOf(settings.showPopupPreview) }
    var vibrate by remember { mutableStateOf(settings.vibrateOnKey) }
    var vibrateMs by remember { mutableIntStateOf(settings.vibrateDurationMs) }
    var sound by remember { mutableStateOf(settings.soundOnKey) }
    var autoCaps by remember { mutableStateOf(settings.autoCapitalization) }
    var gesture by remember { mutableStateOf(settings.gestureTyping) }
    var predictions by remember { mutableStateOf(settings.showPredictions) }
    var autoGrammar by remember { mutableStateOf(settings.autoGrammarCheck) }
    var doubleSpace by remember { mutableStateOf(settings.doubleSpacePeriod) }
    var kurdishDigits by remember { mutableStateOf(settings.kurdishDigits) }
    var heightScale by remember { mutableFloatStateOf(settings.heightScale) }
    var fontScale by remember { mutableFloatStateOf(settings.fontScale) }
    var cornerRadius by remember { mutableFloatStateOf(settings.cornerRadiusDp) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(settings.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, if (isKu) "پاشکەوت کرا!" else "Backup saved!", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (settings.importBackupJson(json)) {
                    enabledLangs = settings.enabledLanguages.toSet()
                    showNumberRow = settings.showNumberRow
                    showBorders = settings.showKeyBorders
                    showPopup = settings.showPopupPreview
                    vibrate = settings.vibrateOnKey
                    vibrateMs = settings.vibrateDurationMs
                    sound = settings.soundOnKey
                    autoCaps = settings.autoCapitalization
                    gesture = settings.gestureTyping
                    predictions = settings.showPredictions
                    autoGrammar = settings.autoGrammarCheck
                    doubleSpace = settings.doubleSpacePeriod
                    kurdishDigits = settings.kurdishDigits
                    heightScale = settings.heightScale
                    fontScale = settings.fontScale
                    cornerRadius = settings.cornerRadiusDp
                    onThemeChanged()
                    Toast.makeText(context, if (isKu) "زانیارییەکان گەڕێندرانەوە!" else "Backup restored!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Invalid backup file", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Restore failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Languages
        item {
            SectionCard(title = if (isKu) "زمانە چالاکەکان" else "Enabled Languages") {
                KeyboardLanguage.entries.forEach { lang ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val updated = enabledLangs.toMutableSet()
                                if (updated.contains(lang) && updated.size > 1) {
                                    updated.remove(lang)
                                } else {
                                    updated.add(lang)
                                }
                                enabledLangs = updated
                                settings.enabledLanguages = updated.toList()
                                if (!updated.contains(settings.activeLanguage)) {
                                    settings.activeLanguage = updated.first()
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = enabledLangs.contains(lang),
                            onCheckedChange = { checked ->
                                val updated = enabledLangs.toMutableSet()
                                if (!checked && updated.size > 1) updated.remove(lang)
                                else if (checked) updated.add(lang)
                                enabledLangs = updated
                                settings.enabledLanguages = updated.toList()
                            }
                        )
                        Text(lang.displayName, color = Color.White, fontSize = 14.sp)
                    }
                }
            }
        }

        // Layout Sliders
        item {
            SectionCard(title = if (isKu) "قەبارە و شێواز" else "Size & Appearance") {
                LabeledSlider(
                    label = if (isKu) "بەرزی کیبۆرد: ${(heightScale * 100).toInt()}%" else "Keyboard Height: ${(heightScale * 100).toInt()}%",
                    value = heightScale,
                    range = 0.80f..1.35f
                ) {
                    heightScale = it
                    settings.heightScale = it
                }
                LabeledSlider(
                    label = if (isKu) "قەبارەی فۆنت: ${(fontScale * 100).toInt()}%" else "Font Size: ${(fontScale * 100).toInt()}%",
                    value = fontScale,
                    range = 0.80f..1.35f
                ) {
                    fontScale = it
                    settings.fontScale = it
                }
                LabeledSlider(
                    label = if (isKu) "گۆشەی دوگمەکان: ${cornerRadius.toInt()}dp" else "Key Corners: ${cornerRadius.toInt()}dp",
                    value = cornerRadius,
                    range = 0f..18f
                ) {
                    cornerRadius = it
                    settings.cornerRadiusDp = it
                }
            }
        }

        // Toggles
        item {
            SectionCard(title = if (isKu) "تایبەتمەندییەکانی نووسین" else "Typing Preferences") {
                ToggleRow(if (isKu) "ڕیزی ژمارەکان" else "Number Row", showNumberRow) {
                    showNumberRow = it; settings.showNumberRow = it
                }
                ToggleRow(if (isKu) "چوارچێوەی دوگمەکان" else "Key Borders", showBorders) {
                    showBorders = it; settings.showKeyBorders = it
                }
                ToggleRow(if (isKu) "پیشاندانی پیت لەکاتی داگرتن" else "Key Popup Preview", showPopup) {
                    showPopup = it; settings.showPopupPreview = it
                }
                ToggleRow(if (isKu) "پێشبینیکردنی وشەکان" else "Smart Predictions", predictions) {
                    predictions = it; settings.showPredictions = it
                }
                ToggleRow(if (isKu) "نووسین بە خلیسکاندن (Gesture)" else "Gesture / Swipe Typing", gesture) {
                    gesture = it; settings.gestureTyping = it
                }
                ToggleRow(if (isKu) "گەورەکردنی خۆکارانە (ئینگلیزی)" else "Auto-Capitalization (English)", autoCaps) {
                    autoCaps = it; settings.autoCapitalization = it
                }
                ToggleRow(if (isKu) "دوو سپەیس بۆ خاڵ" else "Double-Space Period", doubleSpace) {
                    doubleSpace = it; settings.doubleSpacePeriod = it
                }
                ToggleRow(if (isKu) "ژمارەی کوردی (١٢٣)" else "Kurdish Digits (١٢٣)", kurdishDigits) {
                    kurdishDigits = it; settings.kurdishDigits = it
                }
                ToggleRow(if (isKu) "ڕاستکردنەوەی خۆکارانەی ڕێزمان" else "Auto Grammar Check (off = faster)", autoGrammar) {
                    autoGrammar = it; settings.autoGrammarCheck = it
                }
                ToggleRow(if (isKu) "لەرینەوە لەکاتی داگرتن" else "Haptic Vibration", vibrate) {
                    vibrate = it; settings.vibrateOnKey = it
                }
                if (vibrate) {
                    LabeledSlider(
                        label = if (isKu) "هێزی لەرینەوە: ${vibrateMs}ms" else "Vibration: ${vibrateMs}ms",
                        value = vibrateMs.toFloat(),
                        range = 5f..50f
                    ) {
                        vibrateMs = it.toInt()
                        settings.vibrateDurationMs = it.toInt()
                    }
                }
                ToggleRow(if (isKu) "دەنگی دوگمەکان" else "Key Click Sound", sound) {
                    sound = it; settings.soundOnKey = it
                }
            }
        }

        // Backup & Restore
        item {
            SectionCard(title = if (isKu) "پاراستن و گەڕاندنەوەی زانیارییەکان" else "Backup & Restore") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = { exportLauncher.launch("kurdkey-backup.json") }
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isKu) "پاشکەوت" else "Backup")
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isKu) "گەڕاندنەوە" else "Restore")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF111827)),
        border = BorderStroke(1.dp, Color(0xFF1E293B))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFFF59E0B))
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(label, color = Color(0xFFCBD5E1), fontSize = 12.5.sp)
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

private fun detectLang(text: String): KeyboardLanguage {
    return if (text.any { it in '\u0600'..'\u06FF' }) KeyboardLanguage.KURDISH_SORANI
    else KeyboardLanguage.ENGLISH
}

private fun isKurdKeyEnabled(context: Context): Boolean {
    return try {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.enabledInputMethodList.any { it.packageName == context.packageName }
    } catch (_: Exception) {
        false
    }
}

private fun isKurdKeySelected(context: Context): Boolean {
    return try {
        val current = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        current?.contains(context.packageName) == true
    } catch (_: Exception) {
        false
    }
}
