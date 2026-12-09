plugins {
    id("com.android.application")
}

android {
    namespace = "ai.nimra.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "ai.nimra.mobile"
        minSdk = 23
        targetSdk = 35
        versionCode = 10
        versionName = "1.9"
    }

    buildTypes {
        getByName("release") {
            // Signed with the standard debug key for private testing installs.
            // Replace with a private release keystore before public distribution.
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
