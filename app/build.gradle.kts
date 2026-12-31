plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "br.com.graubrasil"
    compileSdk = 35
    defaultConfig {
        applicationId = "br.com.graubrasil"
        minSdk = 23
        targetSdk = 28
        versionCode = 2
        versionName = "1.1.0"
    }
}
kotlin { jvmToolchain(17) }
