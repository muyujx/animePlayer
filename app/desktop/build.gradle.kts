import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.plugin.compose)
    alias(libs.plugins.kotlin.plugin.serialization)
}

kotlin {
    jvmToolchain(21)

    jvm()

    sourceSets {
        val jvmMain by getting {
            dependencies {
                implementation(project(":app:shared:application"))
                implementation(project(":app:shared:ui-foundation"))
                implementation(compose.desktop.currentOs)
                implementation(libs.compose.material3)
                implementation(libs.compose.material.icons.extended)
                implementation(libs.jna)
                implementation(libs.jna.platform)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.vlcj)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.animeplayer.MainKt"

        // 配置 VLC 本地库路径
        val vlcLibDir = file("appResources/windows-x64/lib").absolutePath
        jvmArgs("-Djava.library.path=$vlcLibDir")

        nativeDistributions {
            targetFormats(TargetFormat.Msi)
            packageName = "AnimePlayer"
            appResourcesRootDir.set(file("appResources"))
        }
    }
}
