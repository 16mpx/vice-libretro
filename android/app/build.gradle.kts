import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val abis = (findProperty("abis") as String? ?: "arm64-v8a").split(",")

android {
    namespace = "dev.c64hobby.emulator"
    compileSdk = 36
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "dev.c64hobby.emulator"
        minSdk = 30
        targetSdk = 36
        versionCode = 2
        versionName = "0.2"
        ndk { abiFilters += abis }
    }
    externalNativeBuild { ndkBuild { path = file("src/main/cpp/Android.mk") } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
