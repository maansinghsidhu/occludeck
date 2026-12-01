package io.appfactory.occludeck

import android.app.Application
import android.os.Looper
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
import io.appfactory.occludeck.data.prefs.ThemeMode
import io.appfactory.occludeck.platform.AccountState
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.AuthProviderKind
import io.appfactory.occludeck.platform.CloudSyncPayload
import io.appfactory.occludeck.ui.screens.auth.AuthMode
import io.appfactory.occludeck.ui.screens.auth.AuthScreen
import io.appfactory.occludeck.ui.screens.auth.AuthViewModel
import io.appfactory.occludeck.ui.screens.settings.SettingsScreen
import io.appfactory.occludeck.ui.screens.settings.SettingsViewModel
import io.appfactory.occludeck.ui.screens.settings.SubscriptionScreen
import io.appfactory.occludeck.ui.theme.AppFactoryTheme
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h1100dp-xhdpi")
class AuthAndAccountFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var fakeAuth: FakeAccountAuthRepository
    private lateinit var container: AppContainer

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        fakeAuth = FakeAccountAuthRepository()
        container = AppContainer.inMemory(context = app, auth = fakeAuth)
        runBlocking { container.entitlements.setPreviewTier(AppTier.FREE) }
    }

    @After
    fun tearDown() {
        container.scope.cancel()
        container.database.close()
    }

    @Test
    fun authViewModel_validatesInputsAndClearsErrorsOnModeSwitch() {
        val viewModel = AuthViewModel(container)
        val job = container.scope.launch { viewModel.state.collect {} }
        try {
            viewModel.submitEmailAuth()
            awaitCondition { viewModel.state.value.emailError != null }
            assertEquals("Enter your email address.", viewModel.state.value.emailError)
            assertEquals("Enter your password.", viewModel.state.value.passwordError)

            viewModel.updateEmail("not-an-email")
            viewModel.updatePassword("12345")
            viewModel.submitEmailAuth()
            awaitCondition { viewModel.state.value.emailError == "Enter a valid email address." }
            assertEquals("Password must be at least 6 characters.", viewModel.state.value.passwordError)

            viewModel.setMode(AuthMode.CREATE_ACCOUNT)
            awaitCondition { viewModel.state.value.mode == AuthMode.CREATE_ACCOUNT }
            assertNull(viewModel.state.value.emailError)
            assertNull(viewModel.state.value.passwordError)
            assertNull(viewModel.state.value.bannerMessage)

            viewModel.setMode(AuthMode.SIGN_IN)
            awaitCondition { viewModel.state.value.mode == AuthMode.SIGN_IN }
        } finally {
            job.cancel()
        }
    }

    @Test
    fun authViewModel_passwordResetAndFriendlyFailureBanner() {
        val viewModel = AuthViewModel(container)
        val job = container.scope.launch { viewModel.state.collect {} }
        try {
            viewModel.sendPasswordReset("bad-email")
            awaitCondition { viewModel.state.value.bannerIsError }
            assertEquals("Enter a valid email address.", viewModel.state.value.bannerMessage)

            viewModel.sendPasswordReset("ada@occludeck.test")
            awaitCondition {
                !viewModel.state.value.busy &&
                    viewModel.state.value.bannerMessage == "Password reset link sent to ada@occludeck.test."
            }
            assertFalse(viewModel.state.value.bannerIsError)
            assertEquals("ada@occludeck.test", fakeAuth.resetCalledWithEmail)

            fakeAuth.nextSignInError = "Network unavailable. Please try again."
            viewModel.signInWithGoogle(null)
            awaitCondition { !viewModel.state.value.busy && viewModel.state.value.bannerIsError }
            assertEquals("Network unavailable. Please try again.", viewModel.state.value.bannerMessage)
            assertFalse(viewModel.state.value.authCompleted)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun authViewModel_googleAndEmailSignInCompleteAuth() = runBlocking {
        val viewModel = AuthViewModel(container)
        val job = container.scope.launch { viewModel.state.collect {} }
        try {
            viewModel.signInWithGoogle(null)
            awaitCondition { !viewModel.state.value.busy && viewModel.state.value.authCompleted }
            val googleAccount = viewModel.state.value.accountState as AccountState.SignedIn
            assertEquals(AuthProviderKind.GOOGLE, googleAccount.providerKind)
            assertEquals("Ada Lovelace", googleAccount.displayName)
            viewModel.consumeAuthCompleted()
            assertFalse(viewModel.state.value.authCompleted)

            fakeAuth.signOut()
            viewModel.setMode(AuthMode.CREATE_ACCOUNT)
            viewModel.updateDisplayName("Marie Curie")
            viewModel.updateEmail("marie@occludeck.test")
            viewModel.updatePassword("radium42")
            viewModel.submitEmailAuth()
            awaitCondition { !viewModel.state.value.busy && viewModel.state.value.authCompleted }

            val emailAccount = viewModel.state.value.accountState as AccountState.SignedIn
            assertEquals(AuthProviderKind.EMAIL_PASSWORD, emailAccount.providerKind)
            assertEquals("Marie Curie", emailAccount.displayName)
            assertEquals("", viewModel.state.value.password)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun authScreen_rendersGoogleCtaPasswordToggleCreateAccountAndOfflineButton() {
        val viewModel = AuthViewModel(container)
        var backClicks = 0
        composeRule.setContent {
            AppFactoryTheme {
                AuthScreen(
                    controller = viewModel,
                    onBack = { backClicks++ },
                    onAuthenticated = {},
                )
            }
        }

        waitForText("Continue with Google")
        composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Show password").performClick()
        composeRule.onNodeWithContentDescription("Hide password").assertIsDisplayed()

        composeRule.onNodeWithText("Create Account").performClick()
        waitForText("Display name (optional)")
        composeRule.onNodeWithText("Display name (optional)").assertIsDisplayed()

        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Continue Without Account (Offline Mode)"))
        composeRule.onNodeWithText("Continue Without Account (Offline Mode)").performClick()
        assertEquals(1, backClicks)
    }

    @Test
    fun settingsViewModel_signOutKeepsLocalDecksAndCardsIntact() = runBlocking {
        fakeAuth.signInWithEmail("scholar@occludeck.test", "secret12")
        val deckId = container.decks.createDeck("Neurology")
        container.cards.addBasic(deckId, "Synapse", "Signal junction between neurons")

        val viewModel = SettingsViewModel(container)
        val job = container.scope.launch { viewModel.state.collect {} }
        try {
            viewModel.signOut()
            awaitCondition {
                viewModel.state.value.accountState == AccountState.SignedOut &&
                    !viewModel.state.value.statusMessage.isNullOrBlank()
            }
            assertEquals(1, fakeAuth.signOutCalls)
            assertTrue(viewModel.state.value.statusMessage.orEmpty().contains("Signed out"))
            assertEquals(listOf("Neurology"), container.decks.decks().map { it.name })
            assertEquals(1, container.cards.cardCount())
        } finally {
            job.cancel()
        }
    }

    @Test
    fun settingsViewModel_deleteAccountRequiresReauthBeforeWipingCloudAndPreservesLocalDecks() = runBlocking {
        fakeAuth.signInWithEmail("scholar@occludeck.test", "secret12")
        fakeAuth.storedBackup = CloudSyncPayload(1_700_000_000_000L, 1, "{}", emptyMap())
        fakeAuth.requireReauthOnDelete = true
        val deckId = container.decks.createDeck("Anatomy")
        container.cards.addBasic(deckId, "Aorta", "Main systemic artery")

        val viewModel = SettingsViewModel(container)
        val job = container.scope.launch { viewModel.state.collect {} }
        try {
            viewModel.deleteAccount()
            awaitCondition { !viewModel.state.value.busy && viewModel.state.value.reauthPrompt != null }

            assertEquals(0, fakeAuth.cloudWipeCount)
            assertEquals(0, fakeAuth.userDeleteCount)
            assertNotNull(fakeAuth.storedBackup)
            assertEquals(AuthProviderKind.EMAIL_PASSWORD, viewModel.state.value.reauthPrompt?.providerKind)

            viewModel.reauthenticateAndDelete(null, "secret12")
            awaitCondition {
                !viewModel.state.value.busy &&
                    viewModel.state.value.accountState == AccountState.SignedOut
            }

            assertEquals("secret12", fakeAuth.reauthEmailPassword)
            assertEquals(1, fakeAuth.cloudWipeCount)
            assertEquals(1, fakeAuth.userDeleteCount)
            assertNull(fakeAuth.storedBackup)
            assertNull(viewModel.state.value.reauthPrompt)
            assertEquals(listOf("Anatomy"), container.decks.decks().map { it.name })
            assertEquals(1, container.cards.cardCount())
        } finally {
            job.cancel()
        }
    }

    @Test
    fun settingsScreen_themeSwitcherLegalDialogsAndDeveloperPreviewWork() {
        val viewModel = SettingsViewModel(container)
        composeRule.setContent {
            AppFactoryTheme {
                SettingsScreen(
                    controller = viewModel,
                    onOpenAuth = {},
                    onOpenSubscription = {},
                    onShowMessage = {},
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Dark"))
        composeRule.onNodeWithText("Dark").performClick()
        composeRule.waitUntil(5_000) {
            runBlocking { container.settings.settings.first().themeMode == ThemeMode.DARK }
        }
        composeRule.onNodeWithText("Light").performClick()
        composeRule.waitUntil(5_000) {
            runBlocking { container.settings.settings.first().themeMode == ThemeMode.LIGHT }
        }
        composeRule.onNodeWithText("System").performClick()
        composeRule.waitUntil(5_000) {
            runBlocking { container.settings.settings.first().themeMode == ThemeMode.SYSTEM }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Privacy Policy"))
        composeRule.onNodeWithText("Privacy Policy").performClick()
        waitForText("1. Local-First Ownership")
        composeRule.onNodeWithText("Close").performClick()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Terms of Service"))
        composeRule.onNodeWithText("Terms of Service").performClick()
        waitForText("1. Software License")
        composeRule.onNodeWithText("Close").performClick()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Developer & Preview", ignoreCase = true))
        composeRule.onNodeWithText("Pro Preview").assertDoesNotExist()
        composeRule.onNodeWithText("Developer & Preview", ignoreCase = true).performClick()
        waitForText("Pro Preview")
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Pro Preview"))
        composeRule.onNodeWithText("Pro Preview").performClick()
        composeRule.waitUntil(5_000) { container.entitlements.tier.value == AppTier.PRO }
    }

    @Test
    fun subscriptionScreen_planSelectionUpdatesActionAndUnlocksProPreview() {
        val viewModel = SettingsViewModel(container)
        composeRule.setContent {
            AppFactoryTheme {
                SubscriptionScreen(
                    controller = viewModel,
                    onBack = {},
                    onShowMessage = {},
                )
            }
        }

        waitForText("OccluDeck Plans & Pro")
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Monthly"))
        composeRule.onNodeWithText("Monthly").performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Continue with Monthly"))
        composeRule.onNodeWithText("Continue with Monthly").assertIsDisplayed()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Lifetime"))
        composeRule.onNodeWithText("Lifetime").performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Continue with Lifetime"))
        composeRule.onNodeWithText("Continue with Lifetime").performClick()

        waitForText("Try Pro Preview")
        composeRule.onNodeWithText("Try Pro Preview").performClick()
        composeRule.waitUntil(5_000) { container.entitlements.tier.value == AppTier.PRO }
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
