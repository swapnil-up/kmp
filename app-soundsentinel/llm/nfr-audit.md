# Non-Functional Requirements Audit

## 1. ✅ No allocations in hot audio loop

**Now zero allocations per frame in steady state (monitoring + recording):**

| Allocation | Fix |
|---|---|
| `ShortArray` from `audioRecorder.read()` via `buf.copyOf()` | `AudioRecorder.read()` returns shared internal buffer directly. Stale tail zeroed if `samplesRead < buf.size`. |
| `mutableListOf<RecordingEffect>()` in `processFrame:62` | Lazy init — `var effects: MutableList? = null`, only allocates when transitions fire (rare). Returns `emptyList()` singleton for common case. |
| `Transition` data class in `dispatch:97` | `RecordingStateMachine.reduce` now returns `Transition?` — `null` for no-ops. `dispatch` returns `emptyList()` singleton for no-ops. |
| `ByteArray(3200)` in `WavFileWriter.write()` | Pre-allocated `writeBuffer` reused across writes, grows only if frame size increases. |
| `listOf()` / `emptyList()` | `emptyList()` is a cached singleton — no allocation. Real `listOf(...)` only on transitions. |
| `trailingBuffer.add(frame)` list node | Only during Trailing (max 50 frames × 5s). Frame data copied via `frame.copyOf()` since read buffer is now shared. |
| `SoundDetected` / `Uuid` / `Instant` | Only allocated on trigger/sound-lost transitions (~once per speech burst). Acceptable. |

## 2. ✅ No blocking calls in audio thread

Audio loop runs on `Dispatchers.IO`. Effects offloaded via `Channel<List<RecordingEffect>>`:

| Change | Detail |
|---|---|
| `effectsProcessor()` coroutine | Reads from `effectsChannel` in a `for` loop, serializes all effect processing |
| `audioLoop()` sends via `trySend` | Non-blocking — audio loop never waits for DB or file I/O |
| `@Volatile` on `currentWriter`, `activeClipId`, `clipStartTime` | Thread-safe visibility between audio loop and effects processor |
| `writerSetupPending` flag | Prevents frame duplication: during StartWriter→FlushPreBuffer window, `currentWriter?.write(frame)` is skipped (all frames are in the circular buffer, flushed by FlushPreBuffer) |

**Bonus fix**: Effects order in `onSoundDetected` changed from `[OpenClip, FlushPreBuffer, StartWriter]` to `[OpenClip, StartWriter, FlushPreBuffer]` — the old order was a bug: FlushPreBuffer ran before the writer existed, silently dropping 7s of pre-buffer audio. Now StartWriter creates the writer first, then FlushPreBuffer flushes the circular buffer into it.

**Shutdown**: `stop()` still processes effects inline (`runBlocking`) — acceptable for the one-time shutdown path. The `effectsChannel` coroutine is cancelled by `serviceScope.cancel()`.

**Edge case**: If SoundDetected and SoundLost are produced within ~100ms (extremely short utterance + fast DB), the channel serializes them. Writer setup and teardown never overlap.

## 3. ✅ No Android imports in commonMain

Only `androidx.compose.*` — these are Compose Multiplatform (KMP) cross-platform APIs, not Android SDK. No `import android.*` found.

## 4. ✅ No reducer side effects

`RecordingStateMachine.reduce` is pure: takes state+event, returns `Transition`. No I/O, no mutable external state, no random, no clock.

## 5. ✅ 100% deterministic reducer tests

All edge cases now covered (17 new tests + 1 updated):

| Missing edge case | Tests added |
|---|---|
| `ForceStopClip` from Recording / Trailing | Assert Monitoring + [CloseClip, StopWriter, NotifyUi] |
| `ForceStopClip` from Monitoring / Finalizing / Off | Assert null (ignored) |
| `SoundLost` from Trailing / Finalizing / Off | Assert null (ignored) |
| `TailExpired` from Recording / Finalizing / Off | Assert null (ignored) |
| `FinalizationComplete` from Recording / Trailing / Off | Assert null (ignored) |
| `RecoveryComplete` from Monitoring / Recording / Trailing / Finalizing | Assert null (ignored) |
| `Error` from all states | Now verifies `result.effects` per state (was checking only `newState`) |
