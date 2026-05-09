package com.animeplayer.favorite.storage

/**
 * 平台特定的文件存储接口
 * 用于在不同平台上实现文件读写操作
 */
expect class FileStorage {
    /**
     * 读取文件内容
     * @param path 文件路径
     * @return 文件内容字符串，如果文件不存在则返回空字符串
     */
    suspend fun read(path: String): String

    /**
     * 写入文件内容
     * @param path 文件路径
     * @param content 要写入的内容
     */
    suspend fun write(path: String, content: String)
}

/**
 * 创建平台特定的FileStorage实例
 * Android需要Context参数，JVM不需要
 */
expect fun createFileStorage(): FileStorage
