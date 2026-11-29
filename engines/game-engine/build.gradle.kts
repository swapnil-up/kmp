import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
}

// The game engine is Android-only for now.
//
// The engine itself is pure Kotlin and has no platform dependencies at all,
// so it would compile for iOS as it stands. The iOS targets are left out
// anyway because nothing consumes the engine there yet, and a target with no
// consumer is a target that quietly stops compiling.
//
// When a game ships on iOS, the engine's iOS targets are added and the
// renderer is implemented against UIKit or Metal. The engine's own code does
// not change: it never mentions a platform.

kotlin {
    androidLibrary {
        namespace = "com.kmp.engine.game"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.platform)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
