package io.appfactory.occludeck

import io.appfactory.occludeck.domain.fsrs.Fsrs5
import io.appfactory.occludeck.domain.fsrs.MemoryState
import io.appfactory.occludeck.domain.fsrs.ReviewEvent
import io.appfactory.occludeck.domain.fsrs.StudyAnalytics
import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardState
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.Rating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class Fsrs5AndAnalyticsTest {
    private val fsrs = Fsrs5()
    private val baseNow = 1_700_000_000_000L

    @Test
    fun newCard_schedulesAgainHardToLearningAndGoodEasyToReview() {
        val preview = fsrs.preview(MemoryState(), baseNow)

        val again = preview.getValue(Rating.AGAIN)
        assertEquals(CardState.LEARNING, again.state)
        assertEquals(baseNow + Fsrs5.AGAIN_STEP_MS, again.due)
        assertEquals(1, again.reps)
        assertEquals(0, again.lapses)
        assertEquals(baseNow, again.lastReview)

        val hard = preview.getValue(Rating.HARD)
        assertEquals(CardState.LEARNING, hard.state)
        assertEquals(baseNow + Fsrs5.HARD_STEP_MS, hard.due)
        assertEquals(1, hard.reps)

        val good = preview.getValue(Rating.GOOD)
        assertEquals(CardState.REVIEW, good.state)
        assertTrue(good.due >= baseNow + Fsrs5.DAY_MS)
        assertTrue(good.stability > 0.0)

        val easy = preview.getValue(Rating.EASY)
        assertEquals(CardState.REVIEW, easy.state)
        assertTrue(easy.due > good.due)
        assertTrue(easy.stability > good.stability)
    }

    @Test
    fun learningCard_againStaysLearningAndGoodGraduatesToReview() {
        val learning = fsrs.review(MemoryState(), Rating.HARD, baseNow)
        val t2 = baseNow + Fsrs5.HARD_STEP_MS

        val again = fsrs.review(learning, Rating.AGAIN, t2)
        assertEquals(CardState.LEARNING, again.state)
        assertEquals(t2 + Fsrs5.AGAIN_STEP_MS, again.due)
        assertEquals(2, again.reps)

        val good = fsrs.review(learning, Rating.GOOD, t2)
        assertEquals(CardState.REVIEW, good.state)
        assertTrue(good.due >= t2 + Fsrs5.DAY_MS)
        assertEquals(2, good.reps)
    }

    @Test
    fun reviewCard_ordersHardBeforeGoodBeforeEasyAndAgainRelearns() {
        val card =
            MemoryState(
                state = CardState.REVIEW,
                due = baseNow,
                stability = 10.0,
                difficulty = 5.0,
                reps = 3,
                lapses = 1,
                lastReview = baseNow - 10 * Fsrs5.DAY_MS,
            )
        val preview = fsrs.preview(card, baseNow)

        val again = preview.getValue(Rating.AGAIN)
        assertEquals(CardState.RELEARNING, again.state)
        assertEquals(baseNow + Fsrs5.AGAIN_STEP_MS, again.due)
        assertEquals(2, again.lapses)
        assertTrue(again.stability < card.stability)

        val hard = preview.getValue(Rating.HARD)
        val good = preview.getValue(Rating.GOOD)
        val easy = preview.getValue(Rating.EASY)
        assertEquals(CardState.REVIEW, hard.state)
        assertEquals(CardState.REVIEW, good.state)
        assertEquals(CardState.REVIEW, easy.state)
        assertEquals(1, easy.lapses)
        assertTrue(hard.due >= baseNow + Fsrs5.DAY_MS)
        assertTrue(hard.due < good.due)
        assertTrue(good.due < easy.due)
    }

    @Test
    fun retrievability_decaysMonotonicallyAndMatchesRequestedRetentionAtStability() {
        assertEquals(0.0, fsrs.retrievability(5.0, 0.0), 1e-9)
        assertEquals(1.0, fsrs.retrievability(0.0, 10.0), 1e-9)
        assertEquals(0.9, fsrs.retrievability(10.0, 10.0), 1e-6)
        assertEquals(10, fsrs.intervalDays(10.0))

        val r1 = fsrs.retrievability(1.0, 10.0)
        val r5 = fsrs.retrievability(5.0, 10.0)
        val r10 = fsrs.retrievability(10.0, 10.0)
        val r30 = fsrs.retrievability(30.0, 10.0)
        assertTrue(r1 > r5 && r5 > r10 && r10 > r30)
    }

    @Test
    fun formatInterval_formatsSubMinuteMinutesHoursDaysMonthsYears() {
        assertEquals("<1m", Fsrs5.formatInterval(0L, 30_000L))
        assertEquals("1m", Fsrs5.formatInterval(0L, 60_000L))
        assertEquals("5m", Fsrs5.formatInterval(0L, 5 * 60_000L))
        assertEquals("2h", Fsrs5.formatInterval(0L, 2 * 3_600_000L))
        assertEquals("3d", Fsrs5.formatInterval(0L, 3 * Fsrs5.DAY_MS))
        assertEquals("2.1mo", Fsrs5.formatInterval(0L, 63 * Fsrs5.DAY_MS))
        assertEquals("2.0y", Fsrs5.formatInterval(0L, 730 * Fsrs5.DAY_MS))
    }

    @Test
    fun studyAnalytics_emptyInputs_produces84DayHeatmapAnd31CurvePoints() {
        val snap = StudyAnalytics.compute(emptyList(), emptyList(), baseNow, fsrs)

        assertEquals(0, snap.totalCards)
        assertEquals(0, snap.totalReviews)
        assertEquals(0, snap.currentStreakDays)
        assertEquals(0, snap.longestStreakDays)
        assertEquals(0, snap.overallRetentionPct)
        assertEquals(100, snap.avgRetrievabilityPct)
        assertEquals(84, snap.heatmapDays.size)
        assertEquals(31, snap.forgettingCurve.size)
        assertEquals(0, snap.forgettingCurve.first().day)
        assertEquals(30, snap.forgettingCurve.last().day)
        val curve = snap.forgettingCurve
        assertTrue(curve.first().averageRetrievability > curve.last().averageRetrievability)
    }

    @Test
    fun studyAnalytics_computesCurrentAndLongestStreaksAndHeatmapCounts() {
        val todayStart = StudyAnalytics.startOfDay(baseNow)
        val logDays = listOf(-10, -9, -8, -7, -2, -1, 0, 0)
        val logs =
            logDays.map { offset ->
                ReviewEvent(
                    rating = Rating.GOOD.value,
                    stateBefore = CardState.REVIEW,
                    reviewedAt = dayTimestamp(todayStart, offset),
                    stability = 12.0,
                )
            }

        val withToday = StudyAnalytics.compute(emptyList(), logs, todayStart + 12 * 3_600_000L, fsrs)
        assertEquals(3, withToday.currentStreakDays)
        assertEquals(4, withToday.longestStreakDays)
        assertEquals(2, withToday.reviewsToday)
        assertEquals(8, withToday.totalReviews)
        assertEquals(2, withToday.heatmapDays.last().count)
        assertEquals(8, withToday.heatmapDays.sumOf { it.count })

        val withoutToday = StudyAnalytics.compute(emptyList(), logs.dropLast(2), todayStart + 12 * 3_600_000L, fsrs)
        assertEquals(2, withoutToday.currentStreakDays)
        assertEquals(4, withoutToday.longestStreakDays)
        assertEquals(0, withoutToday.reviewsToday)
    }

    @Test
    fun studyAnalytics_computesRetentionCountsMaturityAndForgettingCurve() {
        val cards =
            listOf(
                sampleCard(1L, CardState.NEW, due = baseNow, stability = 0.0),
                sampleCard(2L, CardState.LEARNING, due = baseNow - 1_000L, stability = 0.5),
                sampleCard(3L, CardState.REVIEW, due = baseNow - 5_000L, stability = 8.0),
                sampleCard(4L, CardState.REVIEW, due = baseNow + 10 * Fsrs5.DAY_MS, stability = 25.0),
            )
        val logs =
            listOf(
                ReviewEvent(Rating.AGAIN.value, CardState.REVIEW, baseNow - 1_000L, 1.0),
                ReviewEvent(Rating.HARD.value, CardState.LEARNING, baseNow - 2_000L, 2.0),
                ReviewEvent(Rating.GOOD.value, CardState.REVIEW, baseNow - 3_000L, 10.0),
                ReviewEvent(Rating.EASY.value, CardState.REVIEW, baseNow - 4_000L, 25.0),
            )

        val snap = StudyAnalytics.compute(cards, logs, baseNow, fsrs)
        assertEquals(4, snap.totalCards)
        assertEquals(1, snap.newCards)
        assertEquals(1, snap.learningCards)
        assertEquals(2, snap.reviewCards)
        assertEquals(1, snap.matureCards)
        assertEquals(2, snap.dueNow)
        assertEquals(75, snap.overallRetentionPct)
        assertEquals(67, snap.matureRetentionPct)
        assertEquals(1, snap.ratingCounts[Rating.AGAIN])
        assertEquals(1, snap.ratingCounts[Rating.GOOD])
        assertTrue(snap.avgStabilityDays > 10.0)
        val day10 = snap.forgettingCurve[10]
        assertTrue(day10.matureRetrievability > day10.averageRetrievability)
    }

    private fun dayTimestamp(todayStart: Long, offsetDays: Int): Long = Calendar.getInstance().apply {
        timeInMillis = todayStart
        add(Calendar.DAY_OF_YEAR, offsetDays)
        add(Calendar.HOUR_OF_DAY, 10)
    }.timeInMillis

    private fun sampleCard(id: Long, state: CardState, due: Long, stability: Double) = Card(
        id = id,
        deckId = 1L,
        type = CardType.BASIC,
        front = "Front $id",
        back = "Back $id",
        imagePath = null,
        masks = emptyList(),
        activeMask = 0,
        hideAll = false,
        clozeIndex = 0,
        groupId = "g$id",
        state = state,
        due = due,
        stability = stability,
        difficulty = 5.0,
        reps = 1,
        lapses = 0,
        lastReview = if (state == CardState.NEW) null else baseNow - Fsrs5.DAY_MS,
    )
}
