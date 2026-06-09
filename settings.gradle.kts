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

// Apps will be added as they are migrated:
// include(":app-emom:shared")
// include(":app-emom:androidApp")
// include(":app-localscribe:shared")
// include(":app-localscribe:androidApp")
// include(":app-soundsentinel:shared")
// include(":app-soundsentinel:androidApp")

// Core modules will be added as they are extracted:
// include(":core:ui-theme")
// include(":core:ui-components")
// include(":core:data-preferences")
