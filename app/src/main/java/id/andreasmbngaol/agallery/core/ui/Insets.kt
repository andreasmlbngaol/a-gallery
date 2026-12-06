package id.andreasmbngaol.agallery.core.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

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
