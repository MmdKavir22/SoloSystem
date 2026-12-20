plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val appVersion = (project.findProperty("appVersion") as String?) ?: "1.0.0"
val appCode = ((project.findProperty("appCode") as String?) ?: "1").toInt()
val repoSlug = (project.findProperty("repoSlug") as String?) ?: "USERNAME/REPO"

android {
    namespace = "com.solosystem.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.solosystem.hunter"
        minSdk = 24
        targetSdk = 34
        versionCode = appCode
        versionName = appVersion
        buildConfigField("String", "REPO", "\"$repoSlug\"")
    }

    buildFeatures { buildConfig = true }

    signingConfigs {
        create("release") {
            storeFile = file("release.jks")
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: "solosystem123"
            keyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: "solo"
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: "solosystem123"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("release")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
}
