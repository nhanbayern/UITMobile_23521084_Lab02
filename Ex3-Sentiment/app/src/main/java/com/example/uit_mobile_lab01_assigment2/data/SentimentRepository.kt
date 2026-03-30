package com.example.uit_mobile_lab01_assigment2.data

import android.util.Log
import com.example.uit_mobile_lab01_assigment2.BuildConfig
import com.example.uit_mobile_lab01_assigment2.model.SentimentResult
import retrofit2.HttpException

class SentimentRepository(
    private val geminiApi: SentimentApi,
    private val phoBertApi: SentimentApi
) {
    private val apiKey = BuildConfig.GEMINI_API_KEY
    private val huggingToken = BuildConfig.HUGGING_TOKEN

    suspend fun analyzeSentiment(sentence: String): SentimentResult {
        Log.d("API_KEY_DEBUG", "API_KEY from BuildConfig: $apiKey")
        Log.d("API_KEY_DEBUG", "API_KEY is empty: ${apiKey.isEmpty()}")
        Log.d("API_KEY_DEBUG", "API_KEY length: ${apiKey.length}")

        return try {
            val prompt = "Classify the sentiment of the following sentence. Respond ONLY with one word: Positive, Negative, or Neutral. Sentence: \"$sentence\""
            Log.d("SentimentRepository", "Prompt: $prompt")

            val request = GenerateContentRequest(
                contents = listOf(
                    Content(
                        parts = listOf(
                            Part(text = prompt)
                        )
                    )
                )
            )
            Log.d("SentimentRepository", "Request created successfully")
            Log.d("SentimentRepository", "Making API call with key length: ${apiKey.length}")
            Log.d("SentimentRepository", "API key preview: ${if (apiKey.length > 10) apiKey.substring(0, 10) + "..." else "key too short"}")

            val response = geminiApi.analyzeSentiment(apiKey, request)
            Log.d("SentimentRepository", "API Response received: $response")

            val sentiment = response.candidates[0].content.parts[0].text.trim()
            Log.d("SentimentRepository", "Extracted sentiment: $sentiment")

            val (emoji, colorResId) = sentimentToVisuals(sentiment)

            SentimentResult(
                sentiment = sentiment,
                emoji = emoji,
                colorResId = colorResId
            )
        } catch (e: HttpException) {
            Log.e("SentimentRepository", "HTTP Error Code: ${e.code()}")
            Log.e("SentimentRepository", "HTTP Error Message: ${e.message()}")
            try {
                val errorBody = e.response()?.errorBody()?.string()
                Log.e("SentimentRepository", "HTTP Response Body: $errorBody")
            } catch (ex: Exception) {
                Log.e("SentimentRepository", "Could not read error body: ${ex.message}")
            }
            Log.e("SentimentRepository", "Full request URL would be: https://generativelanguage.googleapis.com/v1/models/gemini-1.5-flash:generateContent?key=$apiKey")
            throw e
        } catch (e: Exception) {
            Log.e("SentimentRepository", "Error analyzing sentiment: ${e.message}", e)
            throw e
        }
    }

    suspend fun analyzeSentimentPhoBert(sentence: String): SentimentResult {
        if (huggingToken.isBlank()) {
            throw IllegalStateException("Missing HUGGING_TOKEN in local.properties")
        }

        return try {
            val response = phoBertApi.analyzeSentimentPhoBert(
                authorization = "Bearer $huggingToken",
                request = PhoBertRequest(inputs = sentence)
            )

            val topPrediction = response.firstOrNull()
                ?.maxByOrNull { it.score }
                ?: throw IllegalStateException("PhoBERT response is empty")

            val sentiment = when (topPrediction.label.uppercase()) {
                "POS" -> "Positive"
                "NEG" -> "Negative"
                else -> "Neutral"
            }

            val (emoji, colorResId) = sentimentToVisuals(sentiment)

            SentimentResult(
                sentiment = "$sentiment (${topPrediction.label}: ${"%.3f".format(topPrediction.score)})",
                emoji = emoji,
                colorResId = colorResId
            )
        } catch (e: Exception) {
            Log.e("SentimentRepository", "Error analyzing PhoBERT sentiment: ${e.message}", e)
            throw e
        }
    }

    private fun sentimentToVisuals(sentiment: String): Pair<String, Int> {
        return when {
            sentiment.contains("Positive", ignoreCase = true) -> "😀" to 0xFF2ECC71.toInt()
            sentiment.contains("Negative", ignoreCase = true) -> "☹️" to 0xFFE74C3C.toInt()
            else -> "😐" to 0xFF95A5A6.toInt()
        }
    }
}
