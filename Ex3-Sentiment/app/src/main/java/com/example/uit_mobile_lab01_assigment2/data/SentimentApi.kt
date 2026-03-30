package com.example.uit_mobile_lab01_assigment2.data

import com.example.uit_mobile_lab01_assigment2.model.GenerateContentResponse
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

interface SentimentApi {

    @POST("v1/models/gemini-2.5-flash:generateContent")
    suspend fun analyzeSentiment(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse

    @POST("hf-inference/models/wonrax/phobert-base-vietnamese-sentiment")
    suspend fun analyzeSentimentPhoBert(
        @Header("Authorization") authorization: String,
        @Body request: PhoBertRequest
    ): List<List<PhoBertPrediction>>
}

@Serializable
data class GenerateContentRequest(
    val contents: List<Content>
)

@Serializable
data class Content(
    val parts: List<Part>
)

@Serializable
data class Part(
    val text: String
)

@Serializable
data class PhoBertRequest(
    val inputs: String
)

@Serializable
data class PhoBertPrediction(
    val label: String,
    val score: Double
)
