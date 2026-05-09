# Kajian Transcriber

A native Android app that transcribes live Islamic lectures (kajian) in real
time. Audio is captured at 16 kHz mono and fed to Whisper, which handles
Bahasa Indonesia / Quranic Arabic code-switching with `language=auto`.
Arabic-tagged segments are rendered right-to-left in a roomy Arabic typeface
so diacritics sit correctly above the consonantal skeleton.

## Project layout

```
app/                       Application module (DI root, navigation)
core/data                  Room entities, DAOs, repositories, DataStore prefs
core/ui                    Material 3 theme, ArabicText composable
feature/recorder           AudioRecord wrapper, VAD, sliding-window Chunker
feature/asr                AsrEngine contract, whisper.cpp JNI bridge,
                           OpenAI Whisper API fallback, LanguageDetector
feature/transcript         Compose live transcript screen, ViewModel
feature/library            Saved sessions, in-app search, .txt / .docx export
```

## Build

```sh
./gradlew assembleDebug
```

The unit tests for the language detector and the audio chunker run on the
JVM and don't require a device:

```sh
./gradlew :feature:asr:testDebugUnitTest :feature:recorder:testDebugUnitTest
```

Min SDK 26, target SDK 34. Built with AGP 8.5, Kotlin 2.0, Compose BOM
2024.09, Hilt 2.52, Room 2.6.

## Whisper model file

The on-device engine expects a ggml-format Whisper model on the device's
external files dir. Download one of:

- [`ggml-medium.bin`](https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-medium.bin) (~1.5 GB) — recommended balance of accuracy and latency
- [`ggml-large-v3.bin`](https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-large-v3.bin) (~3.0 GB) — best accuracy, ≥6 GB RAM device

Push it to:

```
/sdcard/Android/data/com.kajian.transcriber/files/models/ggml-medium.bin
```

(or use the corresponding path for `ggml-large-v3`; if you use the larger
model, also rename or update `WhisperCppEngine.kt` to point at it).

If the file is missing the app will still launch and capture, but the
transcript will stay empty until the model is in place.

## Building the native library

The Kotlin `WhisperBridge` declares JNI methods backed by
`libwhisperjni.so`. Build and bundle the native library yourself:

1. Clone <https://github.com/ggerganov/whisper.cpp>.
2. Build for Android using the [whisper.cpp Android example](https://github.com/ggerganov/whisper.cpp/tree/master/examples/whisper.android),
   which produces a JNI shim around `whisper_full`.
3. Adapt the shim's exported symbols to match `WhisperBridge.kt` (the names
   are `nativeInit`, `nativeFree`, `nativeTranscribe`, `nativeText`,
   `nativeStartMs`, `nativeEndMs` — all under
   `com/kajian/transcriber/asr/whisper/WhisperBridge`).
4. Place `libwhisperjni.so` in `app/src/main/jniLibs/<abi>/` for each ABI
   you target (`arm64-v8a` is the common one).

Until the .so is in place, the app silently falls back to "no transcription"
and logs a single warning. This keeps the project runnable as a UI/data
scaffold while the native build is being set up.

## Cloud fallback

Settings → "Use cloud Whisper API" routes capture windows to OpenAI's
`/v1/audio/transcriptions` endpoint. The implementation in
`WhisperCloudEngine` handles WAV encoding and multipart upload; supply an
API key via the prefs screen. Network errors degrade to empty results
without crashing the pipeline.

## Permissions

- `RECORD_AUDIO` — microphone capture
- `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MICROPHONE` — keep capture
  alive when the user navigates away
- `POST_NOTIFICATIONS` — Android 13+ for the recording notification
- `INTERNET` — only used in cloud mode

## Architecture notes

- **Streaming**: 5-second windows with 1-second overlap (see
  `AudioConfig`). `Chunker` is a buffer-arithmetic class with no audio I/O,
  fully covered by JVM unit tests.
- **VAD**: a lightweight RMS gate ships by default. Drop a Silero ONNX
  model into `feature/recorder/src/main/assets/silero_vad.onnx` and swap
  the implementation behind `VoiceActivityDetector` to upgrade.
- **Language tagging**: `LanguageDetector` inspects rendered text after
  Whisper, not raw audio. Punctuation and digits are excluded from the
  ratio so an Indonesian sentence ending in a single Arabic word still
  classifies sensibly.
- **State survives process death**: `TranscriptViewModel` persists
  `sessionId` and the in-flight live draft via `SavedStateHandle`;
  finalized segments come back from Room.

## Known limitations

- No iOS, web, or tablet-optimized layout. Phone portrait only.
- No speaker diarization.
- No translation between ID and AR.
- No cloud sync of transcripts — exports are the migration path.
- The bundled VAD is energy-based; in noisy mosques you may want Silero.
- The Amiri / Scheherazade fonts are not bundled; drop a TTF into
  `core/ui/src/main/res/font/` and point `ArabicFontFamily` at it for
  best diacritic rendering. The default Android serif is a reasonable
  fallback.
- Live latency target (≤ 4s on Snapdragon 7 Gen 1) requires `ggml-medium`;
  `ggml-large-v3` is more accurate but typically 2-3× slower.

## Repository layout for assets

```
app/src/main/jniLibs/arm64-v8a/libwhisperjni.so   (you build this)
core/ui/src/main/res/font/amiri_regular.ttf       (optional, RTL polish)
feature/recorder/src/main/assets/silero_vad.onnx  (optional, better VAD)
```

## Demo

A short screen recording lives at [`docs/transcription.gif`](docs/transcription.gif)
showing live transcription mid-kajian. (Capture this on-device once the
model file is in place — the file is intentionally not committed because it
must be produced from a real recording session.)
