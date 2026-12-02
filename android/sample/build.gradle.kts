plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "click.erikaalk.coloroskit.sample"
    compileSdk {
        version = release(37) { minorApiLevel = 0 }
    }
    defaultConfig {
        applicationId = "click.erikaalk.coloroskit.sample"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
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
    sourceSets["main"].assets.directories.add("../../flutter/example/assets")
    // 看滚动性能用 release 包：debug 包可调试，ART 不做预编译，Compose 会明显卡。和 debug 包同一把签名，能直接覆盖安装
    buildTypes { release { signingConfig = signingConfigs.getByName("debug") } }
}

dependencies {
    implementation(project(":kit"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.material.icons.core)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.ui.test.junit4)
}
