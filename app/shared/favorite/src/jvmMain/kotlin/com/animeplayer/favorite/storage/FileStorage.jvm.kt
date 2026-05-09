package com.animeplayer.favorite.storage

import java.io.File

/**
 * JVM 平台的文件存储实现
 * 使用用户目录下的 .animeplayer 目录来保存文件
 */
actual class FileStorage {
    private val baseDir: File = File(System.getProperty("user.home"), ".animeplayer").apply {
        mkdirs()
    }

    /**
     * 读取文件内容
     * @param path 文件路径（相对于基础目录）
     * @return 文件内容字符串，如果文件不存在则返回空字符串
     */
    actual suspend fun read(path: String): String {
        return try {
            val file = File(baseDir, path)
            if (file.exists()) {
                file.readText()
            } else {
                ""
            }
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * 写入文件内容
     * @param path 文件路径（相对于基础目录）
     * @param content 要写入的内容
     */
    actual suspend fun write(path: String, content: String) {
        try {
            val file = File(baseDir, path)
            file.parentFile?.mkdirs()
            file.writeText(content)
        } catch (e: Exception) {
            // 忽略写入错误
        }
    }
}

/**
 * JVM平台创建FileStorage实例
 */
actual fun createFileStorage(): FileStorage = FileStorage()
