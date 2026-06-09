# Deepening Opportunities — SoundSentinel

## Status

| # | Candidate | Status |
|---|-----------|--------|
| 1 | Consolidate domain types | ✅ Done — 6 files → 1 `Domain.kt` |
| 2 | Split App.kt | ✅ Done — 862 lines → 6 files in `ui/` package |
| 3 | Non-nullable Transition | ✅ Done — `Transition.Valid` / `Transition.None` sealed interface |
| 4 | Extract CommandProcessor | ✅ Done — 404-line service → 3 files (231 + 212 + 25 lines) |
| 5 | Fix ADR for Settings | ✅ Done — D8 updated to reflect SQLDelight; DataStore removed from D10 deps table |

## Summary

Architecture is remarkably clean for an MVP — reducer pattern, two-lane pipeline, platform interface discipline create good seams. Most modules earn their keep. However, four genuine deepening opportunities exist, plus one ADR documentation drift. None require rewrites.

---

## Candidates

### 1. Consolidate fragmented domain types — ✅ Done

**Files:** `core/AudioClip.kt`, `core/Session.kt`, `core/AudioFormat.kt`, `core/ClipStatus.kt`, `core/SessionMode.kt`, `core/SessionStatus.kt` → `core/Domain.kt`

**What was done:** 6 files (~60 lines total) merged into a single `Domain.kt` in the same package. All existing imports continued to resolve correctly — no import changes needed. Deleted 6 source files.

---

### 2. Split App.kt — ✅ Done

**Files:** `App.kt` (862 lines) → `ui/DashboardScreen.kt`, `ui/SettingsScreen.kt`, `ui/RecordingsSection.kt`, `ui/SignalMeter.kt`, `ui/DebugOverlay.kt`, `ui/State.kt`

**What was done:** `App.kt` reduced to a 60-line entry point wrapping `DashboardScreen` + `SettingsScreen` selection in `MaterialTheme`/`Surface`. Six focused files in the new `com.soundsentinel.ui` package. `SoundSentinelUiState` moved to `ui/State.kt` — requires `import com.soundsentinel.ui.SoundSentinelUiState` in `MainActivity.kt`.

---

### 3. Make Transition non-nullable — ✅ Done

**Files:** `Transition.kt`, `RecordingStateMachine.kt`, `RecordingEngine.kt`, `RecordingStateMachineTest.kt`

**What was done:** `Transition` changed from `data class Transition(newState, effects)` to `sealed interface Transition` with `Transition.Valid(newState, effects)` and `Transition.None`. All `Transition?` → `Transition`, `return null` → `return Transition.None`. Engine's `dispatch()` uses `when (is)` instead of `?:`. `processFrame()` mutable list replaced with composable `soundEffects + tailEffects + finalizeEffects`. Tests assert on `is Transition.Valid` / `is Transition.None` — zero `!!` or `assertNull`.

---

### 4. Extract CommandProcessor from SoundSentinelService — ✅ Done

**Files:** `SoundSentinelService.kt` (404 → 231 lines), `CommandProcessor.kt` (212 lines), `TrailingBufferManager.kt` (25 lines)

**What was done:** Extracted two classes from the service:

- **`TrailingBufferManager`** — owns the `MutableList<ShortArray>` with synchronized `add()`/`flush(block)`/`discard()` methods. Replaces inline `bufferTrailingFrame()`/`flushTrailingBuffer()`/`discardTrailingBuffer()`.
- **`CommandProcessor`** — owns `effectsChannel`, writer state (`currentWriter`, `activeClipId`, `clipStartTime`, `writerSetupPending`), `currentSessionId`, and all effect handling. Constructor takes `engine`, `sessionRepository`, `audioClipRepository`, `getFilesDir`, `updateNotification`. Exposes: `send()`, `effectsProcessor()`, `forceStopClip()`, `handleStopEffects()`, and read-only accessors for writer state.

The service keeps: lifecycle (`onCreate`/`onStartCommand`/`onBind`), `start()`/`stop()`, `audioLoop()`, `updateNotification()`. The audio loop delegates trailing-buffer operations and writer writes through the extracted classes' exposed properties. Effect handling is entirely in `CommandProcessor`.

**Benefits:** `CommandProcessor` is now independently testable (can construct with fakes for engine and repos). `TrailingBufferManager` is independently testable (pure synchronized data structure). The service dropped from 404 to 231 lines — passes the deletion test.

---

### 5. [ADR Drift] Settings stored in SQLDelight, not DataStore — ✅ Done

**Files:** `llm/decisions.md` (D8, D10)

**What was done:** Updated D8 to document the actual implementation — "All persistence uses SQLDelight". Added the `AppSettings` table schema with singleton pattern, migration strategy (raw ALTER TABLE in `DatabaseDriverFactory`), and rationale ("simpler than DataStore since SQLDelight is already a dependency"). Removed DataStore from D10's dependency table. No code changed — the implementation works correctly; only documentation was stale.

---

## Candidates ranked by impact

| Rank | Candidate | Effort | Locality gain | Testability gain | ADR conflict? | Status |
|------|-----------|--------|---------------|------------------|---------------|--------|
| 1 | Consolidate domain types | 10 min | High | None | No | ✅ |
| 2 | Split App.kt | 20 min | High | Enables UI tests | No | ✅ |
| 3 | Non-nullable Transition | 30 min | Medium | Medium | No | ✅ |
| 4 | Extract CommandProcessor | 1-2 hr | High | High | Aligns with D7 | ✅ |
| 5 | Fix ADR for Settings | 5 min | None | None | Fixes D8 | ✅ |
