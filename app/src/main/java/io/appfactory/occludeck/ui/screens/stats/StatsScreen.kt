package io.appfactory.occludeck.ui.screens.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.domain.fsrs.HeatmapDay
import io.appfactory.occludeck.domain.fsrs.RetentionCurvePoint
import io.appfactory.occludeck.domain.fsrs.StudyStatsSnapshot
import io.appfactory.occludeck.domain.model.Rating
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.SectionLabel
import io.appfactory.occludeck.ui.theme.DeckTheme
import java.util.Locale

@Composable
fun StatsScreen(controller: StatsViewModel, modifier: Modifier = Modifier) {
    val stats by controller.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("FSRS-5 Retention & Streaks", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${stats.totalReviews} lifetime reviews · ${stats.dueNow} due right now",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { HeroMetricsCard(stats) }
        item { StreakHeatmapCard(stats) }
        item { ForgettingCurveCard(stats) }
        item { MaturityAndRatingsCard(stats) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun HeroMetricsCard(stats: StudyStatsSnapshot) {
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Memory Telemetry")
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MetricCell("Streak", "${stats.currentStreakDays}d", Modifier.weight(1f))
            MetricCell("Best", "${stats.longestStreakDays}d", Modifier.weight(1f))
            MetricCell("Today", "${stats.reviewsToday}", Modifier.weight(1f))
            MetricCell("Recall", "${stats.avgRetrievabilityPct}%", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MetricCell("Avg Stability", "${"%.1f".format(Locale.US, stats.avgStabilityDays)}d", Modifier.weight(1f))
            MetricCell("Pass Rate", "${stats.overallRetentionPct}%", Modifier.weight(1f))
            MetricCell("Mature Pass", "${stats.matureRetentionPct}%", Modifier.weight(1f))
            MetricCell("Total Cards", "${stats.totalCards}", Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StreakHeatmapCard(stats: StudyStatsSnapshot) {
    val colors = DeckTheme.colors
    val ink = MaterialTheme.colorScheme.primary
    val active84 = stats.heatmapDays.sumOf { it.count }

    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel("84-Day Study Heatmap")
            Text("$active84 reviews", style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(10.dp))
        HeatmapGridCanvas(days = stats.heatmapDays, ink = ink, accent = colors.again, emptyColor = colors.desk)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Less  ", style = MaterialTheme.typography.labelSmall)
            listOf(colors.desk, ink.copy(alpha = 0.30f), ink.copy(alpha = 0.65f), ink, colors.again).forEach { tint ->
                Box(
                    modifier =
                    Modifier
                        .padding(horizontal = 2.dp)
                        .size(10.dp)
                        .background(tint, RoundedCornerShape(2.dp)),
                )
            }
            Text("  More", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun HeatmapGridCanvas(days: List<HeatmapDay>, ink: Color, accent: Color, emptyColor: Color) {
    val total = days.sumOf { it.count }
    val activeDays = days.count { it.count > 0 }
    Canvas(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(104.dp)
            .semantics {
                contentDescription = "84-day study heatmap: $total reviews across $activeDays active days"
            },
    ) {
        val cols = 12
        val rows = 7
        val gap = 4.dp.toPx()
        val cellW = (size.width - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows
        val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        days.take(cols * rows).forEachIndexed { idx, day ->
            val col = idx / rows
            val row = idx % rows
            val tint =
                when {
                    day.count == 0 -> emptyColor
                    day.count < 3 -> ink.copy(alpha = 0.30f)
                    day.count < 8 -> ink.copy(alpha = 0.65f)
                    day.count < 16 -> ink
                    else -> accent
                }
            drawRoundRect(
                color = tint,
                topLeft = Offset(col * (cellW + gap), row * (cellH + gap)),
                size = Size(cellW, cellH),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun ForgettingCurveCard(stats: StudyStatsSnapshot) {
    val colors = DeckTheme.colors
    val ink = MaterialTheme.colorScheme.primary

    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel("FSRS-5 Retention Curve (0–30d)", modifier = Modifier.weight(1f))
            Text("Target 90%", style = MaterialTheme.typography.labelSmall, color = colors.again, maxLines = 1)
        }
        Spacer(Modifier.height(10.dp))
        ForgettingCurveCanvas(
            points = stats.forgettingCurve,
            avgColor = ink,
            matureColor = colors.easy,
            targetColor = colors.again,
            gridColor = colors.rule,
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0d", style = MaterialTheme.typography.labelSmall)
            Text("Avg S vs Mature S", style = MaterialTheme.typography.labelSmall, color = colors.easy)
            Text("30d", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ForgettingCurveCanvas(
    points: List<RetentionCurvePoint>,
    avgColor: Color,
    matureColor: Color,
    targetColor: Color,
    gridColor: Color,
) {
    Canvas(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(136.dp)
            .semantics {
                contentDescription = "FSRS-5 30-day forgetting curve compared with 90 percent retention target"
            },
    ) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val targetY = h * (1f - 0.90f)
        drawLine(gridColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1.dp.toPx())
        drawLine(
            color = targetColor.copy(alpha = 0.65f),
            start = Offset(0f, targetY),
            end = Offset(w, targetY),
            strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
        )
        val avgPath = Path()
        val maturePath = Path()
        val maxDay = (points.last().day).coerceAtLeast(1)
        points.forEachIndexed { idx, pt ->
            val x = (pt.day.toFloat() / maxDay) * w
            val yAvg = h * (1f - pt.averageRetrievability.toFloat().coerceIn(0f, 1f))
            val yMat = h * (1f - pt.matureRetrievability.toFloat().coerceIn(0f, 1f))
            if (idx == 0) {
                avgPath.moveTo(x, yAvg)
                maturePath.moveTo(x, yMat)
            } else {
                avgPath.lineTo(x, yAvg)
                maturePath.lineTo(x, yMat)
            }
        }
        drawPath(maturePath, matureColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        drawPath(avgPath, avgColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun MaturityAndRatingsCard(stats: StudyStatsSnapshot) {
    val colors = DeckTheme.colors
    val maxRating = (stats.ratingCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)

    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Card Maturity")
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MetricCell("New", "${stats.newCards}", Modifier.weight(1f))
            MetricCell("Learning", "${stats.learningCards}", Modifier.weight(1f))
            MetricCell("Review", "${stats.reviewCards}", Modifier.weight(1f))
            MetricCell("Mature (21d+)", "${stats.matureCards}", Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        SectionLabel("Rating Distribution")
        Spacer(Modifier.height(6.dp))
        Rating.entries.forEach { rating ->
            val count = stats.ratingCounts[rating] ?: 0
            val tint =
                when (rating) {
                    Rating.AGAIN -> colors.again
                    Rating.HARD -> colors.hard
                    Rating.GOOD -> colors.good
                    Rating.EASY -> colors.easy
                }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    rating.label,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.widthIn(min = 52.dp),
                )
                LinearProgressIndicator(
                    progress = { count.toFloat() / maxRating },
                    color = tint,
                    trackColor = colors.desk,
                    modifier = Modifier.weight(1f).height(8.dp),
                )
                Text("$count", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
