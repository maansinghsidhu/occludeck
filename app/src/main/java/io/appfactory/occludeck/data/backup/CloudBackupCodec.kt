package io.appfactory.occludeck.data.backup

import io.appfactory.occludeck.data.local.CardEntity
import io.appfactory.occludeck.data.local.DeckEntity
import io.appfactory.occludeck.data.prefs.SettingsRepository
import io.appfactory.occludeck.data.prefs.ThemeMode
import io.appfactory.occludeck.data.prefs.UserSettings
import io.appfactory.occludeck.data.repository.CardRepository
import io.appfactory.occludeck.data.repository.DeckRepository
import io.appfactory.occludeck.data.repository.StudyRepository
import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.MaskJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupDeckRecord(val name: String)

@Serializable
data class BackupCardRecord(
    val deckName: String,
    val type: String,
    val front: String,
    val back: String,
    val masksJson: String? = null,
    val activeMask: Int = 0,
    val hideAll: Boolean = false,
    val clozeIndex: Int = 0,
    val groupId: String,
    val state: String,
    val due: Long,
    val stability: Double,
    val difficulty: Double,
    val reps: Int,
    val lapses: Int,
    val lastReview: Long? = null,
)

@Serializable
data class BackupPreferencesRecord(
    val themeMode: String = ThemeMode.SYSTEM.name,
    val dynamicColor: Boolean = false,
    val haptics: Boolean = true,
    val defaultHideAll: Boolean = false,
)

@Serializable
data class CloudBackupSnapshot(
    val version: Int = 1,
    val exportedAtMs: Long,
    val preferences: BackupPreferencesRecord = BackupPreferencesRecord(),
    val decks: List<BackupDeckRecord> = emptyList(),
    val cards: List<BackupCardRecord> = emptyList(),
)

data class RestoreSummary(val addedDecks: Int, val addedCards: Int)

/** Serializes & restores OccluDeck libraries + preferences within Firestore's 512 KB document bound. */
object CloudBackupCodec {
    const val MAX_CLOUD_BYTES = 480_000

    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun encode(
        deckNamesById: Map<Long, String>,
        cards: List<Card>,
        settings: UserSettings,
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        val decks = deckNamesById.values.distinct().map { BackupDeckRecord(it) }
        val cardRecords =
            cards.map { card ->
                BackupCardRecord(
                    deckName = deckNamesById[card.deckId] ?: "Restored Deck",
                    type = card.type.name,
                    front = card.front,
                    back = card.back,
                    masksJson = card.masks.takeIf { it.isNotEmpty() }?.let { MaskJson.encode(it) },
                    activeMask = card.activeMask,
                    hideAll = card.hideAll,
                    clozeIndex = card.clozeIndex,
                    groupId = card.groupId,
                    state = card.state.name,
                    due = card.due,
                    stability = card.stability,
                    difficulty = card.difficulty,
                    reps = card.reps,
                    lapses = card.lapses,
                    lastReview = card.lastReview,
                )
            }
        val snapshot =
            CloudBackupSnapshot(
                version = 1,
                exportedAtMs = nowMs,
                preferences =
                BackupPreferencesRecord(
                    themeMode = settings.themeMode.name,
                    dynamicColor = settings.dynamicColor,
                    haptics = settings.haptics,
                    defaultHideAll = settings.defaultHideAll,
                ),
                decks = decks,
                cards = cardRecords,
            )
        return json.encodeToString(snapshot)
    }

    fun decode(rawJson: String): Result<CloudBackupSnapshot> = runCatching {
        json.decodeFromString<CloudBackupSnapshot>(rawJson)
    }

    fun fitsCloudLimit(payloadJson: String): Boolean = payloadJson.toByteArray(Charsets.UTF_8).size <= MAX_CLOUD_BYTES
}

/** Coordinates snapshot creation and non-destructive merge restoration into local Room + DataStore. */
class CloudBackupService(
    private val decks: DeckRepository,
    private val cards: CardRepository,
    private val study: StudyRepository,
    private val settings: SettingsRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun buildSnapshotJson(userSettings: UserSettings): Pair<String, Int> {
        val deckMap = decks.decks().associate { it.id to it.name }
        val allCards = cards.allCards()
        val json = CloudBackupCodec.encode(deckMap, allCards, userSettings, clock())
        return json to allCards.size
    }

    suspend fun restoreSnapshot(snapshot: CloudBackupSnapshot): RestoreSummary {
        val existingDecks = decks.decks().associateBy { it.name.trim() }.toMutableMap()
        val existingKeys = cards.allCards().map { cardFingerprint(it.groupId, it.clozeIndex, it.activeMask) }.toSet()
        var addedDecks = 0
        val toInsert = mutableListOf<CardEntity>()

        for (deck in snapshot.decks) {
            val clean = deck.name.trim().ifBlank { "Restored Deck" }
            if (!existingDecks.containsKey(clean)) {
                val id = decks.createDeck(clean)
                existingDecks[clean] = DeckEntity(id = id, name = clean, createdAt = clock())
                addedDecks++
            }
        }

        for (card in snapshot.cards) {
            val deckName = card.deckName.trim().ifBlank { "Restored Deck" }
            val deckId =
                existingDecks[deckName]?.id ?: decks.createDeck(deckName).also { id ->
                    existingDecks[deckName] = DeckEntity(id = id, name = deckName, createdAt = clock())
                    addedDecks++
                }
            val key = cardFingerprint(card.groupId, card.clozeIndex, card.activeMask)
            if (key !in existingKeys) {
                toInsert +=
                    CardEntity(
                        deckId = deckId,
                        type = card.type,
                        front = card.front,
                        back = card.back,
                        masksJson = card.masksJson,
                        activeMask = card.activeMask,
                        hideAll = card.hideAll,
                        clozeIndex = card.clozeIndex,
                        groupId = card.groupId,
                        state = card.state,
                        due = card.due,
                        stability = card.stability,
                        difficulty = card.difficulty,
                        reps = card.reps,
                        lapses = card.lapses,
                        lastReview = card.lastReview,
                        createdAt = clock(),
                    )
            }
        }
        study.insertRawBatch(toInsert)
        applyPreferences(snapshot.preferences)
        return RestoreSummary(addedDecks = addedDecks, addedCards = toInsert.size)
    }

    private suspend fun applyPreferences(prefs: BackupPreferencesRecord) {
        val parsedTheme = runCatching { ThemeMode.valueOf(prefs.themeMode) }.getOrNull() ?: ThemeMode.SYSTEM
        settings.setThemeMode(parsedTheme)
        settings.setDynamicColor(prefs.dynamicColor)
        settings.setHaptics(prefs.haptics)
        settings.setDefaultHideAll(prefs.defaultHideAll)
    }

    private fun cardFingerprint(groupId: String, clozeIndex: Int, activeMask: Int): String =
        "$groupId|$clozeIndex|$activeMask"
}
