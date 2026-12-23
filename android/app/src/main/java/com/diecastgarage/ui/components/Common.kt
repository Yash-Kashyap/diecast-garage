package com.diecastgarage.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diecastgarage.data.Car
import com.diecastgarage.ui.theme.Ink
import com.diecastgarage.ui.theme.Ink2
import com.diecastgarage.ui.theme.Link
import com.diecastgarage.ui.theme.Outline
import com.diecastgarage.ui.theme.OutlineSoft
import com.diecastgarage.ui.theme.Rare
import com.diecastgarage.ui.theme.SurfaceTint
import com.diecastgarage.ui.theme.SurfaceWhite
import com.diecastgarage.ui.theme.Track

/** Wordmark: DIECAST in ink, GARAGE in orange, with a skewed orange track under it. */
@Composable
fun Wordmark(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            buildAnnotatedString {
                append("DIECAST ")
                withStyle(SpanStyle(color = Track)) { append("GARAGE") }
            },
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, letterSpacing = (-0.2).sp),
            color = Ink,
        )
        Canvas(Modifier.width(78.dp).height(4.dp)) {
            val skew = 6f
            drawPath(
                Path().apply { moveTo(skew, 0f); lineTo(size.width, 0f); lineTo(size.width - skew, size.height); lineTo(0f, size.height); close() },
                Track,
            )
        }
    }
}

@Composable
fun SectionHead(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 28.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title.uppercase(), style = MaterialTheme.typography.titleSmall, color = Ink, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(action, style = MaterialTheme.typography.labelMedium, color = Link, modifier = Modifier.clickable(onClick = onAction).padding(vertical = 14.dp, horizontal = 4.dp))
        }
    }
}

/** White panel with a hairline border (Material surface, 16dp corners). */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, OutlineSoft),
        content = content,
    )
}

@Composable
fun Tag(text: String, background: Color, content: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(6.dp)).background(background).padding(horizontal = 8.dp, vertical = 4.dp),
    ) { Text(text, style = MaterialTheme.typography.labelSmall, color = content) }
}

/** Series progress drawn as a segmented, slanted track. */
@Composable
fun TrackProgress(done: Int, total: Int, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        val gap = 3.dp.toPx()
        val skew = 3.dp.toPx()
        val w = (size.width - gap * (total - 1)) / total
        for (i in 0 until total) {
            val x = i * (w + gap)
            drawPath(
                Path().apply {
                    moveTo(x + skew, 0f); lineTo(x + w, 0f); lineTo(x + w - skew, size.height); lineTo(x, size.height); close()
                },
                if (i < done) Track else Outline,
            )
        }
    }
}

/** Two cards per row. Sample sizes are small, so a plain column is enough. */
@Composable
fun CardGrid(cars: List<Car>, modifier: Modifier = Modifier, card: @Composable (Car, Modifier) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        cars.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { card(it, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Small card-coloured thumbnail for list rows. */
@Composable
fun CarThumb(car: Car, modifier: Modifier = Modifier) {
    Box(
        modifier.size(width = 64.dp, height = 48.dp).clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 6.dp, bottomEnd = 6.dp)).background(car.card.card).padding(5.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(6.dp)).background(Color.White), contentAlignment = Alignment.Center) {
            CarArt(car.shape, car.paint, Modifier.fillMaxWidth(0.86f))
        }
    }
}

@Composable
fun QuietNotice(text: String, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = SurfaceTint) {
        Text(text, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium, color = Ink2)
    }
}

val RareRed = Rare
val BoldWeight = FontWeight.Bold
