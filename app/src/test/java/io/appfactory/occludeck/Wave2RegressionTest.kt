package io.appfactory.occludeck

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.domain.model.Rating
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.VisionMode
import io.appfactory.occludeck.platform.VoiceIO
import io.appfactory.occludeck.ui.components.InteractiveOcclusionEditorCanvas
import io.appfactory.occludeck.ui.screens.studio.SnapNotesViewModel
import io.appfactory.occludeck.ui.screens.study.StudyScreen
import io.appfactory.occludeck.ui.screens.study.StudyUiState
import io.appfactory.occludeck.ui.screens.study.StudyViewModel
import io.appfactory.occludeck.ui.theme.AppFactoryTheme
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

private class NoOpTestVoiceIO : VoiceIO {
    override val available: Boolean = false

    override fun speak(text: String, onDone: () -> Unit) = onDone()

    override fun listen(onResult: (String?) -> Unit) = onResult(null)

    override fun stop() = Unit

    override fun release() = Unit
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h1100dp-xhdpi")
class Wave2RegressionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var container: AppContainer

    @Before
    fun setup() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        container =
            AppContainer.inMemory(
                context = app,
                voiceFactory = { NoOpTestVoiceIO() },
            )
        runBlocking { container.entitlements.setPreviewTier(AppTier.FREE) }
    }

    @After
    fun tearDown() {
        container.scope.cancel()
        container.database.close()
    }

    @Test
    fun interactiveOcclusionEditorCanvas_multiStepDragMoveUpdatesMaskAcrossCumulativeDelta() {
        val bitmap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        var latestMasks: List<OcclusionMask> = emptyList()
        var latestSelectedId: Int? = null
        var updateCallbacks = 0

        try {
            composeRule.setContent {
                var masks by remember {
                    mutableStateOf(
                        listOf(OcclusionMask(id = 1, left = 0.20f, top = 0.20f, width = 0.20f, height = 0.20f)),
                    )
                }
                var selectedMaskId by remember { mutableStateOf<Int?>(null) }
                var updateCount by remember { mutableIntStateOf(0) }
                latestMasks = masks
                latestSelectedId = selectedMaskId
                updateCallbacks = updateCount

                AppFactoryTheme {
                    Box(modifier = Modifier.width(320.dp)) {
                        InteractiveOcclusionEditorCanvas(
                            bitmap = bitmap,
                            masks = masks,
                            selectedMaskId = selectedMaskId,
                            drawMode = true,
                            hideAll = false,
                            zoomScale = 1f,
                            panOffset = Offset.Zero,
                            onTransform = { _, _ -> },
                            onSelectMask = { selectedMaskId = it },
                            onAddMask = { masks = masks + it },
                            onUpdateMask = { updated ->
                                updateCount++
                                masks = masks.map { if (it.id == updated.id) updated else it }
                            },
                            modifier = Modifier.testTag("editorCanvas"),
                        )
                    }
                }
            }

            composeRule.onNodeWithTag("editorCanvas").performTouchInput {
                down(Offset(width * 0.26f, height * 0.26f))
                moveBy(Offset(width * 0.08f, height * 0.06f))
                moveBy(Offset(width * 0.08f, height * 0.06f))
                moveBy(Offset(width * 0.08f, height * 0.06f))
                up()
            }
            composeRule.waitForIdle()

            assertEquals(1, latestSelectedId)
            assertEquals(1, latestMasks.size)
            assertTrue("Expected >= 3 drag updates, got $updateCallbacks", updateCallbacks >= 3)
            val moved = latestMasks.single()
            assertTrue("Expected left > 0.36f after cumulative drag, was ${moved.left}", moved.left > 0.36f)
            assertTrue("Expected top > 0.30f after cumulative drag, was ${moved.top}", moved.top > 0.30f)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun interactiveOcclusionEditorCanvas_multiStepDrawModeCommitsNewMask() {
        val bitmap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        var latestMasks: List<OcclusionMask> = emptyList()

        try {
            composeRule.setContent {
                var masks by remember { mutableStateOf(emptyList<OcclusionMask>()) }
                latestMasks = masks

                AppFactoryTheme {
                    Box(modifier = Modifier.width(320.dp)) {
                        InteractiveOcclusionEditorCanvas(
                            bitmap = bitmap,
                            masks = masks,
                            selectedMaskId = null,
                            drawMode = true,
                            hideAll = false,
                            zoomScale = 1f,
                            panOffset = Offset.Zero,
                            onTransform = { _, _ -> },
                            onSelectMask = {},
                            onAddMask = { masks = masks + it },
                            onUpdateMask = {},
                            modifier = Modifier.testTag("editorCanvas"),
                        )
                    }
                }
            }

            composeRule.onNodeWithTag("editorCanvas").performTouchInput {
                down(Offset(width * 0.15f, height * 0.15f))
                moveBy(Offset(width * 0.10f, height * 0.08f))
                moveBy(Offset(width * 0.10f, height * 0.08f))
                moveBy(Offset(width * 0.10f, height * 0.08f))
                up()
            }
            composeRule.waitForIdle()

            assertEquals(1, latestMasks.size)
            val created = latestMasks.single()
            assertTrue("Expected created mask width > 0.20f, was ${created.width}", created.width > 0.20f)
            assertTrue("Expected created mask height > 0.15f, was ${created.height}", created.height > 0.15f)
        } finally {
            bitmap.recycle()
        }
    }

    @Test
    fun studyViewModel_rateAgainOnSingleCardResetsFlippedBeforeNextLoad() {
        val deckId =
            runBlocking {
                val id = container.decks.createDeck("Solo Deck")
                container.cards.addBasic(id, "Solo Prompt", "Solo Secret")
                id
            }
        val viewModel = StudyViewModel(container)
        val emissions = mutableListOf<StudyUiState>()
        val collectJob = container.scope.launch { viewModel.state.collect { emissions += it } }

        try {
            viewModel.ensureLoaded(deckId)
            awaitCondition { !viewModel.state.value.loading && viewModel.state.value.currentCard != null }

            viewModel.flip(true)
            awaitCondition { viewModel.state.value.flipped }

            val preRateCount = emissions.size
            viewModel.rate(Rating.AGAIN)
            awaitCondition { viewModel.state.value.reviewedInSession == 1 && !viewModel.state.value.loading }

            val postRateEmissions = emissions.drop(preRateCount).filter { it.reviewedInSession >= 1 }
            assertTrue("Expected emissions after rate()", postRateEmissions.isNotEmpty())
            assertTrue(
                "flipped must remain false once reviewedInSession advances",
                postRateEmissions.none { it.flipped },
            )
            assertFalse(viewModel.state.value.flipped)
            assertEquals(1, viewModel.state.value.sessionRatings[Rating.AGAIN])
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun studyViewModel_rateGoodWithTwoCardsResetsFlippedAndAdvancesToNextCard() {
        val deckId =
            runBlocking {
                val id = container.decks.createDeck("Pair Deck")
                container.cards.addBasic(id, "Prompt One", "Answer One")
                container.cards.addBasic(id, "Prompt Two", "Answer Two")
                id
            }
        val viewModel = StudyViewModel(container)
        val emissions = mutableListOf<StudyUiState>()
        val collectJob = container.scope.launch { viewModel.state.collect { emissions += it } }

        try {
            viewModel.ensureLoaded(deckId)
            awaitCondition { !viewModel.state.value.loading && viewModel.state.value.currentCard != null }
            val firstCardId = viewModel.state.value.currentCard!!.id

            viewModel.flip(true)
            awaitCondition { viewModel.state.value.flipped }

            val preRateCount = emissions.size
            viewModel.rate(Rating.GOOD)
            awaitCondition {
                viewModel.state.value.reviewedInSession == 1 &&
                    !viewModel.state.value.loading &&
                    viewModel.state.value.currentCard != null
            }

            val postRateEmissions = emissions.drop(preRateCount).filter { it.reviewedInSession >= 1 }
            assertTrue("Expected emissions after rate()", postRateEmissions.isNotEmpty())
            assertTrue(
                "flipped must remain false once reviewedInSession advances",
                postRateEmissions.none { it.flipped },
            )
            assertFalse(viewModel.state.value.flipped)
            val nextCard = viewModel.state.value.currentCard
            assertNotNull(nextCard)
            assertTrue("Expected second card, still got $firstCardId", nextCard!!.id != firstCardId)
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun studyScreen_flipAndRateGoodWithTwoCardsShowsPromptFaceWithoutAnswerLeak() {
        val deckId =
            runBlocking {
                val id = container.decks.createDeck("UI Pair Deck")
                container.cards.addBasic(id, "Prompt Alpha", "Hidden Answer Alpha")
                container.cards.addBasic(id, "Prompt Beta", "Hidden Answer Beta")
                id
            }
        val viewModel = StudyViewModel(container)

        composeRule.setContent {
            AppFactoryTheme {
                StudyScreen(
                    controller = viewModel,
                    initialDeckId = deckId,
                    onGoToDesk = {},
                    onGoToStats = {},
                    onOpenProSettings = {},
                )
            }
        }

        waitForText("Prompt Alpha")
        composeRule.onNodeWithText("Tap card or Show Answer to flip").assertIsDisplayed()
        composeRule.onNodeWithText("Hidden Answer Alpha").assertDoesNotExist()

        composeRule.onNodeWithText("Show Answer").performClick()
        waitForText("Hidden Answer Alpha")
        waitForText("Good")
        composeRule.onNodeWithText("Good").performClick()

        waitForText("Prompt Beta")
        composeRule.onNodeWithText("Tap card or Show Answer to flip").assertIsDisplayed()
        composeRule.onNodeWithText("Show Answer").assertIsDisplayed()
        composeRule.onNodeWithText("Hidden Answer Alpha").assertDoesNotExist()
        composeRule.onNodeWithText("Hidden Answer Beta").assertDoesNotExist()
    }

    @Test
    fun studyScreen_flipAndRateAgainOnSingleCardResetsFlippedWithoutLeakingAnswer() {
        val deckId =
            runBlocking {
                val id = container.decks.createDeck("UI Solo Deck")
                container.cards.addBasic(id, "Solo Prompt", "Solo Secret Answer")
                id
            }
        val viewModel = StudyViewModel(container)

        composeRule.setContent {
            AppFactoryTheme {
                StudyScreen(
                    controller = viewModel,
                    initialDeckId = deckId,
                    onGoToDesk = {},
                    onGoToStats = {},
                    onOpenProSettings = {},
                )
            }
        }

        waitForText("Solo Prompt")
        composeRule.onNodeWithText("Tap card or Show Answer to flip").assertIsDisplayed()
        composeRule.onNodeWithText("Solo Secret Answer").assertDoesNotExist()

        composeRule.onNodeWithText("Show Answer").performClick()
        waitForText("Solo Secret Answer")
        waitForText("Again")
        composeRule.onNodeWithText("Again").performClick()

        waitForText("Desk cleared!")
        assertFalse(viewModel.state.value.flipped)
        composeRule.onNodeWithText("Solo Secret Answer").assertDoesNotExist()
    }

    @Test
    fun snapNotesViewModel_firstAddedPageIsLabeledPageOne() {
        val vm = SnapNotesViewModel(container)
        vm.addImagePaths(listOf("/tmp/page_a.png", "/tmp/page_b.png"))
        assertEquals(listOf("Page 1", "Page 2"), vm.state.value.pages.map { it.label })
    }

    @Test
    fun visionEngine_extremeAspectRatioBitmap_doesNotCrash() {
        val thin = Bitmap.createBitmap(1, 2048, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        try {
            val result = runBlocking { container.vision.analyze(thin, VisionMode.DIAGRAM) }
            assertNotNull(result)
        } finally {
            if (!thin.isRecycled) thin.recycle()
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

    private fun waitForText(text: String) {
        runCatching {
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
            }
        }.onFailure { err ->
            val tree = composeRule.onRoot().printToString()
            throw AssertionError("Timed out waiting for '$text'. Tree:\n$tree", err)
        }
    }
}
