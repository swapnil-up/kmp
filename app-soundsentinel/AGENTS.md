# Agent Instructions — SoundSentinel

## Workflow
- Assume an Android phone is connected via USB at all times.
- After every code change, run `./gradlew :shared:testAndroidHostTest` to run deterministic host-side tests.
- If tests pass, run `./gradlew :androidApp:installDebug` to build and push the APK to the connected device.
- After install, launch with `adb shell monkey -p com.soundsentinel 1` so the user sees the new version immediately.
- Do NOT commit unless explicitly asked.

## Testing
- Source of truth: `./gradlew :shared:testAndroidHostTest` (105+ tests, deterministic, no timing deps).
- Always run tests before installing on device.

## Project Structure
- `shared/src/commonMain/` — multiplatform shared code (state machine, engine, UI, audio analysis)
- `shared/src/androidMain/` — Android-specific impls (repositories, audio recording, platform DI)
- `androidApp/` — Android app shell (Service, MainActivity, AndroidManifest)
- `llm/todo.md` — phased project plan
