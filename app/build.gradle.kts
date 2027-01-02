plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.awd.wristroute"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.awd.wristroute"
        minSdk = 26
        targetSdk = 35
        versionCode = 4
        versionName = "1.0.3"

        vectorDrawables {
            useSupportLibrary = true
        }

        // SHA-256 signing fingerprint of the watch app
        // (com.awd.wristroute.watch) for Wear Engine setPeerFingerPrint.
        // Empty default = not configured; the HarmonyOS transport then
        // degrades honestly. Fill via -PwearPeerFingerprint=AA:BB:... or
        // gradle.properties once the watch signing certificate exists.
        // Never commit a guessed value.
        val wearPeerFingerprint =
            (project.findProperty("wearPeerFingerprint") as String?).orEmpty()
        buildConfigField(
            "String",
            "WEAR_PEER_FINGERPRINT",
            "\"$wearPeerFingerprint\""
        )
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    implementation("com.google.android.gms:play-services-wearable:18.2.0")

    // Huawei Wear Engine SDK — DISABLED until the Wear Engine application
    // is approved and the current SDK version/repository are verified
    // against official docs (only the older codelab coordinate
    // com.huawei.hms:wearengine:5.0.0.300 is confirmed). The transport
    // binds reflectively (ReflectiveWearEngineTransport), so enabling the
    // dependency is the only change needed here. Do not guess a version.
    // implementation("com.huawei.hms:wearengine:<verified-version>")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
