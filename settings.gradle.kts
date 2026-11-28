rootProject.name = "kmp"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

includeBuild("build-logic")

include(":template:shared")
include(":template:androidApp")

include(":app-emom:shared")
include(":app-emom:androidApp")
include(":app-localscribe:shared")
include(":app-localscribe:androidApp")
include(":app-soundsentinel:shared")
include(":app-soundsentinel:androidApp")
include(":app-StrideZen:shared")
include(":app-StrideZen:androidApp")
include(":app-grep:shared")
include(":app-grep:androidApp")

include(":core:platform")
include(":core:permissions")
include(":core:data-preferences")
include(":core:ui-theme")

include(":engines:audio-engine")

// ---------------------------------------------------------------------------
// Published coordinates for the shared modules
//
// The private `kmp-private` repo consumes this build as a composite build and
// depends on `com.kmp.core:<module>`. Composite builds do not carry type-safe
// project accessors across the build boundary, so the modules are addressed by
// explicit group:name:version coordinates and substituted to the local
// projects by Gradle's automatic included-build substitution.
//
// Every module gets group `com.kmp.core` so the dependency coordinates read
// `com.kmp.core:platform`. The intermediate `core` container project
// (`:kmp:core`) is deliberately left with the default group so it cannot
// shadow the real modules during substitution.
//
// These coordinates are set here rather than in build.gradle.kts because
// Gradle's included-build substitution resolves group/name/version while
// evaluating settings.
//
// IMPORTANT: only the shared modules get a group. Compose Multiplatform derives
// its generated-resources package from the project group as well as the root
// project name, so assigning a group to the app modules would rewrite packages
// like `kmp.app_emom.shared.generated.resources` into
// `com.kmp.app_emom.shared.generated.resources` and break every CoreIcons
// import. The app modules must keep the default (empty) group.
// ---------------------------------------------------------------------------
val sharedCoreModules = setOf(
    ":core:platform",
    ":core:permissions",
    ":core:data-preferences",
    ":core:ui-theme",
)

gradle.beforeProject {
    version = "0.1.0"

    when {
        path in sharedCoreModules -> group = "com.kmp.core"
        path == ":engines:audio-engine" -> group = "com.kmp.engine"
        // Everything else keeps the default group so Compose resource packages
        // stay rooted at the project name (e.g. `kmp.app_emom.shared...`).
    }
}
