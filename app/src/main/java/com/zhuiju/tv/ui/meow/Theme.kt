// Adapted from lixiangyong9131/MEOW (GPL-3.0)
package com.zhuiju.tv.ui.meow

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Reduces image and animation work on low-power TV boxes. Provided by MainActivity. */
val LocalLightweightUi = staticCompositionLocalOf { false }

@Composable
fun ShieldStreamTheme(
    content: @Composable () -> Unit,
) {
    val accent = AppColors.Accent
    val onAccent = AppColors.OnAccent
    val accentDark = AppColors.AccentDark
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accentDark,
            background = AppColors.Background,
            onBackground = Color.White,
            surface = AppColors.Surface,
            onSurface = Color.White,
        ),
        content = content,
    )
}
