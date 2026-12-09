plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "com.familymesh.core.storage"
    compileSdk = 36
    defaultConfig {
        minSdk = 31
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    sourceSets.getByName("test").assets.srcDir("$projectDir/schemas")
    sourceSets.getByName("test").assets.srcDir(layout.buildDirectory.dir("generated/roomSchemas"))
    sourceSets.getByName("debug").assets.srcDir(layout.buildDirectory.dir("generated/roomSchemas"))
}
// Robolectric reads the debug variant's assets, so the Room schema files that KSP
// writes into schemas/ are copied into the generated assets before they are merged.
val copyRoomSchemasForTests = tasks.register<Copy>("copyRoomSchemasForTests") {
    dependsOn("kspDebugKotlin")
    from("$projectDir/schemas")
    into(layout.buildDirectory.dir("generated/roomSchemas"))
}
tasks.matching { it.name == "mergeDebugAssets" }
    .configureEach { dependsOn(copyRoomSchemasForTests) }
dependencies {
    implementation(project(":core:common"))
    api(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    api(libs.androidx.datastore.preferences)
    testImplementation(libs.junit)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.room.testing)
}
