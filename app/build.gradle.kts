plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

android {
    // https://github.com/aj3423/SpamBlocker/issues/184
    dependenciesInfo {
        // Disables dependency metadata when building APKs.
        includeInApk = false
        // Disables dependency metadata when building Android App Bundles.
        includeInBundle = false
    }

    signingConfigs {
        create("release") {
            enableV2Signing = true
            enableV3Signing = true

            val keystorePath = System.getenv("ANDROID_KEYSTORE_PATH") ?: "../../keystore.jks"
            storeFile = file(keystorePath)
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            keyAlias = System.getenv("ANDROID_KEY_ALIAS")
        }
    }
    namespace = "spam.blocker"
    compileSdk = 37

    defaultConfig {
        minSdk = 29
        targetSdk = 36
        versionCode = 20261211
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    bundle {
        language {
            // Keep all locales in the base APK so in-app language switching works in Play Store AABs.
            enableSplit = false
        }
    }

    flavorDimensions += "market"
    productFlavors {
        create("fdroid") {
            dimension = "market"
            applicationId = "com.hdg.removespammers"
        }
        create("googleplay") {
            dimension = "market"
            applicationId = "com.hdg.removespammers.play"
        }
    }

    buildTypes {
        val releaseSigningConfig = signingConfigs.getByName("release")
        val hasReleaseSigning = releaseSigningConfig.storeFile?.exists() == true &&
            !releaseSigningConfig.storePassword.isNullOrBlank() &&
            !releaseSigningConfig.keyAlias.isNullOrBlank() &&
            !releaseSigningConfig.keyPassword.isNullOrBlank()

        // for github action & release builds
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            if (hasReleaseSigning) {
                signingConfig = releaseSigningConfig
            }
        }
        create("releaseNoR8") {
            initWith(getByName("release"))
            isMinifyEnabled = false
            isShrinkResources = false
            matchingFallbacks += listOf("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
            all { it.useJUnitPlatform() }
        }
        packaging {
            resources.excludes.add("META-INF/LICENSE.md")
            resources.excludes.add("META-INF/LICENSE-notice.md")
            jniLibs {
                useLegacyPackaging = true
            }
        }
    }

    // Sideload liblitertlm_jni.so from Downloads/test in Debug.summarize().
    packaging {
        jniLibs {
            excludes += "**/liblitertlm_jni.so"
        }
    }

    lint {
        baseline = file("lint-baseline.xml")
    }
}

tasks.configureEach {
    if (name.contains("ReleaseNoR8") && name.contains("lintVital", ignoreCase = true)) {
        enabled = false
    }
}

dependencies {
    implementation(libs.androidx.browser)
    implementation(libs.androidx.runtime)
    // third-party
    implementation(libs.lazycolumnscrollbar) // for scroll bar
    implementation(libs.reorderable) // for reordering Action items with drag & drop

    // google
    implementation(libs.libphonenumber) // for checking whether 33123 and +33123 are the same number
    implementation(libs.geocoder) // geo database from libphonenumber
    implementation(libs.carrier) // carrier database from libphonenumber

    // jetbrains kotlinx
    implementation(libs.serialization.json) // for backup/restore json serialization
    implementation(libs.androidx.work.runtime.ktx) // for WorkManager

    // jetpack compose
    implementation(platform(libs.compose.bom)) // auto compose version control
    implementation(libs.compose.activity) // for ComponentActivity
    implementation(libs.compose.material3) // for components like Scaffold, Surface
    implementation(libs.compose.ui)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.core.splashscreen)

    // testing
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.mockk)
}
