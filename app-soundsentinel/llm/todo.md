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

- [x] **Exit criteria: 77 tests pass, no timing deps, no coroutines/flows in tested code, 100% deterministic**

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

> **BUG: Re-trigger from Trailing doesn't merge clips.**
> The PRD says "if sound resumes during tail period: timer resets, current file remains open"
> but the state machine creates a new OpenClip without CloseClip-ing the old one.
> This means overlapping bursts produce orphan clips with status RECORDING that never finalize.
> Fix: re-trigger from Trailing should either reuse the same clipId or CloseClip the old one first.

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

- [ ] **3.5 — Crash recovery on startup**
      Scan Pending clips, patch WAV headers, mark Recovered

- [ ] **3.6 — RecoveryLog table**
      Log recovery events for debugging

---

## Phase 4 — UI + Real Device Validation

- [x] **4.1 — Dashboard**
      Start/Stop toggle, status card

- [x] **4.2 — Recordings list**
      Sessions with collapsible clips

- [ ] **4.3 — Live signal meter / level indicator**

- [ ] **4.4 — Settings screen**
      Trigger sensitivity, tail duration, storage cap

- [ ] **4.5 — Persist settings (DataStore)**

- [ ] **4.6 — Playback**
      Play, pause, seek for completed clips

- [ ] **4.7 — Export**
      Single clip share, session ZIP, merged WAV

- [ ] **4.8 — Notification improvements**
      Elapsed timer, Stop Recording / Stop All actions

- [ ] **4.9 — Storage management**
      Retention policy, auto-cleanup, max storage cap

- [ ] **4.10 — Hardware shortcuts**
      Double-press volume, notification action fallback

- [ ] **4.11 — Boot receiver**
      Resume monitoring after reboot (optional permission)

- [ ] **4.12 — Calibration mode**
      Auto-suggest sensitivity from 30s ambient listen

- [ ] **4.13 — Real device validation**
      Overnight monitoring, crash recovery, background kill, storage pressure
