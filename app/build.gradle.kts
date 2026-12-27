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
        versionName = "1.1"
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

    // Windows 11 Mica / Acrylic glass backdrop blur
    implementation("dev.chrisbanes.haze:haze:1.1.1")

    // EXIF metadata reading for photo timestamps and aspect ratio
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // Coil for smooth async image + video frame thumbnail loading
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil-video:2.7.0")

    // Media3 ExoPlayer for timeline & fullscreen video playback
    val media3Version = "1.5.0"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")

    // Room for local album & moment persistence
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // Google Sign-In & OAuth token access for BYO-15GB Google Drive shared albums
    implementation("com.google.android.gms:play-services-auth:21.2.0")

    // Lightweight pure-Java QR code generator for shared album invites
    implementation("com.google.zxing:core:3.5.3")
}
