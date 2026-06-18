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

include(":app-emom:shared")
include(":app-emom:androidApp")
include(":app-localscribe:shared")
include(":app-localscribe:androidApp")
include(":app-soundsentinel:shared")
include(":app-soundsentinel:androidApp")
include(":app-wirepro:shared")
include(":app-wirepro:androidApp")
include(":app-StrideZen:shared")
include(":app-StrideZen:androidApp")

include(":core:platform")
include(":core:database")
include(":core:ui")
include(":core:permissions")
include(":core:di")
include(":core:data")
include(":core:data-preferences")
include(":core:ui-theme")

include(":engines:audio-engine")
