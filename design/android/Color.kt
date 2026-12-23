package com.diecastgarage.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// DieCast Garage colours. Mirrors design/web/tokens.css; change both together.

// Ground and surfaces
val Ground = Color(0xFFF4F4F2)
val Surface = Color(0xFFFFFFFF)
val Surface2 = Color(0xFFEDEDE9)
val Outline = Color(0xFFD6D6D0)
val OutlineSoft = Color(0xFFE6E6E1)
val Ink = Color(0xFF141414)
val Ink2 = Color(0xFF55554F)

// Primary action: classic orange track. Text on it is always Ink.
val Track = Color(0xFFFF6B1A)
val TrackPress = Color(0xFFE85A0C)
val TrackSoft = Color(0xFFFFE6D6)
val OnTrackSoft = Color(0xFF7A2E00)

// Rare only (Treasure Hunt / Super Treasure Hunt)
val Rare = Color(0xFFE4002B)
val RareSoft = Color(0xFFFFE1E6)

// Links, selection, focus
val Link = Color(0xFF0049FF)
val LinkSoft = Color(0xFFE3EBFF)
val OnLinkSoft = Color(0xFF0033B3)

// Status
val Ok = Color(0xFF0E7A43)
val OkSoft = Color(0xFFDDF3E6)
val Warn = Color(0xFF8A5300)
val WarnSoft = Color(0xFFFFF0D1)
val ErrorRed = Color(0xFFB3261E)
val ErrorSoft = Color(0xFFF9DEDC)

/** Blister card colours by product line. Red is reserved for rare and is not in this list. */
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
    primary = Track,
    onPrimary = Ink,
    primaryContainer = TrackSoft,
    onPrimaryContainer = OnTrackSoft,
    secondary = Link,
    onSecondary = Color.White,
    secondaryContainer = LinkSoft,
    onSecondaryContainer = OnLinkSoft,
    tertiary = Rare,
    onTertiary = Color.White,
    tertiaryContainer = RareSoft,
    onTertiaryContainer = Color(0xFF7A0017),
    background = Ground,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Surface2,
    onSurfaceVariant = Ink2,
    surfaceContainerLowest = Surface,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = Surface2,
    surfaceContainerHighest = Color(0xFFE2E2DD),
    outline = Outline,
    outlineVariant = OutlineSoft,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorSoft,
    onErrorContainer = Color(0xFF601410),
    scrim = Color(0xFF141414),
)

/** Colours Material 3 has no role for. Read with DieCastTheme.extra. */
@Immutable
data class ExtraColors(
    val ok: Color = Ok,
    val okSoft: Color = OkSoft,
    val warn: Color = Warn,
    val warnSoft: Color = WarnSoft,
    val rare: Color = Rare,
    val link: Color = Link,
)

val LocalExtraColors = staticCompositionLocalOf { ExtraColors() }
