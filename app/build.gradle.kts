import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.wifikey.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.wifikey.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 5
        versionName = "2.2.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        compose = true
        buildConfig = true
    }
}

// Sign release with the operator's keystore (ibr4him.jks) when provided via env
// (CI secrets: KEYSTORE_BASE64 + KEYSTORE_PASSWORD + KEY_ALIAS + KEY_PASSWORD).
// Falls back to the debug keystore otherwise, so builds never break.
val jksB64 = System.getenv("KEYSTORE_BASE64")
val jksPass = System.getenv("KEYSTORE_PASSWORD")
val jksAlias = System.getenv("KEY_ALIAS")
val jksKeyPass = System.getenv("KEY_PASSWORD")
if (!jksB64.isNullOrBlank() && !jksPass.isNullOrBlank() && !jksAlias.isNullOrBlank()) {
    android.signingConfigs.create("releaseJks") {
        val ks = rootProject.file(".release.jks")
        if (!ks.exists()) ks.writeBytes(Base64.getDecoder().decode(jksB64.trim()))
        storeFile = ks
        storePassword = jksPass
        keyAlias = jksAlias
        keyPassword = jksKeyPass ?: jksPass
    }
    android.buildTypes.getByName("release").signingConfig = android.signingConfigs.getByName("releaseJks")
} else {
    android.buildTypes.getByName("release").signingConfig = android.signingConfigs.getByName("debug")
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
