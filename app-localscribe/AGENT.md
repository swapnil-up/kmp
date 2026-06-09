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

---

## Model Downloads

Models should be downloadable.

Never commit model files to git.

Assume users download models on first use.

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