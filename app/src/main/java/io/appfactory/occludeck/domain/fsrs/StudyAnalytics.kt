package io.appfactory.occludeck.domain.fsrs

import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardState
import io.appfactory.occludeck.domain.model.Rating
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/** One cell in the study streak heatmap. */
data class HeatmapDay(val dayStartMs: Long, val label: String, val count: Int)

/** Predicted retrievability point on the FSRS-5 forgetting curve. */
data class RetentionCurvePoint(val day: Int, val averageRetrievability: Double, val matureRetrievability: Double)

/** Snapshot of FSRS-5 progress, streaks, retention, and card maturity. */
data class StudyStatsSnapshot(
    val totalCards: Int,
    val newCards: Int,
    val learningCards: Int,
    val reviewCards: Int,
    val matureCards: Int,
    val dueNow: Int,
    val reviewsToday: Int,
    val totalReviews: Int,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val overallRetentionPct: Int,
    val matureRetentionPct: Int,
    val avgStabilityDays: Double,
    val avgRetrievabilityPct: Int,
    val ratingCounts: Map<Rating, Int>,
    val heatmapDays: List<HeatmapDay>,
    val forgettingCurve: List<RetentionCurvePoint>,
)

/** Minimal log projection decoupled from Room entities. */
data class ReviewEvent(val rating: Int, val stateBefore: CardState, val reviewedAt: Long, val stability: Double)

/** Pure-Kotlin FSRS-5 retention, streak, and heatmap analytics calculator. */
object StudyAnalytics {
    private const val HEATMAP_DAYS = 84
    private const val CURVE_DAYS = 30
    private const val MATURE_STABILITY_DAYS = 21.0

    fun compute(cards: List<Card>, logs: List<ReviewEvent>, now: Long, fsrs: Fsrs5 = Fsrs5()): StudyStatsSnapshot {
        val todayStart = startOfDay(now)
        val newCards = cards.count { it.state == CardState.NEW }
        val learningCards = cards.count { it.state == CardState.LEARNING || it.state == CardState.RELEARNING }
        val reviewCards = cards.count { it.state == CardState.REVIEW }
        val matureCards = cards.count { it.state == CardState.REVIEW && it.stability >= MATURE_STABILITY_DAYS }
        val dueNow = cards.count { it.state != CardState.NEW && it.due <= now }

        val dayBuckets = buildDayBuckets(logs)
        val reviewsToday = dayBuckets[todayStart] ?: 0
        val (currentStreak, longestStreak) = computeStreaks(dayBuckets, todayStart)
        val heatmap = buildHeatmap(dayBuckets, todayStart)

        val ratingCounts = Rating.entries.associateWith { r -> logs.count { it.rating == r.value } }
        val overallRetention = passRatePct(logs)
        val matureRetention = passRatePct(logs.filter { it.stateBefore == CardState.REVIEW })

        val activeStabilities = cards.filter { it.stability > 0.0 }
        val avgStability =
            if (activeStabilities.isEmpty()) 0.0 else activeStabilities.map { it.stability }.average()
        val avgRetrievability =
            if (activeStabilities.isEmpty()) {
                100
            } else {
                val avgR =
                    activeStabilities.map { c ->
                        val msSince = c.lastReview?.let { (now - it).coerceAtLeast(0L) } ?: 0L
                        fsrs.retrievability(msSince / Fsrs5.DAY_MS.toDouble(), c.stability)
                    }.average()
                (avgR * 100.0).roundToInt().coerceIn(0, 100)
            }

        val curve = buildForgettingCurve(avgStability.coerceAtLeast(3.0), fsrs)

        return StudyStatsSnapshot(
            totalCards = cards.size,
            newCards = newCards,
            learningCards = learningCards,
            reviewCards = reviewCards,
            matureCards = matureCards,
            dueNow = dueNow,
            reviewsToday = reviewsToday,
            totalReviews = logs.size,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            overallRetentionPct = overallRetention,
            matureRetentionPct = matureRetention,
            avgStabilityDays = avgStability,
            avgRetrievabilityPct = avgRetrievability,
            ratingCounts = ratingCounts,
            heatmapDays = heatmap,
            forgettingCurve = curve,
        )
    }

    private fun passRatePct(logs: List<ReviewEvent>): Int {
        if (logs.isEmpty()) return 0
        val passed = logs.count { it.rating >= Rating.HARD.value }
        return ((passed * 100.0) / logs.size).roundToInt().coerceIn(0, 100)
    }

    private fun buildDayBuckets(logs: List<ReviewEvent>): Map<Long, Int> {
        val buckets = HashMap<Long, Int>()
        for (log in logs) {
            val day = startOfDay(log.reviewedAt)
            buckets[day] = (buckets[day] ?: 0) + 1
        }
        return buckets
    }

    private fun computeStreaks(buckets: Map<Long, Int>, todayStart: Long): Pair<Int, Int> {
        val activeDays = buckets.filterValues { it > 0 }.keys.sorted()
        if (activeDays.isEmpty()) return 0 to 0
        var longest = 1
        var run = 1
        for (i in 1 until activeDays.size) {
            if (isNextCalendarDay(activeDays[i - 1], activeDays[i])) {
                run++
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }
        var current = 0
        var cursor = if ((buckets[todayStart] ?: 0) > 0) todayStart else previousDay(todayStart)
        while ((buckets[cursor] ?: 0) > 0) {
            current++
            cursor = previousDay(cursor)
        }
        return current to longest
    }

    private fun buildHeatmap(buckets: Map<Long, Int>, todayStart: Long): List<HeatmapDay> {
        val cal = Calendar.getInstance().apply { timeInMillis = todayStart }
        cal.add(Calendar.DAY_OF_YEAR, -(HEATMAP_DAYS - 1))
        val out = ArrayList<HeatmapDay>(HEATMAP_DAYS)
        repeat(HEATMAP_DAYS) {
            val dayStart = cal.timeInMillis
            val month = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.US) ?: ""
            val dom = cal.get(Calendar.DAY_OF_MONTH)
            out += HeatmapDay(dayStart, "$month $dom", buckets[dayStart] ?: 0)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return out
    }

    private fun buildForgettingCurve(avgStability: Double, fsrs: Fsrs5): List<RetentionCurvePoint> {
        val matureStab = maxOf(avgStability * 2.5, MATURE_STABILITY_DAYS)
        return (0..CURVE_DAYS).map { day ->
            RetentionCurvePoint(
                day = day,
                averageRetrievability = fsrs.retrievability(day.toDouble(), avgStability),
                matureRetrievability = fsrs.retrievability(day.toDouble(), matureStab),
            )
        }
    }

    fun startOfDay(timestampMs: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun previousDay(dayStartMs: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = dayStartMs }
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return cal.timeInMillis
    }

    private fun isNextCalendarDay(prevDayStart: Long, nextDayStart: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = prevDayStart }
        cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis == nextDayStart
    }
}
