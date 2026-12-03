// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.com.android.application) apply false
    alias(libs.plugins.com.android.library) apply false
    alias(libs.plugins.org.jetbrains.kotlin.plugin.serialization) apply false
    alias(libs.plugins.org.jetbrains.kotlin.plugin.parcelize) apply false
    alias(libs.plugins.com.google.gms.google.services) apply false
    alias(libs.plugins.com.google.firebase.crashlytics) apply false
    alias(libs.plugins.com.google.firebase.firebase.pref) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.com.mikepenz.aboutlibraries) apply false
    alias(libs.plugins.com.google.dagger.hilt.android) apply false
    // Declared with Hilt in the same scope, otherwise the two plugins get different classloaders
    // and the Hilt plugin cannot find the KSP task classes (same as upstream).
    alias(libs.plugins.com.google.devtools.ksp) apply false
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}