# Sentiment Analysis Android App (Gemini + PhoBERT)

## Overview

Single Android app that classifies input sentences as Positive, Negative, or Neutral and lets you pick the provider: Google Gemini 2.5 Flash or HuggingFace PhoBERT for Vietnamese.

## Demo

- Video & screenshots: see [project root README](../README.md) or the shared Drive folder.

## Architecture

- MVVM with a shared `SentimentRepository` supporting both providers.
- Retrofit clients: Gemini at `https://generativelanguage.googleapis.com/`; PhoBERT at `https://router.huggingface.co/`.
- OkHttp interceptors log JSON request/response bodies for debugging.

## Project Structure (high level)

- `ui/MainActivity.kt`: Provider toggle (Gemini/PhoBERT) + observe results.
- `ui/MainViewModel.kt`: Builds Retrofit clients, switches provider, handles loading/error state.
- `data/SentimentRepository.kt`: Calls Gemini or PhoBERT, maps sentiment to emoji/color.
- `data/SentimentApi.kt`: Retrofit interfaces + request/response DTOs.
- `res/layout/activity_main.xml`: Text input, provider radio buttons, result card, loading/error views.

## Features

1. Provider toggle: Gemini or PhoBERT via radio buttons.
2. Minimal UI with emoji + colored card for sentiment.
3. Network logging for easier debugging of API calls.
4. Loading/error handling; empty-input validation.

## Technology Stack

- Kotlin, MVVM, LiveData, Coroutines
- Retrofit + Kotlinx Serialization
- OkHttp logging + custom JSON interceptor
- Material Components UI

## Setup

### Prerequisites
- Android Studio Hedgehog/Koala+, Android SDK 24+.

### API keys
- Add to `local.properties` (same level as `gradlew`):
  - `GEMINI_API_KEY=<your_google_ai_key>`
  - `HUGGING_TOKEN=<your_hf_token>` (for wonrax/phobert-base-vietnamese-sentiment)
- BuildConfig injects these into the app (see `app/build.gradle.kts`).

### Build and Run
1. Open project in Android Studio.
2. Sync Gradle.
3. Run on device/emulator; pick provider and analyze.

## Notes

- Gemini prompt lives in `SentimentRepository.analyzeSentiment`; PhoBERT mapping handled in `analyzeSentimentPhoBert`.
- Color mapping uses inline ARGB ints; adjust in `sentimentToVisuals` if you want theme resources.

