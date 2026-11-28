# Building

## Prerequisites

- **JDK 17+** (Gradle 8.x enforces this). If your default JDK is older:

  ```bash
  export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
  ```

- Android SDK with API 36 for Android builds
- Xcode for iOS builds (macOS only)

## Clone

```bash
git clone https://github.com/swapnil-up/kmp.git
cd kmp
```

## Build an app

```bash
./gradlew :app-emom:androidApp:assembleDebug
./gradlew :app-localscribe:androidApp:assembleDebug
./gradlew :app-soundsentinel:androidApp:assembleDebug
./gradlew :app-StrideZen:androidApp:assembleDebug
./gradlew :app-grep:androidApp:assembleDebug
```

## Test

```bash
./gradlew :app-emom:shared:testAndroidHostTest
./gradlew :app-soundsentinel:shared:testAndroidHostTest
./gradlew :core:platform:testAndroidHostTest
```

## Release signing

Release signing is **optional** and driven entirely by local files that are
gitignored. Without them, `assembleRelease` still succeeds and produces an
unsigned APK — useful for CI and for contributors who only want to check that
release builds compile.

To produce a signed release build:

1. Generate a keystore:

   ```bash
   keytool -genkey -v -keystore release.keystore \
     -alias incremental_emom -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Copy the example properties file and fill it in:

   ```bash
   cp app-emom/androidApp/keystore.properties.example \
      app-emom/androidApp/keystore.properties
   ```

   ```properties
   storeFile=release.keystore
   storePassword=...
   keyAlias=incremental_emom
   keyPassword=...
   ```

3. Build:

   ```bash
   ./gradlew :app-emom:androidApp:assembleRelease
   ```

### Keeping your signing key safe

`release.keystore` and `keystore.properties` are both in `.gitignore`. **Back up
the keystore somewhere you control** (password manager, encrypted cloud drive).
Losing it means you cannot update the published app unless you request an upload
key reset through the Play Console.

For stronger separation, use Play App Signing: the key in your repo is then only
an *upload* key, and Google holds the *app signing* key.

## Monetization identifiers

Advertising identifiers are **never** committed to this repository.

If you later add advertising to an app, inject the values at build time rather
than hardcoding them:

```kotlin
// app-<name>/androidApp/build.gradle.kts
val admobAppId = providers.gradleProperty("admobAppId")
    .getOrElse("ca-app-pub-3940256099942544~3347511713") // Google test app ID
```

Supply production values via `local.properties` (gitignored) or CI secrets:

```properties
# local.properties
admobAppId=ca-app-pub-xxxxxxxxxxxx~yyyyyyyyyy
```

The fallback above is Google's public **test** app ID. Using it guarantees that
an accidental release build serves test ads and does not pollute live metrics.

### Why this matters

Production ad unit IDs are tied to your AdMob account. If they are published in
source, anyone can build a variant that drives impressions to your account.
Insufficiently genuine traffic can trigger an invalid-traffic suspension, and
AdMob penalties are applied **account-wide** — one bad app can zero out revenue
for every app on the account.

## Private apps

Commercial apps that are not part of the open-source project live in a separate
private repository. See [`PRIVATE_APPS.md`](PRIVATE_APPS.md).
