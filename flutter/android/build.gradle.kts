group = "click.erikaalk.coloroskit.flutter"
version = "0.1.0"

// AGP / Kotlin 由宿主应用提供（插件自带 buildscript 会让两份 AGP 落进不同 classloader）。
plugins {
    id("com.android.library")
}

android {
    namespace = "click.erikaalk.coloroskit.flutter"
    compileSdk = 37

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets {
        getByName("main") {
            // 系统材质桥只有一份，和 Compose 库共用（仓库根下的 android/bridge），不要复制
            java.srcDirs("src/main/kotlin", "../../android/bridge/src/main/kotlin")
        }
    }

    defaultConfig {
        minSdk = 26
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}
