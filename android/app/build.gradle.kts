import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val abis = (findProperty("abis") as String? ?: "arm64-v8a").split(",")

// VICE's own ROM for the C64DTV is too big to build into the core
val dtvRom = tasks.register<Copy>("dtvRom") {
    from("../../vice/data/C64DTV/dtvrom.bin")
    into(layout.buildDirectory.dir("dtvRom"))
}

android {
    namespace = "dev.c64hobby.emulator"
    compileSdk = 36
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "dev.c64hobby.emulator"
        minSdk = 30
        targetSdk = 36
        versionCode = 8
        versionName = "0.8"
        ndk { abiFilters += abis }
    }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("dtvRom"))
    externalNativeBuild { ndkBuild { path = file("src/main/cpp/Android.mk") } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

tasks.named("preBuild") { dependsOn(dtvRom) }

dependencies {
    implementation("org.apache.commons:commons-compress:1.27.1")
    implementation("org.tukaani:xz:1.10")
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
