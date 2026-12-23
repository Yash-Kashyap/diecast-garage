package com.diecastgarage.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.diecastgarage.R

// Archivo static TTFs go in app/src/main/res/font/ (Google Fonts, OFL licence):
// archivo_regular.ttf, archivo_medium.ttf, archivo_bold.ttf, archivo_extrabold.ttf, archivo_black_italic.ttf
val Archivo = FontFamily(
    Font(R.font.archivo_regular, FontWeight.Normal),
    Font(R.font.archivo_medium, FontWeight.Medium),
    Font(R.font.archivo_bold, FontWeight.Bold),
    Font(R.font.archivo_extrabold, FontWeight.ExtraBold),
    Font(R.font.archivo_black_italic, FontWeight.Black, FontStyle.Italic),
)

private val Display = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)

/**
 * Material type roles with the brand face. Headings are Archivo Black Italic and are
 * written in UPPERCASE at the call site (text.uppercase()), so screen readers get normal case.
 */
val DieCastTypography = Typography(
    displaySmall = Display.copy(fontSize = 34.sp, lineHeight = 34.sp, letterSpacing = (-0.01).em),
    headlineMedium = Display.copy(fontSize = 26.sp, lineHeight = 28.sp),
    titleLarge = Display.copy(fontSize = 18.sp, lineHeight = 21.sp),
    titleMedium = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp),
    titleSmall = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.08.em), // section heads, uppercase
    bodyLarge = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 14.sp),
)

/** Toy number / code style: tabular, tracked caps. */
val CodeStyle = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, letterSpacing = 0.08.em, fontFeatureSettings = "tnum")

/** Card collector-number badge ("3/10", "TH"). */
val BadgeStyle = Display.copy(fontSize = 12.sp, textAlign = TextAlign.Center, fontFeatureSettings = "tnum")
