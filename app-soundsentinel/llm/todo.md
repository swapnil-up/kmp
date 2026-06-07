# Sound Sentinel — Full Implementation Plan

**Legend:** [x] = done, [ ] = pending

---

## Phase 1 — Pure Engine (JVM, no Android)

- [x] **1.1 — Domain models + enums**
      Session, AudioClip, Settings, RecordingState (sealed), RecordingEvent (sealed),
      RecordingEffect (sealed), Transition, ClipStatus, SessionStatus, SessionMode, AudioFormat

- [x] **1.2 — State machine reducer**
      `RecordingStateMachine.reduce(state, event): Transition` — pure function,
      fully deterministic, tested with `assertEquals`

- [x] **1.3 — Circular audio buffer**
      Fixed-size ring buffer, 7s at 16kHz, overwrite semantics, prebuffer extraction

- [x] **1.4 — Signal analyzer (RMS)**
      `SignalAnalyzer.level(ShortArray): Float` — RMS from PCM samples

- [x] **1.5 — Trigger detector with hysteresis**
      Moving average smoothing, separate trigger/release thresholds, noise floor compensation

- [x] **1.6 — WAV recovery logic**
      RIFF/WAV header construction, file size calc, corruption edge cases

- [x] **Exit criteria: 77+105 tests pass, no timing deps, no coroutines/flows in tested code, 100% deterministic**

---

## Phase 2 — Simulated Runtime (fake audio loop)

- [x] **2.1 — Simulated audio loop runner**
      `SimulatedAudioLoop` with scenario builder, frame-by-frame feed,
      `FrameGenerator` interface, full effect/state capture

- [x] **2.2 — Full pipeline integration under timing pressure**
      End-to-end: silence → trigger → recording → trail → finalize → monitoring
      Frame-accurate timing at 100ms intervals with 16kHz PCM frames

- [x] **2.3 — Effect ordering invariants**
      OpenClip before CloseClip, FlushPreBuffer before StartWriter,
      StartWriter before StopWriter — verified across full lifecycle

- [x] **2.4 — Deterministic scenario tests**
      Rapid toggling, burst patterns, silence-only, mid-level hysteresis,
      long monitoring (5 min bounded buffer), re-trigger during trailing

- [x] **Exit criteria: 105 tests pass, deterministic output verified
      (identical inputs → identical effects)**

---

## Phase 3 — Android Integration

- [x] **3.1 — AudioRecord wrapper**
      Streams PCM into engine

- [x] **3.2 — File I/O layer**
      WAV streaming, recovery patching

- [x] **3.3 — SQLDelight schema**
      Session + AudioClip tables, indexes, queries

- [x] **3.4 — Foreground service**
      Lifecycle binding, notification state sync

- [x] **3.5 — Crash recovery on startup**
      `RecoveryManager` scans pending clips (RECORDING/FINALIZING),
      reads WAV files, patches headers via `WavRecovery.createHeader()`,
      calculates duration, marks as RECOVERED or CORRUPTED.
      Runs automatically in service start before audio loop.

- [x] **3.6 — RecoveryLog table**
      `RecoveryLogRepository` (interface + impl) wrapping SQLDelight
      `RecoveryLog` table. Logs every recovery attempt with event type,
      clip ID, and timestamp. Injected via Koin `platformModule`.

---

## Phase 4 — UI + Real Device Validation

- [x] **4.1 — Dashboard**
      Start/Stop toggle, status card

- [x] **4.2 — Recordings list**
      Sessions with collapsible clips

- [x] **4.3 — Live signal meter / level indicator**
      `SignalMeter` composable: animated bar (green/yellow/red) with
      trigger (white) and release (faded) threshold markers. Polls
      `engine.detector.smoothedLevel` every 200ms.

- [x] **4.4 — Settings screen**
      Full-screen settings with sliders for trigger sensitivity
      (1–50%), release threshold (auto-clamped below trigger),
      and tail duration (1–30s). Read-only card for storage
      limit and pre-buffer size. Settings apply live via
      `engine.updateSettings()`.

- [x] **4.5 — Persist settings (SQLDelight)**
      `AppSettings` table with single-row CHECK(id=1). `SettingsRepository`
      (interface + impl) with `load()` / `save()`. Loaded on startup in
      `LaunchedEffect` and applied to engine. Saved on every settings
      change via `engine.updateSettings()`.

- [x] **4.6 — Playback**
      `WavPlayer` wrapping `MediaPlayer` (play/pause/toggle/seek/stop).
      Tap a completed clip to play; tap again to pause. Seek bar with
      position/duration labels shown during playback. Polls playback
      state every 200ms alongside engine state.

- [x] **4.7 — Export**
      `Exporter` (share single clip via FileProvider/Intent.ACTION_SEND).
      `WavMerger` concatenates WAV data chunks into a single file.
      `Merge & Share` button appears on sessions with >1 completed clip.
      Exporter + WavPlayer registered in Koin DI.
      FileProvider configured with clips/ and cache/ paths.

- [x] **4.8 — Notification improvements**
      Elapsed timer (MM:SS) shown in notification during Recording/Trailing.
      Stop Recording action → force-closes current clip via new `ForceStopClip` event,
      keeps session alive in Monitoring. Stop All action → stops service entirely.
      Periodic notification updates every ~1s during active recording.
      `PendingIntent.getService()` used for action PendingIntents (minSdk 26).

- [x] **4.9 — Storage management**
      Retention policy: auto-deletes clips older than `retentionDays` (default 14, configurable 1-365).
      Storage cap: deletes oldest clips when total exceeds `storageLimitMb` (default 2048 MB).
      Orphan cleanup: removes WAV files without DB entries on service startup.
      `StorageManager` class in androidMain, injected via Koin.
      Cleanup runs on service startup (after crash recovery).
      Retention slider in Settings screen.

- [ ] **4.10 — Hardware shortcuts**
      Double-press volume, notification action fallback

- [ ] **4.11 — Boot receiver**
      Resume monitoring after reboot (optional permission)

- [ ] **4.12 — Calibration mode**
      Auto-suggest sensitivity from 30s ambient listen

- [ ] **4.13 — Real device validation**
      Overnight monitoring, crash recovery, background kill, storage pressure

## Release Blockers

- [x] Re-trigger during trailing reuses existing clip instead of creating orphaned clip
  The PRD says "if sound resumes during tail period: timer resets, current file remains open".
  The state machine suppresses CloseClip+OpenClip on re-trigger (no orphaned clips).
  The tail-period silence is stripped by buffering frames during Trailing and discarding
  the buffer on natural CloseClip (TailExpired). On re-trigger the buffer is flushed,
  preserving pauses between speech bursts. On manual stop/force-stop the buffer is
  flushed so the trailing silence is included.
