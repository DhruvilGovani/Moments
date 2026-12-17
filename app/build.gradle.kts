plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.moments.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.moments.app"
        minSdk = 26
        targetSdk = 35
        val ciCode = project.findProperty("versionCode")?.toString()?.toIntOrNull() ?: 1
        versionCode = ciCode
        versionName = "1.0.$ciCode"
    }

    signingConfigs {
        getByName("debug") {
            val ciKeystore = file("moments-debug.keystore")
            if (ciKeystore.exists()) {
                storeFile = ciKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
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
    val composeBom = platform("androidx.compose:compose-bom:2024.11.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Firebase (Firestore + Anonymous Auth) for serverless Shared Albums
    implementation(platform("com.google.firebase:firebase-bom:33.6.0"))
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    // OkHttp for fast Cloudinary image uploads
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Windows 11 Mica / Acrylic glass backdrop blur
    implementation("dev.chrisbanes.haze:haze:1.1.1")

    // EXIF metadata reading for photo timestamps and aspect ratio
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // Coil for smooth async image loading
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Room for local album & moment persistence
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}
