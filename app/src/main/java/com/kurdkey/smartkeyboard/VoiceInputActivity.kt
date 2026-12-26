package com.kurdkey.smartkeyboard

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class VoiceInputActivity : ComponentActivity() {

    private val speechLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val best = matches?.firstOrNull()
                if (!best.isNullOrBlank()) {
                    onResultCallback?.invoke(best)
                }
            }
            finish()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val locale = intent.getStringExtra(EXTRA_LOCALE) ?: "ckb-IQ"
        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "قسە بکە • Speak now")
        }
        try {
            speechLauncher.launch(speechIntent)
        } catch (_: Exception) {
            Toast.makeText(this, "خزمەتگوزاری دەنگ بەردەست نییە", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    companion object {
        const val EXTRA_LOCALE = "extra_locale"
        var onResultCallback: ((String?) -> Unit)? = null
    }
}
