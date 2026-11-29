dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "build-logic"

// The plugin is consumed by other repositories through the public `kmp`
// composite build. Gradle substitutes included-build dependencies by
// group:name:version, so the coordinates have to be stable and explicit —
// otherwise the consumer falls back to resolving the plugin from a
// repository and gets a version that does not match the local source.
//
// The group is `com.kmp.buildlogic` and the name is `kmp-shared-convention`.
// Applying the plugin by ID (`id("kmp.shared.convention")`) works regardless
// of these coordinates; the coordinates exist so a consumer that declares
// `implementation("com.kmp.buildlogic:kmp-shared-convention:<version>")`
// is substituted with the local project instead of downloaded.
gradle.beforeProject {
    group = "com.kmp.buildlogic"
    version = "0.1.0"
}
