package com.diecastgarage.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

val DieCastShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),   // tags
    small = RoundedCornerShape(8.dp),        // chips, snackbar
    medium = RoundedCornerShape(12.dp),      // fields, notices
    large = RoundedCornerShape(16.dp),       // panels, list groups
    extraLarge = RoundedCornerShape(28.dp),  // bottom sheets
)

/** Blister card body: big top corners, smaller bottom corners. */
val BlisterShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
val BlisterHeroShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 16.dp, bottomEnd = 16.dp)

/**
 * Light theme only for v1 (owner decision). Dynamic colour is off on purpose:
 * the track orange is the brand and must not change with the wallpaper.
 */
@Composable
fun DieCastTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalExtraColors provides ExtraColors()) {
        MaterialTheme(
            colorScheme = DieCastLightColors,
            typography = DieCastTypography,
            shapes = DieCastShapes,
            content = content,
        )
    }
}

object DieCastTheme {
    val extra: ExtraColors
        @Composable @ReadOnlyComposable get() = LocalExtraColors.current
}
