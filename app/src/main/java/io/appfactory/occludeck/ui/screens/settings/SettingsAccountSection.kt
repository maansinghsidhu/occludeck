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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.occludeck.R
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
        SectionLabel(stringResource(R.string.settings_account_cloud_title))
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
            SectionLabel(stringResource(R.string.settings_account_foss_title))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.settings_account_foss_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SignedOutAccountBody(onOpenAuth: () -> Unit) {
    Text(
        stringResource(R.string.settings_account_signed_out_body),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(10.dp))
    Button(onClick = onOpenAuth, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(R.string.settings_btn_sign_in_create),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
            Text(stringResource(R.string.settings_btn_sync_now))
        }
        OutlinedButton(onClick = onRestoreCloud, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_btn_restore))
        }
        OutlinedButton(onClick = onRequestSignOut, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_btn_log_out))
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
        Text(stringResource(R.string.settings_btn_delete_account))
    }
}

@Composable
private fun SignedInHeaderRow(account: AccountState.SignedIn, lastSyncedAtMs: Long?) {
    val syncBadgeText =
        when {
            lastSyncedAtMs != null ->
                stringResource(
                    R.string.settings_sync_badge_synced,
                    DateUtils.getRelativeTimeSpanString(lastSyncedAtMs).toString(),
                )
            account.isPreviewSession -> stringResource(R.string.settings_sync_badge_preview)
            else -> stringResource(R.string.settings_sync_badge_ready)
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
        title = {
            Text(stringResource(R.string.settings_logout_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Text(
                stringResource(R.string.settings_logout_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_btn_log_out))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun DeleteAccountStepOneDialog(onDismiss: () -> Unit, onContinue: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.settings_delete_step1_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Text(
                stringResource(R.string.settings_delete_step1_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = DeckTheme.colors.again),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.action_continue)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun DeleteAccountStepTwoDialog(busy: Boolean, onDismiss: () -> Unit, onConfirmDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.settings_delete_step2_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Text(
                stringResource(R.string.settings_delete_step2_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = DeckTheme.colors.again),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.settings_delete_permanently)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_keep_account))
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
        title = {
            Text(stringResource(R.string.settings_reauth_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(prompt.message, style = MaterialTheme.typography.bodyMedium)
                if (prompt.providerKind != AuthProviderKind.GOOGLE) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.settings_reauth_current_password)) },
                        singleLine = true,
                        visualTransformation = visual,
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription =
                                    stringResource(
                                        if (passwordVisible) {
                                            R.string.auth_cd_hide_password
                                        } else {
                                            R.string.auth_cd_show_password
                                        },
                                    ),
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
                ) { Text(stringResource(R.string.settings_reauth_verify_google)) }
            } else {
                Button(
                    onClick = { onConfirmPassword(password) },
                    enabled = !busy && password.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.settings_reauth_verify_delete)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
