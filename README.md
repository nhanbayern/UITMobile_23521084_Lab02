# Lab02 - Mobile App Development

**Demo video & screenshots:** [Drive folder](https://drive.google.com/drive/folders/1t9O2TS8NvhBWb7kh-SGwtrmAepk_Ea7W?usp=sharing)

## Ex1 - FlappyNhan (Pygame + AI/Android)
- Flappy Bird clone in Pygame; Android wrapper lets you play manually or let the AI play.
- Train AI with NEAT: run `python train.py` to produce `winner.pkl`, watch the AI with `python test_ai.py`.
- Key files: game loop in `game.py`, NEAT config in `config.txt`, Android code in `app/`.
- Quick requirements: Python 3.10+, `pip install -r requirements` (pygame, neat-python), or open `app/` in Android Studio to run on device.

## Ex2 - Speech2Text Translator (Android)
- Uses Android SpeechRecognizer to capture voice, shows recognized text, translates to target language via REST API.
- Supports multiple languages (en, vi, zh, ja, ko, fr, de, es, ru, ar); handles start/stop listening and network errors.
- Tech: Kotlin, Coroutines, Retrofit; main logic in `app/src/main/java/com/example/speech2texttranslator/`.
- Config: add `TRANS_API_KEY=<token>` to `local.properties`, open in Android Studio, Sync and Run.

## Ex3 - Sentiment Analysis (Gemini + PhoBERT in one app)
- Single app with provider toggle (radio buttons) to choose Gemini 2.5 Flash or HuggingFace PhoBERT for Vietnamese.
- Minimal UI (emoji + colored card) on MVVM; logs requests/responses for easier debugging.
- Tech: Kotlin, Coroutines, Retrofit, Material Design; code in `app/src/main/java/com/example/uit_mobile_lab01_assigment2/`.
- Config: put `GEMINI_API_KEY` and `HUGGING_TOKEN` in `local.properties` (BuildConfig wires them into the app).
- Run: open the project in Android Studio, sync, build, pick provider in the UI, and test on device/emulator.
