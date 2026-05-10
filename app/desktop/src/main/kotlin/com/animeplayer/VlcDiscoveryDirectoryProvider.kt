package com.animeplayer

import uk.co.caprica.vlcj.factory.discovery.provider.DiscoveryDirectoryProvider
import uk.co.caprica.vlcj.factory.discovery.provider.DiscoveryProviderPriority
import java.io.File

/**
 * VLC 库目录发现提供者
 * 在开发环境中从 appResources 目录加载 VLC 库
 */
class VlcDiscoveryDirectoryProvider : DiscoveryDirectoryProvider {
    override fun priority(): Int = DiscoveryProviderPriority.USER_DIR

    override fun directories(): Array<String> {
        // 开发环境：从 appResources 目录加载
        val libs = File(System.getProperty("user.dir")).resolve("appResources/windows-x64/lib")
        if (libs.exists()) {
            return arrayOf(libs.absolutePath)
        }

        // 备用：从 resources 目录加载
        val resourceLibs = File(System.getProperty("user.dir"))
            .resolve("src/jvmMain/resources/win32-x86-64")
        if (resourceLibs.exists()) {
            return arrayOf(resourceLibs.absolutePath)
        }

        return emptyArray()
    }

    override fun supported(): Boolean = true
}
