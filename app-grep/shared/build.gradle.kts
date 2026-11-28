import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("kmp.shared.convention")
    alias(libs.plugins.sqldelight)
}

// Grep is an Android-only app. Its search providers read the Android contacts
// table and the package manager, and its actions dispatch Android intents and
// use the Android clipboard. There is no iOS implementation of those, and no
// iOS host app.
//
// The iOS targets are disabled rather than left half-implemented: a module
// that cannot compile for iOS should not advertise the target.
kmpConventionExtension {
    enableIosTargets.set(false)
}

kotlin {
    androidLibrary {
        namespace = "com.kmp.grep.shared"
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
            implementation(libs.koin.android)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            api(projects.core.platform)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
