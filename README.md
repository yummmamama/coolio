# NOVA — On-device AI assistant

NOVA is being developed as a native Android app that runs a language model directly on the phone using Google's LiteRT-LM runtime. It is an AI application built around an existing model, not a newly trained frontier model.

## Android app

See [android/README.md](android/README.md) for build and setup instructions.

The Android app supports local model import, on-device chat, GPU-first initialization with CPU fallback, and locally stored chat history. It does not require a cloud API key for inference.

## Pixel 6 hardware

The Pixel 6 uses Google Tensor G1. Google's currently documented LiteRT-LM Tensor NPU model table lists Tensor G5 and G6 models, not G1. NOVA therefore targets GPU/CPU inference on Pixel 6 and does not claim Tensor TPU acceleration.

Check the current [LiteRT-LM Tensor NPU compatibility table](https://developers.google.com/edge/litert/next/litert_lm_npu) before choosing a model for a different Tensor generation.

## Other prototype

The repository root also contains an earlier Python/FastAPI agent prototype. It is separate from the native Android app and requires a computer or server to run; it is not needed for local Android inference.

## Development

The Android APK is built by the GitHub Actions workflow in `.github/workflows/android.yml`. The Python prototype tests can be run with:

```bash
python -m unittest discover -s tests -v
```

NOVA does not yet implement advanced agent tools, document retrieval, or a model fine-tuning pipeline. These are future development tasks.
