import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.xiebro.campushelper"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.xiebro.campushelper"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "2.0.1"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.core:core-ktx:1.19.0")

    implementation("top.yukonga.miuix.kmp:miuix-ui:0.9.5-rc04")
    implementation("top.yukonga.miuix.kmp:miuix-preference:0.9.5-rc04")
    implementation("top.yukonga.miuix.kmp:miuix-icons-symbol:0.9.5-rc04")
    implementation("top.yukonga.miuix.kmp:miuix-glass:0.9.5-rc04")

    implementation("androidx.camera:camera-core:1.6.2")
    implementation("androidx.camera:camera-camera2:1.6.2")
    implementation("androidx.camera:camera-lifecycle:1.6.2")
    implementation("androidx.camera:camera-view:1.6.2")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
}
