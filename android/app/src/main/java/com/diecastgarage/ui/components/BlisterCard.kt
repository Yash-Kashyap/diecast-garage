package com.diecastgarage.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.diecastgarage.data.Car
import com.diecastgarage.ui.theme.BadgeStyle
import com.diecastgarage.ui.theme.BlisterHeroShape
import com.diecastgarage.ui.theme.BlisterShape
import com.diecastgarage.ui.theme.CodeStyle
import com.diecastgarage.ui.theme.Ground
import com.diecastgarage.ui.theme.Ink
import com.diecastgarage.ui.theme.Ink2
import com.diecastgarage.ui.theme.Outline
import com.diecastgarage.ui.theme.SurfaceTint
import com.diecastgarage.ui.theme.SurfaceWhite

/**
 * The signature component: a car on its own blister card, as on the shop peg.
 * Twin of `.bc` in design/web/components.css.
 *
 * @param missing true for wishlist / not-owned cars: outline card with a faded picture.
 * @param footer small tags under the name (quantity, line).
 */
@Composable
fun BlisterCard(
    car: Car,
    modifier: Modifier = Modifier,
    missing: Boolean = false,
    hero: Boolean = false,
    onClick: (() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val cardColor = if (missing) SurfaceWhite else car.card.card
    val onCard = if (missing) Ink2 else car.card.onCard
    val shape = if (hero) BlisterHeroShape else BlisterShape
    val tabShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    val badgeSize = if (hero) 52.dp else 38.dp

    Box(
        modifier
            .semantics(mergeDescendants = true) {
                contentDescription = listOf(car.name, car.toyNumber, car.series, car.badge).joinToString(", ")
            }
            .padding(top = 14.dp),
    ) {
        // Hang tab with peg hole
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-14).dp)
                .fillMaxWidth(0.46f)
                .height(if (hero) 30.dp else 24.dp)
                .clip(tabShape)
                .background(cardColor)
                .then(if (missing) Modifier.border(2.dp, Outline, tabShape) else Modifier),
        ) {
            Box(
                Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                    .size(width = 30.dp, height = 8.dp).clip(RoundedCornerShape(4.dp)).background(Ground),
            )
        }

        Surface(
            onClick = onClick ?: {},
            enabled = onClick != null,
            shape = shape,
            color = cardColor,
            contentColor = onCard,
            shadowElevation = if (missing) 0.dp else 1.dp,
            border = if (missing) BorderStroke(2.dp, Outline) else null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(start = 10.dp, end = 10.dp, top = if (hero) 22.dp else 18.dp, bottom = if (hero) 16.dp else 12.dp)) {
                // Bubble: pale window holding the car, with one diagonal sheen
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (missing) SurfaceTint else Color.White.copy(alpha = 0.94f))
                        .drawWithContent {
                            drawContent()
                            if (!missing) {
                                drawRect(
                                    Brush.linearGradient(
                                        0.0f to Color.Transparent, 0.18f to Color.Transparent,
                                        0.24f to Color.White.copy(alpha = 0.7f), 0.36f to Color.Transparent,
                                        start = Offset(0f, 0f), end = Offset(size.width, size.height * 0.6f),
                                    ),
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    CarArt(car.shape, car.paint, Modifier.fillMaxWidth(0.82f).then(if (missing) Modifier.alpha(0.35f) else Modifier))
                }

                Column(Modifier.padding(top = 10.dp, start = 2.dp, end = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (hero) "${car.toyNumber} \u00B7 ${car.year}".uppercase() else car.toyNumber.uppercase(),
                        style = CodeStyle,
                    )
                    Text(
                        car.name.uppercase(),
                        style = if (hero) MaterialTheme.typography.headlineMedium
                        else MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp, lineHeight = 16.sp),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (hero || footer == null) Text(car.series, style = MaterialTheme.typography.labelSmall)
                    if (footer != null) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { footer() }
                }
            }
        }

        // Collector-number badge
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-8).dp, y = (-10).dp)
                .size(badgeSize)
                .shadow(1.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) { Text(car.badge, style = BadgeStyle, color = Ink) }
    }
}
