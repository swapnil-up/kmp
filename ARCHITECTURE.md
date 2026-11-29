# KMP Monorepo Architecture

## Repository Scope

This repository is the public, open-source half of the project. It contains the
shared modules, the scaffolding template, and the apps published under the
Apache License 2.0.

Commercial apps with professional-liability value — currently **WirePro** — live
in the separate private `kmp-private` repository. That repo consumes this one as
a Gradle composite build, so shared-module changes here reach it immediately.
See [`docs/PRIVATE_APPS.md`](docs/PRIVATE_APPS.md) for the wiring.

**Rule:** do not add commercial app source back into this repository.

## Core Principles

### 1. Shared Core, Independent Apps

```
kmp/
├── core/          -- shared KMP libraries (platform, permissions, data-preferences, ui-theme)
├── engines/       -- standalone engines used by one or more apps
├── app-*/         -- individual apps (each is a directory with shared/ + androidApp/ + iosApp/)
├── template/      -- blueprint for scaffolding new apps
└── build-logic/   -- convention plugins shared across all apps
```

Each app is independent: its own package, its own SQLDelight database, its own Koin module, its own
features. Apps depend only on `core/*` and `engines/*` — never on each other.

### 2. Convention over Configuration via `build-logic`

The `kmp.shared.convention` plugin (in `build-logic/`) bakes in:
- `kotlin.multiplatform`
- `com.android.kotlin.multiplatform.library`
- `org.jetbrains.compose`
- `org.jetbrains.kotlin.plugin.compose`
- iOS targets (`iosArm64`, `iosSimulatorArm64`)

Apps just apply `id("kmp.shared.convention")` — no need to repeat these.

`build-logic/` is itself an included build (`includeBuild("build-logic")` in
`settings.gradle.kts`). When this repository is consumed as a composite build,
Gradle picks up the nested included build, so a consumer applies
`id("kmp.shared.convention")` against this source without keeping a copy.

### 3. Version Catalog as Single Source of Truth

All dependency versions live in `gradle/libs.versions.toml`. No hardcoded versions in any
`build.gradle.kts`. When you add a new library:
1. Add the version + library entry in `libs.versions.toml`
2. Reference via `libs.some.library` in the app's `build.gradle.kts`

**When you update a dependency** (e.g. Koin 4.2.1 → 4.3.0): change the version in `libs.versions.toml`
and every app picks it up.

### 3a. Toolchain Versions Shared Across Repositories

Six versions are not just "this repository's versions" — they are the versions
every repository in the workspace must agree on, because a composite build
compiles the shared modules and the consumer's app modules together:

| Property | Meaning |
|---|---|
| `kmp.agp` | Android Gradle Plugin |
| `kmp.kotlin` | Kotlin compiler |
| `kmp.composeMultiplatform` | Compose Multiplatform |
| `kmp.android.compileSdk` | Android compile SDK |
| `kmp.android.minSdk` | Android minimum SDK |
| `kmp.android.targetSdk` | Android target SDK |

They live in `gradle.properties` because that file is plain text a consumer can
read from another directory. A version catalog's type-safe accessors (`libs.*`)
are scoped to a single build and cannot cross the composite-build boundary, so
a consumer cannot read this repository's catalog.

This repository's own `gradle/libs.versions.toml` states the same six values,
because a TOML catalog cannot interpolate a Gradle property. The build **fails**
if the two disagree, so a version bump that misses one of them is caught
immediately instead of surfacing later as a confusing plugin error in a
consumer. To change a version, update both `gradle.properties` and
`gradle/libs.versions.toml`.

See [`docs/PRIVATE_APPS.md`](docs/PRIVATE_APPS.md) for the consumer-side view.

### 4. Apps Are Thin Shells + Feature Modules

Each app's `shared/` module follows feature-oriented packaging:

```
app-<name>/shared/src/commonMain/kotlin/com/<app>/
├── App.kt                -- root composable
├── Platform.kt           -- expect declarations
├── di/                   -- Koin modules
├── theme/                -- app-specific theme overrides
├── navigation/           -- NavGraph (if needed)
├── domain/               -- domain models, repository interfaces
├── data/                 -- repository implementations (SQLDelight, etc.)
└── features/
    ├── home/             -- one directory per feature
    ├── recording/
    ├── settings/
    └── ...
```

The `androidApp/` module is a thin shell: `MainActivity` + `Application` class + Android-specific
services. The `iosApp/` is an Xcode project hosting Compose via `ComposeUIViewController`.

## Adding a New App

Use the scaffold script:

```bash
python3 scripts/scaffold-app.py <name> [--package com.example]
```

This copies `template/`, renames namespace and framework `baseName`, and registers
the app in `settings.gradle.kts`.

### Manual steps (if not using the script)

The scaffold script automates these:

1. Copy `template/` → `app-<name>/`
2. Replace `com.kmp.template.shared` with `com.<app>.shared` in `shared/build.gradle.kts`
3. Replace `TemplateShared` with `<Name>Shared` for the iOS framework `baseName`
4. Replace `com.kmp.template` with `com.<app>` in `androidApp/build.gradle.kts`
5. Register `include(":app-<name>:shared")` and `include(":app-<name>:androidApp")` in `settings.gradle.kts`

### After scaffolding

Add core dependencies and features in the generated `shared/build.gradle.kts`:

```kotlin
commonMain.dependencies {
    api(projects.core.platform)
    api(projects.core.database)
    api(projects.core.di)
    api(projects.core.uiTheme)
    api(projects.core.dataPreferences)
    // ... add what you need
}
```

Build:

```bash
./gradlew :app-<name>:androidApp:assembleDebug
```

## Cross-Cutting Changes (One Fix for All Apps)

| Change | Where to edit |
|--------|--------------|
| Compose version | `gradle/libs.versions.toml` → `composeMultiplatform` |
| Kotlin version | `gradle/libs.versions.toml` → `kotlin` |
| AGP version | `gradle/libs.versions.toml` → `agp` |
| SQLDelight version | `gradle/libs.versions.toml` → `sqldelight` |
| Koin version | `gradle/libs.versions.toml` → `koin` |
| Android compileSdk/minSdk/targetSdk | `gradle/libs.versions.toml` → `android-*` (update per-app `compileSdk`/`minSdk` references in each `shared/build.gradle.kts` too) |
| iOS target config | `build-logic/.../KmpSharedConventionPlugin.kt` |
| Common Compose/Android plugins | `build-logic/.../KmpSharedConventionPlugin.kt` |
| Gradle version | `gradle/wrapper/gradle-wrapper.properties` |

**Rule of thumb**: If a setting is the same across all apps, push it into `build-logic/`. If it's a
version, put it in `libs.versions.toml`. If it varies per app, keep it in the app's `build.gradle.kts`.

## Patterns That Scale

### Dependency Direction

```
apps (app-*/shared) → core/*, engines/*
core/* → nothing (pure KMP libraries)
engines/* → core/* only (if needed)
```

Apps never import from other apps. Core modules never depend on apps.

### Fine-Grained Core Modules

Core modules are small and focused: `platform`, `permissions`, `data-preferences`, `ui-theme`, `model-store`,
`support-link`. Apps only
pull in what they need. If a core module grows too large, split it.

### The Game Engine

`engines/game-engine` is the shared 2D engine. Games themselves live in their
own repository (or in the private one) and consume the engine; the
reusable logic lives here.

The engine is split the same way as the model store — the protocol is
platform-independent, the mechanisms are not:

| Piece | Where | What it does |
|---|---|---|
| `Vec2` | `commonMain` | The arithmetic of the engine: positions, velocities, directions. |
| `World` | `commonMain` | Entities and their components. Components are held in typed stores, so no reflection is needed. |
| `System` | `commonMain` | A piece of behaviour: reads components, writes components. |
| `GameLoop` | `commonMain` | Runs the systems at a fixed timestep, and reports how far to interpolate when drawing. |
| `InputState` | `commonMain` | A snapshot of what the player is doing. The same shape for a keyboard, a controller or a touch screen. |
| `Sprite`, `SpriteAtlas` | `commonMain` | Where a sprite is in a sheet, and the sheet's frames. |
| `TextureLoader` | `commonMain` | The seam to the platform: how a texture is actually loaded. |
| `Renderer` | `commonMain` | The seam to the platform: what gets drawn. |
| `Scene`, `SceneManager` | `commonMain` | Named states — the title screen, the level, game over. |

**The simulation advances in fixed steps, however long a frame took.** A
system that moves something by `speed * dt` produces a different result if
`dt` is whatever the last frame happened to take: a phone that drops a frame
would move everything further that frame, and the game would behave
differently depending on how busy the device is. With a fixed step, the
same inputs produce the same result everywhere.

Drawing is not stepped. The renderer is given an interpolation factor and
draws the state between two steps, so a game running at 60 steps a second
on a 120 Hz screen does not judder.

The engine's iOS targets are left out for now: nothing consumes the engine
there yet, and a target with no consumer is a target that quietly stops
compiling. The engine's own code never mentions a platform, so adding them
is a matter of adding the targets and writing a renderer.

`app-game-demo` is the demo: a small game that uses the engine and runs on
Android. Its sprite sheet is generated by `scripts/draw-game-demo-sprites.py`,
so the exact pixel dimensions are known without opening an image editor.

### The Model Store

`core/model-store` owns model files: downloading them, verifying them, keeping
them, and reclaiming space.

The module is split so that the interesting part is testable without a
network:

| Piece | Where | What it does |
|---|---|---|
| `ModelManifest` | `commonMain` | What a model is: its id, version, URL, size, and SHA-256. |
| `ModelStore` | `commonMain` | The interface an app talks to. |
| `DefaultModelStore` | `commonMain` | The download protocol: resuming, verification, LRU eviction. |
| `Transport` | `commonMain` | How bytes are fetched. An interface, so the protocol can be tested without a network. |
| `ModelFileSystem` | `commonMain` | Where files live. An interface, for the same reason. |
| `ModelRegistry` | `commonMain` | Which models are cached and when they were last used. |
| `AndroidModelFileSystem` | `androidMain` | Files under the app's private directory; free space via `StatFs`. |
| `HttpTransport` | `androidMain` | Ranged GETs via `HttpURLConnection`. |
| `IosModelFileSystem` | `iosMain` | Files under Documents; hashing via CommonCrypto. |
| `IosTransport` | `iosMain` | Ranged GETs via `NSURLSession`. |

A download is verified before it is published. The file is written under a
partial name, hashed, and only then moved into place, so a corrupt or
truncated file is never mistaken for a complete one. An interrupted download
leaves its partial file behind, and the next attempt resumes from it.

The Whisper models are served from Hugging Face and need no account or
token. Their sizes and checksums are in `WhisperModels`, taken from the
Hugging Face API, where the `lfs.oid` field is the file's SHA-256.

### The Support Link

Every app offers the user a way to support development. The link is the
same everywhere, so it lives in one place:

| Piece | Where | What it does |
|---|---|---|
| `openUrl` | `core/platform` | Opens a URL in the browser. Android `ACTION_VIEW`, iOS `UIApplication`. |
| `isWebUrl` | `core/platform` | The rule for what may be opened: `http` and `https` only. |
| `SupportDevCard` | `core/ui-theme` | The card, in the shared Neo style. |
| `SupportLink` | `core/support-link` | The URL and the wording, in one place. |
| `SupportLinkCard` | `core/support-link` | The card an app puts on its settings screen. |

The URL is the `kmp.supportUrl` Gradle property rather than a constant in
the source. It is written into a generated Kotlin file at build time, so
the payment provider can be changed without touching code — a new build
is not needed to move from one provider to another. Set it in
`local.properties` to override the default for a local build.

The link is a courtesy. It is never a modal, it never interrupts what the
user is doing, and no feature is ever blocked behind a donation.

### expect/actual per Platform Concern

Platform-specific implementations use the `expect`/`actual` pattern:
- `core:platform`: `currentTimeMillis()`, `getPlatform()`, `Clock`, `Dispatcher`, `KoinInit`, `openUrl()`
- `core:permissions`: Record-audio permission composable
- `core:data-preferences`: typed preferences over `multiplatform-settings`

### Shared Code Cannot Use JVM APIs

`commonMain` code compiles for both Android and iOS, so it may not reference
`java.*` or `android.*`. Two things follow from that:

- **Logging** goes through `core:platform`'s `Log` facade, not
  `android.util.Log`. The Android implementation swallows failures so the
  stubbed `Log` in local unit tests cannot break a test run.
- **Formatting** uses string interpolation rather than `String.format`, and
  `kotlin.math` rather than `java.lang.Math`.

The iOS compilation is covered by CI (`compileKotlinIosArm64` and
`compileKotlinIosSimulatorArm64` for every shared module). A module that
cannot compile for iOS should not advertise the target — see the
`enableIosTargets` option on the `kmp.shared.convention` plugin, which the
Android-only `app-grep` uses.

### Dependency Version Alignment

`compose.material3` pulls in a newer `kotlinx-datetime` than the version
declared in the catalog, so Gradle upgrades it. kotlinx-datetime 0.7 removed
`kotlinx.datetime.Clock`; the stdlib's `kotlin.time.Clock` replaces it and is
version-independent. Keep the catalog on 0.7.1 and use `kotlin.time.Clock`.

### Shared Module Coordinates

Core modules are published under explicit coordinates so private repositories can
depend on them across a composite-build boundary:

| Module | Coordinate |
|---|---|
| `core/platform` | `com.kmp.core:platform` |
| `core/permissions` | `com.kmp.core:permissions` |
| `core/data-preferences` | `com.kmp.core:data-preferences` |
| `core/ui-theme` | `com.kmp.core:ui-theme` |
| `core/model-store` | `com.kmp.core:model-store` |
| `core/support-link` | `com.kmp.core:support-link` |
| `engines/audio-engine` | `com.kmp.engine:audio-engine` |
| `engines/game-engine` | `com.kmp.engine:game-engine` |

These are assigned in `settings.gradle.kts` via `gradle.beforeProject`, because
Gradle resolves group/name/version while evaluating settings.

> **Caution:** do not assign a group to *all* projects. Compose Multiplatform derives
> its generated-resources package from the project group as well as the root project
> name, so a blanket group assignment would rewrite packages like
> `kmp.app_emom.shared.generated.resources` into
> `com.kmp.app_emom.shared.generated.resources` and break every `CoreIcons` import.
> Only the shared modules get a group; app modules keep the default.

### Each App Owns Its Database

Each app declares its own SQLDelight database with its own schema. No shared databases. This keeps
apps decoupled and makes it safe to change schema in one app without affecting others.

### AGENTS.md per App

Each app has its own `AGENTS.md` (and/or `CONTEXT.md`) that documents:
- How to build/test/run
- App-specific jargon and domain language
- Key architectural decisions

This is how agents know what to do when working on a specific app. Keep them updated.

## CI / Automation Opportunities

Current state: no CI pipelines defined. As the repo grows, consider:

1. **Selective builds**: Build only changed apps and their dependencies
   ```bash
   ./gradlew :app-<changed>:androidApp:assembleDebug
   ```

2. **Matrix CI**: Run each app's tests in parallel on separate CI runners

3. **Template validation**: Script that checks all `build.gradle.kts` files follow convention
   (e.g., all use `kmp.shared.convention`, all have correct structure)

4. **App health check**: A script that verifies every registered app in `settings.gradle.kts`
   has all required directories and build files

5. **Secret scanning**: Enable GitHub secret scanning and push protection. The
   `.gitignore` already excludes signing material and credential files, but
   scanning catches what the ignore rules miss.

## Testing

### Per-App Testing

```bash
./gradlew :app-<name>:shared:testAndroidHostTest   # Host-side tests
./gradlew :app-<name>:androidApp:assembleDebug       # Android build
```

### Shared Core Testing

```bash
./gradlew :core:<module>:testAndroidHostTest         # Host-side tests for a core module
```

Keep core modules tested in isolation. Each `core/*` module should have its own `commonTest`.

## Future Considerations

- **Gradle build cache** is already enabled in `gradle.properties` — it reduces rebuild time.
- **Configuration cache** is enabled — speeds up subsequent Gradle invocations.
- **Composite builds**: `build-logic` is already consumed via `includeBuild`. If it grows complex,
  extract it into a separate repo with published artifacts.
- **Gradle's `--rerun-tasks`** to force a clean rebuild when things get weird.
- **Publishing shared modules**: if the private repos grow beyond a couple, consider publishing
  `com.kmp.core:*` to a Maven repository so consumers can pin versions instead of tracking a checkout.
