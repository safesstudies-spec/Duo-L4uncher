plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.duolauncher.app"
    // Target Android 14 (API 34) as the compile/target baseline. Android 17 / One UI 9
    // behavior notes are documented in README.md — there is no separate compileSdk bump
    // required to be correct on it today; see README "Android 17 / One UI 9" section for
    // the windowing + permission deltas you MUST account for in code once that SDK ships.
    compileSdk = 34

    defaultConfig {
        applicationId = "com.duolauncher.app"
        minSdk = 29 // Android 10+ : needed for adaptive icon + gesture-nav baseline assumptions
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0-skeleton"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    // Compose BOM keeps all Compose artifact versions aligned.
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation") // HorizontalPager, gestures
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")

    // DataStore for pinned items / layout persistence (replaces raw SharedPreferences).
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // AppWidgetHost support (embedding 3rd-party widgets in the Utility Pane).
    implementation("androidx.core:core-ktx:1.13.1")

    // Multi-window / ActivityOptions helpers rely only on framework APIs (no extra lib),
    // see multiwindow/MultiWindowLaunchHelper.kt.

    debugImplementation("androidx.compose.ui:ui-tooling")
}
