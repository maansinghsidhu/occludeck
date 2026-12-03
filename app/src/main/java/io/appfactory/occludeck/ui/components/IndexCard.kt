package io.appfactory.occludeck.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.occludeck.domain.text.LineKind
import io.appfactory.occludeck.domain.text.MarkdownParser
import io.appfactory.occludeck.ui.theme.DeckTheme
import io.appfactory.occludeck.ui.theme.DisplaySerif
import io.appfactory.occludeck.ui.theme.TabularMono
import kotlin.math.abs

/** A physical index card: alabaster surface, ruled lines and a crimson margin rule. */
@Composable
fun IndexCard(modifier: Modifier = Modifier, ruled: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val deck = DeckTheme.colors
    val ink = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = deck.card,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier =
            Modifier
                .drawBehind {
                    if (ruled) {
                        val spacing = 28.dp.toPx()
                        var y = 64.dp.toPx()
                        while (y < size.height) {
                            drawLine(deck.rule, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                            y += spacing
                        }
                        val headerEnd = Offset(size.width, 36.dp.toPx())
                        drawLine(ink.copy(alpha = 0.55f), Offset(0f, 36.dp.toPx()), headerEnd, 2.dp.toPx())
                        val marginX =
                            if (layoutDirection == LayoutDirection.Rtl) {
                                size.width - 30.dp.toPx()
                            } else {
                                30.dp.toPx()
                            }
                        drawLine(deck.margin, Offset(marginX, 0f), Offset(marginX, size.height), 1.5.dp.toPx())
                    }
                }
                .padding(start = if (ruled) 44.dp else 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
            content = content,
        )
    }
}

/** Renders the Markdown + LaTeX subset with the deck's typography and the crimson study highlight. */
@Composable
fun RichText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val deck = DeckTheme.colors
    val highlightBg = MaterialTheme.colorScheme.secondaryContainer
    val highlightFg = MaterialTheme.colorScheme.onSecondaryContainer
    val lines = remember(markdown) { MarkdownParser.parse(markdown) }
    Column(modifier = modifier, verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
        lines.forEach { line ->
            val annotated = buildLineText(line, deck, highlightBg, highlightFg)
            when (line.kind) {
                LineKind.RULE -> {
                    val ruleMod = Modifier.fillMaxWidth().padding(vertical = 6.dp).background(deck.rule)
                    Box(ruleMod.padding(0.5.dp))
                }
                LineKind.HEADING -> {
                    val headingSp = if (style.fontSize.isSp) style.fontSize.value + 4f else 20f
                    BasicText(
                        annotated,
                        style = style.copy(fontFamily = DisplaySerif, fontSize = headingSp.sp, color = color),
                    )
                }
                else -> BasicText(annotated, style = style.copy(color = color))
            }
        }
    }
}

private fun buildLineText(
    line: io.appfactory.occludeck.domain.text.RichLine,
    deck: io.appfactory.occludeck.ui.theme.DeckColors,
    highlightBg: Color,
    highlightFg: Color,
): AnnotatedString = buildAnnotatedString {
    if (line.kind == LineKind.BULLET) append("•  ")
    line.spans.forEach { span ->
        val bg =
            when {
                span.highlight -> highlightBg
                span.code -> deck.rule
                else -> Color.Unspecified
            }
        val spanStyle =
            SpanStyle(
                fontWeight = if (span.bold) FontWeight.SemiBold else null,
                fontStyle = if (span.italic) FontStyle.Italic else null,
                fontFamily = if (span.code || span.math) TabularMono else null,
                background = bg,
                color = if (span.highlight) highlightFg else Color.Unspecified,
            )
        withStyle(spanStyle) { append(span.text) }
    }
}

/** Spring-physics card flip with a paper-tick haptic at the 90 degree mid-point. */
@Composable
fun FlipCard(
    flipped: Boolean,
    modifier: Modifier = Modifier,
    onMidpoint: () -> Unit = {},
    front: @Composable () -> Unit,
    back: @Composable () -> Unit,
) {
    val rotation = remember { Animatable(if (flipped) 180f else 0f) }
    var crossed by remember { mutableStateOf(false) }
    LaunchedEffect(flipped) {
        val target = if (flipped) 180f else 0f
        if (rotation.value == target) return@LaunchedEffect
        crossed = false
        rotation.animateTo(target, spring(dampingRatio = 0.62f, stiffness = 260f, visibilityThreshold = 0.5f)) {
            val passed = if (flipped) value >= 90f else value <= 90f
            if (!crossed && passed) {
                crossed = true
                onMidpoint()
            }
        }
    }
    Box(
        modifier =
        modifier.graphicsLayer {
            rotationY = rotation.value
            cameraDistance = 14f * density
        },
    ) {
        if (abs(rotation.value) <= 90f) {
            front()
        } else {
            Box(Modifier.graphicsLayer { rotationY = 180f }) { back() }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}
