plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "ir.enginplus.tahavol365"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.enginplus.tahavol365"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }
    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_PATH") ?: "tahavol365-release.jks")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    defaultConfig {
        buildConfigField("String", "IN_APP_BILLING_KEY", "\"MIHNMA0GCSqGSIb3DQEBAQUAA4G7ADCBtwKBrwDdNvkKyAZlpOEc7DIv+9pPCSNKC3oIiMhAOrrMuyRNlGRKIdMhFM68wNLkGo7Hs3+E74XNIO1jb/ZOPgceKGGvAb/nxkI7uwQDWyBlP9CPzIciBu803JdrHlF7fH2VDx8NXry/0Qr29W9gZGxa+1oE8B2IIluo1S3q1RnHCY5S4cXdE6B+rfQHIbzSX3wTyORIkTt8PYmDRpNtDXfQDFBmWK38grQIKdeIFwj+0kMCAwEAAQ==\"")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("com.adivery:sdk:4.10.0-alpha.1")
    implementation("com.github.cafebazaar.Poolakey:poolakey:2.2.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
