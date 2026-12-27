plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Optional release signing. Provide these env vars (e.g. GitHub secrets) to sign with your own key.
// Without them, the release build is signed with the debug key so it is still installable.
val ksPath: String? = System.getenv("NEOLOCK_KEYSTORE")

android {
    namespace = "com.neolock.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.neolock.app"
        minSdk = 26
        targetSdk = 36
        // Minutes since 2023-11-14 (UTC). Always grows with time, whichever workflow or machine builds,
        // so a newer build can never look older than an installed one (Android refuses downgrades).
        versionCode = ((System.currentTimeMillis() / 1000 - 1_700_000_000L) / 60).toInt()
        versionName = "3.7.0"
    }

    signingConfigs {
        if (ksPath != null) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = System.getenv("NEOLOCK_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NEOLOCK_KEY_ALIAS")
                keyPassword = System.getenv("NEOLOCK_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (ksPath != null) signingConfig = signingConfigs.getByName("release")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (ksPath != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.06.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.fragment:fragment-ktx:1.8.8")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    implementation("androidx.biometric:biometric:1.1.0")
}
