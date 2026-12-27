plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    kotlinOptions { jvmTarget = "17" }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    namespace = "com.gpt8bp.line"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.gpt8bp.line"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }
}
dependencies {
    implementation("org.opencv:opencv:4.10.0")
}
