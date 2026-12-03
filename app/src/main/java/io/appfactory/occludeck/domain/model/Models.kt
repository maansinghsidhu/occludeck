package io.appfactory.occludeck.domain.model

import androidx.annotation.StringRes
import io.appfactory.occludeck.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class CardType {
    BASIC,
    CLOZE,
    OCCLUSION,
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                BASIC -> R.string.card_type_basic
                CLOZE -> R.string.card_type_cloze
                OCCLUSION -> R.string.card_type_occlusion
            }
}

enum class CardState(val displayLabel: String) {
    NEW("New"),
    LEARNING("Learning"),
    REVIEW("Review"),
    RELEARNING("Relearning"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                NEW -> R.string.card_state_new
                LEARNING -> R.string.card_state_learning
                REVIEW -> R.string.card_state_review
                RELEARNING -> R.string.card_state_relearning
            }
}

enum class Rating(val value: Int, val label: String) {
    AGAIN(1, "Again"),
    HARD(2, "Hard"),
    GOOD(3, "Good"),
    EASY(4, "Easy"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                AGAIN -> R.string.rating_again
                HARD -> R.string.rating_hard
                GOOD -> R.string.rating_good
                EASY -> R.string.rating_easy
            }

    companion object {
        fun fromValue(value: Int): Rating = entries.firstOrNull { it.value == value } ?: GOOD
    }
}

/** A rectangular occlusion mask. All coordinates are normalised to the image (0..1). */
@Serializable
data class OcclusionMask(
    val id: Int,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val label: String = "",
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height

    fun clamped(): OcclusionMask {
        val safeW = if (width.isFinite()) width else MIN_SIZE
        val safeH = if (height.isFinite()) height else MIN_SIZE
        val safeL = if (left.isFinite()) left else 0f
        val safeT = if (top.isFinite()) top else 0f
        val w = safeW.coerceIn(MIN_SIZE, 1f)
        val h = safeH.coerceIn(MIN_SIZE, 1f)
        return copy(
            left = safeL.coerceIn(0f, 1f - w),
            top = safeT.coerceIn(0f, 1f - h),
            width = w,
            height = h,
        )
    }

    fun contains(x: Float, y: Float): Boolean = x in left..right && y in top..bottom

    companion object {
        const val MIN_SIZE = 0.015f
    }
}

object MaskJson {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(masks: List<OcclusionMask>): String = json.encodeToString(masks)

    fun decode(raw: String?): List<OcclusionMask> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<OcclusionMask>>(raw) }.getOrDefault(emptyList())
    }
}

/** Domain view of a stored card (decoupled from Room). */
data class Card(
    val id: Long,
    val deckId: Long,
    val type: CardType,
    val front: String,
    val back: String,
    val imagePath: String?,
    val masks: List<OcclusionMask>,
    val activeMask: Int,
    val hideAll: Boolean = false,
    val clozeIndex: Int,
    val groupId: String,
    val state: CardState,
    val due: Long,
    val stability: Double,
    val difficulty: Double,
    val reps: Int,
    val lapses: Int,
    val lastReview: Long?,
) {
    val activeMaskOrNull: OcclusionMask? get() = masks.firstOrNull { it.id == activeMask }
}

data class DeckSummary(val id: Long, val name: String, val total: Int, val newCount: Int, val dueCount: Int)

/** A detected word / label with a normalised bounding box. */
data class OcrWord(
    val text: String,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val confidence: Float = 1f,
    val lineIndex: Int = 0,
)
