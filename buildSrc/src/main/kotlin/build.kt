// 参考 animeko buildSrc/src/main/kotlin/build.kt
// 提供 androidLibrary {} DSL 辅助函数和通用工具

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import com.android.build.gradle.api.KotlinMultiplatformAndroidPlugin
import org.gradle.api.Action
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * 在 kotlin {} 块中使用 androidLibrary {} 配置 Android 目标.
 * 仅当 com.android.kotlin.multiplatform.library 插件已应用时才可用.
 */
fun KotlinMultiplatformExtension.androidLibrary(
    action: Action<KotlinMultiplatformAndroidLibraryTarget>
) {
    if (!project.plugins.hasPlugin(KotlinMultiplatformAndroidPlugin::class.java)) {
        throw IllegalStateException("KMP Android library plugin is not applied")
    }
    extensions.configure("android", action)
}

/** 从 gradle.properties 获取整型属性 */
fun Project.getIntProperty(name: String): Int =
    property(name).toString().toInt()

/** 版本目录快捷访问 */
fun Project.versionCatalogLibs(): VersionCatalog =
    extensions.getByType<VersionCatalogsExtension>().named("libs")

/** 版本目录中获取 library 的字符串坐标 */
fun VersionCatalog.getLibraryString(name: String): String =
    findLibrary(name).get().orNull?.toString()
        ?: error("Library $name not found in version catalog")
