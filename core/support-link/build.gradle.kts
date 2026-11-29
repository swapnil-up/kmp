import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "SupportLink"
            isStatic = true
        }
    }

    androidLibrary {
        namespace = "com.kmp.support"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        withHostTest { isIncludeAndroidResources = true }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.platform)
            api(projects.core.uiTheme)
            implementation(libs.compose.material3)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

// The support URL is a Gradle property rather than a constant in the source,
// so the payment provider can be changed without touching code.
//
// The value is written into a generated Kotlin file so that shared code can
// read it as a constant on every platform. A Gradle property cannot be read
// from `commonMain` directly, and a generated file keeps the value in the
// binary rather than making every app look it up at runtime.
val generateSupportLink by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/supportLink/kotlin")
    val supportUrl = providers.gradleProperty("kmp.supportUrl")
        .orElse("https://github.com/sponsors/swapnil-up")

    inputs.property("supportUrl", supportUrl)
    outputs.dir(outputDir)

    doLast {
        val target = outputDir.get().asFile.resolve("com/kmp/support/SupportLinkConfig.kt")
        target.parentFile.mkdirs()

        // The URL is written into a Kotlin string literal, so the
        // characters that would end the literal or start an escape have to
        // be escaped. A URL with a stray quote in it is unlikely, but a
        // build that fails with a confusing parse error in a generated
        // file is worse than a build that fails with a clear message.
        val escaped = supportUrl.get()
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("$", "\${'$'}")

        target.writeText(
            """
            package com.kmp.support

            /**
             * The link the "support development" card sends the user to.
             *
             * Generated from the `kmp.supportUrl` Gradle property. Do not
             * edit this file: change the property instead.
             */
            public const val SUPPORT_URL: String = "$escaped"
            """.trimIndent() + "\n",
        )
    }
}

kotlin.sourceSets.named("commonMain") {
    kotlin.srcDir(generateSupportLink)
}
