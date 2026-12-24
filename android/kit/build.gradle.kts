buildscript {
    if (providers.gradleProperty("coScreenshotTests").orNull == "true") {
        repositories { google(); mavenCentral() }
        dependencies {
            classpath("com.android.compose.screenshot:screenshot-test-gradle-plugin:0.0.1-alpha16")
        }
    }
}

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

val screenshotTestsEnabled = providers.gradleProperty("coScreenshotTests").orNull == "true"
if (screenshotTestsEnabled) apply(plugin = "com.android.compose.screenshot")

android {
    if (screenshotTestsEnabled) experimentalProperties["android.experimental.enableScreenshotTest"] = true
    namespace = "click.erikaalk.coloroskit"
    compileSdk {
        version = release(37) { minorApiLevel = 0 }
    }
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Robolectric 在 SDK 36 上要反射 jdk.internal.access（ApplicationSharedMemory），JDK 17+ 默认不开放
        unitTests.all { it.jvmArgs("--add-opens=java.base/jdk.internal.access=ALL-UNNAMED") }
    }
}

dependencies {
    api(project(":bridge"))
    api(platform(libs.compose.bom))
    api(libs.compose.ui)
    api(libs.compose.foundation)
    api(libs.androidx.navigation.compose)
    implementation(libs.androidx.dynamicanimation)
    implementation(libs.androidx.window)
    implementation("com.airbnb.android:lottie-compose:6.7.1")
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.compose.ui.test.manifest)
    if (screenshotTestsEnabled) {
        add("screenshotTestImplementation", libs.screenshot.validation.api)
        add("screenshotTestImplementation", libs.compose.ui.tooling)
    }
}
