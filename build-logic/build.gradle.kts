plugins {
    id("org.jetbrains.kotlin.jvm") version "2.3.21" apply false
}

tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}
