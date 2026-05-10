package com.animeplayer.ui.foundation.layout

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

/**
 * 窗口宽度断点常量
 */
private const val COMPACT_WIDTH_DP = 600

/**
 * 判断当前窗口是否为紧凑宽度（手机竖屏）
 * 紧凑宽度：< 600dp
 */
@Composable
fun isCompactWidth(): Boolean {
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val widthDp = with(density) { windowInfo.containerSize.width.toDp() }
    return widthDp < COMPACT_WIDTH_DP.dp
}

/**
 * 判断当前窗口是否为中等或更大宽度（平板/桌面）
 * 中等宽度：>= 600dp
 */
@Composable
fun isMediumOrWiderWidth(): Boolean {
    return !isCompactWidth()
}
