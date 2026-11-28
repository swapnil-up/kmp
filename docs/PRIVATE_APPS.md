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
| `engines/audio-engine` | `com.kmp.engine:audio-engine` |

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
