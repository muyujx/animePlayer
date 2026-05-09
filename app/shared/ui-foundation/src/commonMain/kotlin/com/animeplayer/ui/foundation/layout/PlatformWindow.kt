package com.animeplayer.ui.foundation.layout

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.animeplayer.platform.PlatformWindow

/**
 * 增加桌面端标题栏窗口 padding
 */
fun Modifier.desktopTitleBarPadding(): Modifier = composed({ name = "desktopTitleBarPadding" }) {
    Modifier.windowInsetsPadding(WindowInsets.desktopTitleBar)
}

@Composable
fun WindowInsets.Companion.desktopTitleBar() = desktopTitleBar

val WindowInsets.Companion.desktopTitleBar
    @Composable
    get() = LocalTitleBarInsets.current

val WindowInsets.Companion.desktopCaptionButton
    @Composable
    get() = LocalCaptionButtonInsets.current

val ZeroInsets = WindowInsets(0.dp)

val LocalTitleBarInsets = compositionLocalOf { ZeroInsets }
val LocalCaptionButtonInsets = compositionLocalOf { ZeroInsets }

@Composable
inline fun WindowInsets.isTopRight() = getRight(LocalDensity.current, LocalLayoutDirection.current) > 0

operator fun WindowInsets.plus(other: WindowInsets): WindowInsets {
    return PlusWindowInsets(this, other) { a, b -> a + b }
}

@Immutable
private class PlusWindowInsets(
    private val a: WindowInsets,
    private val b: WindowInsets,
    private val function: (Int, Int) -> Int,
) : WindowInsets {
    override fun getBottom(density: Density): Int {
        return function(a.getBottom(density), b.getBottom(density))
    }

    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int {
        return function(a.getLeft(density, layoutDirection), b.getLeft(density, layoutDirection))
    }

    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int {
        return function(a.getRight(density, layoutDirection), b.getRight(density, layoutDirection))
    }

    override fun getTop(density: Density): Int {
        return function(a.getTop(density), b.getTop(density))
    }
}

val LocalPlatformWindow: ProvidableCompositionLocal<PlatformWindow> = staticCompositionLocalOf {
    error("No PlatformWindow provided")
}
