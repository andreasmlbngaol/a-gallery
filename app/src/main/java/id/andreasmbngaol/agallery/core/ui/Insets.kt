package id.andreasmbngaol.agallery.core.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * On GoogleBook OS the window caption bar is part of the system bars, not the
 * status bar. Use this for every top bar so content is not drawn under the
 * title bar when the window is free-form.
 */
val CaptionBarInsets: WindowInsets
    @Composable
    get() = WindowInsets.systemBars.only(WindowInsetsSides.Top)

@Composable
fun Modifier.captionBarPadding(): Modifier = windowInsetsPadding(CaptionBarInsets)

/**
 * Scale a phone-tuned grid column count by the current window width so cells
 * keep roughly phone size on desktop/tablet windows instead of stretching.
 * [base] is the column count at phone width (~360dp); the result is capped
 * at 16 so very wide windows don't produce postage-stamp cells.
 */
@Composable
fun rememberScaledGridColumns(base: Int): Int {
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    return remember(base, windowWidth) { scaledGridColumns(base, windowWidth) }
}

/** Pure computation behind [rememberScaledGridColumns]. */
fun scaledGridColumns(base: Int, windowWidth: Dp): Int {
    val factor = (windowWidth / 360.dp).roundToInt().coerceAtLeast(1)
    return (base * factor).coerceAtMost(16)
}
