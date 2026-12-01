package io.appfactory.occludeck.ui.screens.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.platform.AccountState
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.SectionLabel

@Composable
fun SettingsScreen(controller: SettingsViewModel, onShowMessage: (String) -> Unit, modifier: Modifier = Modifier) {
    val state = controller.state.collectAsStateWithLifecycle().value
    val context = LocalContext.current
    val activity = context as? Activity
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            if (uri != null) controller.exportAll(context, uri)
        }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) controller.importApkg(context, uri)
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
                Text(state.distributionChannel, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (state.busy) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        item { TierSwitcherCard(state = state, onSelectTier = { controller.setPreviewTier(it) }) }
        item {
            PreferencesCard(
                state = state,
                onDynamicColor = { controller.updatePreference(PreferenceChange.DynamicColor(it)) },
                onHaptics = { controller.updatePreference(PreferenceChange.Haptics(it)) },
                onDefaultHideAll = { controller.updatePreference(PreferenceChange.DefaultHideAll(it)) },
            )
        }
        item {
            BackupApkgCard(
                onExport = { exportLauncher.launch("occludeck-backup.apkg") },
                onImport = { importLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
            )
        }
        item {
            AccountSyncCard(
                state = state,
                onSignIn = { controller.signIn(activity) },
                onSignOut = { controller.signOut() },
            )
        }
        item { AboutPrivacyCard(state) }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun TierSwitcherCard(state: SettingsUiState, onSelectTier: (AppTier) -> Unit) {
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Tier Preview Switcher")
        Spacer(Modifier.height(6.dp))
        Text(
            "Billing live: ${state.billingLive} · Source: ${state.entitlementSource.name}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf(AppTier.FREE to "Free", AppTier.PRO to "Pro Preview").forEachIndexed { idx, pair ->
                SegmentedButton(
                    selected = state.tier == pair.first,
                    onClick = { onSelectTier(pair.first) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                ) { Text(pair.second) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Free includes FSRS-5 scheduling, manual Image Occlusion Studio, Markdown + LaTeX, Glance widget, " +
                "Share Target, and Anki .apkg import/export. Pro adds One-Tap Vision Auto-Occlusion, " +
                "Snap-Notes-to-Atomic-Cards, Batch Multi-Page Builder, and Voice-Recall Grading.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun PreferencesCard(
    state: SettingsUiState,
    onDynamicColor: (Boolean) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onDefaultHideAll: (Boolean) -> Unit,
) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Desk Feel & Defaults")
        Spacer(Modifier.height(6.dp))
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

@Composable
private fun BackupApkgCard(onExport: () -> Unit, onImport: () -> Unit) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Anki .apkg Data Ownership")
        Spacer(Modifier.height(6.dp))
        Text(
            "Export your full library (including occlusion masks and images) as standard Anki .apkg files anytime.",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onExport, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export .apkg")
            }
            OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import .apkg")
            }
        }
    }
}

@Composable
private fun AccountSyncCard(state: SettingsUiState, onSignIn: () -> Unit, onSignOut: () -> Unit) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Optional Account & Sync")
        Spacer(Modifier.height(6.dp))
        when (val acc = state.accountState) {
            AccountState.SignedOut -> {
                Text(
                    "All decks, diagrams, and FSRS logs live offline on your device. Sign-in is strictly optional.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onSignIn, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isFirebaseConfigured) "Sign in with Google" else "Use Local Profile")
                }
            }
            is AccountState.SignedIn -> {
                Text("${acc.displayName} (${acc.provider})", style = MaterialTheme.typography.titleSmall)
                if (acc.email.isNotBlank()) {
                    Text(acc.email, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
private fun AboutPrivacyCard(state: SettingsUiState) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Offline & Open-Source Guarantee")
        Spacer(Modifier.height(6.dp))
        Text("Vision OCR: ${state.visionEngineName}", style = MaterialTheme.typography.bodySmall)
        Text(
            "Zero ads, zero telemetry, zero mandatory account. FSRS-5 scheduling runs locally.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
