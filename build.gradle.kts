// Only standard distribution builds resolve the Google Services Gradle plugin.
buildscript {
    if (gradle.startParameter.projectProperties["corefetchEdition"] != "foss") {
        repositories { google(); mavenCentral() }
        dependencies { classpath("com.google.gms:google-services:4.4.1") }
    }
}
// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    id("com.android.application") version "9.1.1" apply false
    id("com.android.library") version "9.1.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.10" apply false
}
tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}