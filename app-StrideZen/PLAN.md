# StrideZen — Plan

## Core concept

Minimalist cadence-aware running tracker. Real-time biofeedback (haptic + audio) when cadence drops below target. GPS logging for post-run GPX export. No maps, no charts, no social during the run.

## Design constraints

- **Phone position:** Pocket / waist belt (90% of runners)
- **No biomechanics in v1:** Cadence-only from accelerometer magnitude peaks. Vertical oscillation, fatigue warning, ground contact time = v2 research.
- **No training modes in v1:** Base tracking mode only. 60/30 drill, progressive turnover = v2.
- **Simple audio:** Metronome fade-in via SoundPool. No DSP, no pitch-shifting.
- **GPS on, map off:** Log coordinates silently. Post-run summary is clean text. Zen map = v2.
- **No Strava OAuth in v1:** GPX export to local file (shared sheet) only. Upload = v2.

## Module structure

```
app-StrideZen/
├── shared/
│   └── src/commonMain/kotlin/com/stridezen/
│       ├── App.kt                       — Root composable (local state for standalone)
│       ├── analytics/
│       │   ├── CadenceEngine.kt         — Peak detection, SPM calculation
│       │   └── GpxExporter.kt           — GPX XML builder, pure-Kotlin epoch→ISO8601
│       ├── domain/
│       │   └── RunningSession.kt        — SessionManager + sealed class (state machine)
│       ├── platform/
│       │   ├── CadenceSensorManager.kt  — expect interface
│       │   ├── HapticDriver.kt          — expect interface
│       │   └── AudioMetronome.kt        — expect interface
│       ├── presentation/
│       │   └── UiState.kt              — TrackedRunUiState + SessionPhase
│       └── ui/
│           ├── StrideZenApp.kt          — Root composable (accepts platform-driven params)
│           ├── SetupScreen.kt           — Target cadence selector
│           ├── ActiveRunScreen.kt       — Live run display + debug overlay
│           ├── SummaryScreen.kt         — Post-run stats + GPX export
│           └── ModifierExtensions.kt    — noRippleClickable
├── androidApp/
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/stridezen/
│       │   ├── MainActivity.kt          — Permissions, service intents, ViewModel→CMP bridge
│       │   ├── platform/
│       │   │   ├── HapticDriver.kt      — Android vibrator (API-level branching)
│       │   │   └── AudioMetronome.kt    — SoundPool tick
│       │   ├── service/
│       │   │   ├── StrideZenForegroundService.kt  — Sensor + GPS + feedback + state push
│       │   │   └── ServiceStateHolder.kt           — Singleton StateFlow bridge
│       │   ├── utils/
│       │   │   ├── CsvGpxBridge.kt      — CSV → List<GpxPoint>
│       │   │   └── ShareUtils.kt        — Android share sheet via FileProvider
│       │   └── viewmodel/
│       │       └── StrideZenViewModel.kt — Collects ServiceStateHolder → TrackedRunUiState
│       └── res/
│           ├── raw/tick.wav
│           ├── values/
│           └── xml/file_paths.xml       — FileProvider paths
└── PLAN.md
```

## State machine

```
Idle ──[Start]──> Tracking ──[Pause]──> Paused
                    │                     │
                    │                     └──[Resume]──> Tracking
                    │
                    └──[Stop]──> Summary ──[Discard]──> Idle
```

During `Tracking`:
- If rolling SPM < target for >2 seconds → `BelowTargetAlert` substate
- Cleared when SPM recovers above target

## SPM algorithm

1. Read accelerometer (x, y, z) at sensor rate (SENSOR_DELAY_GAME ≈ 50 Hz)
2. Compute magnitude `√(x² + y² + z²)`
3. Apply low-pass filter: `filtered = last + α * (raw - last)` with α ≈ 0.35
4. Adaptive threshold: track running mean of filtered magnitude; peak = value > mean + σ
5. Refractory period: 250ms minimum between peaks (240 SPM ceiling)
6. 3-second rolling window: `SPM = (peak_count / 3.0) * 60`

## Data flow

```
Accelerometer → CadenceEngine.processSample(x, y, z, ts)
  → SessionManager.updateCadence(spm)
    → ServiceStateHolder.push(ServiceSnapshot)  [singleton StateFlow]
      → StrideZenViewModel (collects)
        → TrackedRunUiState (StateFlow)
          → StrideZenApp (CMP composable renders)
```

Camera/GPS: `LocationManager → onLocationChanged → fileWriter (CSV)`  
→ `CsvGpxBridge.parseCsvToGpxPoints` → `GpxExporter.build` → `ShareUtils.shareGpxFile`

Raw telemetry: `onSensorChanged → rawFileWriter (timestamp_ms,x,y,z)`  
→ pulled via `adb pull` for offline CadenceEngine calibration

## V1 feature matrix

| Feature | Status | Detail |
|---------|--------|--------|
| SPM calculation | ✅ | 3s rolling window, adaptive threshold, hysteresis |
| Foreground service | ✅ | HEALTH + LOCATION types |
| GPS logging | ✅ | Silent lat/lon/cadence per second |
| Haptic feedback | ✅ | Pulse when below target |
| Audio feedback | ✅ | Metronome fade-in via SoundPool |
| Setup screen | ✅ | Target cadence dial + Start |
| Active run screen | ✅ | SPM vs target, color-shift background |
| Post-run summary | ✅ | Time, avg cadence, avg SPM, GPX share |
| GPX export | ✅ | GpxExporter + CsvGpxBridge + ShareUtils |
| Android ViewModel | ✅ | StateFlow bridge from singleton ServiceStateHolder |
| CMP→Android wiring | ✅ | MainActivity passes ViewModel state to StrideZenApp |
| Debug overlay | ✅ | Magnitude bar + sample count, `BuildConfig.DEBUG`-gated |
| Raw telemetry log | ✅ | `raw_{runId}.csv` alongside GPS CSV |
| Unit tests (engine) | ✅ | 6 tests covering 180/155 detection, stationary, noise |
| Zen map | 🔷 | Post-v1 |
| Strava OAuth + upload | 🔷 | Post-v1 |
| 60/30 Drill / Progressive | 🔷 | Post-v1 |
| Workout history | 🔷 | Post-v1 |
| Settings screen | 🔷 | Post-v1 |
| Vertical oscillation | 🔬 | Research |
| Fatigue warning | 🔬 | Research |

## Build phases

### Phase 1 — Core engine
- `CadenceEngine` with adaptive threshold + hysteresis
- `RunningSession` state machine
- `expect` platform interfaces (sensor, haptic, audio)
- Unit tests for cadence engine

### Phase 2 — Android plumbing
- `StrideZenForegroundService`
- `SensorEventListener` → CadenceEngine pipeline
- Haptic + audio actual implementations
- GPS logging to file

### Phase 3 — UI
- Setup screen (target selector + Start)
- Active run screen (big text, background color)
- Post-run summary
- GPX share button
- CMP composable refactored to accept platform-driven params

### Phase 4 — Android Glue
- `ServiceStateHolder` singleton (StateFlow bridge)
- `StrideZenViewModel` collecting service state
- `CsvGpxBridge` + `ShareUtils`
- MainActivity: permissions, service intents, ViewModel→CMP wiring
- `BuildConfig.DEBUG`-gated debug overlay

### Phase 5 — Calibration
- Raw telemetry recording (`raw_*.csv`)
- Pull data → replay through `CadenceEngine` in tests
- Tune α (0.25–0.40), σ threshold (1.8–2.5σ), window size
- Verify with real gait signal from outdoor run
