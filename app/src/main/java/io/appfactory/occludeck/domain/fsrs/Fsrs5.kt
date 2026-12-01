package io.appfactory.occludeck.domain.fsrs

import io.appfactory.occludeck.domain.model.CardState
import io.appfactory.occludeck.domain.model.Rating
import java.util.Locale
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Scheduling-relevant memory state of one card. */
data class MemoryState(
    val state: CardState = CardState.NEW,
    val due: Long = 0L,
    val stability: Double = 0.0,
    val difficulty: Double = 0.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val lastReview: Long? = null,
)

private object FsrsMath {
    const val MIN_STABILITY = 0.01
    const val DECAY = -0.5
    const val FACTOR = 19.0 / 81.0

    fun initialStability(w: DoubleArray, rating: Rating): Double = max(w[rating.value - 1], MIN_STABILITY)

    fun initialDifficulty(w: DoubleArray, rating: Rating): Double =
        (w[4] - exp(w[5] * (rating.value - 1)) + 1.0).coerceIn(1.0, 10.0)

    fun nextDifficulty(w: DoubleArray, d: Double, rating: Rating): Double {
        val delta = -w[6] * (rating.value - 3)
        val damped = d + delta * (10.0 - d) / 9.0
        val reverted = w[7] * initialDifficulty(w, Rating.EASY) + (1.0 - w[7]) * damped
        return reverted.coerceIn(1.0, 10.0)
    }

    fun recallStability(w: DoubleArray, d: Double, s: Double, r: Double, rating: Rating): Double {
        val hardPenalty = if (rating == Rating.HARD) w[15] else 1.0
        val easyBonus = if (rating == Rating.EASY) w[16] else 1.0
        val growth = exp(w[8]) * (11.0 - d) * s.pow(-w[9]) * (exp(w[10] * (1.0 - r)) - 1.0)
        return s * (1.0 + growth * hardPenalty * easyBonus)
    }

    fun forgetStability(w: DoubleArray, d: Double, s: Double, r: Double): Double {
        val next = w[11] * d.pow(-w[12]) * ((s + 1.0).pow(w[13]) - 1.0) * exp(w[14] * (1.0 - r))
        return min(max(next, MIN_STABILITY), s)
    }

    fun shortTermStability(w: DoubleArray, s: Double, rating: Rating): Double {
        var next = s * exp(w[17] * (rating.value - 3 + w[18]))
        if (rating.value >= Rating.GOOD.value) next = max(next, s)
        return max(next, MIN_STABILITY)
    }
}

/**
 * Pure-Kotlin implementation of the FSRS-5 (Free Spaced Repetition Scheduler) algorithm with
 * minute-level learning / relearning steps. Deterministic (no fuzz) so it is trivially testable.
 */
class Fsrs5(
    private val w: DoubleArray = DEFAULT_WEIGHTS,
    val requestRetention: Double = 0.9,
    private val maxIntervalDays: Int = 36_500,
) {
    init {
        require(w.size >= WEIGHT_COUNT) { "FSRS-5 needs $WEIGHT_COUNT weights" }
        require(requestRetention in 0.7..0.99) { "retention out of range" }
    }

    fun retrievability(elapsedDays: Double, stability: Double): Double {
        if (stability <= 0.0) return 0.0
        return (1.0 + FsrsMath.FACTOR * max(elapsedDays, 0.0) / stability).pow(FsrsMath.DECAY)
    }

    fun intervalDays(stability: Double): Int {
        val raw = stability / FsrsMath.FACTOR * (requestRetention.pow(1.0 / FsrsMath.DECAY) - 1.0)
        return raw.roundToInt().coerceIn(1, maxIntervalDays)
    }

    /** Computes the next [MemoryState] for every possible [Rating]. */
    fun preview(card: MemoryState, now: Long): Map<Rating, MemoryState> {
        val raw = Rating.entries.associateWith { next(card, it, now) }
        if (card.state != CardState.REVIEW) return raw
        val hard = raw.getValue(Rating.HARD)
        val good = raw.getValue(Rating.GOOD)
        val easy = raw.getValue(Rating.EASY)
        val hardDays = intervalDays(hard.stability)
        val goodDays = max(intervalDays(good.stability), hardDays + 1)
        val easyDays = max(intervalDays(easy.stability), goodDays + 1)
        return raw +
            mapOf(
                Rating.HARD to hard.copy(due = now + hardDays * DAY_MS),
                Rating.GOOD to good.copy(due = now + goodDays * DAY_MS),
                Rating.EASY to easy.copy(due = now + easyDays * DAY_MS),
            )
    }

    fun review(card: MemoryState, rating: Rating, now: Long): MemoryState = preview(card, now).getValue(rating)

    private fun next(card: MemoryState, rating: Rating, now: Long): MemoryState {
        val elapsedDays = card.lastReview?.let { (now - it).coerceAtLeast(0L) / DAY_MS.toDouble() } ?: 0.0
        val reps = card.reps + 1
        return when (card.state) {
            CardState.NEW -> {
                val s = FsrsMath.initialStability(w, rating)
                val d = FsrsMath.initialDifficulty(w, rating)
                finish(card, rating, now, s, d, reps, card.lapses, learningFor = CardState.LEARNING)
            }
            CardState.LEARNING, CardState.RELEARNING -> {
                val s =
                    if (elapsedDays < 1.0) {
                        FsrsMath.shortTermStability(w, card.stability, rating)
                    } else {
                        val r = retrievability(elapsedDays, card.stability)
                        if (rating == Rating.AGAIN) {
                            FsrsMath.forgetStability(w, card.difficulty, card.stability, r)
                        } else {
                            FsrsMath.recallStability(w, card.difficulty, card.stability, r, rating)
                        }
                    }
                val d = FsrsMath.nextDifficulty(w, card.difficulty, rating)
                finish(card, rating, now, s, d, reps, card.lapses, learningFor = card.state)
            }
            CardState.REVIEW -> {
                val r = retrievability(elapsedDays, card.stability)
                val d = FsrsMath.nextDifficulty(w, card.difficulty, rating)
                if (rating == Rating.AGAIN) {
                    val s = FsrsMath.forgetStability(w, card.difficulty, card.stability, r)
                    finish(card, rating, now, s, d, reps, card.lapses + 1, learningFor = CardState.RELEARNING)
                } else {
                    val s = FsrsMath.recallStability(w, card.difficulty, card.stability, r, rating)
                    finish(card, rating, now, s, d, reps, card.lapses, learningFor = CardState.REVIEW)
                }
            }
        }
    }

    @Suppress("LongParameterList")
    private fun finish(
        card: MemoryState,
        rating: Rating,
        now: Long,
        stability: Double,
        difficulty: Double,
        reps: Int,
        lapses: Int,
        learningFor: CardState,
    ): MemoryState {
        val inStepsAlready = card.state == CardState.LEARNING || card.state == CardState.RELEARNING
        return when {
            rating == Rating.AGAIN ->
                MemoryState(
                    state = if (learningFor == CardState.REVIEW) CardState.RELEARNING else learningFor,
                    due = now + AGAIN_STEP_MS,
                    stability = stability,
                    difficulty = difficulty,
                    reps = reps,
                    lapses = lapses,
                    lastReview = now,
                )
            rating == Rating.HARD && (card.state == CardState.NEW || inStepsAlready) ->
                MemoryState(
                    state = if (card.state == CardState.NEW) CardState.LEARNING else card.state,
                    due = now + HARD_STEP_MS,
                    stability = stability,
                    difficulty = difficulty,
                    reps = reps,
                    lapses = lapses,
                    lastReview = now,
                )
            else ->
                MemoryState(
                    state = CardState.REVIEW,
                    due = now + intervalDays(stability) * DAY_MS,
                    stability = stability,
                    difficulty = difficulty,
                    reps = reps,
                    lapses = lapses,
                    lastReview = now,
                )
        }
    }

    companion object {
        const val DAY_MS: Long = 86_400_000L
        const val AGAIN_STEP_MS: Long = 60_000L
        const val HARD_STEP_MS: Long = 5 * 60_000L
        private const val WEIGHT_COUNT = 19

        /** Official FSRS-5 default parameters. */
        val DEFAULT_WEIGHTS: DoubleArray =
            doubleArrayOf(
                0.40255, 1.18385, 3.173, 15.69105, 7.1949, 0.5345, 1.4604, 0.0046, 1.54575, 0.1192,
                1.01925, 1.9395, 0.11, 0.29605, 2.2698, 0.2315, 2.9898, 0.51655, 0.6621,
            )

        /** Human friendly interval label ("1m", "5m", "3d", "2.1mo"). */
        fun formatInterval(from: Long, to: Long): String {
            val ms = (to - from).coerceAtLeast(0L)
            val minutes = ms / 60_000L
            return when {
                minutes < 1 -> "<1m"
                minutes < 60 -> "${minutes}m"
                ms < DAY_MS -> "${minutes / 60}h"
                ms < 30 * DAY_MS -> "${(ms / DAY_MS)}d"
                ms < 365 * DAY_MS -> "%.1fmo".format(Locale.US, ms / (30.0 * DAY_MS))
                else -> "%.1fy".format(Locale.US, ms / (365.0 * DAY_MS))
            }
        }
    }
}
