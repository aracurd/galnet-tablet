plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Without a keystore the release APK is built unsigned.
val keystore: String? = System.getenv("KEYSTORE_FILE")

android {
    namespace = "com.galnet.tablet"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.galnet.tablet"
        minSdk = 23
        targetSdk = 34
        versionCode = (findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = findProperty("versionName") as String? ?: "1.0"
    }
    signingConfigs {
        if (keystore != null) create("release") {
            storeFile = file(keystore)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = "release"
            keyPassword = System.getenv("KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release { signingConfig = signingConfigs.findByName("release") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies { testImplementation("junit:junit:4.13.2") }
