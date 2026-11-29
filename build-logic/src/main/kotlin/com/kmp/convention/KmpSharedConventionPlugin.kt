package com.kmp.convention

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KmpSharedConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        target.pluginManager.apply("com.android.kotlin.multiplatform.library")
        target.pluginManager.apply("org.jetbrains.compose")
        target.pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

        // Modules that are Android-only opt out of the iOS targets. An app
        // whose providers, intents, and clipboard integration are all
        // platform-specific cannot implement the shared `expect` declarations,
        // and a module that cannot compile for iOS should not pretend to.
        //
        // Set `kmp.enableIosTargets=false` in the module's build script, or
        // pass -Pkmp.enableIosTargets=false on the command line.
        val enableIos = target.extensions
            .create("kmpConventionExtension", KmpConventionExtension::class.java)
            .enableIosTargets
            .orElse(target.providers.gradleProperty("kmp.enableIosTargets").map(String::toBoolean))
            .orElse(true)

        // The iOS targets are added after the module's build script has run.
        //
        // The module's build script says whether it wants them with
        //
        //     kmpConventionExtension { enableIosTargets.set(false) }
        //
        // which happens while the script is being evaluated. Reading the
        // setting any earlier — during `apply`, say — would see the default
        // rather than what the module asked for, and every module would end
        // up with iOS targets whether it wanted them or not.
        //
        // Adding a target is only allowed before the Kotlin extension is
        // finalised, which is why this is done in `afterEvaluate` rather than
        // on a task or at configuration time.
        target.afterEvaluate {
            target.extensions.configure<KotlinMultiplatformExtension> {
                if (enableIos.get()) {
                    iosArm64()
                    iosSimulatorArm64()
                }
            }
        }
    }
}

/** Options for the `kmp.shared.convention` plugin. */
abstract class KmpConventionExtension {
    /** Whether to configure the `iosArm64` and `iosSimulatorArm64` targets. */
    abstract val enableIosTargets: Property<Boolean>
}
