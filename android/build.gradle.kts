plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// includeBuild 时按 group:name 替换成本地模块
allprojects {
    group = "click.erikaalk.coloroskit"
    version = "0.1.0"
}
