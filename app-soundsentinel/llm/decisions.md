# Sound Sentinel — Architecture Decisions

## D1: KMP Target Strategy

**Date:** 2026-06-06
**Status:** Locked

**Decision:** Full KMP from day one. Common source set (`commonMain`) stays completely platform-free. No Android APIs leak into shared code. iOS target is structurally supported from the start even if not active in MVP.

**Rationale:** Extensibility without rewrites. Android-only shared code would need refactoring to add iOS later. Starting with clean platform boundaries avoids that.

---

## D2: State Machine — Reducer Pattern

**Date:** 2026-06-06
**Status:** Locked

**Decision:** Separate state machine (pure function) from state store (reactive wrapper).

```
class RecordingStateMachine {
    fun reduce(current: RecordingState, event: RecordingEvent): Transition
}

data class Transition(
    val newState: RecordingState,
    val effects: List<RecordingEffect>
)
```

The `RecordingController` wraps this with a `MutableStateFlow` and an effect handler. The reducer itself has no knowledge of coroutines, Flows, Android, or side effects.

**States (sealed interface):**
- `Off`
- `Monitoring(sessionId: UUID)`
- `Recording(clipId: UUID, startedAt: Instant)`
- `Trailing(clipId: UUID, silenceStarted: Instant)`
- `Finalizing(clipId: UUID)`

**Events (sealed interface):**
- `StartMonitoring`, `StopMonitoring`
- `SoundDetected`, `SoundLost`
- `TailExpired`
- `FinalizationComplete`, `RecoveryComplete`
- `Error(cause: Throwable)`

**Effects (sealed interface):**
- `OpenClip`, `CloseClip`, `FlushPreBuffer`
- `StartWriter`, `StopWriter`
- `RecoverPending`, `NotifyUi`
- `StartSession`, `EndSession`

**Naming convention:**
- `dispatch(event)` — controller-level entry point
- `reduce(state, event)` — pure state machine
- effect handler — executes I/O, DB, platform work

**Rationale:** Testability. Reducer is a pure function with zero dependencies — unit test with `assertEquals` directly, no coroutines needed.

---

## D3: Audio Pipeline — Two-Lane Architecture

**Date:** 2026-06-06
**Status:** Locked

**Decision:** Split into real-time lane and async lane.

| Lane 1 (real-time) | Lane 2 (async/background) |
|---|---|
| AudioRecord → CircularBuffer → SignalAnalyzer → TriggerDetector → dispatch() | PCM writer, DB, recovery, cleanup |
| No allocations, no suspension, no I/O | Coroutines, channels, mutexes OK |
| Synchronous, deterministic | Not latency-sensitive |
| No SharedFlow or Channel consumption | Can suspend and retry freely |

**Key constraint:** The microphone loop is a single synchronous pipeline. RMS values are computed and fed directly to the trigger detector — no SharedFlow, no coroutine hops, no queuing between analysis and detection.

**Trigger detector** encapsulates hysteresis:
- Separate trigger threshold and release threshold (e.g. trigger at 0.65, release at 0.50)
- Moving average smoothing
- Noise floor compensation
- Prevents rapid oscillation at boundary

**AudioEngine** owns the entire hot path: AudioRecord → CircularBuffer → SignalAnalyzer → TriggerDetector → StateMachineDispatcher. It converts raw PCM into high-level events only (`SoundDetected`, `SoundLost`, `SamplesAvailable`).

**Rationale:** Audio pipeline latency must be deterministic. A SharedFlow or coroutine hop between RMS calculation and trigger detection adds scheduling jitter for zero benefit.

---

## D4: Audio Format — WAV with Placeholder Header

**Date:** 2026-06-06
**Status:** Locked

**Decision:** Stream directly to `.wav` file with a placeholder 44-byte header. On finalization, seek to beginning and patch header sizes. No intermediate `.pcm` file or conversion step.

**Recovery after crash:**
1. Find unfinished WAV
2. Measure file length
3. Recalculate data chunk size
4. Rewrite first 44 bytes

**Why not PCM→WAV conversion:** A 6-hour recording at 16 kHz mono 16-bit is ~690 MB. Converting would mean reading 690 MB + writing 690 MB, consuming ~1.38 GB of temporary storage. Patching a placeholder header avoids this entirely.

**Future roadmap:** Background archival compression (WAV → FLAC) when device is idle + charging. The recording pipeline stays WAV; compression is a post-processing step.

**`AudioClip` schema includes format metadata** for forward compatibility:
```kotlin
data class AudioClip(
    val id: UUID,
    val sessionId: UUID,
    val path: String,
    val format: AudioFormat,   // WAV for MVP
    val sampleRate: Int,       // 16000
    val channels: Int,         // 1
    val bitsPerSample: Int,    // 16
    val durationMs: Long,
    val status: ClipStatus
)
```

**Rationale:** Zero encoding CPU overhead, deterministic writes, universal playback, trivial crash recovery, no double I/O on finalization.

---

## D5: Foreground Service — Notification Strategy

**Date:** 2026-06-06
**Status:** Locked

**Decision:** Single notification channel ("Sound Sentinel"), low importance, one active notification instance updated in place. Non-dismissable while service is running.

**Three visual states:**

| State | Content | Actions |
|---|---|---|
| Monitoring | "Monitoring microphone…" with optional live signal | [Stop Monitoring] |
| Recording | "Recording audio — 00:12 elapsed" with session label | [Stop Recording] [Stop All] |
| Trailing | "Finishing recording… Silence detected — saving clip (8s)" | [Stop Recording] |

**Architecture:** Notification is a renderer over the state machine, not updated ad-hoc.
```
state machine → NotificationRenderer → NotificationManager.update()
```

**Service lifecycle rules:**
- `startForeground()` called before audio capture begins
- Foreground service type: `FOREGROUND_SERVICE_TYPE_MICROPHONE`
- Only started by explicit user action
- Notification removed when service stops
- `stopForeground(true)` on service stop

**Rationale:** State-driven notifications prevent bugs (stale labels, timer drift, state mismatch). Differentiated visual states prevent confusion between "listening" and "actively recording."

---

## D6: Module Structure

**Date:** 2026-06-06
**Status:** Locked

**Decision:** Single `:shared` KMP module for MVP. Multi-module split deferred until audio engine stabilizes or iOS build starts.

```
androidApp/
    ui/            (Compose screens, navigation, permissions)

shared/
    commonMain/
        core/          (domain models, state machine, events, effects)
        data/          (repositories, SQLDelight schema)
        engine/        (audio engine, trigger engine, recovery)
    androidMain/
        platform/      (AudioRecord wrapper, file I/O, notifications)
```

**Strict rules:**
- `shared` must NOT import any Android API
- Platform specifics go through interfaces defined in `commonMain`
- UI never touches platform internals
- All dependency direction is outward (UI → shared → nothing platform-specific)

**Shared module dependencies (whitelist):**
- Kotlin stdlib
- kotlinx-coroutines
- SQLDelight runtime
- kotlinx-datetime (if needed)

**Blocked from shared:**
- AndroidX, lifecycle, Compose, WorkManager
- Any Android SDK import

**Rationale:** One module keeps build fast and avoids premature abstraction. Package-level boundaries enforce separation without Gradle overhead. Platform isolation via interfaces keeps iOS port viable.

---

## D7: Threading — Real-Time to Async Handoff

**Date:** 2026-06-06
**Status:** Locked

**Decision:** Audio loop produces a `Transition` with batched commands and hands them off via `trySend` into a bounded `Channel<List<Command>>` (capacity 64, `DROP_OLDEST` on overflow). A single `CommandProcessor` coroutine drains the channel on `Dispatchers.Default`.

**Sequence:**
1. Audio loop: `reduce(state, event)` → `Transition(newState, commands)`
2. State updated immediately: `state = transition.state`
3. Fire-and-forget: `commandChannel.trySend(transition.commands)`
4. Background: `CommandProcessor` drains channel and executes commands sequentially

**Constraints:**
- Audio loop NEVER suspends
- `trySend` returns immediately (non-suspending)
- Channel is bounded — overflow drops oldest commands (system degrades gracefully under pressure)
- Command batching preserves ordering and prevents half-initialized states

**Rationale:** No backpressure on hot path. Deterministic handoff without hidden scheduling latency.

---

## D8: Database Schema

**Date:** 2026-06-06
**Status:** Locked — updated 2026-06-07

**Decision:** All persistence uses SQLDelight — Sessions, AudioClips, RecoveryLog, and Settings.

### Session
```sql
CREATE TABLE Session (
    id TEXT NOT NULL PRIMARY KEY,
    start_time INTEGER NOT NULL,
    end_time INTEGER,
    status TEXT NOT NULL,
    label TEXT NOT NULL,
    mode TEXT NOT NULL
);
CREATE INDEX idx_session_status ON Session(status);
```

### AudioClip
```sql
CREATE TABLE AudioClip (
    id TEXT NOT NULL PRIMARY KEY,
    session_id TEXT NOT NULL,
    path TEXT NOT NULL,
    format TEXT NOT NULL,
    sample_rate INTEGER NOT NULL,
    channels INTEGER NOT NULL,
    bits_per_sample INTEGER NOT NULL,
    duration_ms INTEGER NOT NULL,
    status TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    FOREIGN KEY(session_id) REFERENCES Session(id) ON DELETE CASCADE
);
CREATE INDEX idx_clip_session ON AudioClip(session_id);
CREATE INDEX idx_clip_status ON AudioClip(status);
```

### RecoveryLog
```sql
CREATE TABLE RecoveryLog (
    id TEXT NOT NULL PRIMARY KEY,
    clip_id TEXT NOT NULL,
    event TEXT NOT NULL,
    timestamp INTEGER NOT NULL
);
```

### Settings (singleton table)
```sql
CREATE TABLE AppSettings (
    id INTEGER NOT NULL PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    trigger_threshold REAL NOT NULL DEFAULT 0.05,
    release_threshold REAL NOT NULL DEFAULT 0.02,
    tail_timeout_ms INTEGER NOT NULL DEFAULT 5000,
    pre_buffer_capacity INTEGER NOT NULL DEFAULT 220500,
    storage_limit_mb INTEGER NOT NULL DEFAULT 2048,
    retention_days INTEGER NOT NULL DEFAULT 14
);
```

The singleton guard `CHECK (id = 1)` ensures exactly one row. Initially created via `INSERT OR IGNORE` in `DatabaseDriverFactory`. Migrations (e.g. adding `retention_days`) are handled via raw `ALTER TABLE` in the driver factory since SQLDelight's schema versioning isn't used.

### ClipStatus (enum, NOT defaulted)
```kotlin
enum class ClipStatus {
    RECORDING, FINALIZING, COMPLETED, RECOVERED, CORRUPTED
}
```

### SessionStatus (enum, NOT defaulted)
```kotlin
enum class SessionStatus {
    ACTIVE, CLOSED, CRASH_RECOVERED
}
```

**Pattern:** No default values for status — always explicitly set by engine. Settings values have SQL defaults and a Kotlin `Settings()` default constructor.

**Critical rule:** Settings must never be required for recovery correctness.

**Rationale:** SQLDelight for settings is simpler than DataStore since SQLDelight is already a dependency — no new database driver, no migration tooling, no platform-specific setup.

---

## D9: Build Sequence — 4 Phases

**Date:** 2026-06-06
**Status:** Locked

**Decision:** Build in four phases, ordered by dependency graph.

### Phase 1 — Pure Engine (JVM only, no Android)
1. Domain models + enums
2. State machine reducer + full unit tests
3. Circular buffer + tests
4. Signal analyzer (RMS) + test vectors
5. Trigger detector (hysteresis, smoothing) + tests
6. WAV recovery logic + corruption edge case tests

**Exit criteria:** 100% deterministic, no timing dependencies, no coroutines/flows in tested code, no file system (except WAV temp files).

### Phase 2 — Simulated Runtime (fake audio loop)
7. Fake audio loop runner (16 kHz PCM simulation, silence/speech bursts)
8. Full pipeline integration under timing pressure
9. CommandProcessor (mock effects, verifies ordering)
10. Deterministic scenario tests (rapid toggling, burst patterns, edge cases)

**Exit criteria:** No race conditions, no missed triggers, no scheduler-dependent failures.

### Phase 3 — Android Integration
11. AudioRecord wrapper (streams PCM into engine)
12. File I/O layer (WAV streaming, recovery patching)
13. SQLDelight schema + migrations
14. Foreground service (lifecycle binding, notification state sync)

### Phase 4 — UI + Real Device Validation
15. Compose dashboard
16. History + settings screens
17. Export
18. Real device tests: overnight monitoring, crash recovery, storage pressure, background kill

**Rationale:** Phase 2 is the critical addition — validates the system under real-time iteration pressure before touching any Android API. Audio systems fail in timing and scheduling, not in isolation logic.

---

## D10: Dependency Strategy

**Date:** 2026-06-06
**Status:** Locked

**Decision:** Minimal external dependency set. Phase 1 core engine uses zero third-party code — pure Kotlin.

### Installed

| Dependency | Purpose | Phase |
|---|---|---|---|
| Compose Multiplatform + Material3 | Shared UI | 4 |
| Koin (core, compose-viewmodel, android) | Dependency injection | 3 |
| SQLDelight (runtime, coroutines, drivers) | Database + Settings | 3 |
| kotlinx-datetime | Date/time types | 1 |
| kotlinx-coroutines (core, android, test) | Async + async testing | 1 |
| Kermit | Structured logging | 1 |
| Turbine | StateFlow testing | 2 |

### Explicitly Skipped

| Dependency | Reason |
|---|---|
| MockK | Over-mocking risk for deterministic state machine. System is transformation-heavy, not object-interaction-heavy. Add only if Android integration (Phase 3) demands it. |
| Koin test module | Not needed until DI complexity grows (Phase 3+) |
| Permissions library | Thin `expect`/`actual` wrapper instead — permissions are a query interface, not a service |
| Napier | Kermit is more structured for audio pipeline debugging |
| Ktor / Coil / kotlinx.serialization / Navigation | Stripped from baseline — not needed for voice-triggered recorder |

### Logging Strategy

Each major component gets its own Kermit tag:

```
AudioEngine
StateMachine
CommandProcessor
RecoveryManager
```

**Rationale:** Audio systems fail in timing, not crashes. Structured, tagged logging is essential for debugging latency and scheduling issues.

---

## Invariants (system-wide)

- Only one state active at a time
- Transitions must be atomic
- Illegal transitions are prohibited
- Recording file exists only in states: `Recording`, `Trailing`, `Finalizing`
- Pending clip exists only while file is open
- Exactly one session active at a time
- Exactly one clip recorded at a time
- All clips reference exactly one parent session
- No clip exists without a parent session
- No files are created below trigger threshold
- RAM usage remains bounded during monitoring
- Settings are never required for recording recovery
