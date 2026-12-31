plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.daywall.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hemma.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "1.4"
    }
    // The key comes from repository secrets and is never committed.
    val keyFile = System.getenv("SIGNING_STORE_FILE")
    if (keyFile != null) {
        signingConfigs {
            create("release") {
                storeFile = file(keyFile)
                storePassword = System.getenv("SIGNING_PASSWORD")
                keyAlias = "hemma"
                keyPassword = System.getenv("SIGNING_PASSWORD")
            }
        }
        buildTypes {
            getByName("release") { signingConfig = signingConfigs.getByName("release") }
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.work:work-runtime-ktx:2.10.4")
    testImplementation("junit:junit:4.13.2")
}
