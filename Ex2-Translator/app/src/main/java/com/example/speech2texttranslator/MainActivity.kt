package com.example.speech2texttranslator

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.speech2texttranslator.api.TranslationRepository
import com.example.speech2texttranslator.speech.SpeechHelper
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var speechHelper: SpeechHelper
    private lateinit var translationRepository: TranslationRepository

    private lateinit var sourceLanguageSpinner: Spinner
    private lateinit var targetLanguageSpinner: Spinner
    private lateinit var originalTextView: TextView
    private lateinit var translatedTextView: TextView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private lateinit var translateButton: Button
    private lateinit var listeningIndicator: TextView
    private lateinit var errorTextView: TextView
    private lateinit var loadingProgressBar: ProgressBar

    private lateinit var permissionLauncher: ActivityResultLauncher<String>

    private var sourceLanguage = "en"
    private var targetLanguage = "vi"
    private var isListening = false

    private val languages = mapOf(
        "en" to "English",
        "vi" to "Vietnamese",
        "zh" to "Chinese",
        "ja" to "Japanese",
        "ko" to "Korean",
        "fr" to "French",
        "de" to "German",
        "es" to "Spanish",
        "ru" to "Russian",
        "ar" to "Arabic"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        speechHelper = SpeechHelper(this)
        translationRepository = TranslationRepository()

        initializeViews()
        setupSpinners()
        setupListeners()
        setupPermissionLauncher()

        listeningIndicator.visibility = View.VISIBLE
        listeningIndicator.text = "San sang"

        observeSpeechHelper()
    }

    private fun initializeViews() {
        sourceLanguageSpinner = findViewById(R.id.sourceLanguageSpinner)
        targetLanguageSpinner = findViewById(R.id.targetLanguageSpinner)
        originalTextView = findViewById(R.id.originalTextView)
        translatedTextView = findViewById(R.id.translatedTextView)
        startButton = findViewById(R.id.startButton)
        stopButton = findViewById(R.id.stopButton)
        translateButton = findViewById(R.id.translateButton)
        listeningIndicator = findViewById(R.id.listeningIndicator)
        errorTextView = findViewById(R.id.errorTextView)
        loadingProgressBar = findViewById(R.id.loadingProgressBar)
    }

    private fun setupSpinners() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, languages.values.toList())
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        sourceLanguageSpinner.adapter = adapter
        targetLanguageSpinner.adapter = adapter

        sourceLanguageSpinner.setSelection(languages.keys.indexOf(sourceLanguage))
        targetLanguageSpinner.setSelection(languages.keys.indexOf(targetLanguage))

        sourceLanguageSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                sourceLanguage = languages.keys.elementAt(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        targetLanguageSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                targetLanguage = languages.keys.elementAt(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupListeners() {
        startButton.setOnClickListener { startRecording() }
        stopButton.setOnClickListener { stopRecording() }
        translateButton.setOnClickListener { translateText() }
        originalTextView.setOnClickListener { showRawInputDialog() }
    }

    private fun setupPermissionLauncher() {
        permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                errorTextView.visibility = View.GONE
            } else {
                errorTextView.text = "⚠️ Microphone permission denied"
                errorTextView.visibility = View.VISIBLE
            }
        }
    }

    private fun observeSpeechHelper() {
        lifecycleScope.launch {
            speechHelper.recognizedText.collect { text ->
                if (text.isNotEmpty()) {
                    originalTextView.text = text
                    Log.d("MainActivity", "recognizedText=$text")
                    // Avoid API spam from partial results while recognizer is still listening.
                    if (!isListening) {
                        translateText()
                    }
                }
            }
        }

        lifecycleScope.launch {
            speechHelper.recognitionStatus.collect { status ->
                listeningIndicator.visibility = View.VISIBLE
                listeningIndicator.text = status
                Log.d("MainActivity", "recognitionStatus=$status")
            }
        }

        lifecycleScope.launch {
            speechHelper.error.collect { error ->
                if (error.isNotEmpty()) {
                    errorTextView.text = "Status: $error"
                    errorTextView.visibility = View.VISIBLE
                    Log.e("MainActivity", "speechError=$error")
                }
            }
        }

        lifecycleScope.launch {
            speechHelper.isListening.collect { listening ->
                isListening = listening
                startButton.isEnabled = !listening
                stopButton.isEnabled = listening
            }
        }
    }

    private fun startRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }

        speechHelper.clearText()
        originalTextView.text = ""
        translatedTextView.text = ""
        errorTextView.visibility = View.GONE
        val speechLang = getLanguageCode(sourceLanguage)
        Log.d("MainActivity", "startRecording sourceLanguage=$sourceLanguage speechLang=$speechLang")
        speechHelper.startListening(speechLang)
    }

    private fun stopRecording() {
        speechHelper.stopListening()
    }

    private fun translateText() {
        val text = originalTextView.text.toString().trim()
        if (text.isEmpty()) {
            errorTextView.text = "⚠️ Please enter or speak some text first"
            errorTextView.visibility = View.VISIBLE
            return
        }

        loadingProgressBar.visibility = View.VISIBLE
        translateButton.isEnabled = false
        errorTextView.visibility = View.GONE

        lifecycleScope.launch {
            val result = translationRepository.translate(text, sourceLanguage, targetLanguage)
            result.onSuccess { translated ->
                translatedTextView.text = translated
                errorTextView.visibility = View.GONE
            }
            result.onFailure { e ->
                val errorMsg = e.message ?: "Unknown error occurred"
                errorTextView.text = "⚠️ $errorMsg"
                errorTextView.visibility = View.VISIBLE
                android.util.Log.e("MainActivity", "Translation failed: $errorMsg", e)
            }
            loadingProgressBar.visibility = View.GONE
            translateButton.isEnabled = true
        }
    }

    private fun showRawInputDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setText(originalTextView.text.toString())
            setSelection(text.length)
            minLines = 3
        }

        AlertDialog.Builder(this)
            .setTitle("Nhap text de test dich")
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val rawText = input.text.toString().trim()
                originalTextView.text = rawText
                translatedTextView.text = ""
                errorTextView.visibility = View.GONE
                Log.d("MainActivity", "manualRawText=$rawText")
            }
            .setNegativeButton("Huy", null)
            .show()
    }

    override fun onDestroy() {
        speechHelper.destroy()
        super.onDestroy()
    }

    private fun getLanguageCode(language: String): String {
        return when (language) {
            "vi" -> "vi-VN"
            "zh" -> "zh-CN"
            "ja" -> "ja-JP"
            "ko" -> "ko-KR"
            "fr" -> "fr-FR"
            "de" -> "de-DE"
            "es" -> "es-ES"
            "ru" -> "ru-RU"
            "ar" -> "ar-SA"
            else -> "en-US"
        }
    }
}