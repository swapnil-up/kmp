# AGENTS.md

## Project Context

This is a Kotlin Multiplatform application.

Current target:

- Android only

Future target:

- iOS

Do not spend time implementing iOS features unless explicitly requested.

---

## Development Philosophy

Prioritize:

1. Shipping
2. Simplicity
3. Maintainability

Avoid:

- Premature abstractions
- Enterprise architecture
- Over-engineering
- Future-proofing beyond current requirements

Prefer boring solutions.

---

## Build Environment

Primary development device:

- Android phone connected via USB

Assume APK deployment is preferred over emulator deployment.

When testing:

1. Build APK
2. Install on connected device
3. Verify functionality on device

Do not assume Android Emulator is available.

---

## Commands

Before finishing work:

```bash
./gradlew assembleDebug
```

If Android-specific changes were made:

```bash
./gradlew installDebug
```

Verify build succeeds.

---

## Kotlin Multiplatform Guidelines

Keep shared code small.

Shared module should contain:

- Models
- Repositories
- Use cases
- Business logic

Android-specific code belongs in androidMain.

Do not place Android framework code into commonMain.

---

## UI Guidelines

Use Compose Multiplatform.

Prefer:

- Small composables
- State hoisting
- Material 3

Avoid:

- Large screen files
- Deep composable nesting

---

## Architecture

Default architecture:

Feature-oriented.

You can look at the llm/PRD.md to get the full picture. 

Example:

features/
  recording/
  transcription/
  history/
  settings/

Avoid creating layers solely for architectural purity.

---

## Dependencies

Before introducing a dependency:

- Confirm it solves a real problem
- Prefer platform APIs where reasonable
- Minimize dependency count

Do not replace working code with libraries without justification.

---

## Database

Prefer SQLDelight.

Store:

- Transcript metadata
- History

Do not store large transcript blobs unless required.

---

## Audio

Primary transcription engine:

whisper.cpp

Wrap implementation behind interfaces.

Shared code must not depend directly on whisper.cpp APIs.

### The native build

The JNI bridge lives in `androidApp/src/main/jni/whisper/`. Upstream whisper.cpp
is consumed as a CMake project (`FetchContent_MakeAvailable`), not by listing
its source files — an upstream release that adds a translation unit must not
break this build.

To change the whisper.cpp version, edit `WHISPER_CPP_TAG` in
`androidApp/src/main/jni/whisper/CMakeLists.txt`. It is pinned to a release
tag; a branch would let the build break without a commit here.

The build produces a single `libwhisper.so` with whisper and ggml linked in
statically. `System.loadLibrary("whisper")` still finds it — the CMake target
name is `whisper_jni`, but the file name is `libwhisper.so`.

---

## Model Downloads

Models should be downloadable.

Never commit model files to git.

Assume users download models on first use.

### Where the models come from

The downloads are handled by `core/model-store`. The app does not implement
downloading itself — `ModelManager` is a thin adapter over the shared store,
and `StoreModelManager` is its implementation.

The store:

- Downloads to a partial file and only moves it into place after its SHA-256
  matches the manifest, so a corrupt file is never mistaken for a complete
  one.
- Resumes an interrupted download from the partial file.
- Verifies both the size and the checksum.
- Evicts least-recently-used models when asked to stay within a limit.

The Whisper models are served from Hugging Face and need no account or a
token. The catalog lives in `core/model-store` (`WhisperModels`): tiny, base,
and small, each with its size and checksum.

To add a model, add it to `WhisperModels` in `core/model-store`. The size
and SHA-256 come from the Hugging Face API, where the `lfs.oid` field is the
file's SHA-256.

---

## Performance

Mobile-first.

Avoid:

- Loading large files into memory unnecessarily
- Blocking UI thread
- Excessive recomposition

---

## Agent Expectations

When implementing features:

- Make the smallest reasonable change
- Keep diffs focused
- Avoid unrelated refactors

If requirements are unclear:

- Leave a TODO
- Document assumptions

Do not invent large new features.

---

## Definition of Done

A task is complete when:

- Code builds
- App launches
- Feature works on Android device
- No obvious regressions introduced

Not complete:

- "Code compiles in theory"
- "Should work"
- Untested implementation