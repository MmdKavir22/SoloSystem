import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val appVersion = (project.findProperty("appVersion") as String?) ?: "1.0.0"

// IMPORTANT: versionCode MUST only ever increase, otherwise Android refuses to install the APK
// over an existing install ("App not installed" / INSTALL_FAILED_VERSION_DOWNGRADE).
// CI builds use the Unix timestamp (seconds). Local builds use the exact same scheme so that a
// local APK can always be installed over a CI APK and vice-versa (never pass a small number like 1).
val appCode: Int = (project.findProperty("appCode") as String?)?.toIntOrNull()
    ?: (System.currentTimeMillis() / 1000L).toInt()
val repoSlug = (project.findProperty("repoSlug") as String?) ?: "USERNAME/REPO"

// Signing credentials live OUTSIDE tracked source: an untracked app/keystore.properties
// locally, or environment variables (GitHub Actions secrets) in CI. No plaintext password
// is committed anywhere. Properties first, env vars second, clear failure otherwise.
val signingProps = Properties()
val signingPropsFile = file("keystore.properties")
if (signingPropsFile.exists()) {
    signingPropsFile.inputStream().use { signingProps.load(it) }
}

fun signingCredential(propertyName: String, envName: String): String {
    val fromFile = signingProps.getProperty(propertyName)
    if (!fromFile.isNullOrBlank()) return fromFile.trim()
    val fromEnv = System.getenv(envName)
    if (!fromEnv.isNullOrBlank()) return fromEnv.trim()
    error(
        "Signing '$propertyName' not found. Add it to app/keystore.properties (untracked) " +
            "or export the $envName environment variable."
    )
}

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

        // MediaPipe ships native libraries; keep only the ABIs real phones use to limit APK size.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    // The pose model must not be compressed inside the APK.
    androidResources { noCompress += listOf("task", "tflite") }

    buildFeatures { buildConfig = true }

    signingConfigs {
        create("release") {
            // ONE signing identity for every build type and for every machine (local + CI).
            // Two different keys = "App not installed" when updating. See README.md.
            val ks = file("release.jks")
            if (!ks.exists()) {
                logger.warn(
                    "WARNING: app/release.jks is missing, APK signing will fail. Restore it from the " +
                        "secure backup (F:\\devtools\\keys) or let CI decode ANDROID_KEYSTORE_B64."
                )
            }
            storeFile = ks
            storeType = "pkcs12"
            keyAlias = signingCredential("keyAlias", "ANDROID_KEY_ALIAS")
            storePassword = signingCredential("storePassword", "ANDROID_KEYSTORE_PASSWORD")
            keyPassword = signingCredential("keyPassword", "ANDROID_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            // Same key as release on purpose, so debug/release APKs can replace each other.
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

    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity:1.9.3")

    // Local camera + pose tracking (all processing on-device)
    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")
    implementation("com.google.mediapipe:tasks-vision:0.10.14")

    testImplementation("junit:junit:4.13.2")
}
