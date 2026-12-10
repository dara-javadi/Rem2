plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ir.gapgpt.yadavakht"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.gapgpt.yadavakht"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
