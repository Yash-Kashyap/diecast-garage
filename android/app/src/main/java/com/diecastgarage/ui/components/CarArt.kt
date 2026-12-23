package com.diecastgarage.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.diecastgarage.data.Silhouette

private class Shape(val body: String, val glass: String)

private val shapes = mapOf(
    Silhouette.Coupe to Shape(
        "M8 54C8 46 14 42 24 40L52 36 74 22C80 18 88 16 98 16H128C138 16 146 20 152 26L162 36 184 40C192 42 196 46 196 52V58H8Z",
        "M80 24 98 20H126L146 34H72Z",
    ),
    Silhouette.Wagon to Shape(
        "M8 52C8 44 14 42 22 40L46 36 62 20H160C168 20 172 24 176 30L186 40C192 44 196 48 196 54V58H8Z",
        "M66 24H104V36H56ZM110 24H158L170 36H110Z",
    ),
    Silhouette.Muscle to Shape(
        "M8 52C8 46 12 42 20 41L60 38 82 26H134L156 38 188 41C194 42 196 46 196 52V58H8Z",
        "M88 30H130L146 38H80Z",
    ),
    Silhouette.Rod to Shape(
        "M10 50 30 44 70 42 90 28H130L136 42 190 44 192 56H10Z",
        "M96 32H126L128 42H92Z",
    ),
    Silhouette.Wedge to Shape(
        "M8 50 40 40 100 32H150L196 46V58H8Z",
        "M104 36H146L160 42H96Z",
    ),
    Silhouette.Truck to Shape(
        "M8 40H110V20H150L170 34 196 38V58H8Z",
        "M116 24H148L162 34H116Z",
    ),
)

private val Glass = Color(0xFFA9C8E8)
private val Tyre = Color(0xFF141414)
private val Hub = Color(0xFFC9C9C4)

/** Side-profile die-cast illustration, drawn from vector paths (200 x 80 design units). */
@Composable
fun CarArt(shape: Silhouette, paint: Color, modifier: Modifier = Modifier) {
    val parsed = remember(shape) {
        val s = shapes.getValue(shape)
        PathParser().parsePathString(s.body).toPath() to PathParser().parsePathString(s.glass).toPath()
    }
    Canvas(modifier.aspectRatio(200f / 80f)) {
        val k = size.width / 200f
        withTransform({ scale(k, k, pivot = Offset.Zero) }) {
            drawPath(parsed.first, paint)
            drawPath(parsed.second, Glass)
            drawCircle(Tyre, 14f, Offset(48f, 58f)); drawCircle(Tyre, 14f, Offset(158f, 58f))
            drawCircle(Hub, 6f, Offset(48f, 58f)); drawCircle(Hub, 6f, Offset(158f, 58f))
        }
    }
}
