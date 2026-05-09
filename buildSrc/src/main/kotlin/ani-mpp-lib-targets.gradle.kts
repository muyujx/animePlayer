// 参考 animeko buildSrc/src/main/kotlin/ani-mpp-lib-targets.gradle.kts
// 简化版 convention 插件: 配置 KMP + Android Library 的通用目标

@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

val kotlinExt = extensions.findByType(KotlinMultiplatformExtension::class)
    ?: error("KotlinMultiplatformExtension not found. Apply kotlin.multiplatform plugin first.")

configure<KotlinMultiplatformExtension> {
    // JVM (desktop) 目标
    jvm()

    // Android Library 目标
    androidLibrary {
        compileSdk = project.getIntProperty("android.compile.sdk")
        minSdk = project.getIntProperty("android.min.sdk")
    }

    // 默认层级模板
    applyDefaultHierarchyTemplate()

    // 编译器选项
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
}
