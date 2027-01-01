# Local models, downloads, and cloud providers

## What Hugging Face does here

Hugging Face is currently the public file host for the built-in Qwen GGUF model. JARVIS downloads the model file during setup and stores it in the app's private files directory. Hugging Face is not the inference engine and is not contacted for each local prompt.

The local runtime is the ARM64 `llama-server` executable compiled from llama.cpp and packaged in the ARM64 APK. It loads the downloaded GGUF file and exposes a loopback-only API to the app.

## Current built-in model

| Item | Current value |
|---|---|
| Model | Qwen2.5-1.5B-Instruct |
| Format | GGUF, Q4_K_M |
| Approximate download | About 1 GB |
| Free storage target | At least 1.2 GB |
| Runtime | llama.cpp, ARM64 build |
| Offline use | Yes, after the model file has been downloaded and verified |

The model is downloaded separately from the APK so the APK does not need to carry a large model-weight file. The downloader checks available storage, supports resuming interrupted transfers, checks the GGUF header and size, and verifies SHA-256 when the host exposes a usable digest. A download is not considered installed until verification completes.

## Cloud fallback

Gemini and other configured providers are optional cloud models. A Gemini API key is only needed when using Gemini. Keep keys in the app's provider configuration, never in source code or the public repository.

The router chooses models according to the selected AI mode and configured providers. Offline mode uses local profiles only. Online and Auto modes can use cloud providers when permitted by the routing policy.

## Speech model boundary

The existing app currently integrates sherpa-onnx/Kokoro components for its local voice path. Oswald ASR and Fatiman TTS are candidate Haitian Creole models, not confirmed production integrations in this repository. Before adding them, validate their exact model files, licences, required encoders/decoders, Android operator support, memory use, latency, and audio quality on the target phone. Do not download them automatically or claim they work until those tests pass.

## Device constraints

Storage capacity and working memory are different constraints. A phone can have several gigabytes free on disk while Android still limits how much memory a single app process can use. The runtime should load only the model needed for the current operation and release it when idle. Real latency, heat, battery drain, and memory pressure must be measured on the actual phone; a successful CI build does not prove on-device performance.
