plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "pl.olekstomek.pert"
    // Compose 1.13 needs the Android 17 QPR SDK (API 37.1+).
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "pl.olekstomek.pert"
        minSdk = 24
        targetSdk = 37
        versionCode = 7
        versionName = "2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Release signing comes from environment variables, so no key or password is kept in the repository.
    // CI sets them from GitHub secrets (see .github/workflows/release.yml). Locally, export them before assembleRelease.
    // PERT_SIGN_WITH_DEBUG_KEY=true signs the release with the debug key instead (installable test build only).
    val releaseKeystore = providers.environmentVariable("PERT_KEYSTORE_FILE").orNull
    val signWithDebugKey = providers.environmentVariable("PERT_SIGN_WITH_DEBUG_KEY").orNull == "true"

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = providers.environmentVariable("PERT_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("PERT_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("PERT_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            signingConfig = when {
                releaseKeystore != null -> signingConfigs.getByName("release")
                signWithDebugKey -> signingConfigs.getByName("debug")
                else -> null
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        localeFilters += listOf("en", "pl")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
}
