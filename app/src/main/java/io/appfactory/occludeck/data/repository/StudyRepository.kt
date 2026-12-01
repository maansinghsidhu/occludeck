package io.appfactory.occludeck.data.repository

import io.appfactory.occludeck.data.local.CardDao
import io.appfactory.occludeck.data.local.CardEntity
import io.appfactory.occludeck.data.local.DeckDao
import io.appfactory.occludeck.data.local.DeckEntity
import io.appfactory.occludeck.data.local.ReviewDao
import io.appfactory.occludeck.data.local.ReviewLogEntity
import io.appfactory.occludeck.domain.fsrs.Fsrs5
import io.appfactory.occludeck.domain.fsrs.MemoryState
import io.appfactory.occludeck.domain.fsrs.ReviewEvent
import io.appfactory.occludeck.domain.fsrs.StudyAnalytics
import io.appfactory.occludeck.domain.fsrs.StudyStatsSnapshot
import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardState
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.DeckSummary
import io.appfactory.occludeck.domain.model.MaskJson
import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.domain.model.Rating
import io.appfactory.occludeck.domain.text.ClozeEngine
import io.appfactory.occludeck.domain.vision.DraftCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.util.UUID

fun CardEntity.toDomain(): Card = Card(
    id = id,
    deckId = deckId,
    type = runCatching { CardType.valueOf(type) }.getOrDefault(CardType.BASIC),
    front = front,
    back = back,
    imagePath = imagePath,
    masks = MaskJson.decode(masksJson),
    activeMask = activeMask,
    hideAll = hideAll,
    clozeIndex = clozeIndex,
    groupId = groupId,
    state = runCatching { CardState.valueOf(state) }.getOrDefault(CardState.NEW),
    due = due,
    stability = stability,
    difficulty = difficulty,
    reps = reps,
    lapses = lapses,
    lastReview = lastReview,
)

fun Card.memory(): MemoryState = MemoryState(state, due, stability, difficulty, reps, lapses, lastReview)

/** Manages deck CRUD and reactive deck due summaries. */
class DeckRepository(
    private val deckDao: DeckDao,
    private val cardDao: CardDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val onChanged: () -> Unit = {},
) {
    fun observeSummaries(): Flow<List<DeckSummary>> = deckDao.observeDecksWithCards().map { rows ->
        val ts = clock()
        rows.map { row ->
            val deckCards = row.cards
            DeckSummary(
                id = row.deck.id,
                name = row.deck.name,
                total = deckCards.size,
                newCount = deckCards.count { it.state == CardState.NEW.name },
                dueCount = deckCards.count { it.state != CardState.NEW.name && it.due <= ts },
            )
        }
    }.flowOn(Dispatchers.Default)

    suspend fun summaries(): List<DeckSummary> =
        deckDao.summaries(clock()).map { DeckSummary(it.id, it.name, it.total, it.newCount, it.dueCount) }

    suspend fun decks(): List<DeckEntity> = deckDao.decks()

    suspend fun createDeck(name: String): Long {
        val clean = name.trim().ifBlank { "Untitled deck" }
        return deckDao.insertDeck(DeckEntity(name = clean, createdAt = clock()))
    }

    suspend fun getOrCreateDeck(name: String): Long = deckDao.deckByName(name.trim())?.id ?: createDeck(name)

    suspend fun renameDeck(id: Long, name: String) {
        if (name.isNotBlank()) deckDao.renameDeck(id, name.trim())
    }

    suspend fun deleteDeck(id: Long) {
        deckDao.deleteDeck(id)
        onChanged()
    }
}

/** Manages creating, editing, and querying cards (Basic, Cloze, Occlusion). */
class CardRepository(
    private val cardDao: CardDao,
    private val reviewDao: ReviewDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val onChanged: () -> Unit = {},
) {
    fun observeCards(deckId: Long): Flow<List<Card>> =
        cardDao.observeCards(deckId).map { list -> list.map { it.toDomain() } }

    suspend fun cards(deckId: Long): List<Card> = cardDao.cards(deckId).map { it.toDomain() }

    suspend fun allCards(): List<Card> = cardDao.allCards().map { it.toDomain() }

    suspend fun allFronts(): List<String> = reviewDao.allFronts()

    suspend fun cardCount(): Int = reviewDao.cardCount()

    suspend fun card(id: Long): Card? = cardDao.card(id)?.toDomain()

    suspend fun addBasic(deckId: Long, front: String, back: String, imagePath: String? = null): Long {
        val entity =
            baseCardEntity(deckId, CardType.BASIC, front.trim(), back.trim(), createdAt = clock())
                .copy(imagePath = imagePath)
        val id = cardDao.insertCard(entity)
        onChanged()
        return id
    }

    suspend fun updateCardContent(cardId: Long, front: String, back: String) {
        val stored = cardDao.card(cardId) ?: return
        cardDao.updateCard(stored.copy(front = front.trim(), back = back.trim()))
        onChanged()
    }

    /** Adds one card per distinct `{{cN::..}}` index and returns their ids. */
    suspend fun addCloze(deckId: Long, text: String, extra: String = ""): List<Long> {
        val indices = ClozeEngine.indices(text)
        if (indices.isEmpty()) return emptyList()
        val group = UUID.randomUUID().toString()
        val ids =
            cardDao.insertCards(
                indices.map { idx ->
                    baseCardEntity(deckId, CardType.CLOZE, text.trim(), extra.trim(), group, clock())
                        .copy(clozeIndex = idx)
                },
            )
        onChanged()
        return ids
    }

    /** One occlusion card per mask ("hide one" or "hide all"). */
    @Suppress("LongParameterList")
    suspend fun addOcclusion(
        deckId: Long,
        imagePath: String,
        masks: List<OcclusionMask>,
        title: String = "",
        extra: String = "",
        hideAll: Boolean = false,
    ): List<Long> {
        if (masks.isEmpty()) return emptyList()
        val group = UUID.randomUUID().toString()
        val json = MaskJson.encode(masks)
        val ids =
            cardDao.insertCards(
                masks.map { mask ->
                    baseCardEntity(deckId, CardType.OCCLUSION, title.trim(), extra.trim(), group, clock())
                        .copy(imagePath = imagePath, masksJson = json, activeMask = mask.id, hideAll = hideAll)
                },
            )
        onChanged()
        return ids
    }
}

@Suppress("LongParameterList")
private fun baseCardEntity(
    deckId: Long,
    type: CardType,
    front: String,
    back: String,
    group: String = UUID.randomUUID().toString(),
    createdAt: Long,
) = CardEntity(
    deckId = deckId,
    type = type.name,
    front = front,
    back = back,
    groupId = group,
    createdAt = createdAt,
)

suspend fun addDraftsToDeck(deckId: Long, drafts: List<DraftCard>, cards: CardRepository): Int {
    var created = 0
    for (draft in drafts) {
        when (draft.type) {
            CardType.CLOZE -> created += cards.addCloze(deckId, draft.front, draft.back).size
            else -> {
                cards.addBasic(deckId, draft.front, draft.back)
                created++
            }
        }
    }
    return created
}

/** Handles FSRS-5 review scheduling, logging, occlusion toggle, and analytics. */
class StudyRepository(
    private val cardDao: CardDao,
    private val reviewDao: ReviewDao,
    private val fsrs: Fsrs5 = Fsrs5(),
    private val clock: () -> Long = System::currentTimeMillis,
    private val onChanged: () -> Unit = {},
) {
    fun observeStats(): Flow<StudyStatsSnapshot> =
        combine(cardDao.observeAllCards(), reviewDao.observeAllLogs()) { cards, logs ->
            val domainCards = cards.map { it.toDomain() }
            val events =
                logs.map { log ->
                    ReviewEvent(
                        rating = log.rating,
                        stateBefore = runCatching { CardState.valueOf(log.stateBefore) }.getOrDefault(CardState.NEW),
                        reviewedAt = log.reviewedAt,
                        stability = log.stability,
                    )
                }
            StudyAnalytics.compute(domainCards, events, clock(), fsrs)
        }.flowOn(Dispatchers.Default)

    fun observeReviewsToday(): Flow<Int> = reviewDao.observeAllLogs().map { logs ->
        val dayStart = StudyAnalytics.startOfDay(clock())
        logs.count { it.reviewedAt >= dayStart }
    }.flowOn(Dispatchers.Default)

    suspend fun insertRawBatch(entities: List<CardEntity>) {
        if (entities.isNotEmpty()) {
            cardDao.insertCards(entities)
            onChanged()
        }
    }

    suspend fun hasGuid(guid: String): Boolean = reviewDao.guidCount(guid) > 0

    suspend fun deleteCard(id: Long) {
        cardDao.deleteCardById(id)
        onChanged()
    }

    suspend fun setGroupHideAll(groupId: String, hideAll: Boolean) {
        cardDao.cardsByGroup(groupId).forEach { entity ->
            cardDao.updateCard(entity.copy(hideAll = hideAll))
        }
        onChanged()
    }

    suspend fun nextCard(deckId: Long? = null): Card? {
        val d = deckId ?: -1L
        val entity = reviewDao.nextDue(d, clock()) ?: reviewDao.nextNew(d)
        return entity?.toDomain()
    }

    suspend fun remaining(deckId: Long? = null): Int = reviewDao.remaining(deckId ?: -1L, clock())

    fun previewIntervals(card: Card): Map<Rating, String> {
        val now = clock()
        return fsrs.preview(card.memory(), now).mapValues { (_, next) -> Fsrs5.formatInterval(now, next.due) }
    }

    suspend fun review(card: Card, rating: Rating): Card {
        val now = clock()
        val next = fsrs.review(card.memory(), rating, now)
        val updated =
            card.copy(
                state = next.state,
                due = next.due,
                stability = next.stability,
                difficulty = next.difficulty,
                reps = next.reps,
                lapses = next.lapses,
                lastReview = next.lastReview,
            )
        cardDao.card(card.id)?.let { stored ->
            cardDao.updateCard(
                stored.copy(
                    state = next.state.name,
                    due = next.due,
                    stability = next.stability,
                    difficulty = next.difficulty,
                    reps = next.reps,
                    lapses = next.lapses,
                    lastReview = next.lastReview,
                ),
            )
        }
        reviewDao.insertLog(
            ReviewLogEntity(
                cardId = card.id,
                rating = rating.value,
                stateBefore = card.state.name,
                reviewedAt = now,
                stability = next.stability,
                difficulty = next.difficulty,
                scheduledDays = (next.due - now) / Fsrs5.DAY_MS.toDouble(),
            ),
        )
        onChanged()
        return updated
    }
}
