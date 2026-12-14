plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.mindbloom.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.mindbloom.app"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }

        getByName("debug") {
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"http://127.0.0.1:5000/\""
            )
        }

        //This is a placeholder if go to PROD.
        getByName("release") {
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"https://api.example.com/\""
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    // Retrofit HTTP client
    implementation("com.squareup.retrofit2:retrofit:2.11.0")

    // Convert JSON responses into Kotlin objects
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // Kotlin coroutines for asynchronous operations
    // Coroutines allow us to perform network requests without blocking the Android main thread.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // Lifecycle-aware coroutine scope
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.2")

    // Purpose: Display mood history efficiently.
    implementation("androidx.recyclerview:recyclerview:1.4.0")
}