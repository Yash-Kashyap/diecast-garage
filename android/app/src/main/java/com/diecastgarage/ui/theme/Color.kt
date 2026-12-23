package com.diecastgarage.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Mirrors design/web/tokens.css and DESIGN.md. Change them together.
val Ground = Color(0xFFF4F4F2)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceTint = Color(0xFFEDEDE9)
val Outline = Color(0xFFD6D6D0)
val OutlineSoft = Color(0xFFE6E6E1)
val Ink = Color(0xFF141414)
val Ink2 = Color(0xFF55554F)

val Track = Color(0xFFFF6B1A)
val TrackSoft = Color(0xFFFFE6D6)
val OnTrackSoft = Color(0xFF7A2E00)

val Rare = Color(0xFFE4002B)

val Link = Color(0xFF0049FF)
val LinkSoft = Color(0xFFE3EBFF)
val OnLinkSoft = Color(0xFF0033B3)

val Ok = Color(0xFF0E7A43)
val OkSoft = Color(0xFFDDF3E6)
val Warn = Color(0xFF8A5300)
val WarnSoft = Color(0xFFFFF0D1)
val ErrorRed = Color(0xFFB3261E)

/** Blister card colours by product line. Red is reserved for rare cars (Rare). */
enum class CardColor(val card: Color, val onCard: Color) {
    Mainline(Color(0xFF1E4FD8), Color.White),
    Premium(Color(0xFF1B1B1B), Color.White),
    Teal(Color(0xFF0B7F77), Color.White),
    Purple(Color(0xFF6A3FD0), Color.White),
    Green(Color(0xFF2C7A35), Color.White),
    Yellow(Color(0xFFF2B705), Ink),
    Silver(Color(0xFF6F757E), Color.White),
    Rare(Color(0xFFE4002B), Color.White),
}

val DieCastLightColors = lightColorScheme(
    primary = Track, onPrimary = Ink,
    primaryContainer = TrackSoft, onPrimaryContainer = OnTrackSoft,
    secondary = Link, onSecondary = Color.White,
    secondaryContainer = LinkSoft, onSecondaryContainer = OnLinkSoft,
    tertiary = Rare, onTertiary = Color.White,
    background = Ground, onBackground = Ink,
    surface = SurfaceWhite, onSurface = Ink,
    surfaceVariant = SurfaceTint, onSurfaceVariant = Ink2,
    surfaceContainerLowest = SurfaceWhite, surfaceContainerLow = SurfaceWhite,
    surfaceContainer = SurfaceWhite, surfaceContainerHigh = SurfaceTint,
    surfaceContainerHighest = Color(0xFFE2E2DD),
    outline = Outline, outlineVariant = OutlineSoft,
    error = ErrorRed, onError = Color.White,
)
