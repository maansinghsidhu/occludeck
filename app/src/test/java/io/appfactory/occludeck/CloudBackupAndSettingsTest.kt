package io.appfactory.occludeck

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.appfactory.occludeck.data.backup.BackupCardRecord
import io.appfactory.occludeck.data.backup.BackupDeckRecord
import io.appfactory.occludeck.data.backup.BackupPreferencesRecord
import io.appfactory.occludeck.data.backup.CloudBackupCodec
import io.appfactory.occludeck.data.backup.CloudBackupSnapshot
import io.appfactory.occludeck.data.prefs.ThemeMode
import io.appfactory.occludeck.data.prefs.UserSettings
import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardState
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.MaskJson
import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.domain.model.Rating
import io.appfactory.occludeck.ui.screens.settings.PreferenceChange
import io.appfactory.occludeck.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.io.File

@RunWith(RobolectricTestRunner::class)
class CloudBackupAndSettingsTest {
    private lateinit var app: Application
    private lateinit var fakeAuth: FakeAccountAuthRepository
    private lateinit var container: AppContainer

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        fakeAuth = FakeAccountAuthRepository()
        container = AppContainer.inMemory(context = app, auth = fakeAuth)
    }

    @After
    fun tearDown() {
        container.scope.cancel()
        container.database.close()
    }

    @Test
    fun cloudBackupCodec_roundTripsDecksCardsMasksFsrsAndPreferences() {
        val masks =
            listOf(
                OcclusionMask(id = 1, left = 0.1f, top = 0.2f, width = 0.3f, height = 0.15f, label = "Aorta"),
                OcclusionMask(id = 2, left = 0.5f, top = 0.4f, width = 0.25f, height = 0.2f, label = "Atrium"),
            )
        val cards =
            listOf(
                sampleCard(
                    id = 1L,
                    deckId = 10L,
                    type = CardType.BASIC,
                    front = "What is **FSRS**?",
                    back = "Spaced repetition scheduler",
                    state = CardState.REVIEW,
                    stability = 14.5,
                    reps = 3,
                ),
                sampleCard(
                    id = 2L,
                    deckId = 10L,
                    type = CardType.CLOZE,
                    front = "The {{c1::mitochondria}} generates ATP.",
                    back = "Cell biology",
                    clozeIndex = 1,
                    state = CardState.LEARNING,
                ),
                sampleCard(
                    id = 3L,
                    deckId = 20L,
                    type = CardType.OCCLUSION,
                    front = "Heart Anatomy",
                    back = "Thorax",
                    masks = masks,
                    activeMask = 2,
                    hideAll = true,
                ),
            )
        val prefs =
            UserSettings(
                themeMode = ThemeMode.DARK,
                dynamicColor = true,
                haptics = false,
                defaultHideAll = true,
            )

        val encoded =
            CloudBackupCodec.encode(
                deckNamesById = mapOf(10L to "Core Bio", 20L to "Diagrams"),
                cards = cards,
                settings = prefs,
                nowMs = 1_700_000_123_000L,
            )
        val decoded = CloudBackupCodec.decode(encoded).getOrThrow()

        assertEquals(1_700_000_123_000L, decoded.exportedAtMs)
        assertEquals(listOf("Core Bio", "Diagrams"), decoded.decks.map { it.name })
        assertEquals(ThemeMode.DARK.name, decoded.preferences.themeMode)
        assertTrue(decoded.preferences.dynamicColor)
        assertFalse(decoded.preferences.haptics)
        assertTrue(decoded.preferences.defaultHideAll)
        assertEquals(3, decoded.cards.size)
        assertEquals(14.5, decoded.cards[0].stability, 0.001)
        assertEquals(1, decoded.cards[1].clozeIndex)
        assertEquals(2, decoded.cards[2].activeMask)
        assertTrue(decoded.cards[2].hideAll)
        assertEquals(masks, MaskJson.decode(decoded.cards[2].masksJson))
        assertTrue(CloudBackupCodec.decode("{not valid json").isFailure)
    }

    @Suppress("LongParameterList")
    private fun sampleCard(
        id: Long,
        deckId: Long,
        type: CardType,
        front: String,
        back: String,
        masks: List<OcclusionMask> = emptyList(),
        activeMask: Int = 0,
        hideAll: Boolean = false,
        clozeIndex: Int = 0,
        state: CardState = CardState.NEW,
        stability: Double = 0.0,
        reps: Int = 0,
    ): Card = Card(
        id = id,
        deckId = deckId,
        type = type,
        front = front,
        back = back,
        imagePath = if (masks.isNotEmpty()) "/local/heart.jpg" else null,
        masks = masks,
        activeMask = activeMask,
        hideAll = hideAll,
        clozeIndex = clozeIndex,
        groupId = "grp-$id",
        state = state,
        due = 1_800_000_000_000L,
        stability = stability,
        difficulty = 4.2,
        reps = reps,
        lapses = 0,
        lastReview = 1_750_000_000_000L,
    )

    @Test
    fun cloudBackupCodec_fitsCloudLimitRejectsPayloadsOver480Kb() {
        assertTrue(CloudBackupCodec.fitsCloudLimit("a".repeat(CloudBackupCodec.MAX_CLOUD_BYTES)))
        assertFalse(CloudBackupCodec.fitsCloudLimit("a".repeat(CloudBackupCodec.MAX_CLOUD_BYTES + 1)))
        assertFalse(CloudBackupCodec.fitsCloudLimit("€".repeat(200_000)))
    }

    @Test
    fun cloudBackupService_restoreSnapshotMergesWithoutDuplicateDecksOrCards() = runBlocking {
        val existingDeckId = container.decks.createDeck("Anatomy")
        val existingCardId = container.cards.addBasic(existingDeckId, "Femur", "Thigh bone")
        val existingCard = container.cards.card(existingCardId)!!

        val snapshot =
            CloudBackupSnapshot(
                exportedAtMs = 1_700_000_000_000L,
                preferences = BackupPreferencesRecord(themeMode = ThemeMode.LIGHT.name, haptics = false),
                decks = listOf(BackupDeckRecord("Anatomy"), BackupDeckRecord("Pharmacology")),
                cards =
                listOf(
                    BackupCardRecord(
                        deckName = "Anatomy",
                        type = existingCard.type.name,
                        front = existingCard.front,
                        back = existingCard.back,
                        groupId = existingCard.groupId,
                        clozeIndex = existingCard.clozeIndex,
                        activeMask = existingCard.activeMask,
                        state = existingCard.state.name,
                        due = existingCard.due,
                        stability = existingCard.stability,
                        difficulty = existingCard.difficulty,
                        reps = existingCard.reps,
                        lapses = existingCard.lapses,
                    ),
                    BackupCardRecord(
                        deckName = "Pharmacology",
                        type = CardType.BASIC.name,
                        front = "Beta-blocker suffix",
                        back = "-olol",
                        groupId = "pharma-card-1",
                        state = CardState.NEW.name,
                        due = 0L,
                        stability = 0.0,
                        difficulty = 0.0,
                        reps = 0,
                        lapses = 0,
                    ),
                ),
            )

        val firstSummary = container.cloudBackup.restoreSnapshot(snapshot)
        assertEquals(1, firstSummary.addedDecks)
        assertEquals(1, firstSummary.addedCards)
        assertEquals(listOf("Anatomy", "Pharmacology"), container.decks.decks().map { it.name })
        assertEquals(2, container.cards.cardCount())
        assertEquals(ThemeMode.LIGHT, container.settings.settings.first().themeMode)
        assertFalse(container.settings.settings.first().haptics)

        val secondSummary = container.cloudBackup.restoreSnapshot(snapshot)
        assertEquals(0, secondSummary.addedDecks)
        assertEquals(0, secondSummary.addedCards)
        assertEquals(2, container.decks.decks().size)
        assertEquals(2, container.cards.cardCount())
    }

    @Test
    fun settingsViewModel_syncNowAndRestoreFromCloudEndToEnd() = runBlocking {
        fakeAuth.signInWithGoogle(null)
        val deckId = container.decks.createDeck("Cardiology")
        val cardId = container.cards.addBasic(deckId, "SA Node", "Natural pacemaker")
        container.repository.review(container.cards.card(cardId)!!, Rating.GOOD)
        container.cards.addCloze(deckId, "{{c1::Vagus}} nerve slows heart rate.")

        val sourceVm = SettingsViewModel(container)
        val sourceJob = container.scope.launch { sourceVm.state.collect {} }
        try {
            sourceVm.updatePreference(PreferenceChange.Theme(ThemeMode.DARK))
            sourceVm.updatePreference(PreferenceChange.DefaultHideAll(true))
            awaitCondition {
                sourceVm.state.value.userSettings.themeMode == ThemeMode.DARK &&
                    sourceVm.state.value.userSettings.defaultHideAll
            }

            sourceVm.syncNow()
            awaitCondition { !sourceVm.state.value.busy && fakeAuth.storedBackup != null }
            assertTrue(sourceVm.state.value.statusMessage.orEmpty().contains("Synced 2 card(s)"))
            assertNotNull(fakeAuth.lastSyncedAtMs.value)
        } finally {
            sourceJob.cancel()
        }

        val targetContainer = AppContainer.inMemory(context = app, auth = fakeAuth)
        val targetVm = SettingsViewModel(targetContainer)
        val targetJob = targetContainer.scope.launch { targetVm.state.collect {} }
        try {
            targetVm.restoreFromCloud()
            awaitCondition {
                !targetVm.state.value.busy &&
                    targetVm.state.value.statusMessage.orEmpty().contains("Restored 1 deck(s) and 2 card(s)")
            }

            assertEquals(listOf("Cardiology"), targetContainer.decks.decks().map { it.name })
            val restoredCards = targetContainer.cards.allCards()
            assertEquals(2, restoredCards.size)
            val reviewedCard = restoredCards.first { it.front == "SA Node" }
            assertEquals(CardState.REVIEW, reviewedCard.state)
            assertEquals(1, reviewedCard.reps)
            val targetPrefs = targetContainer.settings.settings.first()
            assertEquals(ThemeMode.DARK, targetPrefs.themeMode)
            assertTrue(targetPrefs.defaultHideAll)
        } finally {
            targetJob.cancel()
            targetContainer.scope.cancel()
            targetContainer.database.close()
        }
    }

    @Test
    fun settingsViewModel_syncNowRejectsOversizedLibraryBeforeUpload() = runBlocking {
        fakeAuth.signInWithGoogle(null)
        val deckId = container.decks.createDeck("Huge Deck")
        val giantText = "X".repeat(250_000)
        container.cards.addBasic(deckId, giantText, giantText)

        val viewModel = SettingsViewModel(container)
        val job = container.scope.launch { viewModel.state.collect {} }
        try {
            viewModel.syncNow()
            awaitCondition {
                !viewModel.state.value.busy &&
                    viewModel.state.value.statusMessage.orEmpty().contains("512 KB")
            }
            assertNull(fakeAuth.storedBackup)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun settingsViewModel_clearCacheDeletesTempFilesWithoutTouchingDiagrams() {
        val tempExport = File(app.cacheDir, "temp-export.apkg").apply { writeText("temp-bytes") }
        val nestedDir = File(app.cacheDir, "nested").apply { mkdirs() }
        val nestedFile = File(nestedDir, "scratch.json").apply { writeText("{}") }
        val diagramsDir = File(app.filesDir, "diagrams").apply { mkdirs() }
        val diagramFile = File(diagramsDir, "keep-heart.jpg").apply { writeText("diagram-image-bytes") }

        val viewModel = SettingsViewModel(container)
        val job = container.scope.launch { viewModel.state.collect {} }
        try {
            viewModel.clearCache(app)
            awaitCondition {
                !viewModel.state.value.busy &&
                    viewModel.state.value.statusMessage.orEmpty().contains("Cleared temporary cache")
            }

            assertFalse(tempExport.exists())
            assertFalse(nestedFile.exists())
            assertTrue(diagramFile.exists())
            assertEquals("diagram-image-bytes", diagramFile.readText())
        } finally {
            job.cancel()
            diagramFile.delete()
        }
    }

    private fun awaitCondition(timeoutMs: Long = 5_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(15L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Timed out waiting for condition", condition())
    }
}
