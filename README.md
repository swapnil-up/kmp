# KMP Monorepo

Three Kotlin Multiplatform apps sharing core modules:

- **StrideZen** — Cadence-aware running tracker with haptic biofeedback
- **Incremental EMOM** — EMOM workout timer with audio/haptic feedback
- **LocalScribe** — Voice transcription with Whisper
- **SoundSentinel** — Audio monitoring and analysis

## Structure

```
app-emom/           — EMOM timer (shared + androidApp + iosApp)
app-localscribe/    — Voice transcription (shared + androidApp + iosApp)
app-soundsentinel/  — Audio monitoring (shared + androidApp + iosApp)
core/
  platform/         — Platform interface, currentTimeMillis, AndroidContext
  database/         — SQLDelight driver factory expect/actual
  ui/               — iOS MainViewController expect/actual
  permissions/      — Record audio permission composable
  di/               — Koin init helper
  data/             — IoDispatcher expect/actual
template/           — Scaffolding for new KMP apps
build-logic/        — Convention plugins
```

## Prerequisites

**Java 17+** is required (Gradle 8.x enforces this). Set `JAVA_HOME` if your default is older:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
```

## Running

```bash
./gradlew :app-emom:androidApp:assembleDebug
./gradlew :app-localscribe:androidApp:assembleDebug
./gradlew :app-soundsentinel:androidApp:assembleDebug
```

## Testing gotchas

**ViewModel tests hang with `StandardTestDispatcher` + `runTest`.**

`viewModelScope` uses `Dispatchers.Main` and some ViewModels have infinite coroutines (`while(true) { delay(...); ... }`). If `Dispatchers.setMain(StandardTestDispatcher())` creates a separate `TestCoroutineScheduler` from the one `runTest` uses, the scheduler never advances and the test hangs forever.

**Fix:** Use `UnconfinedTestDispatcher` for `Dispatchers.Main` and skip `runTest`:

```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun cleanup() {
        Dispatchers.resetMain()
    }

    @Test
    fun `start transitions to active state`() {
        val vm = ViewModel(FakeRecorder(), SystemClock)
        vm.start()
        assertEquals(SomeState.Active, vm.state.value.status)
    }
}
```
