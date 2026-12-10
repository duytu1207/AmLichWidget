plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.amlichwidget"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.amlichwidget"
        minSdk = 26
        targetSdk = 35
        versionCode = 4
        versionName = "4.0.0"
        buildConfigField("String", "GITHUB_REPO", "\"duytu1207/AmLichWidget\"")
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        create("fixed") {
            storeFile = file("amlich-signing.jks")
            storePassword = "AmLich2026@Secure"
            keyAlias = "amlich_key"
            keyPassword = "AmLich2026@Secure"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("fixed")
            isMinifyEnabled = false
        }
        release {
            signingConfig = signingConfigs.getByName("fixed")
            isMinifyEnabled = true
            isShrinkResources = true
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
}
