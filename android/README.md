# NOVA for Android

NOVA is a native Android chat app that runs a local language model using Google's LiteRT-LM Kotlin API. Once a compatible model is imported, chat inference does not require an internet connection.

## Pixel 6 hardware note

The Pixel 6 uses Google Tensor G1. Google's current published LiteRT-LM Tensor NPU model table lists Tensor G5 and G6 models, not Tensor G1. NOVA therefore does **not** claim TPU/NPU acceleration on Pixel 6. The app tries the LiteRT-LM GPU backend and falls back to CPU if GPU initialization fails.

Check Google's live compatibility documentation before assuming a future model or runtime supports Tensor G1:
https://developers.google.com/edge/litert/next/litert_lm_npu

## Build

Open the `android/` folder in Android Studio, or build it from a computer with Android SDK and JDK 17:

```bash
gradle :app:assembleDebug
```

The GitHub Actions workflow builds the APK on pushes to `main`.

## Add a model

1. Obtain a compatible `.litertlm` model package from the LiteRT Community model collection.
2. Transfer the file to your phone.
3. Open NOVA and tap **Import AI model**.
4. Select the model file. It is copied into NOVA's private app storage.
5. Wait for model initialization, then start chatting.

Model files can be large. Check available storage before importing. Model compatibility, speed, memory use, and battery impact depend on the exact model and phone.

LiteRT-LM Kotlin API:
https://developers.google.com/edge/litert-lm/android

## Current scope

- On-device text chat
- GPU-first initialization with CPU fallback
- Local chat history
- Model import using Android's system file picker

Not implemented yet: agent tools, web retrieval, embeddings/RAG, explicit long-term memory management, model download manager, and TPU acceleration on Tensor G1.
