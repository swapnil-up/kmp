# Private Apps

This repository contains the open-source KMP monorepo: shared modules, the
scaffolding template, and the apps that are published under the Apache License
2.0.

Some apps are **not** part of this repository because they carry commercial or
professional-liability value that should not be public. Those live in a
separate private repository that consumes this one as a dependency.

## Why a separate repository

A commercial app benefits from a clean separation:

- The open-source repo can be published without caveat — no mixed licensing, no
  "all rights reserved" folders that contradict the root `LICENSE`.
- The private app can depend on the public shared modules, so `core/*` fixes
  reach it immediately.
- The private app's source is never in the public git history, so it cannot be
  recovered by cloning, inspecting old commits, or scraping the object store.
- A separate repository is independently licensable, sellable, or private by
  default — no special tooling required.

## How the private repository connects to this one

The private repository consumes this repo as a **Gradle composite build**:

```kotlin
// kmp-private/settings.gradle.kts
includeBuild(file("../kmp")) {
    name = "kmp"
}
```

The shared modules are published under explicit coordinates so they can be
addressed across the build boundary:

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

and consumed like any other dependency:

```kotlin
dependencies {
    api("com.kmp.core:platform")
    api("com.kmp.core:permissions")
    api("com.kmp.core:data-preferences")
    api("com.kmp.core:ui-theme")
}
```

Gradle substitutes each coordinate with the corresponding local project, so a
single `./gradlew` invocation builds both repositories together and changes to
`core/*` are picked up without publishing an artifact.

> **Note on the Gradle root project name.** The root project of the private
> repository is intentionally still named `kmp`, not `kmp-private`. Compose
> Multiplatform derives its generated-resources package from the root project
> name plus the module path — for example
> `kmp.app_wirepro.shared.generated.resources`. Renaming the Gradle root would
> break every `import ...generated.resources.Res` in the app sources. The
> *repository* is named `kmp-private`; only the Gradle root stays aligned.

## The convention plugin comes along for free

This repository's `build-logic/` directory is itself an included build
(`includeBuild("build-logic")` in `settings.gradle.kts`). Gradle picks up
nested included builds, so when a consumer includes this repository, the
convention plugin resolves against **this** source:

```kotlin
// kmp-private/app-something/shared/build.gradle.kts
plugins {
    id("kmp.shared.convention")
}
```

The consumer repository therefore does **not** keep its own `build-logic/`
directory. A copy would drift from this one silently, and two included builds
publishing the same plugin ID contend with each other.

## Shared toolchain versions

The versions that both repositories must agree on — Kotlin, the Android Gradle
Plugin, Compose Multiplatform, and the Android SDK levels — live in this
repository's `gradle.properties`:

```properties
kmp.agp=9.0.1
kmp.kotlin=2.4.0
kmp.composeMultiplatform=1.11.1
kmp.android.compileSdk=36
kmp.android.minSdk=24
kmp.android.targetSdk=36
```

A consumer reads them from the included build rather than keeping its own
copy:

```kotlin
// kmp-private/settings.gradle.kts
pluginManagement {
    plugins {
        id("com.android.application") version versionOf("kmp.agp")
        id("org.jetbrains.compose") version versionOf("kmp.composeMultiplatform")
        // ...
    }
}

gradle.beforeProject {
    extensions.extraProperties.set(
        "kmp.android.compileSdk",
        sharedVersion("kmp.android.compileSdk"),
    )
}
```

`gradle.properties` is the carrier because it is plain text that survives
being read from another directory. A version catalog's type-safe accessors
(`libs.*`) are scoped to a single build and cannot cross the composite-build
boundary, so a consumer cannot read this repository's catalog.

This repository's own `gradle/libs.versions.toml` states the same six values,
because a TOML catalog cannot interpolate a Gradle property. The build
**fails** if the two disagree, so a version bump that misses one of them is
caught immediately rather than surfacing later as a confusing plugin error in
a consumer. To change a version, update both `gradle.properties` and
`gradle/libs.versions.toml`.

The consumer's own `gradle/libs.versions.toml` remains for the dependencies
only it uses — SQLDelight, Koin, navigation, and so on.

## Adding a new shared module

1. Create the module under `core/` or `engines/`.
2. Add it to `settings.gradle.kts` via `include(...)`.
3. Give it a coordinate in the `gradle.beforeProject` block so private repos can
   depend on it:

   ```kotlin
   val sharedCoreModules = setOf(
       ":core:platform",
       ":core:permissions",
       ":core:data-preferences",
       ":core:ui-theme",
       // ":core:your-new-module",
   )
   ```

4. Bump `version` if consumers pin a specific version.

## Adding a new app

```bash
python3 scripts/scaffold-app.py <name> [--package com.example]
```

Then register the new modules in `settings.gradle.kts`.

## What is *not* in this repository

- Release signing keys and `keystore.properties` — gitignored, and not required
  to build.
- Production advertising IDs — injected at build time. See
  [`docs/BUILDING.md`](docs/BUILDING.md).
- Commercial apps — see above.

## Trademark

App names, logos, store artwork, and store listings are not covered by the
Apache License 2.0. See [`TRADEMARKS.md`](TRADEMARKS.md).
