plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.coafina.glamscanner"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.coafina.glamscanner"
        minSdk = 26
        targetSdk = 37
        versionCode = 4
        versionName = "1.2.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val keystoreFile = file("../keystore/glamscanner-release.jks")
            if (keystoreFile.exists()) {
                storeFile = keystoreFile
                storePassword = "glamscanner2026"
                keyAlias = "glamscanner"
                keyPassword = "glamscanner2026"
            } else {
                initWith(getByName("debug"))
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // ML Kit Document Scanner
    implementation(libs.play.services.mlkit.document.scanner)
    implementation(libs.play.services.mlkit.subject.segmentation)

    // WebKit for 3D model-viewer
    implementation(libs.androidx.webkit)

    // Image loading with Coil
    implementation(libs.coil.compose)

    // JSON serialization
    implementation(libs.gson)

    // Network / Upload client
    implementation(libs.okhttp)

    // QR Code Generator for Museum Labels
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.print:print:1.0.0")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")

    // CameraX for Integrated 360 Studio Viewfinder with AR level overlay
    val cameraxVersion = "1.3.4"
    implementation("androidx.camera:camera-core:$cameraxVersion")
    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}