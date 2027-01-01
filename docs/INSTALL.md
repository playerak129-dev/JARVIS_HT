# Install and set up

## 1. Apply the changes to your repository (from Termux)

The delivery has two patch sets. Check which one fits your repository:

```bash
cd ~/jarvis
git log --oneline -n 5 | cat
```

- If the log shows **"Jarvis: instant commands, AI modes, local server supervision, memory"** (the previous delivery), use the **series** in `patches/series/` (one commit per phase, applied with `git am`).
- If your history ends at `9ed600d` (the original code), use `patches/cumulative-from-original.patch` (everything in one go).

```bash
git status --short                 # must print nothing
git checkout -b jarvis-v2          # keep master untouched until the APK is tested
unzip -o ~/storage/shared/JARVIS-IMPLEMENTED-v2-complete.zip 'JARVIS-IMPLEMENTED-v2/patches/*' -d /tmp/jv

# A) previous delivery already applied:
git am /tmp/jv/JARVIS-IMPLEMENTED-v2/patches/series/*.patch
# B) original code only:
git apply --check /tmp/jv/JARVIS-IMPLEMENTED-v2/patches/cumulative-from-original.patch && \
git apply /tmp/jv/JARVIS-IMPLEMENTED-v2/patches/cumulative-from-original.patch

git diff --check                   # prints nothing when clean
git push origin jarvis-v2          # or master when you are ready
```

If `git am` stops, run `git am --abort` and use the full `project/` folder instead
(`cp -a` it over the repository, then `chmod +x termux/*.sh scripts/*.sh`) and review with `git diff`.

## 2. Get the APK

GitHub > Actions > the latest **CI** run:

1. Download **`jarvis-debug-arm64-with-runtime`** for an ARM64 phone such as the Samsung Galaxy XCover Pro. This artifact contains the ARM64 `llama-server` and is the build intended for the built-in local model.
2. `jarvis-debug-apk` is the baseline APK without the separately compiled embedded runtime. It can still use configured cloud providers or a Termux model server.
3. The CI builds the ARM64 runtime from source and checks the ELF architecture and that the binary is inside the APK before publishing the artifact.

## 3. First start on the phone

1. Open Jarvis, allow microphone, notifications and phone control (Accessibility) as before.
2. **On-device model**: the Qwen GGUF is downloaded separately (about 1 GB; allow about 1.2 GB free storage). The app shows progress. On metered mobile data it waits unless you enable mobile-data downloads. After it is verified and stored, the model can run offline.
3. **Calls**: Settings > Assistant > *Allow contacts and calling* (contacts, calling, and phone state so Jarvis can confirm that a call started).
4. Battery: set Jarvis to *Unrestricted*; on Realme also allow auto-launch / background activity and lock the app in recents.

## 4. Termux (optional now)

Offline mode uses the built-in model through an app-private socket. To use Termux in Auto or Online mode, configure a trusted HTTPS endpoint for its server, add its `/v1` URL as a custom model, and run
`bash termux/install-termux.sh` once, as described in the previous release notes (kept in `termux/`).

## 5. Try it

"Hey Jarvis" · "open YouTube and play Despacito" · "call Rahul" · "put that in the background and open WhatsApp" ·
"stop that, open Chrome" · "what are you doing" · "when I say you too, I mean youtube" · "remember that I prefer short answers" ·
"offline mode" · "is the local model running".

## 6. Logs for me if something misbehaves

Tags: `JarvisLatency` (stage timings incl. first speech), `JarvisTiming` (model requests, stream first-token time), `EmbeddedRuntime`,
`LocalServer`, `FastAction`, `VoiceInput`, `PhoneAgent`. The runtime's own log is `llama.log` in the app's files folder.
They contain stage names and timings, not what you said.


## Local model and Gemini

- Gemini is an optional cloud provider. Add your Google API key in the provider settings; do not put it in GitHub, source files, screenshots, or chat messages.
- The built-in local brain is Qwen2.5 1.5B Instruct in Q4_K_M GGUF format. It is downloaded on first use, not bundled as model weights in the APK.
- Hugging Face currently hosts the configured model files. It is a download source, not a service JARVIS must contact for every prompt. Once the GGUF is verified and stored, local inference does not require Hugging Face or an API key.
- In Offline mode, JARVIS uses the built-in model only. In Online/Auto modes, the router can use configured cloud providers and the local model according to the routing policy.
- Do not assume the experimental Oswald ASR or Fatiman TTS models are installed. The currently integrated speech pipeline uses the existing sherpa-onnx/Kokoro components; those Haitian Creole models require separate compatibility and device tests before integration.
- See [LOCAL_MODELS.md](LOCAL_MODELS.md) for storage, download verification, and current integration boundaries.
