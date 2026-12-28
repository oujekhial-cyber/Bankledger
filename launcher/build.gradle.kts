plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    val stableStore = System.getenv("LAUNCHER_STORE_FILE")
    if (!stableStore.isNullOrBlank()) {
        signingConfigs.create("stable") {
            storeFile = file(stableStore)
            storeType = "PKCS12"
            storePassword = requireNotNull(System.getenv("LAUNCHER_STORE_PASSWORD"))
            keyAlias = "paperlauncher"
            keyPassword = storePassword
        }
    }
    namespace = "com.rahim.paperlauncher"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.rahim.paperlauncher"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        minSdk = 24
        targetSdk = 34
        versionCode = 1000 + (System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1)
        versionName = "0.6.1-diagonal"
    }

    buildTypes {
        release {
            if (!stableStore.isNullOrBlank()) signingConfig = signingConfigs.getByName("stable")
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
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.09.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("androidx.compose.animation:animation")
    testImplementation("org.json:json:20240303")
    testImplementation("junit:junit:4.13.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
}
