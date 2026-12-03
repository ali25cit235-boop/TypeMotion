plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.typemotion.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.typemotion.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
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
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.5")
    implementation("androidx.activity:activity-compose:1.9.2")
    // Declared explicitly (not relied on transitively via Compose):
    // ExportStateHolder exposes a StateFlow and the editor's playback
    // loop uses delay(). Version matches Compose BOM 2024.09.00's
    // kotlinx-coroutines 1.8.1.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    // ML Kit selfie segmentation (Part D / Step 5 — background remover).
    // Documented Google route (developers.google.com/ml-kit/vision/
    // selfie-segmentation/android), latest version 16.0.0-beta6: the
    // TFLite model is downloaded from Google on first use, NOT copied
    // from the reference APK. On-device, no image leaves the phone.
    // Only used for ONE still photo at pick time — never per video frame.
    implementation("com.google.mlkit:segmentation-selfie:16.0.0-beta6")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
