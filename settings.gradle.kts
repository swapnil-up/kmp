rootProject.name = "kmp"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

// ---------------------------------------------------------------------------
// Canonical toolchain versions
//
// `gradle.properties` holds the versions that every repository in the
// workspace must agree on: the Kotlin compiler, the Android Gradle Plugin,
// Compose Multiplatform, and the Android SDK levels.
//
// A consumer repository (consumed as a composite build) reads these from this
// file rather than keeping its own copy, because a version catalog's
// type-safe accessors (`libs.*`) are scoped to a single build and cannot
// cross the composite-build boundary.
//
// This repository's own `gradle/libs.versions.toml` also states these
// versions, because a TOML catalog cannot interpolate a Gradle property. The
// check below fails the build if the two disagree, so there is never a silent
// drift — changing a version means changing it in both places, and the build
// tells you if you forget.
//
// To change a version: update `gradle.properties` and the matching entry in
// `gradle/libs.versions.toml`.
// ---------------------------------------------------------------------------
val canonicalVersions = mapOf(
    "kmp.agp" to "agp",
    "kmp.kotlin" to "kotlin",
    "kmp.composeMultiplatform" to "composeMultiplatform",
    "kmp.android.compileSdk" to "android-compileSdk",
    "kmp.android.minSdk" to "android-minSdk",
    "kmp.android.targetSdk" to "android-targetSdk",
)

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

// The convention plugin is its own included build so it can be compiled
// separately from the rest of the build and reused by consumer repositories.
//
// When this repository is consumed as a composite build (see
// docs/PRIVATE_APPS.md), the nested `includeBuild("build-logic")` is picked up
// automatically and a consumer that applies `id("kmp.shared.convention")`
// resolves against this local source rather than a published artifact. That
// is what keeps the consumer repositories free of a duplicated copy.
includeBuild("build-logic") {
    name = "build-logic"
}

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
include(":app-game-demo:shared")
include(":app-game-demo:androidApp")

include(":core:platform")
include(":core:permissions")
include(":core:data-preferences")
include(":core:ui-theme")
include(":core:model-store")
include(":core:support-link")

include(":engines:audio-engine")
include(":engines:game-engine")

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
    ":core:model-store",
    ":core:support-link",
)

gradle.beforeProject {
    version = "0.1.0"

    when {
        path in sharedCoreModules -> group = "com.kmp.core"
        path == ":engines:audio-engine" -> group = "com.kmp.engine"
        path == ":engines:game-engine" -> group = "com.kmp.engine"
        // Everything else keeps the default group so Compose resource packages
        // stay rooted at the project name (e.g. `kmp.app_emom.shared...`).
    }
}

// The catalog's own values, read from the TOML file directly.
//
// The `VersionCatalogsExtension` is not registered during settings evaluation,
// and the type-safe `libs.*` accessors do not exist in a settings script, so
// the file is parsed as text. The format is a flat `key = "value"` under
// `[versions]`, which is a handful of lines to read and has no dependency on
// Gradle's catalog API.
val catalogVersionStrings: Map<String, String> = run {
    val catalogFile = rootDir.resolve("gradle/libs.versions.toml")
    val versions = LinkedHashMap<String, String>()
    if (catalogFile.exists()) {
        var inVersions = false
        catalogFile.readLines().forEach { rawLine ->
            val line = rawLine.substringBefore('#').trim()
            when {
                line.startsWith("[") -> inVersions = line == "[versions]"
                inVersions && line.contains('=') -> {
                    val key = line.substringBefore('=').trim()
                    val value = line.substringAfter('=').trim().trim('"').trim('\'')
                    versions[key] = value
                }
            }
        }
    }
    versions
}

// Verify that the version catalog agrees with the canonical versions in
// `gradle.properties`.
//
// The catalog cannot read a Gradle property, so the two files state the same
// values. This check turns a silent divergence into a build failure with a
// message that says exactly what to fix. Consumer repositories read only
// `gradle.properties`, so a mismatch here would mean this build uses one
// version while consumers use another.
gradle.projectsLoaded {
    val properties = java.util.Properties().apply {
        val file = rootDir.resolve("gradle.properties")
        if (file.exists()) {
            file.inputStream().use { load(it) }
        }
    }

    val mismatches = canonicalVersions.mapNotNull { (propertyKey, catalogKey) ->
        val fromProperties = properties.getProperty(propertyKey)
        val fromCatalog = catalogVersionStrings[catalogKey]

        if (fromProperties != null && fromCatalog != null && fromProperties != fromCatalog) {
            "$propertyKey (gradle.properties) = '$fromProperties' but " +
                "'$catalogKey' (gradle/libs.versions.toml) = '$fromCatalog'"
        } else {
            null
        }
    }

    if (mismatches.isNotEmpty()) {
        throw GradleException(
            """
            The canonical versions in `gradle.properties` do not match `gradle/libs.versions.toml`:

            ${mismatches.joinToString("\n") { "  - $it" }}

            Consumer repositories read these versions from `gradle.properties` through the
            composite build, so the two files have to agree. Update both to the same value.
            """.trimIndent()
        )
    }
}
