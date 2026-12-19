plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "nl.jelle.radiomuziek"
    compileSdk = 36

    defaultConfig {
        applicationId = "nl.jelle.radiomuziek"
        minSdk = 26
        targetSdk = 36
        versionCode = 76
        versionName = "7.4.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // Lokale testondertekening met de debug-keystore, zodat de release-build
        // over de bestaande installatie heen kan zonder eerst te de-installeren.
        create("localDebugKey") {
            storeFile = File(System.getProperty("user.home"), ".android/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }

        // Echte uploadsleutel voor publicatie. Alleen actief als het bestand
        // bestaat en de wachtwoorden via omgevingsvariabelen zijn gezet; nooit
        // in de repo. Zie PRODUCTIE.md.
        create("upload") {
            val uploadStore = File(System.getProperty("user.home"), ".radiomuziek/upload-keystore.jks")
            if (uploadStore.exists()) {
                storeFile = uploadStore
                storePassword = System.getenv("RADIOMUZIEK_STORE_PASSWORD")
                keyAlias = System.getenv("RADIOMUZIEK_KEY_ALIAS") ?: "upload"
                keyPassword = System.getenv("RADIOMUZIEK_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // R8 + resource shrinking: zonder dit werd alles meegelinkt (15 dex,
            // 42,9 MB classes.dex) en duurde de koude start ~1,8 s.
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (File(System.getProperty("user.home"), ".radiomuziek/upload-keystore.jks").exists()) {
                signingConfigs.getByName("upload")
            } else {
                signingConfigs.getByName("localDebugKey")
            }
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    implementation("androidx.media3:media3-common:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")

    implementation("androidx.media3:media3-cast:1.4.1")
    implementation("androidx.mediarouter:mediarouter:1.7.0")
    implementation("com.google.android.gms:play-services-cast-framework:21.5.0")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Real Android integration checks; JVM-only tests cannot verify ICY/player contracts.
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")

    testImplementation("junit:junit:4.13.2")
    // Echte org.json-implementatie voor JVM-unittests: de android.jar-stub gooit
    // "Stub!" en dan zijn de InnerTube-parsers niet testbaar buiten een toestel.
    testImplementation("org.json:json:20240303")
}
