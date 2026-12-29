plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.awd.wristroute.wear"
    compileSdk = 35

    defaultConfig {
        // Same applicationId & signing key as :app so Wearable Data Layer P2P connects automatically
        applicationId = "com.awd.wristroute"
        minSdk = 30
        targetSdk = 35
        versionCode = 2
        versionName = "1.0.1"
    }

    signingConfigs {
        val ksPath = System.getenv("ANDROID_KEYSTORE_PATH")
            ?: (project.findProperty("releaseKeystorePath") as String?)
        val ksPassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            ?: (project.findProperty("releaseKeystorePassword") as String?)
        val kAlias = System.getenv("ANDROID_KEY_ALIAS")
            ?: (project.findProperty("releaseKeyAlias") as String?)
        val kPassword = System.getenv("ANDROID_KEY_PASSWORD")
            ?: (project.findProperty("releaseKeyPassword") as String?)
        if (!ksPath.isNullOrBlank() && file(ksPath).exists() &&
            !ksPassword.isNullOrBlank() && !kAlias.isNullOrBlank() && !kPassword.isNullOrBlank()
        ) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = ksPassword
                keyAlias = kAlias
                keyPassword = kPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.wear.compose:compose-material:1.4.0")
    implementation("androidx.wear.compose:compose-foundation:1.4.0")
    implementation("com.google.android.gms:play-services-wearable:18.2.0")
}
