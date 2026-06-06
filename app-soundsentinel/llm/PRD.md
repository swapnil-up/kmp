I actually think that's the better format if you're planning to build this with AI agents.

The previous document is a **Product Design Document (PDD)**. What AI coding agents (and human developers) work best from is a **Product Requirements Document (PRD)** with explicit acceptance criteria, state definitions, invariants, and non-functional requirements.

Here's how I'd write **v1.0**.

---

# Sound Sentinel v1.0 Product Requirements Document (PRD)

## Subtitle

**Sound Sentinel — Voice Trigger Recorder**

Version: **1.0 MVP**

Status: **Implementation Ready**

Target Platform: **Android (Kotlin Multiplatform, Android-first)**

---

# 1. Purpose

Sound Sentinel is a voice-triggered audio recording application designed to minimize battery usage and storage consumption while preserving important spoken events.

Unlike continuous audio recorders, Sound Sentinel continuously monitors microphone input in memory and only persists audio when configurable trigger conditions are met.

The application is intended for:

* accessibility
* workplace documentation
* personal safety
* meeting capture
* environmental audio logging

The MVP prioritizes reliability, battery efficiency, and simple operation over advanced features.

---

# 2. Product Goals

## Primary Goals

* Capture spoken events without requiring manual interaction.
* Never miss the beginning of a conversation.
* Avoid filling storage with silence.
* Recover recordings after unexpected process termination.
* Organize recordings into meaningful sessions.

## Non-Goals

The MVP does **not** include:

* speech-to-text
* cloud synchronization
* AI summaries
* speaker identification
* keyword search
* live transcription
* noise classification

---

# 3. Functional Requirements

## FR-001 Monitoring Service

The application shall provide a foreground service capable of continuously monitoring microphone input.

### Acceptance Criteria

* User can start monitoring from the dashboard.
* User can stop monitoring at any time.
* Foreground notification remains visible while monitoring.
* Notification accurately reflects current state.
* Monitoring continues while screen is off.
* Monitoring survives configuration changes.

---

## FR-002 Passive Monitoring

While monitoring is active, microphone samples shall remain entirely in memory until recording begins.

### Acceptance Criteria

* No files are created below trigger threshold.
* No database clip records are created below trigger threshold.
* RAM usage remains bounded.
* Circular buffers recycle without allocation growth.

---

## FR-003 Trigger Detection

The application shall evaluate microphone signal strength periodically.

### Acceptance Criteria

* Signal evaluated every 100 ms.
* Trigger comparison uses configurable sensitivity.
* Trigger latency under 150 ms.
* False triggering minimized through smoothing.

---

## FR-004 Pre-buffer Capture

The application shall maintain a rolling audio history.

### Acceptance Criteria

* Seven seconds of audio retained in memory.
* Triggered recordings begin with buffered audio.
* Beginning of speech preserved.
* Buffer continuously overwrites oldest samples.

---

## FR-005 Recording State Machine

Recording shall be managed through an explicit deterministic state machine.

## States

```text
OFF

↓

MONITORING

↓

TRIGGERED

↓

RECORDING

↓

TRAILING

↓

FINALIZING

↓

MONITORING
```

### State Rules

Only one state may be active.

Transitions must be atomic.

Illegal transitions are prohibited.

---

## FR-006 Tail Hold

Recording shall continue after sound falls below threshold.

### Acceptance Criteria

Configurable values:

* 5 seconds
* 12 seconds
* 30 seconds

If sound resumes during tail period:

* timer resets
* current file remains open

If silence persists:

* recording finalizes

---

## FR-007 Session Management

Monitoring periods shall be grouped into sessions.

### Acceptance Criteria

Starting monitoring:

* creates Session

Stopping monitoring:

* closes Session

Every clip references one Session.

No clip exists without a parent Session.

---

## FR-008 Audio Clip Creation

Each triggered event creates one audio clip.

### Acceptance Criteria

Each clip stores:

* UUID
* Session ID
* start timestamp
* duration
* path
* status

Status values:

* Pending
* Completed
* Recovered

---

## FR-009 Disk Streaming

Triggered recordings shall stream PCM directly to storage.

### Acceptance Criteria

Writes occur incrementally.

Entire recording never buffered in RAM.

Recording survives long sessions.

Memory usage remains stable.

---

## FR-010 Crash Recovery

Interrupted recordings shall be recoverable.

### Acceptance Criteria

Startup scans Pending clips.

Recovered WAV files become playable.

Recovered clips update status.

Corrupt recovery shall not crash application.

---

## FR-011 Playback

Users shall playback recordings.

### Acceptance Criteria

Playback begins within one second.

Playback controls:

* play
* pause
* seek

Playback survives rotation.

---

## FR-012 Export

Users shall export recordings.

### Acceptance Criteria

Export clip.

Export session.

Merge session into WAV.

Export ZIP.

Share using Android share sheet.

---

# 4. User Interface Requirements

## Dashboard

Displays:

* monitoring toggle
* recording indicator
* signal meter
* session duration
* monitoring status

### Acceptance Criteria

State visible within one glance.

Primary button reachable with thumb.

Recording indicator impossible to miss.

---

## History Screen

Displays sessions.

Sessions expandable.

Shows:

* timestamp
* duration
* playback

### Acceptance Criteria

Loads under 500 ms for 1,000 clips.

Scrolling remains smooth.

---

## Settings

Contains:

* trigger sensitivity
* tail duration
* storage limit
* retention policy
* export settings

Settings persist across restarts.

---

# 5. State Machine Specification

```text
OFF

↓

MONITORING

↓

TRIGGERED

↓

RECORDING

↓

TRAILING

│        ↑

│        │

└────────┘

↓

FINALIZING

↓

MONITORING

↓

OFF
```

## Invariants

Recording file exists only in:

* Recording
* Trailing
* Finalizing

Pending clip exists only while file open.

Exactly one Session active.

Exactly one clip recording simultaneously.

---

# 6. Data Model

## Session

```kotlin
Session(
    id: UUID,
    startTime: Instant,
    endTime: Instant?,
    label: String,
    mode: SessionMode
)
```

---

## AudioClip

```kotlin
AudioClip(
    id: UUID,
    sessionId: UUID,
    filePath: String,
    timestamp: Instant,
    duration: Long,
    status: ClipStatus
)
```

---

## Settings

```kotlin
Settings(
    triggerSensitivity:Int,
    preBufferSeconds:Int,
    tailSeconds:Int,
    storageLimitGB:Int,
    retentionDays:Int?,
    resumeAfterBoot:Boolean
)
```

---

# 7. Non-Functional Requirements

## Startup

Cold launch under 1 second.

---

## Memory

Idle monitoring memory stable.

No unbounded allocations.

---

## Battery

Monitoring optimized for all-day operation.

Avoid unnecessary wakeups.

Avoid object churn.

---

## Storage

Maximum storage configurable.

Old sessions removable.

Storage never grows without user control.

---

## Reliability

Unexpected termination shall not lose finalized recordings.

Application restart shall recover interrupted recordings automatically.

---

## Accessibility

Large controls.

High contrast.

Screen reader labels.

Minimum touch target 48 dp.

No color-only status indicators.

---

# 8. Permissions

Required:

* `RECORD_AUDIO`
* `POST_NOTIFICATIONS`

Optional:

* `RECEIVE_BOOT_COMPLETED` (resume monitoring)
* foreground service permissions required by the target SDK

Application shall degrade gracefully if optional permissions are denied.

---

# 9. Error Handling

Microphone unavailable:

* notify user
* remain stable

Disk full:

* stop recording cleanly
* notify user

Permission revoked:

* stop monitoring
* prompt user

Database corruption:

* preserve files
* rebuild metadata where possible

Recovery failure:

* mark clip failed
* continue startup

---

# 10. Performance Targets

| Metric                        | Target   |
| ----------------------------- | -------- |
| App launch                    | < 1 s    |
| Trigger latency               | < 150 ms |
| Recording start after trigger | < 200 ms |
| History load (1000 clips)     | < 500 ms |
| Playback start                | < 1 s    |
| Idle memory growth            | 0        |
| UI frame rate                 | 60 fps   |

---

# 11. Suggested Architecture

```text
AudioRecord

↓

Circular Audio Buffer

↓

Signal Analyzer

↓

Trigger Detector

↓

Recording State Machine

↓

PCM Stream Writer

↓

Recovery Manager

↓

Repository

↓

SQLDelight

↓

Compose UI
```

Each layer should have a single responsibility and be independently testable.

---

# 12. Acceptance Test Checklist

The implementation can be considered **v1 complete** when all of the following are true:

* ✅ Monitoring creates no files while idle.
* ✅ Triggered speech includes the previous 7 seconds.
* ✅ Tail hold merges nearby speech into one clip.
* ✅ Monitoring can run for an entire workday without memory growth.
* ✅ Process death during recording still results in a recoverable file.
* ✅ All clips belong to exactly one session.
* ✅ Playback works for every completed clip.
* ✅ Export works for clips and sessions.
* ✅ Storage limits are enforced automatically.
* ✅ UI clearly communicates monitoring and recording state.
* ✅ The application remains responsive throughout recording.
* ✅ No recording state can leave the database or filesystem in an inconsistent state.

---

One additional feature I'd strongly consider adding before you build is a **"calibration mode."** The app could listen to the user's typical environment for 30 seconds and automatically recommend an appropriate trigger sensitivity. That would likely reduce false positives significantly and make the experience feel much more polished across different Android devices.
