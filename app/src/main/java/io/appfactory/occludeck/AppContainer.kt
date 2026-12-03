package io.appfactory.occludeck

import android.content.Context
import io.appfactory.occludeck.data.anki.ApkgExporter
import io.appfactory.occludeck.data.anki.ApkgImporter
import io.appfactory.occludeck.data.backup.CloudBackupService
import io.appfactory.occludeck.data.local.OccluDeckDatabase
import io.appfactory.occludeck.data.prefs.SettingsRepository
import io.appfactory.occludeck.data.repository.CardRepository
import io.appfactory.occludeck.data.repository.DeckRepository
import io.appfactory.occludeck.data.repository.StudyRepository
import io.appfactory.occludeck.domain.fsrs.Fsrs5
import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.platform.AccountAuthRepository
import io.appfactory.occludeck.platform.AndroidVoiceIO
import io.appfactory.occludeck.platform.DemoDiagrams
import io.appfactory.occludeck.platform.DiagramVisionEngine
import io.appfactory.occludeck.platform.EntitlementRepository
import io.appfactory.occludeck.platform.FlavorPlatform
import io.appfactory.occludeck.platform.ImageStore
import io.appfactory.occludeck.platform.InAppReviewHelper
import io.appfactory.occludeck.platform.LocalPreviewEntitlementRepository
import io.appfactory.occludeck.platform.NoOpVisionEngine
import io.appfactory.occludeck.platform.ReviewWidgetUpdater
import io.appfactory.occludeck.platform.VoiceIO
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Bundled platform/repository dependencies for [AppContainer]. */
data class AppDependencies(
    val entitlements: EntitlementRepository,
    val auth: AccountAuthRepository,
    val vision: DiagramVisionEngine,
    val settings: SettingsRepository,
    val voiceFactory: (Context) -> VoiceIO = { ctx -> AndroidVoiceIO(ctx) },
    val inAppReview: InAppReviewHelper = FlavorPlatform.createInAppReviewHelper(),
)

/** Navigation targets triggered externally by Share Target or App Shortcuts. */
sealed interface LaunchIntentTarget {
    data object StudyDue : LaunchIntentTarget

    data object NewDiagram : LaunchIntentTarget

    data class OpenImage(val path: String) : LaunchIntentTarget
}

/** Lightweight manual DI container (no annotation processing, instant cold start). */
class AppContainer(
    val context: Context,
    val database: OccluDeckDatabase,
    deps: AppDependencies,
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    widgetUpdates: Boolean = true,
) {
    val entitlements: EntitlementRepository = deps.entitlements
    val auth: AccountAuthRepository = deps.auth
    val vision: DiagramVisionEngine = deps.vision
    val settings: SettingsRepository = deps.settings
    val voiceFactory: (Context) -> VoiceIO = deps.voiceFactory
    val inAppReview: InAppReviewHelper = deps.inAppReview

    val images = ImageStore(context)
    private val notifyWidget: () -> Unit = { if (widgetUpdates) ReviewWidgetUpdater.request(context) }
    val decks = DeckRepository(database.deckDao(), database.cardDao(), onChanged = notifyWidget)
    val cards = CardRepository(database.cardDao(), database.reviewDao(), onChanged = notifyWidget)
    val repository = StudyRepository(database.cardDao(), database.reviewDao(), Fsrs5(), onChanged = notifyWidget)
    val apkgExporter = ApkgExporter(context, images)
    val apkgImporter = ApkgImporter(context, decks, repository, images)
    val cloudBackup = CloudBackupService(decks, cards, repository, settings)

    private val _launchTarget = MutableStateFlow<LaunchIntentTarget?>(null)
    val launchTarget: StateFlow<LaunchIntentTarget?> = _launchTarget.asStateFlow()

    private val _seeding = MutableStateFlow(false)
    val seeding: StateFlow<Boolean> = _seeding.asStateFlow()

    fun offerLaunchTarget(target: LaunchIntentTarget?) {
        _launchTarget.value = target
    }

    fun consumeLaunchTarget(): LaunchIntentTarget? {
        val current = _launchTarget.value
        _launchTarget.value = null
        return current
    }

    /** Seeds a welcome deck exactly once so the first launch has instant utility. */
    fun seedStarterIfNeeded() {
        _seeding.value = true
        scope.launch {
            try {
                if (settings.settings.first().starterSeeded || cards.cardCount() > 0) {
                    settings.markStarterSeeded()
                } else {
                    seedStarter()
                    settings.markStarterSeeded()
                }
            } finally {
                _seeding.value = false
            }
        }
    }

    suspend fun seedStarter() {
        val deck = decks.createDeck("Welcome to OccluDeck")
        cards.addBasic(
            deck,
            "What does **FSRS** stand for?",
            "Free Spaced Repetition Scheduler: it models memory stability and predicts recall.",
        )
        cards.addCloze(
            deck,
            "The {{c1::Ebbinghaus}} forgetting curve is modelled as \$R = e^{-t/S}\$ where {{c2::S}} is stability.",
        )
        cards.addBasic(
            deck,
            "Energy-mass equivalence",
            "\$E = mc^2\$ and ==highlight== key terms with double equals.",
        )
        val (bitmap, truth) = DemoDiagrams.render(DemoDiagrams.anatomy)
        val path = images.saveBitmap(bitmap)
        val masks =
            truth.take(STARTER_MASKS).mapIndexed { i, w ->
                OcclusionMask(i + 1, w.left, w.top, w.width, w.height, w.text).clamped()
            }
        cards.addOcclusion(deck, path, masks, "Heart anatomy")
    }

    companion object {
        private const val STARTER_MASKS = 5

        fun create(context: Context): AppContainer {
            val app = context.applicationContext
            val deps =
                AppDependencies(
                    entitlements = LocalPreviewEntitlementRepository(app),
                    auth = FlavorPlatform.createAuth(app),
                    vision = FlavorPlatform.createVisionEngine(app),
                    settings = SettingsRepository(app),
                )
            return AppContainer(
                context = app,
                database = OccluDeckDatabase.create(app),
                deps = deps,
            )
        }

        fun inMemory(
            context: Context,
            vision: DiagramVisionEngine = NoOpVisionEngine(),
            voiceFactory: (Context) -> VoiceIO = { ctx -> AndroidVoiceIO(ctx) },
            auth: AccountAuthRepository = FlavorPlatform.createAuth(context.applicationContext),
            entitlements: EntitlementRepository? = null,
        ): AppContainer {
            val app = context.applicationContext
            val deps =
                AppDependencies(
                    entitlements = entitlements ?: LocalPreviewEntitlementRepository(app, persist = false),
                    auth = auth,
                    vision = vision,
                    settings = SettingsRepository(app, persist = false),
                    voiceFactory = voiceFactory,
                )
            return AppContainer(
                context = app,
                database = OccluDeckDatabase.inMemory(app),
                deps = deps,
                widgetUpdates = false,
            )
        }
    }
}
