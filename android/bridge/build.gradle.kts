// 系统材质桥：纯 Android View，不依赖 Compose。Flutter 插件通过 sourceSets 直接引用 src/main/kotlin，不要加第三方依赖。
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "click.erikaalk.coloroskit.bridge"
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
}
