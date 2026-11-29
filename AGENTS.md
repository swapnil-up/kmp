# KMP Monorepo — Agent Guide

## Before you start

Read `ARCHITECTURE.md` first — it explains the module layout, dependency rules, and cross-cutting
change patterns.

## Quick reference

- **Apps**: `app-*/shared/` (KMP lib) + `app-*/androidApp/` (Android shell) + `app-*/iosApp/`
- **Core**: `core/*` — shared KMP libraries (platform, permissions, data-preferences, ui-theme)
- **Engines**: `engines/*` — standalone engines used by apps
- **Build plugin**: `build-logic/` — `kmp.shared.convention` handles boilerplate.
  It is an included build, so consumer repos get it without copying it.
- **Versions**: `gradle/libs.versions.toml` — single source of truth for
  dependency versions. The six toolchain versions that consumer repos must
  agree on (Kotlin, AGP, Compose Multiplatform, SDK levels) also live in
  `gradle.properties`; the build fails if the two disagree.
- **Template**: `template/` — blueprint for new apps
- **Docs**: `docs/BUILDING.md`, `docs/PRIVATE_APPS.md`, `TRADEMARKS.md`

## Repository scope

This repo is the **public** half of the project. Commercial apps with
professional-liability value (currently WirePro) live in the separate private
`kmp-private` repository, which consumes this one as a Gradle composite build.

Do not add commercial app source back into this repo. If a shared module needs
to change for a private app, change it here — the private repo picks it up
automatically. See `docs/PRIVATE_APPS.md`.

## Secrets and signing

Never commit signing keys, credentials, or monetization identifiers.

- `release.keystore`, `*.jks`, `keystore.properties` — gitignored, must stay that way
- Production AdMob IDs — inject via `gradleProperty` with Google's public test
  IDs as the default. See `docs/BUILDING.md`.
- Release signing is optional: without `keystore.properties`, `assembleRelease`
  still succeeds and produces an unsigned APK.

## Adding a new app

```
python3 scripts/scaffold-app.py <name> [--package com.example]
```

Then add core dependencies and features in the generated `shared/build.gradle.kts`.

## Common tasks

| Task | Command |
|------|---------|
| Build app | `./gradlew :app-<name>:androidApp:assembleDebug` |
| Test app | `./gradlew :app-<name>:shared:check` |
| Test core module | `./gradlew :core:<module>:check` |
| Update a dependency version | Edit `gradle/libs.versions.toml` |
| Update a toolchain version | Edit `gradle.properties` **and** `gradle/libs.versions.toml` |

## Deploy to device

After every code change, build and push to the connected Android device:

```bash
./gradlew :app-<name>:androidApp:assembleDebug && \
adb install -r app-<name>/androidApp/build/outputs/apk/debug/androidApp-debug.apk && \
adb shell am start -n org.<namespace>/.MainActivity
```

- `adb install -r` replaces the existing install without prompting.
- Use the app's `namespace` from its `androidApp/build.gradle.kts` for the launch intent.
- Assume a device is always connected. If `adb devices` shows `unauthorized`, prompt the user
  to approve USB debugging on the phone, then retry the install.

## Per-app docs

Each app has its own `AGENTS.md` or `CONTEXT.md` with domain language and workflows. Check those
before making changes inside an app directory.
