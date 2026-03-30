package com.example.speech2texttranslator.api

import android.util.Log
import com.example.speech2texttranslator.BuildConfig
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

/**
 * Repository for Translation API operations
 * Handles API calls and error handling
 */
class TranslationRepository(
    private val apiService: ApiService = RetrofitClient.apiService
) {
    /**
     * Translate text from source language to target language
     * @param text Text to translate
     * @param sourceLanguage Source language code (e.g., "en")
     * @param targetLanguage Target language code (e.g., "vi")
     * @return Result containing translated text or exception
     */
    suspend fun translate(
        text: String,
        sourceLanguage: String,
        targetLanguage: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (text.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Text cannot be empty"))
        }

        // Avoid unnecessary API call that some providers reject as bad request.
        if (sourceLanguage == targetLanguage) {
            return@withContext Result.success(text.trim())
        }

        val apiKey = BuildConfig.TRANS_API_KEY.trim()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(Exception("TRANS_API_KEY is missing. Add it in local.properties."))
        }

        try {
            val request = TranslationRequest(
                q = text,
                source = sourceLanguage,
                target = targetLanguage,
                format = "text",
                formality = "auto",
                context = "speech translator demo",
                instructions = "Keep the translation natural and easy to understand."
            )

            val response = apiService.translate("Bearer $apiKey", request)
            if (!response.isSuccessful) {
                val serverMessage = response.errorBody()?.string()?.trim().orEmpty()
                val parsedServerError = parseServerError(serverMessage)
                val message = when (response.code()) {
                    400 -> parsedServerError ?: "Bad request. Please check text and selected language pair."
                    401, 403 -> parsedServerError ?: "Authorization failed. Verify TRANS_API_KEY."
                    429 -> "Rate limit exceeded. Please wait and try again."
                    in 500..599 -> "Translation server is temporarily unavailable."
                    else -> parsedServerError ?: "Translation failed (HTTP ${response.code()})."
                }
                Log.e("TranslationRepo", "HTTP ${response.code()} errorBody=$serverMessage")
                return@withContext Result.failure(Exception(message))
            }

            val rawBody = response.body()?.string()?.trim().orEmpty()
            if (rawBody.isEmpty()) {
                return@withContext Result.failure(Exception("Invalid server response: empty body."))
            }

            val translatedText = parseTranslatedText(rawBody)
                ?: return@withContext Result.failure(Exception("Server returned invalid response format. Please try again later."))

            Result.success(translatedText)
        } catch (e: IOException) {
            Result.failure(Exception("Network error. Please check your internet connection.", e))
        } catch (e: Exception) {
            Result.failure(Exception("Translation failed: ${e.message ?: "Unknown error"}", e))
        }
    }

    private fun parseTranslatedText(rawBody: String): String? {
        return try {
            val json = JSONObject(rawBody)

            // Langbly v2 shape: data.translations[0].translatedText
            val nested = json.optJSONObject("data")
                ?.optJSONArray("translations")
                ?.optJSONObject(0)
                ?.optString("translatedText", "")
                ?.trim()
                .orEmpty()
            if (nested.isNotBlank()) return nested

            // Backward-compatible fallback: translatedText at root
            val root = json.optString("translatedText", "").trim()
            root.takeIf { it.isNotBlank() }
        } catch (_: JSONException) {
            null
        }
    }

    private fun parseServerError(errorBody: String): String? {
        if (errorBody.isBlank()) return null
        return try {
            val json = JSONObject(errorBody)
            val errorNode = json.opt("error")
            when (errorNode) {
                is JSONObject -> errorNode.optString("message", "").trim().ifBlank { errorNode.toString() }
                is String -> errorNode.trim()
                else -> json.optString("message", "").trim()
            }.ifBlank { null }
        } catch (_: JSONException) {
            errorBody.take(180)
        }
    }
}
