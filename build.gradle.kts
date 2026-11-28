plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.urlindir"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.urlindir"
        minSdk = 29            // Scoped Storage + MediaStore sade kalsın diye 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        // yt-dlp + python + ffmpeg yerel kütüphaneleri ABI başına gelir
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    buildFeatures { compose = true }

    // youtubedl-android için ZORUNLU: yerel kütüphaneler APK'dan çıkarılmalı
    packaging { jniLibs { useLegacyPackaging = true } }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // --- yt-dlp + FFmpeg (Android için paketlenmiş) ---
    // NOT: Sürümü Maven Central'da kontrol edip güncelleyin.
    val ytdlVersion = "0.17.2"
    implementation("io.github.junkfood02.youtubedl-android:library:$ytdlVersion")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:$ytdlVersion")

    // --- Compose ---
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")

    // --- Kapak görselleri ve uygulama içi oynatıcı ---
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")
}
