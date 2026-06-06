# Phase 1: Core Deterministic Engine (JVM)

## Goal
Pure Kotlin, zero Android dependencies, 100% unit-testable.

## Steps

- [ ] **1.1 — Domain models + enums**
  Create `core/` package with: `Session`, `AudioClip`, `Settings`, `RecordingState` (sealed interface), `RecordingEvent` (sealed interface), `RecordingEffect` (sealed interface), `Transition`, `ClipStatus`, `SessionStatus`, `SessionMode`, `AudioFormat`

- [ ] **1.2 — State machine reducer**
  `RecordingStateMachine.reduce(RecordingState, RecordingEvent): Transition` — pure function, fully deterministic, tested with `assertEquals`

- [ ] **1.3 — Circular audio buffer**
  Fixed-size ring buffer with overwrite semantics, 7-second capacity at 16kHz, prebuffer extraction

- [ ] **1.4 — Signal analyzer (RMS)**
  `SignalAnalyzer.level(ShortArray): Float` — RMS calculation from PCM samples

- [ ] **1.5 — Trigger detector with hysteresis**
  Moving average smoothing, separate trigger/release thresholds, noise floor compensation

- [ ] **1.6 — WAV recovery logic**
  RIFF/WAV header construction, file size calculation, corruption edge case handling

## Exit Criteria
- [ ] All tests pass
- [ ] No timing dependencies
- [ ] No coroutines or flows in tested code
- [ ] No file system (except WAV temp test files)
- [ ] 100% deterministic
