package io.appfactory.occludeck.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.data.prefs.ThemeMode
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.SectionLabel
import io.appfactory.occludeck.ui.components.findActivity

@Suppress("LongMethod")
@Composable
fun SettingsScreen(
    controller: SettingsViewModel,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = controller.state.collectAsStateWithLifecycle().value
    val context = LocalContext.current
    val activity = context.findActivity()
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableStateOf(0) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var legalDoc by rememberSaveable { mutableStateOf<LegalDocKind?>(null) }
    var developerExpanded by rememberSaveable { mutableStateOf(false) }

    val exportApkgLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            if (uri != null) controller.exportAll(context, uri)
        }
    val importApkgLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) controller.importApkg(context, uri)
        }
    val exportJsonLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) controller.exportJsonBackup(context, uri)
        }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            onShowMessage(it)
            controller.clearStatus()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("Desk Settings & Tier", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${state.distributionChannel} · ${state.appVersionLabel}",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        if (state.busy) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        item {
            AccountAndSyncCard(
                state = state,
                onOpenAuth = onOpenAuth,
                onSyncNow = { controller.syncNow() },
                onRestoreCloud = { controller.restoreFromCloud() },
                onRequestSignOut = { showLogoutDialog = true },
                onRequestDeleteAccount = { deleteStep = 1 },
            )
        }
        item { PlanOverviewCard(tier = state.tier, onOpenSubscription = onOpenSubscription) }
        item {
            PreferencesCard(
                state = state,
                onThemeMode = { controller.updatePreference(PreferenceChange.Theme(it)) },
                onDynamicColor = { controller.updatePreference(PreferenceChange.DynamicColor(it)) },
                onHaptics = { controller.updatePreference(PreferenceChange.Haptics(it)) },
                onDefaultHideAll = { controller.updatePreference(PreferenceChange.DefaultHideAll(it)) },
            )
        }
        item {
            DataAndPrivacyCard(
                busy = state.busy,
                onExportApkg = { exportApkgLauncher.launch("occludeck-backup.apkg") },
                onImportApkg = { importApkgLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
                onExportJson = { exportJsonLauncher.launch("occludeck-backup.json") },
                onClearCache = { showClearCacheDialog = true },
                onOpenPrivacy = { legalDoc = LegalDocKind.PRIVACY },
                onOpenTerms = { legalDoc = LegalDocKind.TERMS },
            )
        }
        item {
            AboutAndGrowthCard(
                state = state,
                onRate = { launchRateApp(context, state.supportsCloudAuth, onShowMessage) },
                onShare = { launchShareApp(context) },
                onFeedback = { launchFeedback(context, state.appVersionLabel, onShowMessage) },
                onOpenLicenses = { legalDoc = LegalDocKind.LICENSES },
            )
        }
        item {
            DeveloperPreviewSection(
                expanded = developerExpanded,
                tier = state.tier,
                onToggleExpanded = { developerExpanded = !developerExpanded },
                onSelectTier = controller::setPreviewTier,
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    SettingsOverlays(
        showLogoutDialog = showLogoutDialog,
        deleteStep = deleteStep,
        showClearCacheDialog = showClearCacheDialog,
        reauthPrompt = state.reauthPrompt,
        legalDoc = legalDoc,
        busy = state.busy,
        supportsCloudAuth = state.supportsCloudAuth,
        activity = activity,
        controller = controller,
        onDismissLogout = { showLogoutDialog = false },
        onDismissDelete = { deleteStep = 0 },
        onContinueDelete = { deleteStep = 2 },
        onDismissClearCache = { showClearCacheDialog = false },
        onConfirmClearCache = {
            showClearCacheDialog = false
            controller.clearCache(context)
        },
        onDismissLegal = { legalDoc = null },
    )
}

@Composable
private fun PlanOverviewCard(tier: AppTier, onOpenSubscription: () -> Unit) {
    val isPro = tier == AppTier.PRO
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel("Subscription & Plan")
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color =
                if (isPro) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
            ) {
                Text(
                    if (isPro) "PRO ACTIVE" else "FREE PLAN",
                    style = MaterialTheme.typography.labelSmall,
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (isPro) {
                "Auto-Occlusion, Snap Notes, Batch 1–20 Page Builder, and Voice Recall are unlocked on this device."
            } else {
                "Free includes FSRS-5, manual Occlusion Studio, Markdown + LaTeX, Glance widget, and .apkg sync. " +
                    "Explore Pro for on-device OCR automation and Voice Recall."
            },
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(10.dp))
        Button(onClick = onOpenSubscription, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Manage Plan & Pro Features", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PreferencesCard(
    state: SettingsUiState,
    onThemeMode: (ThemeMode) -> Unit,
    onDynamicColor: (Boolean) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onDefaultHideAll: (Boolean) -> Unit,
) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("App Preferences")
        Spacer(Modifier.height(8.dp))
        Text("Desk Theme", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                    selected = state.userSettings.themeMode == mode,
                    onClick = { onThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = ThemeMode.entries.size),
                ) { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        Spacer(Modifier.height(8.dp))
        SettingToggleRow(
            title = "Material You dynamic accent",
            subtitle = "Off by default to keep archival ink & crimson card identity",
            checked = state.userSettings.dynamicColor,
            onCheckedChange = onDynamicColor,
        )
        SettingToggleRow(
            title = "Tactile flip & grading haptics",
            subtitle = "Paper tick at card flip midpoint and rating confirms",
            checked = state.userSettings.haptics,
            onCheckedChange = onHaptics,
        )
        SettingToggleRow(
            title = "Default to Hide-All occlusion",
            subtitle = "Mask sibling labels in addition to the active target",
            checked = state.userSettings.defaultHideAll,
            onCheckedChange = onDefaultHideAll,
        )
    }
}

@Composable
private fun SettingToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Suppress("LongParameterList")
@Composable
private fun DataAndPrivacyCard(
    busy: Boolean,
    onExportApkg: () -> Unit,
    onImportApkg: () -> Unit,
    onExportJson: () -> Unit,
    onClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Data & Privacy")
        Spacer(Modifier.height(6.dp))
        Text(
            "Export your full library (including occlusion masks and images) as standard Anki .apkg or JSON anytime.",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onExportApkg, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export .apkg")
            }
            OutlinedButton(onClick = onImportApkg, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import .apkg")
            }
            OutlinedButton(onClick = onExportJson, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export JSON")
            }
            OutlinedButton(onClick = onClearCache, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Clear Cache")
            }
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp)) { Text("Privacy Policy") }
            TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp)) { Text("Terms of Service") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutAndGrowthCard(
    state: SettingsUiState,
    onRate: () -> Unit,
    onShare: () -> Unit,
    onFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("About & Growth")
        Spacer(Modifier.height(6.dp))
        Text("Vision OCR: ${state.visionEngineName}", style = MaterialTheme.typography.bodySmall)
        Text(
            "Zero ads, zero telemetry, zero mandatory account. FSRS-5 scheduling runs offline.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onRate, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Rate App")
            }
            OutlinedButton(onClick = onShare, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
            OutlinedButton(onClick = onFeedback, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Feedback")
            }
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onOpenLicenses, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Open-Source Licenses · ${state.appVersionLabel}")
        }
    }
}

@Composable
private fun DeveloperPreviewSection(
    expanded: Boolean,
    tier: AppTier,
    onToggleExpanded: () -> Unit,
    onSelectTier: (AppTier) -> Unit,
) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onToggleExpanded),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel("Developer & Preview")
            Icon(
                if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse developer preview" else "Expand developer preview",
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Preview Mode lets you test both Free and Pro features locally before store billing connects.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(AppTier.FREE to "Free", AppTier.PRO to "Pro Preview").forEachIndexed { idx, pair ->
                        SegmentedButton(
                            selected = tier == pair.first,
                            onClick = { onSelectTier(pair.first) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                        ) { Text(pair.second, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SettingsOverlays(
    showLogoutDialog: Boolean,
    deleteStep: Int,
    showClearCacheDialog: Boolean,
    reauthPrompt: ReauthPromptState?,
    legalDoc: LegalDocKind?,
    busy: Boolean,
    supportsCloudAuth: Boolean,
    activity: Activity?,
    controller: SettingsViewModel,
    onDismissLogout: () -> Unit,
    onDismissDelete: () -> Unit,
    onContinueDelete: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLegal: () -> Unit,
) {
    if (showLogoutDialog) {
        LogoutConfirmationDialog(
            onDismiss = onDismissLogout,
            onConfirm = {
                onDismissLogout()
                controller.signOut()
            },
        )
    }
    if (deleteStep == 1) {
        DeleteAccountStepOneDialog(onDismiss = onDismissDelete, onContinue = onContinueDelete)
    } else if (deleteStep == 2) {
        DeleteAccountStepTwoDialog(
            busy = busy,
            onDismiss = onDismissDelete,
            onConfirmDelete = {
                onDismissDelete()
                controller.deleteAccount()
            },
        )
    }
    reauthPrompt?.let { prompt ->
        ReauthBeforeDeleteDialog(
            prompt = prompt,
            busy = busy,
            onDismiss = controller::dismissReauthPrompt,
            onConfirmGoogle = { controller.reauthenticateAndDelete(activity, null) },
            onConfirmPassword = { pwd -> controller.reauthenticateAndDelete(activity, pwd) },
        )
    }
    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = onDismissClearCache,
            title = { Text("Clear temporary cache?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "Temporary export files will be removed. Your decks, diagram images, and FSRS logs are safe.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(onClick = onConfirmClearCache, modifier = Modifier.heightIn(min = 48.dp)) { Text("Clear Cache") }
            },
            dismissButton = {
                TextButton(onClick = onDismissClearCache, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            },
        )
    }
    legalDoc?.let { doc ->
        LegalDocumentDialog(kind = doc, supportsCloudAuth = supportsCloudAuth, onDismiss = onDismissLegal)
    }
}

private fun launchRateApp(context: Context, isPlay: Boolean, onShowMessage: (String) -> Unit) {
    val primaryUri =
        if (isPlay) {
            Uri.parse("market://details?id=io.appfactory.occludeck")
        } else {
            Uri.parse("https://github.com/maansinghsidhu/occludeck")
        }
    val intent = Intent(Intent.ACTION_VIEW, primaryUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        if (isPlay) {
            val web =
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=io.appfactory.occludeck"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(web) }.onFailure {
                onShowMessage("Store or browser app unavailable on this device.")
            }
        } else {
            onShowMessage("Browser app unavailable on this device.")
        }
    }
}

private fun launchShareApp(context: Context) {
    val shareText =
        "Study smarter offline with OccluDeck — FSRS-5 flashcards, diagram image occlusion & snap notes: " +
            "https://github.com/maansinghsidhu/occludeck"
    val sendIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "OccluDeck Flashcard Studio")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
    val chooser = Intent.createChooser(sendIntent, "Share OccluDeck").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(chooser) }
}

private fun launchFeedback(context: Context, versionLabel: String, onShowMessage: (String) -> Unit) {
    val emailIntent =
        Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:maanindersinghsidhu@gmail.com")
            putExtra(Intent.EXTRA_SUBJECT, "OccluDeck Feedback ($versionLabel)")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    runCatching { context.startActivity(emailIntent) }.onFailure {
        val issues =
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://github.com/maansinghsidhu/occludeck/issues"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(issues) }.onFailure {
            onShowMessage("No email or browser app found to send feedback.")
        }
    }
}
