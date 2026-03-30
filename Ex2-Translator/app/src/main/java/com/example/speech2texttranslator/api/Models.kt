package com.example.speech2texttranslator.api

data class TranslationRequest(
    val q: String,
    val target: String,
    val source: String,
    val format: String = "text",
    val formality: String = "auto",
    val context: String = "",
    val instructions: String = "",
    val translationMemory: Boolean = true
)
