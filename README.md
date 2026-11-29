<div align="center">

# KMP Monorepo

A Kotlin Multiplatform monorepo: shared modules, a scaffolding template, and
five production-shaped apps for Android and iOS.

[![License](https://img.shields.io/github/license/swapnil-up/kmp?style=for-the-badge)](LICENSE)
[![CI](https://img.shields.io/github/actions/workflow/status/swapnil-up/kmp/ci.yml?branch=main&style=for-the-badge)](https://github.com/swapnil-up/kmp/actions/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/kotlin-2.4.0-blueviolet?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose_Multiplatform-1.11.1-4285F4?style=for-the-badge&logo=jetbrains&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Stars](https://img.shields.io/github/stars/swapnil-up/kmp?style=for-the-badge)](https://github.com/swapnil-up/kmp/stargazers)

</div>

## What is this?

One Gradle build hosting five independent Kotlin Multiplatform applications
alongside the shared modules they are built on. Each app owns its package,
database, dependency-injection graph, and features; apps never import each
other. Shared behaviour lives in small `core/*` modules and reusable `engines/*`.

The apps are real, shippable applications rather than samples — background
services, wake locks, SQLDelight persistence, foreground notifications, and
host-side test suites.

| App | What it does | Platforms |
|---|---|---|
| **Incremental EMOM** | EMOM workout timer with audio and haptic countdown, mid-round warnings, and live round extension | Android, iOS |
| **StrideZen** | Cadence-aware running tracker with haptic biofeedback and GPX export | Android, iOS |
| **LocalScribe** | On-device voice transcription using Whisper via JNI | Android, iOS |
| **SoundSentinel** | Audio monitoring with signal analysis, trigger detection, and WAV recovery | Android, iOS |
| **Grep** | Lightweight launcher with contact, app, calculator, and web search | Android |

## Quick Start

```bash
git clone https://github.com/swapnil-up/kmp.git
cd kmp

# Build an app
./gradlew :app-emom:androidApp:assembleDebug

# Run the tests
./gradlew :app-emom:shared:testAndroidHostTest
```

Requires JDK 17+. See [`docs/BUILDING.md`](docs/BUILDING.md) for release
signing, CI setup, and the full build matrix.

## Project Structure

```
.
├── app-emom/           # EMOM workout timer (shared + androidApp + iosApp)
├── app-grep/           # Launcher / search utility (shared + androidApp)
├── app-localscribe/    # Voice transcription (shared + androidApp + iosApp)
├── app-soundsentinel/  # Audio monitoring (shared + androidApp + iosApp)
├── app-StrideZen/      # Cadence running tracker (shared + androidApp)
│
├── core/
│   ├── data-preferences/  # Typed preferences over multiplatform-settings
│   ├── permissions/       # Runtime permission composable
│   ├── platform/          # Clock, dispatcher, platform info, Koin bootstrap
│   └── ui-theme/          # Shared Compose theme, colours, type, components
│
├── engines/
│   └── audio-engine/      # Recording state machine, signal analysis, WAV I/O
│
├── template/           # Blueprint for scaffolding new KMP apps
├── build-logic/        # Gradle convention plugins
├── docs/               # Building, architecture, private-app notes
└── scripts/            # scaffold-app.py
```

Each app follows the same shape:

```
app-<name>/
├── shared/        # commonMain + androidMain + iosMain + commonTest
├── androidApp/    # Thin shell: MainActivity, Application, services
└── iosApp/        # Xcode project hosting Compose via ComposeUIViewController
```

## Architecture

The guiding rule is **shared core, independent apps**.

```
app-*/shared  →  core/*, engines/*
core/*        →  (nothing)
engines/*     →  core/* (if needed)
```

Cross-cutting concerns are pushed down rather than repeated:

- **Version catalog** — `gradle/libs.versions.toml` is the single source of
  truth for every dependency version.
- **Toolchain versions** — `gradle.properties` holds the versions every
  repository in the workspace must agree on (Kotlin, AGP, Compose Multiplatform,
  the Android SDK levels). Consumer repositories read them from here through
  the composite build instead of keeping a second copy. The build fails if the
  catalog and `gradle.properties` disagree.
- **Convention plugins** — `build-logic/` applies Kotlin Multiplatform, AGP's
  Android KMP library plugin, Compose, and the iOS targets in one line. It is
  an included build, so consumer repositories get it without copying it.
- **expect/actual at genuine seams** — a seam earns its place only when two
  adapters actually exist behind it.
- **Each app owns its database** — no shared schema, so one app's migrations
  can never break another's.

See [`ARCHITECTURE.md`](ARCHITECTURE.md) for the full design, including how to
add a module, how to wire cross-cutting changes, and where the tests live.

## Testing

```bash
./gradlew :app-emom:shared:testAndroidHostTest
./gradlew :app-soundsentinel:shared:testAndroidHostTest
./gradlew :core:platform:testAndroidHostTest
```

Host-side tests (`testAndroidHostTest`) are the fast feedback loop and run on
the JVM without a device.

CI runs the shared-module tests, the per-app tests, a debug build of every
app, and a release build with no signing credentials — the same path a
contributor's clone takes.

> **Gotcha:** ViewModel tests hang with `StandardTestDispatcher` plus
> `runTest`. `viewModelScope` uses `Dispatchers.Main`, and some ViewModels run
> infinite coroutines. If `Dispatchers.setMain` creates a separate
> `TestCoroutineScheduler` from the one `runTest` uses, the scheduler never
> advances. Use `UnconfinedTestDispatcher` and skip `runTest`.

## Documentation

| Resource | Description |
|----------|-------------|
| [`ARCHITECTURE.md`](ARCHITECTURE.md) | Module layout, dependency rules, cross-cutting change patterns |
| [`docs/BUILDING.md`](docs/BUILDING.md) | Build, test, release signing, and build-time secret injection |
| [`docs/PRIVATE_APPS.md`](docs/PRIVATE_APPS.md) | How commercial apps stay private while consuming this repo |
| [`TRADEMARKS.md`](TRADEMARKS.md) | Which names and artwork are *not* covered by the license |
| [`AGENTS.md`](AGENTS.md) | Conventions for AI coding agents working in this repo |
| [`scripts/scaffold-app.py`](scripts/scaffold-app.py) | Generate a new app from the template |
Per-app documentation lives alongside each app — `CONTEXT.md`, `AGENTS.md`,
`PLAN.md`, and `STORE_LISTING.md` where applicable.

## Adding an App

```bash
python3 scripts/scaffold-app.py myapp --package com.example.myapp
```

Then register the new modules in `settings.gradle.kts` and add its dependencies
to `app-myapp/shared/build.gradle.kts`.

## Contributing

Contributions are welcome — bug reports, documentation fixes, translations, and
new shared modules.

Before opening a pull request:

```bash
./gradlew :app-<name>:shared:testAndroidHostTest
./gradlew :app-<name>:androidApp:assembleDebug
```

Keep changes within the existing module boundaries. If you add a shared module,
read [`ARCHITECTURE.md`](ARCHITECTURE.md) first — the dependency direction
rules are what keep the apps independent.

## License

Source code is licensed under the [Apache License 2.0](LICENSE).

App names, logos, store artwork, and store listings are **not** covered by that
license — see [`TRADEMARKS.md`](TRADEMARKS.md).

---

<div align="center">

[![Star History Chart](https://api.star-history.com/svg?repos=swapnil-up/kmp&type=Date)](https://star-history.com/#swapnil-up/kmp&Date)

</div>
