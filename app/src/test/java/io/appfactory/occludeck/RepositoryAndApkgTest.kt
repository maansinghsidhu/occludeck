package io.appfactory.occludeck

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import io.appfactory.occludeck.data.anki.ApkgExporter
import io.appfactory.occludeck.data.anki.ApkgImporter
import io.appfactory.occludeck.data.local.OccluDeckDatabase
import io.appfactory.occludeck.data.repository.CardRepository
import io.appfactory.occludeck.data.repository.DeckRepository
import io.appfactory.occludeck.data.repository.StudyRepository
import io.appfactory.occludeck.domain.fsrs.Fsrs5
import io.appfactory.occludeck.domain.model.CardState
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.domain.model.Rating
import io.appfactory.occludeck.platform.ImageStore
import kotlinx.coroutines.flow.first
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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
class RepositoryAndApkgTest {
    private lateinit var app: Application
    private lateinit var db: OccluDeckDatabase
    private lateinit var images: ImageStore
    private lateinit var decks: DeckRepository
    private lateinit var cards: CardRepository
    private lateinit var study: StudyRepository
    private var now = 1_700_000_000_000L

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        db = OccluDeckDatabase.inMemory(app)
        images = ImageStore(app)
        decks = DeckRepository(db.deckDao(), db.cardDao(), clock = { now })
        cards = CardRepository(db.cardDao(), db.reviewDao(), clock = { now })
        study = StudyRepository(db.cardDao(), db.reviewDao(), Fsrs5(), clock = { now })
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun deckRepository_crudAndReactiveSummaries() = runBlocking {
        decks.observeSummaries().test {
            assertEquals(emptyList<Any>(), awaitItem())

            val id = decks.createDeck("  Cardiology  ")
            assertEquals("Cardiology", awaitItem().single().name)
            assertEquals(id, decks.getOrCreateDeck("Cardiology"))

            decks.renameDeck(id, "Heart Anatomy")
            assertEquals("Heart Anatomy", awaitItem().single().name)

            cards.addBasic(id, "Q", "A")
            val summary = awaitItem().single()
            assertEquals(1, summary.total)
            assertEquals(1, summary.newCount)
            assertEquals(0, summary.dueCount)

            decks.deleteDeck(id)
            assertTrue(awaitItem().isEmpty())
            assertEquals(0, cards.cardCount())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun cardRepository_createsBasicClozeAndOcclusionWithHideAll() = runBlocking {
        val deckId = decks.createDeck("Mixed")
        val basicId = cards.addBasic(deckId, "Front", "Back")
        cards.updateCardContent(basicId, "Updated Front", "Updated Back")
        assertEquals("Updated Front", cards.card(basicId)?.front)

        val clozeIds = cards.addCloze(deckId, "The {{c1::aorta}} exits {{c2::left ventricle}}", "Extra")
        assertEquals(2, clozeIds.size)
        val clozeCards = clozeIds.mapNotNull { cards.card(it) }
        assertEquals(listOf(1, 2), clozeCards.map { it.clozeIndex })
        assertEquals(clozeCards[0].groupId, clozeCards[1].groupId)

        val masks =
            listOf(
                OcclusionMask(1, 0.1f, 0.1f, 0.2f, 0.1f, "Aorta"),
                OcclusionMask(2, 0.4f, 0.5f, 0.2f, 0.1f, "Ventricle"),
            )
        val occIds = cards.addOcclusion(deckId, "/tmp/fake.jpg", masks, "Heart", hideAll = true)
        assertEquals(2, occIds.size)
        val occCards = occIds.mapNotNull { cards.card(it) }
        assertTrue(occCards.all { it.hideAll && it.masks.size == 2 })

        study.setGroupHideAll(occCards.first().groupId, hideAll = false)
        assertTrue(occIds.mapNotNull { cards.card(it) }.none { it.hideAll })
    }

    @Test
    fun studyRepository_schedulesReviewsUpdatesStatsAndRequeuesDueCards() = runBlocking {
        val deckId = decks.createDeck("Study")
        cards.addBasic(deckId, "Q1", "A1")
        cards.addBasic(deckId, "Q2", "A2")

        assertEquals(2, study.remaining(deckId))
        val first = study.nextCard(deckId)!!
        assertEquals(4, study.previewIntervals(first).size)

        val reviewed = study.review(first, Rating.GOOD)
        assertEquals(CardState.REVIEW, reviewed.state)
        assertEquals(1, reviewed.reps)
        assertEquals(1, study.remaining(deckId))

        study.observeStats().test {
            val stats = awaitItem()
            assertEquals(2, stats.totalCards)
            assertEquals(1, stats.totalReviews)
            assertEquals(1, stats.reviewsToday)
            assertEquals(100, stats.overallRetentionPct)
            cancelAndIgnoreRemainingEvents()
        }

        val second = study.nextCard(deckId)!!
        study.review(second, Rating.EASY)
        assertNull(study.nextCard(deckId))

        now = reviewed.due + 1_000L
        assertEquals(first.id, study.nextCard(deckId)?.id)
    }

    @Test
    fun apkgExportImport_roundTripsBasicClozeOcclusionAndSkipsDuplicates() = runBlocking {
        val deckId = decks.createDeck("Bio Export")
        val basicId = cards.addBasic(deckId, "What is ATP?", "Adenosine triphosphate")
        study.review(cards.card(basicId)!!, Rating.GOOD)
        cards.addCloze(deckId, "{{c1::DNA}} encodes {{c2::RNA}}.")

        val bmp = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        val imgPath = images.saveBitmap(bmp)
        val masks =
            listOf(
                OcclusionMask(1, 0.1f, 0.1f, 0.3f, 0.15f, "Atrium"),
                OcclusionMask(2, 0.5f, 0.5f, 0.3f, 0.15f, "Ventricle"),
            )
        cards.addOcclusion(deckId, imgPath, masks, title = "Heart Map", hideAll = true)

        val exportedOut = ByteArrayOutputStream()
        val noteCount = ApkgExporter(app, images).export(cards.allCards(), mapOf(deckId to "Bio Export"), exportedOut)
        assertEquals(4, noteCount)
        val apkgBytes = exportedOut.toByteArray()

        val targetDb = OccluDeckDatabase.inMemory(app)
        try {
            val tDecks = DeckRepository(targetDb.deckDao(), targetDb.cardDao(), clock = { now })
            val tCards = CardRepository(targetDb.cardDao(), targetDb.reviewDao(), clock = { now })
            val tStudy = StudyRepository(targetDb.cardDao(), targetDb.reviewDao(), Fsrs5(), clock = { now })
            val importer = ApkgImporter(app, tDecks, tStudy, images)

            val firstImport = importer.import(ByteArrayInputStream(apkgBytes)).getOrThrow()
            assertEquals(1, firstImport.decks)
            assertEquals(5, firstImport.cards)
            assertEquals(0, firstImport.skipped)
            assertTrue(firstImport.images >= 1)

            val imported = tCards.allCards()
            val importedBasic = imported.single { it.type == CardType.BASIC }
            assertEquals("What is ATP?", importedBasic.front)
            assertEquals(CardState.REVIEW, importedBasic.state)

            val importedCloze = imported.filter { it.type == CardType.CLOZE }.sortedBy { it.clozeIndex }
            assertEquals(listOf(1, 2), importedCloze.map { it.clozeIndex })

            val importedOcc = imported.filter { it.type == CardType.OCCLUSION }.sortedBy { it.activeMask }
            assertEquals(listOf(1, 2), importedOcc.map { it.activeMask })
            assertTrue(importedOcc.all { it.hideAll && it.masks.size == 2 && it.front == "Heart Map" })
            assertNotNull(images.load(importedOcc.first().imagePath))

            val dupImport = importer.import(ByteArrayInputStream(apkgBytes)).getOrThrow()
            assertEquals(0, dupImport.cards)
            assertEquals(5, dupImport.skipped)
        } finally {
            targetDb.close()
        }
    }

    @Test
    fun apkgImporter_invalidStreamReturnsFailure() = runBlocking {
        val importer = ApkgImporter(app, decks, study, images)
        val result = importer.import(ByteArrayInputStream("not-a-zip".toByteArray()))
        assertFalse(result.isSuccess)
    }

    @Test
    fun apkgImporter_corruptAndUnsafePackagesReturnFailureWithoutModifyingDb() = runBlocking {
        val existingDeckId = decks.createDeck("Existing")
        cards.addBasic(existingDeckId, "Keep Front", "Keep Back")

        fun zipWith(entryName: String, content: ByteArray): ByteArray = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zip ->
                zip.putNextEntry(ZipEntry(entryName))
                zip.write(content)
                zip.closeEntry()
            }
        }.toByteArray()

        val corruptInputs =
            listOf(
                byteArrayOf(0x7F, -0x10, 0x00, 0x42, -0x55, 0x13),
                zipWith("media", "{}".toByteArray()),
                zipWith("../evil.txt", "pwn".toByteArray()),
            )

        val importer = ApkgImporter(app, decks, study, images)
        corruptInputs.forEach { payload ->
            val result = importer.import(ByteArrayInputStream(payload))
            assertTrue(result.isFailure)
            assertEquals(1, decks.decks().size)
            assertEquals(1, cards.cardCount())
        }
        assertFalse(File(app.cacheDir, "evil.txt").exists())
    }

    @Test
    fun database_deletingCardCascadesToReviewLogs() = runBlocking {
        val deckId = decks.createDeck("Cascade")
        val cardId = cards.addBasic(deckId, "Q", "A")
        study.review(cards.card(cardId)!!, Rating.GOOD)

        assertEquals(1, db.reviewDao().logCount(cardId))
        assertEquals(1, db.reviewDao().observeAllLogs().first().size)

        db.cardDao().deleteCardById(cardId)

        assertNull(cards.card(cardId))
        assertEquals(0, db.reviewDao().logCount(cardId))
        assertTrue(db.reviewDao().observeAllLogs().first().isEmpty())
    }
}
