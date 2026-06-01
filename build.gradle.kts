// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.google.gms.google.services) apply false
    id("org.jetbrains.kotlin.android") version "2.1.20" apply false
}

buildscript {
    dependencies {
        // Firebase Crashlytics plugin
        classpath("com.google.firebase:firebase-crashlytics-gradle:2.9.9")
        classpath ("com.google.gms:google-services:4.3.15")
    }
}

