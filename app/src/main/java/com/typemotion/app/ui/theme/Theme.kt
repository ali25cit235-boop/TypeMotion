package com.typemotion.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// TypeMotion placeholder theme — Step 2 will replace with the final
// brand palette (crimson/gold direction, per Ali's design taste).
private val LightColors = lightColorScheme(
    primary = Color(0xFFD42B3F),
    secondary = Color(0xFFE3A72F),
    background = Color(0xFFFAF5EB),
    surface = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD42B3F),
    secondary = Color(0xFFE3A72F)
)

@Composable
fun TypeMotionTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
