package io.appfactory.occludeck.ui.screens.settings

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.occludeck.platform.AccountState
import io.appfactory.occludeck.platform.AuthProviderKind
import io.appfactory.occludeck.ui.components.AccountInitialsBadge
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.SectionLabel
import io.appfactory.occludeck.ui.theme.DeckTheme

@Composable
internal fun AccountAndSyncCard(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    if (!state.supportsCloudAuth) {
        FossAccountPrivacyCard()
        return
    }
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Account & Cloud Sync")
        Spacer(Modifier.height(8.dp))
        when (val acc = state.accountState) {
            AccountState.SignedOut -> SignedOutAccountBody(onOpenAuth = onOpenAuth)
            is AccountState.SignedIn ->
                SignedInAccountBody(
                    account = acc,
                    lastSyncedAtMs = state.lastSyncedAtMs,
                    busy = state.busy,
                    onSyncNow = onSyncNow,
                    onRestoreCloud = onRestoreCloud,
                    onRequestSignOut = onRequestSignOut,
                    onRequestDeleteAccount = onRequestDeleteAccount,
                )
        }
    }
}

@Composable
private fun FossAccountPrivacyCard() {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            SectionLabel("Offline-Only Privacy (FOSS)")
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Zero accounts, zero cloud trackers, and zero internet permissions. All decks, occlusion masks, " +
                "and FSRS logs stay strictly on your device. Use Anki .apkg or JSON backup below anytime.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SignedOutAccountBody(onOpenAuth: () -> Unit) {
    Text(
        "Keep an encrypted-in-transit backup of your study decks, occlusion masks, and FSRS progress — " +
            "strictly optional, with zero login walls.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    Button(onClick = onOpenAuth, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Sign In / Create Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Suppress("LongParameterList")
@Composable
private fun SignedInAccountBody(
    account: AccountState.SignedIn,
    lastSyncedAtMs: Long?,
    busy: Boolean,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    SignedInHeaderRow(account = account, lastSyncedAtMs = lastSyncedAtMs)
    Spacer(Modifier.height(12.dp))
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = onSyncNow, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Sync Now")
        }
        OutlinedButton(onClick = onRestoreCloud, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Restore")
        }
        OutlinedButton(onClick = onRequestSignOut, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Log Out")
        }
    }
    Spacer(Modifier.height(6.dp))
    TextButton(
        onClick = onRequestDeleteAccount,
        enabled = !busy,
        colors = ButtonDefaults.textButtonColors(contentColor = DeckTheme.colors.again),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Delete Account")
    }
}

@Composable
private fun SignedInHeaderRow(account: AccountState.SignedIn, lastSyncedAtMs: Long?) {
    val syncBadgeText =
        when {
            lastSyncedAtMs != null -> "Synced ${DateUtils.getRelativeTimeSpanString(lastSyncedAtMs)}"
            account.isPreviewSession -> "Local Preview Session"
            else -> "Ready to sync"
        }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AccountInitialsBadge(displayName = account.displayName)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.email.isNotBlank()) {
                Text(
                    account.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            ) {
                Text(
                    "${account.provider} · $syncBadgeText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
internal fun LogoutConfirmationDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log out of cloud sync?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                "All decks, diagrams, and FSRS review logs stay safely on your device. Cloud sync will pause " +
                    "until you sign back in.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) { Text("Log Out") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
    )
}

@Composable
internal fun DeleteAccountStepOneDialog(onDismiss: () -> Unit, onContinue: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete your account?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                "This will permanently delete your OccluDeck cloud account and any synced cloud backups. " +
                    "Your local on-device decks will remain untouched.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = DeckTheme.colors.again),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Continue") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
    )
}

@Composable
internal fun DeleteAccountStepTwoDialog(busy: Boolean, onDismiss: () -> Unit, onConfirmDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm permanent deletion", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                "Your cloud backup documents and login profile will be erased immediately and cannot be " +
                    "recovered. Proceed with deletion?",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = DeckTheme.colors.again),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Delete Permanently") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Keep Account")
            }
        },
    )
}

@Composable
internal fun ReauthBeforeDeleteDialog(
    prompt: ReauthPromptState,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirmGoogle: () -> Unit,
    onConfirmPassword: (String) -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val visual = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verify identity to delete", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(prompt.message, style = MaterialTheme.typography.bodyMedium)
                if (prompt.providerKind != AuthProviderKind.GOOGLE) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current password") },
                        singleLine = true,
                        visualTransformation = visual,
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                prompt.errorMessage?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (prompt.providerKind == AuthProviderKind.GOOGLE) {
                Button(
                    onClick = onConfirmGoogle,
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Verify with Google") }
            } else {
                Button(
                    onClick = { onConfirmPassword(password) },
                    enabled = !busy && password.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Verify & Delete") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}
