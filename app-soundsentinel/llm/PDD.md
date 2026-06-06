# Product Design Document: Sound Sentinel

## Subtitle: Voice Trigger Recorder

## 0. The user request that inspired this

> “Secondly, noise sensitivity recording apps. The apps I used ages ago no longer seem to be a thing and I cannot find anything like it. I know recording apps took a nose dive after certain privacy laws took effect but I live in a one-party state and I only want to track my safety and safeguard myself against threats. I'm hard of hearing and it makes my job harder. I do not want this app to drain my battery all night recording so a power/volume button to record on command would be splendid. But also an app that wouldn't save the quiet noise and only pick up conversation would be nice, too.”

---

## 1. Executive Summary & Objective

Sound Sentinel is a privacy-focused, battery-efficient, hands-free voice-triggered audio recorder designed for Android using Kotlin Multiplatform (KMP). It continuously monitors ambient sound in memory only, automatically begins high-fidelity recording when sound crosses a configurable trigger threshold, and stops recording after a configurable silence tail. It is designed for accessibility, workplace safety, and personal documentation use cases.

The app emphasizes:

* minimal battery drain,
* no disk writes while idle,
* fast capture of the start of conversations using a rolling pre-buffer,
* session-based organization,
* crash-safe recovery of recordings,
* clear foreground-service behavior for Android compliance.

Sound Sentinel is not a general-purpose always-on recorder. It is a trigger-based recording tool optimized for people who need to capture meaningful audio without filling storage with silence.

---

## 2. Product Principles

1. **Capture only what matters.**
   Noisy environments should trigger recording; quiet periods should not create files.

2. **Stay lightweight.**
   Use low-overhead audio monitoring and small in-memory buffers.

3. **Be understandable.**
   Users should always know when monitoring is active and when recording is actually happening.

4. **Protect user data.**
   Recordings are stored locally, organized clearly, and recoverable after crashes or power loss.

5. **Work on real Android devices.**
   The design assumes background restrictions, microphone permissions, notification permissions, and Play Store scrutiny.

---

## 3. Technical Architecture & Constraints

### High-Level Module Layout

```text
 ┌──────────────────────────────────────────────┐
 │             KMP Common Module                │
 │  - Domain models: Session, AudioClip, Settings│
 │  - State machine / recording logic           │
 │  - Repository interfaces                    │
 │  - SQLDelight schema and queries             │
 └──────────────────────┬───────────────────────┘
                        ▼
 ┌──────────────────────────────────────────────┐
 │            Android Native Module             │
 │  - SoundSentinelForegroundService.kt         │
 │  - AudioRecord monitoring loop               │
 │  - VOX / trigger detection                   │
 │  - PCM file writer and WAV recovery          │
 │  - Jetpack Compose UI                        │
 └──────────────────────────────────────────────┘
```

### Core Constraints

* **Platform:** Android-first, targeting SDK 34+, with shared business logic structured in KMP for future portability.
* **Storage Path:** Active recordings write only to app-private storage (`cacheDir` or `filesDir`) during MVP.
* **Audio Format:** PCM input, 16 kHz, mono, 16-bit.
* **Foreground Service:** Required for monitoring and recording.
* **Privacy:** No cloud upload by default. No background transcription in MVP.
* **Play Store Readiness:** The app must clearly disclose microphone use, show a persistent foreground notification, and only monitor after explicit user action.

---

## 4. Core User Experience

The user opens the app and sees one clear action: start monitoring.

While monitoring is active:

* the app listens continuously in the foreground,
* it displays a live level indicator,
* if sound passes the trigger threshold, it begins recording immediately,
* it includes the recent pre-buffer so the start of speech is not missed,
* it continues recording until sound stays quiet long enough to count as an end of speech.

The result is a clean session history rather than dozens of tiny meaningless files.

---

## 5. Feature Specifications

## Feature 1: Low-Power Passive Acoustic Monitoring

### Purpose

Continuously observe ambient audio levels without writing to disk unless a trigger event occurs.

### API Component

Android `AudioRecord` running inside a persistent `ForegroundService`.

### Audio Specs

* 16 kHz sample rate
* mono channel
* 16-bit PCM
* small read buffer
* low-priority background processing

### Mechanism

1. The service reads raw microphone bytes into a tiny circular buffer held in RAM.
2. Every 100 ms, it computes a signal level from the current buffer.
3. The app compares that signal level to the user-configured trigger sensitivity.
4. No disk writes occur while the sound remains below threshold.

### UI Display

The dashboard shows a live signal meter so the user can see that monitoring is active without needing to record.

### Important Note

The app should refer to this value as a **signal level** or **relative loudness**, not as a calibrated real-world sound pressure measurement. The microphone is not a scientific decibel meter.

---

## Feature 2: Smart Triggering, Pre-Buffering, and Tail Capture

### Purpose

Capture the beginning and end of speech naturally, without chopping off context.

### Trigger Logic

* The app maintains a rolling **7-second pre-buffer** in RAM.
* When sound crosses the trigger threshold, the current recording file starts immediately.
* The pre-buffer is prepended so the beginning of the event is preserved.
* After sound drops below threshold, the app enters a **Trailing** state.
* It stays in that trailing state for a configurable hold period, such as 5, 12, or 30 seconds.
* If sound rises again during that period, the same file continues.
* If silence lasts through the full hold period, the file is closed and finalized.

### Why this matters

This prevents recordings from starting too late or cutting off the final words of a conversation.

### State Flow

```text
Idle
  ↓
Monitoring
  ↓ sound crosses threshold
Triggered
  ↓
Recording
  ↓ sound drops below threshold
Trailing
  ↓ silence continues past hold time
Finalized
```

---

## Feature 3: Zero-Loss Stream Engine

### Purpose

Make recordings resilient to crashes, force-stops, and battery loss.

### Recording Format

During active recording, raw PCM is streamed directly to disk.
Do not use `MediaRecorder` or rely on compressed containers for the core engine.

### File Strategy

* Start by creating a raw `.pcm` file.
* Track it in the database as `PENDING`.
* Stream audio chunks to disk regularly, such as every 200 ms.
* When the recording is finalized normally, convert or wrap the PCM into a playable `.wav` file.
* If the app crashes or power is lost, recover unfinished files on next launch.

### Crash / Dead Battery Recovery

1. Before file streaming begins, insert a database record with `status = PENDING`.
2. On app launch or boot, scan for unfinished records.
3. For each pending file, read the raw PCM data from disk.
4. Construct a valid 44-byte RIFF/WAV header from the final file size.
5. Write out a playable `.wav` file.
6. Update the database record to `COMPLETED`.

### Benefit

This prevents partial captures from being lost just because the app was interrupted.

---

## Feature 4: Session-Based Aggregation

### Purpose

Prevent the history screen from becoming a mess of tiny fragmented clips.

### Data Model

| Entity        | Attributes                                                                                                                                          |
| ------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Session**   | `id` (UUID), `startTime` (Timestamp), `endTime` (Timestamp), `label` (String), `mode` (Manual / Auto / Hardware Shortcut)                           |
| **AudioClip** | `id` (UUID), `sessionId` (Foreign Key), `filePath` (String), `timestamp` (Timestamp), `duration` (Long), `status` (Pending / Completed / Recovered) |

### Session Rules

A session begins when the user turns monitoring on and ends when they turn it off.

All recordings made during that period belong to that session.

### UI Behavior

The history view shows sessions as collapsible group headers. Expanding a session reveals the clips inside it with timestamps and playback controls.

---

## Feature 5: Hardware Shortcut Recording

### Purpose

Support the original user request for command-based recording without opening the app.

### Trigger Options

The app should support configurable hardware shortcuts, such as:

* double press volume up,
* double press volume down,
* power button shortcut if platform constraints allow,
* notification action buttons as a fallback.

### Behavior

* Shortcut starts immediate recording or toggles monitoring, depending on settings.
* Shortcut actions should be optional and clearly explained to the user.
* The feature should not interfere with system-wide accessibility or emergency actions.

---

## Feature 6: Storage Safety and Cleanup

### Purpose

Prevent the app from filling the user’s phone with large recordings.

### Storage Controls

Provide settings for:

* maximum storage cap,
* auto-delete after N days,
* keep forever,
* delete oldest sessions when full,
* notify when storage is nearing limit.

### Recommended Defaults

* Maximum storage cap: enabled
* Auto-delete: off by default
* Warn at: 80% storage usage

### Why this matters

A voice-triggered recorder can generate a lot of data if used all day. The user needs control.

---

## Feature 7: Export and Sharing

### Purpose

Make recorded sessions useful outside the app.

### Export Options

* share a single clip,
* export an entire session as a ZIP,
* export all clips from a session as one merged WAV,
* include a simple metadata file with timestamps and session label.

### Use Case

This is helpful for workplace documentation, accessibility needs, or saving evidence locally.

---

## Feature 8: Auto Cleanup and Retention

### Purpose

Give users control over long-term storage without manual cleanup.

### Settings

* retain for 7 days
* retain for 30 days
* retain for 90 days
* never auto-delete

### Behavior

The cleanup job should only remove completed recordings and should never delete active or pending files.

---

## 6. UI Architecture

The interface should stay clean, large, and obvious.

### Dashboard View

* large start/stop toggle for monitoring
* live signal indicator
* current session status
* prominent recording indicator when active
* shortcut button for manual record if enabled

### Settings View

* trigger sensitivity slider
* tail hold time dropdown
* pre-buffer duration display
* file format and storage settings
* hardware shortcut configuration
* retention and cleanup settings
* permission status for microphone and notifications

### Session History View

* grouped by session
* expandable session headers
* clip timestamp and duration
* inline playback control
* share/export action per session

### Accessibility Requirements

* large touch targets
* high contrast text
* minimal visual clutter
* clear labels for all controls
* no hidden state changes without visible feedback

---

## 7. Trigger Sensitivity Model

The app should not present sensitivity as scientific decibels unless the implementation is actually calibrated per device.

### Recommended UI

A single slider or stepped scale:

* Very High
* High
* Medium
* Low
* Very Low

or

* 0–100 sensitivity

### Internal Mapping

The app can convert this to device-specific RMS thresholds in a way that feels consistent across phones.

### Reasoning

Raw microphone amplitude varies by device, so a universal “30 dB to 90 dB” slider is misleading.

---

## 8. Android / Play Store Considerations

### Foreground Service Behavior

The app must show a permanent foreground notification while monitoring or recording is active.

### Permissions

The app needs runtime handling for:

* `RECORD_AUDIO`
* `POST_NOTIFICATIONS` on Android 13+
* any additional permissions required by shortcut behavior or file access decisions

### User Transparency

The app should clearly tell the user:

* when the microphone is active,
* when recording is happening,
* where files are stored,
* how to stop monitoring.

### Boot Behavior

If the user enables it, the app may resume monitoring after reboot.

### Battery Expectations

The app should emphasize that the microphone is the main battery cost, not disk writing.

---

## 9. Data and Recovery Flow

### Normal Path

1. User starts monitoring.
2. Service starts.
3. Sound remains quiet.
4. No files are created.
5. Sound crosses threshold.
6. Pre-buffer is written.
7. Recording begins.
8. Sound quiets down.
9. Tail timer runs.
10. File closes and finalizes.
11. Session history updates.

### Recovery Path

1. App launches after crash or reboot.
2. Database is scanned for `PENDING` clips.
3. PCM files are recovered.
4. WAV headers are written.
5. Clips are marked completed.
6. Session history is repaired automatically.

---

## 10. Instructions for the Generation Agent

> ### System Generation Rules for the AI Agent:
>
> 1. **Framework Mix:** Implement core domain state, database entities, and repositories inside `shared/src/commonMain`. Implement `AudioRecord`, `ForegroundService`, file I/O, and shortcut handling inside `shared/src/androidMain` or the direct Android app module.
>
> 2. **State Machine First:** Model monitoring and recording as an explicit state machine with states like `Idle`, `Monitoring`, `Triggered`, `Recording`, `Trailing`, `Finalizing`, and `Recovered`.
>
> 3. **Permissions Handling:** Include runtime permission checks for `RECORD_AUDIO` and `POST_NOTIFICATIONS`, plus any permission flows needed for shortcut triggers and export actions.
>
> 4. **Concurrency:** Use Kotlin coroutines, flows, or channels to move audio bytes from the `AudioRecord` loop into the trigger detector and disk writer without blocking the main thread.
>
> 5. **No Placeholders:** Fully implement the RMS/signal calculation routine and the PCM-to-WAV recovery algorithm. Do not leave critical logic as TODOs.
>
> 6. **No Disk Writes While Idle:** Monitoring mode must not create files until a trigger event occurs.
>
> 7. **Session Integrity:** All clips created during a monitoring period must be linked to a single session record.
>
> 8. **Recovery Safety:** Pending files must be recoverable after app restarts, crashes, or unexpected shutdowns.
>
> 9. **Accessibility:** Use large controls, readable labels, and clear state feedback in all screens.
>
> 10. **Play Store Hygiene:** The implementation must keep microphone use explicit, foreground-visible, and user-initiated.

---

## 11. Suggested MVP Scope

To ship faster, the first release should include:

* foreground monitoring
* trigger sensitivity
* 7-second pre-buffer
* tail hold
* session grouping
* playback
* crash recovery
* export
* storage cap
* hardware shortcut basic support

Later versions can add:

* waveform visualization
* transcription
* searchable history
* cloud backup
* advanced shortcut mapping
* per-session notes
* noise tags

---

## 12. Product Positioning

### Primary Use Cases

* hard-of-hearing users
* workplace documentation
* personal safety logging
* voice-triggered meeting capture
* quiet-but-relevant audio preservation

### Positioning Statement

Sound Sentinel helps users capture important speech automatically without recording endless silence, draining battery, or losing context at the start of a conversation.
