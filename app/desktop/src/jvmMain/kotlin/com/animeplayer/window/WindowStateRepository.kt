package com.animeplayer.window

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPosition
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * 保存的窗口状态数据类
 * @param x 窗口X坐标
 * @param y 窗口Y坐标
 * @param width 窗口宽度
 * @param height 窗口高度
 */
@Serializable
data class SavedWindowState(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    fun hasUnspecified(): Boolean =
        x.isNaN() || y.isNaN() || width.isNaN() || height.isNaN()
}

/**
 * 窗口状态仓库
 * 负责保存和加载窗口状态
 */
class WindowStateRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val stateFile: File by lazy {
        val appDir = File(System.getProperty("user.home"), ".animeplayer")
        appDir.mkdirs()
        File(appDir, "window_state.json")
    }

    /**
     * 加载保存的窗口状态
     * @return 保存的窗口状态，如果没有保存过则返回null
     */
    fun load(): SavedWindowState? {
        return try {
            if (stateFile.exists()) {
                val content = stateFile.readText()
                if (content.isNotBlank()) {
                    json.decodeFromString<SavedWindowState>(content)
                } else {
                    null
                }
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 保存窗口状态
     * @param state 窗口状态
     */
    fun save(state: SavedWindowState) {
        try {
            stateFile.writeText(json.encodeToString(state))
        } catch (e: Exception) {
            // 忽略保存错误
        }
    }

    /**
     * 将DpSize转换为SavedWindowState
     * @param x 窗口X坐标
     * @param y 窗口Y坐标
     * @param size 窗口大小
     * @return SavedWindowState
     */
    fun fromDpSize(x: Dp, y: Dp, size: DpSize): SavedWindowState {
        return SavedWindowState(
            x = x.value,
            y = y.value,
            width = size.width.value,
            height = size.height.value,
        )
    }

    /**
     * 获取窗口位置的Dp值
     * @param state 保存的窗口状态
     * @return Pair<x, y>
     */
    fun getPosition(state: SavedWindowState): Pair<Dp, Dp> {
        return Pair(state.x.dp, state.y.dp)
    }

    /**
     * 获取窗口大小的DpSize
     * @param state 保存的窗口状态
     * @return DpSize
     */
    fun getSize(state: SavedWindowState): DpSize {
        return DpSize(state.width.dp, state.height.dp)
    }

    /**
     * 检查窗口状态是否有效
     * 参考 animeko 的实现
     * @param windowSize 窗口大小
     * @param windowPosition 窗口位置
     * @param minimumSize 最小尺寸
     * @return 是否有效
     */
    fun isWindowStateValid(
        windowSize: DpSize,
        windowPosition: WindowPosition,
        minimumSize: DpSize = DpSize(400.dp, 400.dp),
        screenSize: DpSize = runCatching { ScreenUtils.getScreenSize() }.getOrElse { DpSize(1280.dp, 720.dp) },
    ): Boolean {
        return (windowSize.width >= minimumSize.width && windowSize.height >= minimumSize.height)
                && windowPosition.x > 0.dp && windowPosition.y > 0.dp
                && windowPosition.x < screenSize.width - 200.dp && windowPosition.y < screenSize.height - 200.dp
    }
}
