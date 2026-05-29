# The "Zero-Cost" KMP Tech Stack

To build a standalone app that you can set, forget, and let run entirely on the user's hardware, these are the core, industry-standard KMP libraries to utilize:

## 1. Database: SQLDelight or Room

Forget Firebase or external databases. You want a robust, local SQLite database architecture.

- **SQLDelight**: Generates type-safe Kotlin APIs from your raw SQL queries. It's incredibly fast and deeply integrated into the KMP ecosystem.
- **Room (KMP)**: If you prefer Android's official Jetpack suite, Room fully supports KMP.

## 2. UI: Compose Multiplatform

Instead of writing separate layouts for Android and iOS, JetBrains' Compose Multiplatform lets you share your declarative UI across platforms seamlessly. It compiles down to native canvas drawing, so the performance is blazing fast.

## 3. Key-Value Storage: Multiplatform Settings

For simple configurations, user preferences, toggle buttons, or simple state tracking, use Multiplatform Settings. It maps directly to Android's SharedPreferences and iOS's NSUserDefaults under the hood without you needing to write platform-specific code.

---

## 🚀 Speedrunning Your First KMP Project

Don't waste hours trying to manually configure complex multiplatform Gradle files from scratch. JetBrains provides a dedicated tool that outputs a perfectly structured, build-ready starter template.

1. Go to the official web tool: [kmp.jetbrains.com](https://kmp.jetbrains.com)
2. Configure your project:
   - Give it a package ID (e.g., `com.yourname.proudutility`)
   - Select **Android** and **iOS** as your target platforms
   - Toggle **Share UI (Compose Multiplatform)** to keep your layout code unified
3. Click **Download**, unzip the file, and open it directly in Android Studio.

### The Project Layout You'll See

```
├── composeApp/            <-- Where 99% of your code lives (Shared UI + Common Logic)
│   ├── src/
│   │   ├── commonMain/    <-- Shared Kotlin code & Compose layouts
│   │   ├── androidMain/   <-- Android-specific native tweaks (if needed)
│   │   └── iosMain/       <-- iOS-specific native tweaks (if needed)
└── iosApp/                <-- The native Xcode wrapper shell for iOS execution
```

---

## 🧠 A Perfect First Project Idea: "The Strict Flow Timer"

Since you want something easy but satisfying, consider building a custom local interval/cadence productivity timer.

**The Core Logic:** A highly optimized timer system that maps discrete work blocks, rest windows, or physical cadence counts (like an interactive metronome/stopwatch).

**Why it's a great KMP starter:**
- It tests your ability to handle local state transitions cleanly in Kotlin (`commonMain`).
- It doesn't need networking, APIs, or data syncing.
- You can use basic local notifications to trigger sound or haptic feedback when a cycle finishes.
- It provides instant visual and functional satisfaction once deployed to your physical phone.
