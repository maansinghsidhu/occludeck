package io.appfactory.occludeck

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.DemoDiagrams
import io.appfactory.occludeck.platform.DiagramVisionEngine
import io.appfactory.occludeck.platform.VisionMode
import io.appfactory.occludeck.platform.VisionResult
import io.appfactory.occludeck.platform.VoiceIO
import io.appfactory.occludeck.ui.AppRoot
import io.appfactory.occludeck.ui.theme.AppFactoryTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeDiagramVisionEngine : DiagramVisionEngine {
    private val anatomyWords = DemoDiagrams.render(DemoDiagrams.anatomy).second
    override val engineName: String = "FakeVision"

    override suspend fun analyze(bitmap: Bitmap, mode: VisionMode): VisionResult = VisionResult(
        engineName = engineName,
        fullText = "FSRS-5: Predicts recall probability using stability.",
        words = anatomyWords,
    )
}

private class FakeVoiceIO : VoiceIO {
    override val available: Boolean = false

    override fun speak(text: String, onDone: () -> Unit) = onDone()

    override fun listen(onResult: (String?) -> Unit) = onResult(null)

    override fun stop() = Unit

    override fun release() = Unit
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h1100dp-xhdpi")
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var container: AppContainer

    @Before
    fun setup() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        container =
            AppContainer.inMemory(
                context = app,
                vision = FakeDiagramVisionEngine(),
                voiceFactory = { FakeVoiceIO() },
            )
        runBlocking { container.entitlements.setPreviewTier(AppTier.FREE) }
    }

    @After
    fun tearDown() {
        container.database.close()
    }

    @Test
    fun desk_displaysAppNameAndSeededDeck() {
        runBlocking { container.seedStarter() }
        composeRule.setContent {
            AppFactoryTheme {
                AppRoot(container = container)
            }
        }

        waitForText("Welcome to OccluDeck")
        composeRule.onNodeWithText("OccluDeck").assertIsDisplayed()
        composeRule.onNodeWithText("Welcome to OccluDeck").assertIsDisplayed()
    }

    @Test
    fun navigationTabs_switchBetweenDeskStudyStatsAndSettings() {
        runBlocking { container.seedStarter() }
        composeRule.setContent {
            AppFactoryTheme {
                AppRoot(container = container)
            }
        }
        waitForText("Welcome to OccluDeck")

        composeRule.onNodeWithText("Study").performClick()
        waitForText("Show Answer")
        composeRule.onNodeWithText("Show Answer").assertIsDisplayed()

        composeRule.onNodeWithText("Stats").performClick()
        waitForText("FSRS-5 Retention & Streaks")
        composeRule.onNodeWithText("84-Day Study Heatmap", ignoreCase = true).assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        waitForText("Desk Settings & Tier")
        composeRule.onNodeWithText("Subscription & Plan", ignoreCase = true).assertIsDisplayed()

        composeRule.onNodeWithText("Desk").performClick()
        waitForText("Today's Desk Queue", ignoreCase = true)
        composeRule.onNodeWithText("Today's Desk Queue", ignoreCase = true).assertIsDisplayed()
    }

    @Test
    fun study_flipAndRateGradesCardAndUpdatesStats() {
        runBlocking {
            val deckId = container.decks.createDeck("Quick Deck")
            container.cards.addBasic(deckId, "Capital of France?", "Paris")
        }
        composeRule.setContent {
            AppFactoryTheme {
                AppRoot(container = container)
            }
        }
        waitForText("Quick Deck")

        composeRule.onNodeWithText("Study").performClick()
        waitForText("Show Answer")
        composeRule.onNodeWithText("Show Answer").performClick()

        waitForText("Good")
        composeRule.onNodeWithText("Good").performClick()

        waitForText("Desk cleared!")
        composeRule.onNodeWithText("You graded 1 card(s) this session", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Retention Stats").performClick()
        waitForText("1 lifetime reviews · 0 due right now")
        composeRule.onNodeWithText("1 lifetime reviews · 0 due right now").assertIsDisplayed()
    }

    @Test
    fun settingsProSwitcher_unlocksAutoOccludeAndSnapNotes() {
        runBlocking { container.seedStarter() }
        composeRule.setContent {
            AppFactoryTheme {
                AppRoot(container = container)
            }
        }
        waitForText("Occlude Diagram")

        composeRule.onNodeWithText("Occlude Diagram").performClick()
        waitForText("Demo: Heart anatomy")
        composeRule.onNodeWithText("Demo: Heart anatomy").performClick()

        waitForText("Auto-Occlude (Pro)")
        composeRule.onNodeWithText("Auto-Occlude (Pro)").performClick()
        waitForText("One-Tap Auto-Occlusion (Pro)")
        composeRule.onNodeWithText("View Pro Plans").performClick()

        waitForText("OccluDeck Plans & Pro")
        val upgradeLabel = if (container.auth.supportsCloudAuth) "Continue with Annual" else "Preview Pro Features"
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(upgradeLabel))
        waitForText(upgradeLabel)
        composeRule.onNodeWithText(upgradeLabel).performClick()

        waitForText("Try Pro Preview")
        composeRule.onNodeWithText("Try Pro Preview").performClick()
        runCatching {
            composeRule.waitUntil(5_000) { container.entitlements.tier.value == AppTier.PRO }
        }.onFailure { err ->
            val tree = composeRule.onRoot().printToString()
            throw AssertionError("Tier stayed ${container.entitlements.tier.value}. Tree:\n$tree", err)
        }

        composeRule.onNodeWithContentDescription("Back to settings").performClick()

        waitForText("Auto-Occlude")
        composeRule.onNodeWithText("Auto-Occlude").performClick()
        waitForText("Save 10 Card(s)")
        composeRule.onNodeWithText("Save 10 Card(s)").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Back").performClick()
        waitForText("Snap Notes")
        composeRule.onNodeWithText("Snap Notes").performClick()

        waitForText("Generate Atomic Cards")
        composeRule.onNodeWithText("Pro On-Device Synthesis", ignoreCase = true).assertDoesNotExist()
        composeRule.onNodeWithText("Demo Note").performClick()
        waitForText("Demo Lecture Page")
        composeRule.onNodeWithText("Generate Atomic Cards").performClick()
        waitForText("BASIC ATOMIC CARD", substring = true)
    }

    @Test
    fun darkTheme_rendersDeskWithoutError() {
        runBlocking { container.seedStarter() }
        composeRule.setContent {
            AppFactoryTheme(darkTheme = true) {
                AppRoot(container = container)
            }
        }

        waitForText("Welcome to OccluDeck")
        composeRule.onNodeWithText("OccluDeck").assertIsDisplayed()
    }

    @Test
    fun desk_openDeckWithPercentCharacterDisplaysDeckDetailWithoutCrash() {
        runBlocking {
            val deckId = container.decks.createDeck("100% Bio")
            container.cards.addBasic(deckId, "Cell power", "Mitochondria")
        }
        composeRule.setContent {
            AppFactoryTheme {
                AppRoot(container = container)
            }
        }

        waitForText("100% Bio")
        composeRule.onNodeWithText("100% Bio").performClick()

        waitForText("Study This Deck")
        composeRule.onNodeWithText("Study This Deck").assertIsDisplayed()
        composeRule.onNodeWithText("100% Bio").assertIsDisplayed()
    }

    private fun waitForText(text: String, substring: Boolean = false, ignoreCase: Boolean = false) {
        runCatching {
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText(text, substring = substring, ignoreCase = ignoreCase)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
        }.onFailure { err ->
            val tree = composeRule.onRoot().printToString()
            throw AssertionError("Timed out waiting for '$text'. Tree:\n$tree", err)
        }
    }
}
