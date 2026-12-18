plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.supernova.discover.companion"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.supernova.discover.companion"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0-alpha1"
    }

    buildFeatures {
        aidl = true
    }

    // CI probe APK: not debuggable, signed with a temporary build key.
    // Never use the temporary signing key for a public/stable release.
    buildTypes {
        create("probe") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

dependencies {
    testImplementation(libs.junit)
}
