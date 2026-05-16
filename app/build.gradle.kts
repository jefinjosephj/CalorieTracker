plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
}

import java.util.Properties

val localProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.exists()) {
        propertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.example.calorietracker"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.calorietracker"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        val huggingFaceToken = localProperties.getProperty("hf.api.token", "")
        val huggingFaceModelUrl = localProperties.getProperty("hf.model.url", "")
        val usdaApiKey = localProperties.getProperty("usda.api.key", "")
        buildConfigField("String", "HF_API_TOKEN", "\"${huggingFaceToken.replace("\"", "\\\"")}\"")
        buildConfigField("String", "HF_MODEL_URL", "\"${huggingFaceModelUrl.replace("\"", "\\\"")}\"")
        buildConfigField("String", "USDA_API_KEY", "\"${usdaApiKey.replace("\"", "\\\"")}\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    lint {
        // Keep the report focused on project issues we can act on locally.
        // API 37 is not available as a stable installed platform in this environment,
        // so these two checks would only produce toolchain advisories.
        disable += setOf("OldTargetApi", "GradleDependency")
    }
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.activity)
    implementation(libs.recyclerview)
    implementation(libs.mlkit.text.recognition)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
}
