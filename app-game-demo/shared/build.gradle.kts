import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("kmp.shared.convention")
}

// The demo game is Android-only.
//
// The game itself is written in the engine's shared code, so it would
// compile for iOS as it stands. The iOS targets are switched off because
// there is no iOS host app for it, and a target with no host is a target
// that quietly stops compiling.
//
// When an iOS host is added, the targets are switched on and the same game
// code runs there.
kmpConventionExtension {
    enableIosTargets.set(false)
}

kotlin {
    androidLibrary {
        namespace = "com.kmp.gamedemo.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.kotlinx.coroutines.core)

            // The engine and the shared theme.
            api(projects.engines.gameEngine)
            api(projects.core.uiTheme)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
