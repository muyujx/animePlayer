@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    `ani-mpp-lib-targets`
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.plugin.compose)
    alias(libs.plugins.kotlin.plugin.serialization)
}

kotlin {
    androidLibrary {
        namespace = "com.animeplayer.application"
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.material.icons.extended)
            implementation(project(":app:shared:ui-foundation"))
            implementation(project(":app:shared:ui-home"))
            implementation(project(":app:shared:ui-player"))
            implementation(project(":app:shared:datasource-bangumi"))
            implementation(project(":app:shared:video-source"))
            implementation(project(":app:shared:favorite"))
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
