plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.esa.warungseblak"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.warungseblak.aa.admin"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "client"
    productFlavors {
        create("warungSeblak") {
            dimension = "client"
            applicationId = "com.warungseblak.admin"
            resValue("string", "app_name", "Warung Seblak")
            buildConfigField("String", "DEFAULT_API_URL", "\"https://script.google.com/macros/s/AKfycbxIQqZ3BsWhbPPpTL7mloBLZGmzW7DfVRUMP3cx8UP7kGj7AU__zFet2wm5jqrrqXV7bw/exec\"")
        }
        create("seblakAA") {
            dimension = "client"
            applicationId = "com.warungseblak.aa.admin"
            resValue("string", "app_name", "Seblak AA Admin")
            buildConfigField("String", "DEFAULT_API_URL", "\"https://script.google.com/macros/s/AKfycbwu2NxkiFtggc2gtczRNBkgIVLT6u7t1MpA1-W_eVbA5Z-n8gNjyqPSc3PRsUW6NLix/exec\"")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("debug")
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        resValues = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.exifinterface)

    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging.ktx)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
