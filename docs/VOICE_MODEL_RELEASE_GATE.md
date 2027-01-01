# Voice model release gate

**Purpose:** keep JARVIS_HT’s APK small while preventing users from downloading voice engines that have not been proven to work.

## Product architecture
- Keep the Android application, settings, orchestration, permission handling and security controls in the APK.
- Download optional speech engines and model weights during first-run setup, only for languages the user selects.
- Keep model files in app-private storage. Downloads must be resumable, integrity-checked, safely unpacked, and removable.
- Do not require a model download for text-only use.
- The fixed wake phrase is a product trigger, not a promise of general English speech support.

## Language scope
The supported product scope is Haitian Creole and French. Do not expose English, Hindi, or other language packs as product-language choices.

A language pack is a complete voice capability, not just one model. It requires STT recognition, TTS synthesis, language-specific text normalization and command handling, and a compatible Android ARM64 runtime with an exact, versioned model manifest.

## Release statuses
| Status | User can see it | User can download it |
|---|---:|---:|
| IN_TEST | No | No |
| VALIDATED | Yes | Yes |
| FAILED | No | No |

A model URL existing, a file downloading, or a model loading on a desktop is not sufficient to enable a pack.

## Mandatory validation before VALIDATED

### Artifact and legal checks
- Pin exact upstream revision, filenames, sizes, SHA-256 hashes and license.
- Verify redistribution rights and include required attribution/notices.
- Reject incomplete, unexpected, or hash-mismatched files.
- Unpack into a staging directory and atomically install only after all checks pass.
- Keep the release manifest versioned so updates cannot silently replace model files.

### Runtime and language checks
- Build and load the exact runtime on Android ARM64.
- Run STT and TTS separately, then as a complete conversation pipeline.
- Test natural speech from multiple speakers, regional variation, noisy environments, numbers, names, dates and short phone commands.
- Measure recognition quality, pronunciation, first-audio latency, peak RAM, CPU, battery, heat and stability.
- Test cancellation, interruption, repeated use, app restart, low storage and corrupted/incomplete downloads.
- Test fully offline after installation.
- Ensure a transcription cannot directly trigger a sensitive action without the existing user-confirmation policy.

### Device checks
- Run the full flow on a real Android ARM64 device, not only CI or an emulator.
- Include the target 4 GB RAM / Android 13 class of device.
- Verify wake phrase → command capture → transcription → response generation → spoken response.
- Verify the app does not keep multiple heavy models resident at once.
- Record device, OS, model revision, runtime revision, measurements and test evidence.

## Current candidates and blockers

### Haitian Creole
- STT candidate: Oswald-ASR-0.6-V2-GGUF.
- TTS candidate: Fatiman-TTS-v2-onnx.
- Both remain IN_TEST. Neither has been integrated and validated on the target Android device.
- The STT candidate needs its exact V2 audio projector and Android llama.cpp path proven end to end.
- The TTS candidate needs ONNX operator/runtime compatibility, memory use, streaming and interruption proven on Android.

### French
- No French STT + TTS pair has been certified for this application yet.
- Do not advertise a French offline voice pack until a concrete pair is selected, licensed, integrated and passes the same test matrix.
- Android system speech services may be used only if capability and offline availability are detected and tested on the target device; do not assume they exist.

## Current implementation gate
VoiceLanguageCatalog contains only Haitian Creole and French and currently marks both packs IN_TEST. Its downloadable list is intentionally empty. A pack requires validated STT, validated TTS and a non-empty frozen release-manifest ID before it can be exposed for download.

This catalog is a release gate, not proof that the model download/install pipeline is complete. The existing English sherpa/Kokoro implementation is legacy code and must not be relabelled as Creole or French.

The downloader now supports HTTP Range resume when the server supplies a strong ETag, binds resume metadata to the exact URL, restarts rather than appending when a server ignores Range, and exposes SHA-256 verification for a pinned expected digest. Unit tests cover known SHA-256 output, ETag resume, and a server that ignores Range. The existing wake-word, speech and Kokoro URLs do not yet have independently verified, pinned publisher checksums, so those downloads are **not checksum-certified**. No digest is invented and no Creole/French release manifest is enabled. The installer continues to unpack through staging and recover the previous installation on swap failure.