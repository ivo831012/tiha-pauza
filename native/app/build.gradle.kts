plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Пробната версия (β) се инсталира до старата; финалната я заменя.
val preview = (System.getenv("PREVIEW") ?: "1") == "1"
val code = (System.getenv("VERSION_CODE") ?: "100").toInt()

android {
    namespace = "bg.tihapauza.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "bg.tihapauza.app"
        if (preview) applicationIdSuffix = ".preview"
        minSdk = 26
        targetSdk = 35
        versionCode = code
        versionName = System.getenv("VERSION_NAME") ?: "7.0"
        resValue("string", "app_name", if (preview) "Тиха пауза β" else "Тиха пауза")
        buildConfigField("boolean", "PREVIEW", preview.toString())
        buildConfigField("String", "RELEASE_TAG", "\"" + (if (preview) "kotlin-preview" else "latest") + "\"")
    }
    signingConfigs {
        create("release") {
            val ks = System.getenv("KEYSTORE_FILE")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (System.getenv("KEYSTORE_FILE") != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    testOptions { unitTests { isIncludeAndroidResources = true; all { it.systemProperty("robolectric.pixelCopyRenderMode", "hardware"); it.maxHeapSize = "2g" } } }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    // снимки на екраните в CI
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
