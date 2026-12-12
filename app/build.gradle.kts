plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.saklaz.konumwifi"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.saklaz.konumwifi"
        minSdk = 26
        // ÖNEMLİ: targetSdk 28'de kalmalı. Android 10+ cihazlarda, hedefi 29 ve üstü olan
        // uygulamalar Wi-Fi'yi kendisi açıp kapatamıyor (WifiManager.setWifiEnabled çalışmıyor).
        // Uygulama Play Store'a değil, doğrudan telefona kurulduğu için bu mümkün.
        targetSdk = 28
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        // Depodaki sabit anahtar: her derlemede aynı imza olsun ki yeni sürüm
        // eskisinin üzerine kurulabilsin (kaldırmadan güncelleme).
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    lint {
        // targetSdk bilerek eski tutuluyor
        disable += setOf("ExpiredTargetSdkVersion", "OldTargetApi")
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
