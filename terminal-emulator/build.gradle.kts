// Termux terminal emulator (Apache-2.0 upstream: termux/termux-app terminal-emulator).
plugins { id("com.android.library") }

android {
    namespace = "com.termux.emulator"
    compileSdk = 36
    ndkVersion = providers.gradleProperty("mhNdkVersion").orNull ?: "28.2.13676358"
    defaultConfig {
        minSdk = 28
        ndk.abiFilters += "arm64-v8a"
        externalNativeBuild { ndkBuild { abiFilters += "arm64-v8a" } }
    }
    externalNativeBuild { ndkBuild { path = file("src/main/jni/Android.mk") } }
    packaging.jniLibs.useLegacyPackaging = true
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.annotation:annotation:1.9.1")
}
