package com.example.speech2texttranslator.speech

import android.content.Context
import android.content.Intent
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SpeechHelper(context: Context) {
    private var speechRecognizer: SpeechRecognizer? = null

    private val _recognizedText = MutableStateFlow("")
    val recognizedText: StateFlow<String> = _recognizedText

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening

    private val _error = MutableStateFlow("")
    val error: StateFlow<String> = _error

    private val _recognitionStatus = MutableStateFlow("San sang")
    val recognitionStatus: StateFlow<String> = _recognitionStatus

    init {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) {
                    _isListening.value = true
                    _error.value = ""
                    emitStatus("Dang lang nghe...")
                }

                override fun onBeginningOfSpeech() {
                    emitStatus("Da nghe thay, dang xu ly...")
                }

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    emitStatus("Da nghe thay, dang xu ly ket qua...")
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    val errorMessage = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio error"
                        SpeechRecognizer.ERROR_CLIENT -> "Client error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                        SpeechRecognizer.ERROR_NETWORK -> "Network error"
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Khong nghe thay"
                        SpeechRecognizer.ERROR_SERVER -> "Server error"
                        else -> "Unknown error ($error)"
                    }
                    _error.value = errorMessage
                    emitStatus(errorMessage)
                    Log.e(TAG, "onError code=$error message=$errorMessage")
                }

                override fun onResults(results: android.os.Bundle?) {
                    _isListening.value = false
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val bestMatch = matches[0]
                        _recognizedText.value = bestMatch
                        emitStatus("Da nghe thay: $bestMatch -> dang dich...")
                        Log.d(TAG, "onResults bestMatch=$bestMatch allMatches=$matches")
                    } else {
                        emitStatus("Khong nghe thay")
                        Log.w(TAG, "onResults empty matches")
                    }
                }

                override fun onPartialResults(partialResults: android.os.Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val partialText = matches[0]
                        _recognizedText.value = partialText
                        emitStatus("Dang nghe: $partialText")
                        Log.d(TAG, "onPartialResults partial=$partialText")
                    }
                }

                override fun onEvent(eventType: Int, params: android.os.Bundle?) {
                    Log.d(TAG, "onEvent type=$eventType")
                }
            })
        } else {
            emitStatus("Thiet bi khong ho tro SpeechRecognizer")
            _error.value = "Speech recognition is not available on this device"
            Log.e(TAG, "SpeechRecognizer is not available")
        }
    }

    fun startListening(languageCode: String = "en-US") {
        if (speechRecognizer == null) {
            emitStatus("SpeechRecognizer chua san sang")
            return
        }

        _error.value = ""
        emitStatus("Bat dau nghe ($languageCode)...")
        Log.d(TAG, "startListening languageCode=$languageCode")

        val intent = Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, languageCode)
            putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _isListening.value = false
        emitStatus("Da dung nghe")
        Log.d(TAG, "stopListening")
    }

    fun clearText() {
        _recognizedText.value = ""
        _error.value = ""
        emitStatus("San sang")
    }

    fun destroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        Log.d(TAG, "destroy")
    }

    private fun emitStatus(status: String) {
        _recognitionStatus.value = status
        Log.d(TAG, "status=$status")
    }

    companion object {
        private const val TAG = "SpeechHelper"
    }
}
