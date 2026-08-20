# KMP Monorepo — Agent Guide

## Before you start

Read `ARCHITECTURE.md` first — it explains the module layout, dependency rules, and cross-cutting
change patterns.

## Quick reference

- **Apps**: `app-*/shared/` (KMP lib) + `app-*/androidApp/` (Android shell) + `app-*/iosApp/`
- **Core**: `core/*` — shared KMP libraries (platform, database, di, theme, etc.)
- **Engines**: `engines/*` — standalone engines used by apps
- **Build plugin**: `build-logic/` — `kmp.shared.convention` handles boilerplate
- **Versions**: `gradle/libs.versions.toml` — single source of truth
- **Template**: `template/` — blueprint for new apps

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
| Update version | Edit `gradle/libs.versions.toml` |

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
