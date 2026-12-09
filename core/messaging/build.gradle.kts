plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}
android {
    namespace = "com.familymesh.core.messaging"
    compileSdk = 36
    defaultConfig { minSdk = 31 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    api(project(":core:common"))
    api(project(":core:crypto"))
    api(project(":core:transport"))
    api(project(":core:identity"))
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
}
