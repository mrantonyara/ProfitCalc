plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "kz.camwidget"
    compileSdk = 35
    defaultConfig {
        applicationId = "kz.camwidget"
        minSdk = 26
        targetSdk = 35
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.$versionCode"
    }
    // Постоянный ключ, чтобы новая версия ставилась поверх старой
    signingConfigs {
        getByName("debug") {
            storeFile = file("camwidget.p12")
            storeType = "PKCS12"
            storePassword = "camwidget"
            keyAlias = "camwidget"
            keyPassword = "camwidget"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-rtsp:1.5.1")
}
