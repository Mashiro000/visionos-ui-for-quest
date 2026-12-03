plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.questui.sample"
    compileSdk = 36
    defaultConfig {
        applicationId = "dev.questui.sample"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":quest-ui"))
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("com.meta.metavrx.layout:layout-window-compose-compat:1.1.0")
    implementation("androidx.activity:activity-compose:1.12.4")
}
