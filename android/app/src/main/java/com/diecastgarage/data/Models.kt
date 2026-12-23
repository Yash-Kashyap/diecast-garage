package com.diecastgarage.data

import androidx.compose.ui.graphics.Color
import com.diecastgarage.ui.theme.CardColor

enum class Silhouette { Coupe, Wagon, Muscle, Rod, Wedge, Truck }

/**
 * One car (a specific release). Prototype data only: names, numbers and series below are
 * placeholders for design review, not verified catalogue facts.
 */
data class Car(
    val id: String,
    val toyNumber: String,
    val name: String,
    val year: Int,
    val series: String,
    val numberInSeries: Int,
    val seriesTotal: Int,
    val line: String,
    val card: CardColor,
    val paint: Color,
    val shape: Silhouette,
    val rare: String? = null, // "TH" or "STH"
) {
    val badge: String get() = rare ?: "$numberInSeries/$seriesTotal"
}
