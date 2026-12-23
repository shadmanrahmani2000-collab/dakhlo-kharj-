plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "ir.dakhlokharj.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.dakhlokharj.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
