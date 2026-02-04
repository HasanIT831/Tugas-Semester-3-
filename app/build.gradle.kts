plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose") // Wajib untuk Kotlin 2.0+
    id("com.google.gms.google-services")      // Firebase
}

android {
    namespace = "com.example.ursaevent"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.ursaevent"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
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
    }
}

dependencies {

    // ======================================
    // 🔥 Firebase (menggunakan Firebase BoM)
    // ======================================
    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
    implementation("com.google.firebase:firebase-analytics-ktx")
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")

    // ======================================
    // 🎨 Jetpack Compose
    // ======================================
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.2")

    // ✅ Material
    implementation("androidx.compose.material3:material3:1.3.0")
    implementation("com.google.android.material:material:1.12.0")

    // 🔹 Ikon Material
    implementation("androidx.compose.material:material-icons-extended:1.7.3")

    // ======================================
    // ⚙️ AndroidX Core & Lifecycle
    // ======================================
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")

    // ======================================
    // 🔧 Google Play Services (Google Sign-In)
    // ======================================
    // Untuk GoogleSignIn, WAJIB pakai ini:
    implementation("com.google.android.gms:play-services-auth:21.2.0")

    // Opsional: base Google Play Services (boleh dihapus kalau tidak perlu)
    implementation("com.google.android.gms:play-services-base:18.5.0")

    // ======================================
    // 🖼️ Coil (Image Loader for Compose)
    // ======================================
    implementation("io.coil-kt:coil-compose:2.7.0")

    // ======================================
    // 🧪 Debug & Preview Tools
    // ======================================
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    //OCR ML Kit
    implementation("com.google.mlkit:text-recognition:16.0.0")
}
