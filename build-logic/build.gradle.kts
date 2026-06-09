plugins {
    `kotlin-dsl`
}

gradlePlugin {
    plugins {
        register("kmpSharedConvention") {
            id = "kmp.shared.convention"
            implementationClass = "com.kmp.convention.KmpSharedConventionPlugin"
        }
    }
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.0")
    implementation("com.android.tools.build:gradle:9.0.1")
    implementation("org.jetbrains.compose:org.jetbrains.compose.gradle.plugin:1.11.1")
}
