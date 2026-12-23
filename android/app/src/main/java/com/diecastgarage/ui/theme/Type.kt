package com.diecastgarage.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.diecastgarage.R

// Archivo is a variable font (OFL). One file per style, weight picked with variation settings.
@OptIn(ExperimentalTextApi::class)
private fun upright(weight: Int) = Font(
    R.font.archivo, FontWeight(weight), FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

@OptIn(ExperimentalTextApi::class)
private fun italic(weight: Int) = Font(
    R.font.archivo_italic, FontWeight(weight), FontStyle.Italic,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Archivo = FontFamily(
    upright(400), upright(500), upright(700), upright(800), upright(900),
    italic(900),
)

private val Display = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)

/** Headings are Archivo Black Italic and are uppercased at the call site. */
val DieCastTypography = Typography(
    displaySmall = Display.copy(fontSize = 34.sp, lineHeight = 34.sp, letterSpacing = (-0.01).em),
    headlineMedium = Display.copy(fontSize = 26.sp, lineHeight = 28.sp),
    titleLarge = Display.copy(fontSize = 18.sp, lineHeight = 21.sp),
    titleMedium = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp),
    titleSmall = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.08.em),
    bodyLarge = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp, fontFeatureSettings = "tnum"),
    bodyMedium = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, fontFeatureSettings = "tnum"),
    bodySmall = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum"),
    labelLarge = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 14.sp),
)

/** Toy number: tracked caps. */
val CodeStyle = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, lineHeight = 12.sp, letterSpacing = 0.08.em, fontFeatureSettings = "tnum")

/** Card collector-number badge ("3/10", "TH"). */
val BadgeStyle = Display.copy(fontSize = 12.sp, fontFeatureSettings = "tnum")
