plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.shredlab.core.health"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // HealthSource exposes the permission request as an ActivityResultContract.
    api(libs.androidx.activity)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
