// Adapted from lixiangyong9131/MEOW (GPL-3.0)
package com.zhuiju.tv.ui.meow

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object AppColors {
    /** Full-screen canvas. */
    val Background = Color(0xFF0E0E10)

    /** Top stop of subtle full-screen gradients and image placeholders behind backdrops. */
    val BackgroundRaised = Color(0xFF121214)

    /** Panels, cards, dialogs, and unfocused controls. */
    val Surface = Color(0xFF18181B)

    /** Focused panel rows when the control does not invert to white. */
    val SurfaceFocused = Color(0xFF27272B)

    /** Text fields and inset areas inside a [Surface]. */
    val Field = Color(0xFF101012)

    /** Image and skeleton placeholders. */
    val Placeholder = Color(0xFF232327)

    var Accent by mutableStateOf(Color(0xFFE50914))
        private set

    var AccentDark by mutableStateOf(Color(0xFF8C0610))
        private set

    var OnAccent by mutableStateOf(Color.White)
        private set

    var Highlight by mutableStateOf(Color(0xFFE50914))
        private set

    val Alert = Color(0xFFE50914)
    val PillScrim = Color.Black.copy(alpha = 0.62f)
    val Success = Color(0xFF46D369)
    val Warning = Color(0xFFF5B83D)
    val Error = Color(0xFFFF5A5F)
}

object AppShapes {
    val Badge = RoundedCornerShape(4.dp)
    val Control = RoundedCornerShape(14.dp)
    val Panel = RoundedCornerShape(16.dp)
    val Pill = RoundedCornerShape(50)
}

object AppSpacing {
    val ScreenEdge = 48.dp
}
