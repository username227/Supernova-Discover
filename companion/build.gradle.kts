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
        versionCode = 10
        versionName = "0.1.0-alpha10"
    }

    buildFeatures {
        aidl = true
    }

    // Persistent development key is injected by CI or the local developer.
    // When absent, use the temporary debug key for diagnostic APKs only.
    val signingStore = System.getenv("COMPANION_SIGNING_STORE")
    val signingPassword = System.getenv("COMPANION_SIGNING_PASSWORD")
    require((signingStore == null) == (signingPassword == null)) {
        "Set both COMPANION_SIGNING_STORE and COMPANION_SIGNING_PASSWORD"
    }
    if (signingStore != null) {
        signingConfigs.create("persistentProbe") {
            storeFile = file(signingStore)
            storeType = "PKCS12"
            storePassword = signingPassword
            keyAlias = "companion"
            keyPassword = signingPassword
        }
    }

    buildTypes {
        create("probe") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName(
                if (signingStore != null) "persistentProbe" else "debug"
            )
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
