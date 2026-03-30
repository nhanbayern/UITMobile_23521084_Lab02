package com.example.uit_mobile_lab01_assigment2.model

import kotlinx.serialization.Serializable

@Serializable
data class GenerateContentResponse(
    val candidates: List<Candidate>
)

@Serializable
data class Candidate(
    val content: Content
)

@Serializable
data class Content(
    val parts: List<Part>
)

@Serializable
data class Part(
    val text: String
)

data class SentimentResult(
    val sentiment: String,
    val emoji: String,
    val colorResId: Int
)

