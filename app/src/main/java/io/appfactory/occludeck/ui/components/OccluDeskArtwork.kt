package io.appfactory.occludeck.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.occludeck.R
import io.appfactory.occludeck.ui.theme.DeckTheme
import io.appfactory.occludeck.ui.theme.TabularMono

/** Bespoke tactile index-card desk illustration for Auth & Plan hero headers. */
@Composable
fun OccluDeskHeroIllustration(modifier: Modifier = Modifier) {
    val deck = DeckTheme.colors
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outlineVariant
    val textMeasurer = rememberTextMeasurer()
    val heroCd = stringResource(R.string.artwork_hero_cd)

    Canvas(
        modifier =
        modifier.semantics {
            contentDescription = heroCd
        },
    ) {
        val w = size.width
        val h = size.height
        val cardW = w * 0.72f
        val cardH = h * 0.76f
        val left = (w - cardW) * 0.5f
        val top = (h - cardH) * 0.52f
        val corner = CornerRadius(12.dp.toPx(), 12.dp.toPx())

        drawTiltedBackCard(
            fill = deck.desk,
            outline = outline,
            topLeft = Offset(left, top),
            cardSize = Size(cardW, cardH),
            corner = corner,
            pivot = Offset(w * 0.5f, h * 0.5f),
        )

        drawRoundRect(color = deck.card, topLeft = Offset(left, top), size = Size(cardW, cardH), cornerRadius = corner)
        drawRoundRect(
            color = outline,
            topLeft = Offset(left, top),
            size = Size(cardW, cardH),
            cornerRadius = corner,
            style = Stroke(width = 1.5.dp.toPx()),
        )

        val marginX = left + cardW * 0.14f
        drawLine(deck.margin, Offset(marginX, top), Offset(marginX, top + cardH), strokeWidth = 1.8.dp.toPx())
        val headerY = top + cardH * 0.24f
        drawLine(primary.copy(alpha = 0.6f), Offset(left, headerY), Offset(left + cardW, headerY), 2.dp.toPx())

        for (i in 1..3) {
            val lineY = headerY + (cardH * 0.18f) * i
            drawLine(deck.rule, Offset(left, lineY), Offset(left + cardW, lineY), strokeWidth = 1.dp.toPx())
        }

        val maskW = cardW * 0.48f
        val maskH = cardH * 0.24f
        val maskTopLeft = Offset(marginX + cardW * 0.12f, headerY + cardH * 0.14f)
        drawRoundRect(
            color = deck.again,
            topLeft = maskTopLeft,
            size = Size(maskW, maskH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
        val glyph =
            textMeasurer.measure(
                "?",
                style = TextStyle(fontFamily = TabularMono, fontWeight = FontWeight.Bold, fontSize = 15.sp),
            )
        drawText(
            textLayoutResult = glyph,
            color = deck.onRating,
            topLeft =
            Offset(
                maskTopLeft.x + (maskW - glyph.size.width) / 2f,
                maskTopLeft.y + (maskH - glyph.size.height) / 2f,
            ),
        )
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawTiltedBackCard(
    fill: Color,
    outline: Color,
    topLeft: Offset,
    cardSize: Size,
    corner: CornerRadius,
    pivot: Offset,
) {
    rotate(degrees = -5.5f, pivot = pivot) {
        val shifted = Offset(topLeft.x - 8.dp.toPx(), topLeft.y + 4.dp.toPx())
        drawRoundRect(color = fill, topLeft = shifted, size = cardSize, cornerRadius = corner)
        drawRoundRect(
            color = outline,
            topLeft = shifted,
            size = cardSize,
            cornerRadius = corner,
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}

/** Circular initials avatar matching OccluDeck's archival ink palette. */
@Composable
fun AccountInitialsBadge(displayName: String, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val initials =
        displayName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "OD" }
    Box(
        modifier =
        modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
