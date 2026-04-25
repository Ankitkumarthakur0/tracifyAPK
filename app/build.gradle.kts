plugins {
    alias(libs.plugins.android.application)

    // Firebase Google Services Plugin
    id("com.google.gms.google-services")
}

android {
    namespace = "com.ankit.tracifyapk"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ankit.tracifyapk"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false

            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"),"proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility =JavaVersion.VERSION_11

        targetCompatibility =JavaVersion.VERSION_11
    }
}

dependencies {

    // CORE ANDROID LIBRARIES

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // LOCATION SERVICES

    implementation("com.google.android.gms:play-services-location:21.1.0")

    // FIREBASE (Realtime Database + Auth)
    // Firebase BOM (recommended)
    implementation(platform("com.google.firebase:firebase-bom:32.7.2"))

    // Firebase Realtime Database
    implementation("com.google.firebase:firebase-database")

    // Firebase Authentication
    implementation("com.google.firebase:firebase-auth")

    // TESTING

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}