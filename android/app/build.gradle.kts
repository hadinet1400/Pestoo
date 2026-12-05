plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Every CI run produces a higher versionCode, so installing a new APK updates
// the previous one instead of being refused as a downgrade.
val ciVersionCode: Int = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
val appVersionName = "1.2.0"

// CI passes secrets as empty strings when they are not set; treat blank as
// absent so the committed fallback key is still usable.
fun envOrNull(name: String): String? = System.getenv(name)?.takeIf { it.isNotBlank() }

android {
    namespace = "ir.pestoo.vault"
    compileSdk = 34

    defaultConfig {
        applicationId = "ir.pestoo.vault"
        minSdk = 26
        targetSdk = 34
        versionCode = ciVersionCode
        versionName = appVersionName
    }

    // A separate flavour for the Myket store keeps its metadata and signing
    // config apart from the generic build while sharing the same applicationId,
    // so users keep their data across updates.
    flavorDimensions += "store"
    productFlavors {
        create("generic") {
            dimension = "store"
            buildConfigField("String", "STORE", "\"generic\"")
        }
        create("myket") {
            dimension = "store"
            buildConfigField("String", "STORE", "\"myket\"")
        }
    }

    signingConfigs {
        create("release") {
            // A real store key comes from the environment; the committed test
            // key is only a fallback so CI smoke builds still run.
            val storeFileRef = rootProject.file(
                envOrNull("PESTOO_KEYSTORE") ?: "signing/pestoo-release.jks",
            )
            if (storeFileRef.exists()) {
                storeFile = storeFileRef
                storePassword = envOrNull("PESTOO_STORE_PASSWORD") ?: "pestoo-test-store"
                keyAlias = envOrNull("PESTOO_KEY_ALIAS") ?: "ir.pestoo.mayket"
                // PKCS12 (the keytool default) ignores -keypass and protects
                // the key with the store password, so both must match here.
                keyPassword = envOrNull("PESTOO_KEY_PASSWORD")
                    ?: envOrNull("PESTOO_STORE_PASSWORD")
                    ?: "pestoo-test-store"
            }
        }
    }

    buildTypes {
        release {
            // Minification is off until the release build has been exercised;
            // R8 rules for Compose and reflection-heavy code are easy to get wrong.
            isMinifyEnabled = false
            isShrinkResources = false
            val releaseSigning = signingConfigs.findByName("release")
            if (releaseSigning?.storeFile != null) {
                signingConfig = releaseSigning
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            // Same applicationId as release so a test APK can be updated in
            // place later; signing keys still differ, so one reinstall is needed.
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
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.fragment:fragment-ktx:1.8.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.biometric:biometric:1.1.0")

    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    testImplementation("junit:junit:4.13.2")
    // android.jar only ships stubs for org.json, so unit tests need the real
    // implementation to exercise the key envelope and package headers.
    testImplementation("org.json:json:20240303")
}
