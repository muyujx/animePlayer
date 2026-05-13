plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.plugin.compose)
}

android {
    namespace = "com.animeplayer"
    compileSdk = property("android.compile.sdk").toString().toInt()

    defaultConfig {
        applicationId = "com.animeplayer"
        minSdk = property("android.min.sdk").toString().toInt()
        targetSdk = property("android.target.sdk").toString().toInt()
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(project(":app:shared:application"))
    implementation(project(":app:shared:datasource-bangumi"))
    implementation(project(":app:shared:video-source"))
    implementation(project(":app:shared:ui-player"))
    implementation(project(":utils:logging"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.coroutines.android)
    debugImplementation(libs.compose.ui.tooling)
}
