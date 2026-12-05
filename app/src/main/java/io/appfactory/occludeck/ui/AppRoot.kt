package io.appfactory.occludeck.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.appfactory.occludeck.AppContainer
import io.appfactory.occludeck.LaunchIntentTarget
import io.appfactory.occludeck.OccluDeckApplication
import io.appfactory.occludeck.R
import io.appfactory.occludeck.ui.screens.auth.AuthScreen
import io.appfactory.occludeck.ui.screens.auth.AuthViewModel
import io.appfactory.occludeck.ui.screens.desk.DeckDetailScreen
import io.appfactory.occludeck.ui.screens.desk.DeskScreen
import io.appfactory.occludeck.ui.screens.desk.DeskViewModel
import io.appfactory.occludeck.ui.screens.settings.SettingsScreen
import io.appfactory.occludeck.ui.screens.settings.SettingsViewModel
import io.appfactory.occludeck.ui.screens.settings.SubscriptionScreen
import io.appfactory.occludeck.ui.screens.stats.StatsScreen
import io.appfactory.occludeck.ui.screens.stats.StatsViewModel
import io.appfactory.occludeck.ui.screens.studio.OcclusionStudioScreen
import io.appfactory.occludeck.ui.screens.studio.OcclusionStudioViewModel
import io.appfactory.occludeck.ui.screens.studio.SnapNotesScreen
import io.appfactory.occludeck.ui.screens.studio.SnapNotesViewModel
import io.appfactory.occludeck.ui.screens.study.StudyScreen
import io.appfactory.occludeck.ui.screens.study.StudyViewModel
import kotlinx.coroutines.launch

private enum class TopTab(val route: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    DESK("desk", R.string.nav_desk, Icons.Outlined.Style),
    STUDY("study", R.string.nav_study, Icons.Outlined.PlayArrow),
    STATS("stats", R.string.nav_stats, Icons.Outlined.BarChart),
    SETTINGS("settings", R.string.nav_settings, Icons.Outlined.Settings),
}

private object Routes {
    const val DESK = "desk"
    const val STUDY = "study?deckId={deckId}"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val AUTH = "auth"
    const val SUBSCRIPTION = "subscription"
    const val DECK_DETAIL = "deck/{deckId}?name={name}"
    const val STUDIO = "studio?deckId={deckId}&image={image}"
    const val SNAP_NOTES = "snap?deckId={deckId}"

    fun study(deckId: Long? = null): String = if (deckId != null) "study?deckId=$deckId" else "study"

    fun deckDetail(deckId: Long, name: String): String = "deck/$deckId?name=${Uri.encode(name)}"

    fun studio(deckId: Long? = null, imagePath: String? = null): String {
        val encoded = imagePath?.let { Uri.encode(it) }.orEmpty()
        return "studio?deckId=${deckId ?: -1L}&image=$encoded"
    }

    fun snapNotes(deckId: Long? = null): String = "snap?deckId=${deckId ?: -1L}"
}

private class StudioControllers(val studio: OcclusionStudioViewModel, val snap: SnapNotesViewModel)

private class AppControllers(
    val desk: DeskViewModel,
    val study: StudyViewModel,
    val stats: StatsViewModel,
    val settings: SettingsViewModel,
    val auth: AuthViewModel,
    val studioPack: StudioControllers,
)

@Composable
private fun rememberAppControllers(container: AppContainer, useStableKeys: Boolean): AppControllers {
    val scopeKey =
        if (useStableKeys) {
            "app"
        } else {
            remember(container) { System.identityHashCode(container).toString() }
        }
    val desk: DeskViewModel = viewModel(key = "desk_$scopeKey") { DeskViewModel(container) }
    val study: StudyViewModel =
        viewModel(key = "study_$scopeKey") {
            StudyViewModel(container, runCatching { createSavedStateHandle() }.getOrElse { SavedStateHandle() })
        }
    val studio: OcclusionStudioViewModel =
        viewModel(key = "studio_$scopeKey") {
            OcclusionStudioViewModel(
                container,
                runCatching { createSavedStateHandle() }.getOrElse { SavedStateHandle() },
            )
        }
    val snap: SnapNotesViewModel =
        viewModel(key = "snap_$scopeKey") {
            SnapNotesViewModel(container, runCatching { createSavedStateHandle() }.getOrElse { SavedStateHandle() })
        }
    val stats: StatsViewModel = viewModel(key = "stats_$scopeKey") { StatsViewModel(container) }
    val settings: SettingsViewModel = viewModel(key = "settings_$scopeKey") { SettingsViewModel(container) }
    val auth: AuthViewModel = viewModel(key = "auth_$scopeKey") { AuthViewModel(container) }
    return remember(desk, study, studio, snap, stats, settings, auth) {
        AppControllers(desk, study, stats, settings, auth, StudioControllers(studio, snap))
    }
}

@Composable
fun AppRoot(modifier: Modifier = Modifier, container: AppContainer? = null) {
    val context = LocalContext.current
    val resolvedContainer =
        remember(container, context) {
            container ?: (context.applicationContext as OccluDeckApplication).container
        }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val controllers = rememberAppControllers(resolvedContainer, useStableKeys = container == null)

    val pendingLaunch by resolvedContainer.launchTarget.collectAsStateWithLifecycle()
    LaunchedEffect(pendingLaunch) {
        val target = resolvedContainer.consumeLaunchTarget() ?: return@LaunchedEffect
        when (target) {
            LaunchIntentTarget.StudyDue -> navController.navigateSingleTop(Routes.study())
            LaunchIntentTarget.NewDiagram -> navController.navigate(Routes.studio())
            is LaunchIntentTarget.OpenImage -> navController.navigate(Routes.studio(imagePath = target.path))
        }
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route.orEmpty()
    val showChrome = TopTab.entries.any { currentRoute.startsWith(it.route) }
    val showMessage: (String) -> Unit = { msg ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wideLayout = maxWidth >= 600.dp
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = { if (!wideLayout && showChrome) DeckBottomBar(currentRoute, navController) },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
                if (wideLayout && showChrome) DeckNavRail(currentRoute, navController)
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    OccluNavHost(
                        navController = navController,
                        container = resolvedContainer,
                        controllers = controllers,
                        showMessage = showMessage,
                        modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckBottomBar(currentRoute: String, navController: NavHostController) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        TopTab.entries.forEach { tab ->
            val label = stringResource(tab.labelRes)
            NavigationBarItem(
                selected = currentRoute.startsWith(tab.route),
                onClick = { navController.navigateSingleTop(tab.route) },
                icon = { Icon(tab.icon, contentDescription = label) },
                label = {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            letterSpacing = (-0.3).sp,
                        ),
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun DeckNavRail(currentRoute: String, navController: NavHostController) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        windowInsets = WindowInsets(0),
    ) {
        TopTab.entries.forEach { tab ->
            val label = stringResource(tab.labelRes)
            NavigationRailItem(
                selected = currentRoute.startsWith(tab.route),
                onClick = { navController.navigateSingleTop(tab.route) },
                icon = { Icon(tab.icon, contentDescription = label) },
                label = {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            letterSpacing = (-0.3).sp,
                        ),
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun OccluNavHost(
    navController: NavHostController,
    container: AppContainer,
    controllers: AppControllers,
    showMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(navController = navController, startDestination = Routes.DESK, modifier = modifier) {
        primaryTabRoutes(navController, controllers, showMessage)
        accountAndPlanRoutes(navController, controllers, showMessage)
        secondaryStudioRoutes(navController, container, controllers, showMessage)
    }
}

private fun NavGraphBuilder.primaryTabRoutes(
    navController: NavHostController,
    controllers: AppControllers,
    showMessage: (String) -> Unit,
) {
    composable(Routes.DESK) {
        DeskScreen(
            controller = controllers.desk,
            onStudyAll = {
                controllers.study.selectDeck(null)
                navController.navigateSingleTop(Routes.study())
            },
            onStudyDeck = { id -> navController.navigate(Routes.study(id)) },
            onOpenDeck = { id ->
                val name = controllers.desk.state.value.decks.firstOrNull { it.id == id }?.name ?: "Deck"
                navController.navigate(Routes.deckDetail(id, name))
            },
            onOpenOcclusionStudio = { deckId -> navController.navigate(Routes.studio(deckId)) },
            onOpenSnapNotes = { deckId -> navController.navigate(Routes.snapNotes(deckId)) },
            onShowMessage = showMessage,
        )
    }
    composable(
        Routes.STUDY,
        listOf(
            navArgument("deckId") {
                type = NavType.LongType
                defaultValue = -1L
            },
        ),
    ) { entry ->
        StudyScreen(
            controller = controllers.study,
            initialDeckId = (entry.arguments?.getLong("deckId") ?: -1L).takeIf { it >= 0L },
            onGoToDesk = { navController.navigateSingleTop(Routes.DESK) },
            onGoToStats = { navController.navigateSingleTop(Routes.STATS) },
            onOpenProSettings = { navController.navigate(Routes.SUBSCRIPTION) },
        )
    }
    composable(Routes.STATS) { StatsScreen(controller = controllers.stats) }
    composable(Routes.SETTINGS) {
        SettingsScreen(
            controller = controllers.settings,
            onOpenAuth = { navController.navigate(Routes.AUTH) },
            onOpenSubscription = { navController.navigate(Routes.SUBSCRIPTION) },
            onShowMessage = showMessage,
        )
    }
}

private fun NavGraphBuilder.accountAndPlanRoutes(
    navController: NavHostController,
    controllers: AppControllers,
    showMessage: (String) -> Unit,
) {
    composable(Routes.AUTH) {
        AuthScreen(
            controller = controllers.auth,
            onBack = { navController.safePopBackStack() },
            onAuthenticated = { message ->
                showMessage(message)
                navController.safePopBackStack()
            },
        )
    }
    composable(Routes.SUBSCRIPTION) {
        SubscriptionScreen(
            controller = controllers.settings,
            onBack = { navController.safePopBackStack() },
            onShowMessage = showMessage,
        )
    }
}

private fun NavGraphBuilder.secondaryStudioRoutes(
    navController: NavHostController,
    container: AppContainer,
    controllers: AppControllers,
    showMessage: (String) -> Unit,
) {
    composable(
        Routes.DECK_DETAIL,
        listOf(
            navArgument("deckId") { type = NavType.LongType },
            navArgument("name") {
                type = NavType.StringType
                defaultValue = "Deck"
            },
        ),
    ) { entry ->
        val defaultDeckName = stringResource(R.string.deck_default_name)
        val deckId = entry.arguments?.getLong("deckId") ?: 0L
        val deskState by controllers.desk.state.collectAsStateWithLifecycle()
        val liveName = deskState.decks.firstOrNull { it.id == deckId }?.name
        val name = liveName ?: entry.arguments?.getString("name").orEmpty().ifBlank { defaultDeckName }
        DeckDetailScreen(
            deckId = deckId,
            deckName = name,
            controller = controllers.desk,
            onBack = { navController.safePopBackStack() },
            onStudyDeck = { navController.navigate(Routes.study(deckId)) },
            onOccludeInDeck = { navController.navigate(Routes.studio(deckId)) },
        )
    }
    composable(
        Routes.STUDIO,
        listOf(
            navArgument("deckId") {
                type = NavType.LongType
                defaultValue = -1L
            },
            navArgument("image") {
                type = NavType.StringType
                defaultValue = ""
            },
        ),
    ) { entry ->
        val deckId = entry.arguments?.getLong("deckId")?.takeIf { it >= 0L }
        val img = entry.arguments?.getString("image")?.takeIf { it.isNotBlank() }
        OcclusionStudioScreen(
            controller = controllers.studioPack.studio,
            imageStore = container.images,
            initialDeckId = deckId,
            initialImagePath = img,
            onBack = { navController.safePopBackStack() },
            onSaved = { navController.safePopBackStack() },
            onOpenProSettings = { navController.navigate(Routes.SUBSCRIPTION) },
            onShowMessage = showMessage,
        )
    }
    composable(
        Routes.SNAP_NOTES,
        listOf(
            navArgument("deckId") {
                type = NavType.LongType
                defaultValue = -1L
            },
        ),
    ) { entry ->
        SnapNotesScreen(
            controller = controllers.studioPack.snap,
            imageStore = container.images,
            initialDeckId = entry.arguments?.getLong("deckId")?.takeIf { it >= 0L },
            onBack = { navController.safePopBackStack() },
            onSaved = { navController.safePopBackStack() },
            onOpenProSettings = { navController.navigate(Routes.SUBSCRIPTION) },
            onShowMessage = showMessage,
        )
    }
}

private fun NavHostController.safePopBackStack() {
    val active = currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) ?: true
    if (previousBackStackEntry != null && active) {
        popBackStack()
    }
}

private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) {
        launchSingleTop = true
        restoreState = route != Routes.DESK
        popUpTo(Routes.DESK) { saveState = route != Routes.DESK }
    }
}
