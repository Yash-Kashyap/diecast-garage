package com.diecastgarage.ui.components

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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diecastgarage.ui.theme.BadgeStyle
import com.diecastgarage.ui.theme.BlisterHeroShape
import com.diecastgarage.ui.theme.BlisterShape
import com.diecastgarage.ui.theme.CardColor
import com.diecastgarage.ui.theme.CodeStyle
import com.diecastgarage.ui.theme.Ground
import com.diecastgarage.ui.theme.Ink
import com.diecastgarage.ui.theme.Ink2
import com.diecastgarage.ui.theme.Outline
import com.diecastgarage.ui.theme.Surface2

/**
 * The signature component: a car shown on its own blister card, as on the shop peg.
 * Twin of `.bc` in design/web/components.css.
 *
 * @param badge collector number ("3/10") or rare code ("TH", "STH"); null hides it.
 * @param missing true for wishlist / not-owned cars: outline card, faded image.
 * @param image the car picture (photo or illustration) drawn inside the bubble.
 * @param footer optional tags under the name (quantity, line, condition).
 */
@Composable
fun BlisterCard(
    toyNumber: String,
    name: String,
    series: String?,
    color: CardColor,
    modifier: Modifier = Modifier,
    badge: String? = null,
    missing: Boolean = false,
    hero: Boolean = false,
    onClick: (() -> Unit)? = null,
    image: @Composable () -> Unit,
    footer: (@Composable () -> Unit)? = null,
) {
    val cardColor = if (missing) MaterialTheme.colorScheme.surface else color.card
    val onCard = if (missing) Ink2 else color.onCard
    val shape = if (hero) BlisterHeroShape else BlisterShape
    val tabHeight = if (hero) 30.dp else 24.dp

    Box(
        modifier
            .semantics(mergeDescendants = true) { contentDescription = listOfNotNull(name, toyNumber, series, badge).joinToString(", ") }
            .padding(top = 14.dp),
    ) {
        // Hang tab with peg hole
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-14).dp)
                .fillMaxWidth(0.46f)
                .height(tabHeight)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(cardColor)
                .then(if (missing) Modifier.border(2.dp, Outline, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)) else Modifier),
        ) {
            Box(
                Modifier.align(Alignment.TopCenter).padding(top = 4.dp)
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
            border = if (missing) androidx.compose.foundation.BorderStroke(2.dp, Outline) else null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(start = 10.dp, end = 10.dp, top = if (hero) 22.dp else 18.dp, bottom = if (hero) 16.dp else 12.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (missing) Surface2 else Color.White.copy(alpha = 0.92f))
                        .then(if (missing) Modifier.alpha(0.4f) else Modifier),
                    contentAlignment = Alignment.Center,
                ) { image() }

                Column(Modifier.padding(top = 10.dp, start = 2.dp, end = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(toyNumber.uppercase(), style = CodeStyle)
                    Text(
                        name.uppercase(),
                        style = if (hero) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize * 0.84f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (series != null) Text(series, style = MaterialTheme.typography.labelSmall)
                    if (footer != null) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { footer() }
                }
            }
        }

        if (badge != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-8).dp, y = (-10).dp)
                    .size(if (hero) 52.dp else 38.dp)
                    .shadow(1.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) { Text(badge, style = BadgeStyle, color = Ink) }
        }
    }
}
