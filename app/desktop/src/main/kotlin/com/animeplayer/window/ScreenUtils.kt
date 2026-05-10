package com.animeplayer.window

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import java.awt.Dimension
import java.awt.GraphicsEnvironment

/**
 * 屏幕工具类
 */
object ScreenUtils {
    /**
     * 获取屏幕大小
     * @return 屏幕大小
     */
    fun getScreenSize(): DpSize {
        val graphicsEnvironment = GraphicsEnvironment.getLocalGraphicsEnvironment()
        val dimension: Dimension = graphicsEnvironment.maximumWindowBounds.size
        return DpSize(dimension.width.dp, dimension.height.dp)
    }
}
