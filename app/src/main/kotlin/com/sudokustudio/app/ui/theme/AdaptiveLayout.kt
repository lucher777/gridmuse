package com.sudokustudio.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ScreenLayoutMode {
    COMPACT_PORTRAIT,
    EXPANDED_DUAL_PANE,
    TABLET_PORTRAIT
}

@Immutable
data class AdaptiveSpec(
    val mode: ScreenLayoutMode,
    val widthDp: Dp,
    val heightDp: Dp
) {
    val isDualPane: Boolean get() = mode == ScreenLayoutMode.EXPANDED_DUAL_PANE
    val isLargePortrait: Boolean get() = mode == ScreenLayoutMode.TABLET_PORTRAIT
    val isShortHeight: Boolean get() = heightDp < 520.dp
}

fun computeAdaptiveSpec(width: Dp, height: Dp): AdaptiveSpec {
    val mode = when {
        width >= 560.dp && width.value > height.value * 0.90f -> ScreenLayoutMode.EXPANDED_DUAL_PANE
        width >= 560.dp -> ScreenLayoutMode.TABLET_PORTRAIT
        else -> ScreenLayoutMode.COMPACT_PORTRAIT
    }
    return AdaptiveSpec(mode = mode, widthDp = width, heightDp = height)
}

val LocalAdaptiveSpec = staticCompositionLocalOf {
    AdaptiveSpec(ScreenLayoutMode.COMPACT_PORTRAIT, 390.dp, 844.dp)
}
