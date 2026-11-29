plugins {
    `kotlin-dsl`
}

gradlePlugin {
    plugins {
        register("kmpSharedConvention") {
            id = "kmp.shared.convention"
            implementationClass = "com.kmp.convention.KmpSharedConventionPlugin"
            // The version is what makes this plugin substitutable when the
            // public repo is consumed as a composite build from another repo.
            // A composite build substitutes by group:name:version, so all
            // three must match for the substitution to happen.
            displayName = "KMP shared convention"
            description = "Shared configuration for Kotlin Multiplatform modules"
        }
    }
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.0")
    implementation("com.android.tools.build:gradle:9.0.1")
    implementation("org.jetbrains.compose:org.jetbrains.compose.gradle.plugin:1.11.1")
}
