# EMOM Timer

An Incremental EMOM Compose Multiplatform timer app for busy people who want quick, effective workouts. Audio countdown, haptic feedback, live round extension.

## Language

**EMOM**:
Every Minute On the Minute — a workout structure where you perform an exercise at the start of each minute and rest for the remainder.
_Avoid_: Tabata, interval timer

**Round**:
A one-minute interval within an EMOM workout. Each round starts with an alert (GO!) and ends at the next minute mark.
_Avoid_: Set, interval, lap

**Count-in**:
A configurable countdown (3–60 seconds) before the first round begins. Audio and haptic fire on the last 3 ticks (3, 2, 1). The count-in is not part of any round.

**Alert step**:
The second within a minute when an audio/haptic alert fires. Values: 3 (three seconds left), 2, 1, 0 (top of minute → GO!).

**Warning**:
An optional mid-round alert at a configurable time before the round ends. Supported values: 5s, 10s, 15s, 30s. Multiple can be active simultaneously. Audio phrase: "X seconds left".

**Duration**:
Total workout time in minutes (1–99). Determines the total number of rounds.

**Timer state**:
The sealed interface governing UI and behaviour:
- **Idle** — ready to configure and start
- **Starting** — count-in is running
- **Running** — workout in progress, rounds counting down
- **Finished** — workout complete, motivational message shown

**Add extra round**:
Extend the workout by one additional minute while Running. Increases total duration and rounds remaining by one.

**AlertPlayer**:
Platform abstraction for audio playback and haptic feedback. Two implementations: Android (MediaPlayer + Vibrator) and iOS (AVAudioPlayer + UIImpactFeedbackGenerator).

**TimerPreferences**:
Typed persistence wrapper over multiplatform-settings. Stores six keys: duration, count-in, warnings, sound/haptic enabled, theme mode.

## Relationships

- A **Round** is exactly 60 seconds within the **Duration**
- The **Count-in** precedes the first **Round** but is not a **Round**
- An **Alert step** fires at specific seconds within each **Round**
- A **Warning** fires at configurable seconds within each **Round**, distinct from the 3-2-1-GO **Alert step** sequence
- **Add extra round** creates one additional **Round** during **Running** state
- **Idle → Starting → Running → Finished** is the only valid state progression; **Running** → **Idle** via explicit **Add extra round**

## Flagged ambiguities

- "Alert" was used to mean both the 3-2-1-GO countdown and configurable warnings — resolved: **Alert step** for the former, **Warning** for the latter.
- "Count-in" was also called "countdown" — use **Count-in** consistently.
- "Sound off" / "Haptic off" labels in the settings dialog mirror their **TimerPreferences** keys (sound_enabled, haptic_enabled).
