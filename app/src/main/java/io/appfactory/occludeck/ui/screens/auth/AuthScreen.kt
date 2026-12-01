package io.appfactory.occludeck.ui.screens.auth

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.OccluDeskHeroIllustration
import io.appfactory.occludeck.ui.components.SectionLabel
import io.appfactory.occludeck.ui.components.findActivity

@Composable
fun AuthScreen(
    controller: AuthViewModel,
    onBack: () -> Unit,
    onAuthenticated: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.authCompleted) {
        if (state.authCompleted) {
            val msg = state.bannerMessage ?: "Signed in"
            controller.consumeAuthCompleted()
            onAuthenticated(msg)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { AuthTopBar(onBack = onBack) }
        if (state.busy) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        item { AuthHeroCard(supportsCloudAuth = state.supportsCloudAuth) }
        if (!state.supportsCloudAuth) {
            item { FossOfflineNoticeCard(onContinueOffline = onBack) }
        } else {
            item {
                GooglePrimaryCard(
                    isConfigured = state.isFirebaseConfigured,
                    busy = state.busy,
                    onGoogleSignIn = { controller.signInWithGoogle(activity) },
                )
            }
            item {
                EmailAuthFormCard(
                    state = state,
                    onModeChange = controller::setMode,
                    onNameChange = controller::updateDisplayName,
                    onEmailChange = controller::updateEmail,
                    onPasswordChange = controller::updatePassword,
                    onTogglePassword = controller::togglePasswordVisible,
                    onForgotPassword = { showForgotDialog = true },
                    onSubmit = controller::submitEmailAuth,
                )
            }
            item {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Continue Without Account (Offline Mode)", textAlign = TextAlign.Center)
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = state.email,
            onDismiss = { showForgotDialog = false },
            onSend = { email ->
                showForgotDialog = false
                controller.sendPasswordReset(email)
            },
        )
    }
}

@Composable
private fun AuthTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text(
                "Optional Cloud Sync",
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Not Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AuthHeroCard(supportsCloudAuth: Boolean) {
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OccluDeskHeroIllustration(modifier = Modifier.size(width = 104.dp, height = 88.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel(if (supportsCloudAuth) "OccluDeck Cloud" else "Offline First")
                Text(
                    if (supportsCloudAuth) "Back up your study desk" else "Your decks stay on-device",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    if (supportsCloudAuth) {
                        "Sync decks, occlusion masks, and FSRS progress securely across devices. Always optional."
                    } else {
                        "This open-source edition includes zero network trackers or accounts. Export .apkg anytime."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FossOfflineNoticeCard(onContinueOffline: () -> Unit) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("100% Offline FOSS Edition", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Cloud sign-in is excluded in FOSS builds so zero proprietary SDKs or internet permissions are used. " +
                "Back up anytime with Anki .apkg or JSON export in Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Button(onClick = onContinueOffline, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Back to Desk")
        }
    }
}

@Composable
private fun GooglePrimaryCard(isConfigured: Boolean, busy: Boolean, onGoogleSignIn: () -> Unit) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onGoogleSignIn,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Continue with Google", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!isConfigured) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    Icons.Outlined.CloudDone,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    "Offline Preview mode active — sign-in works locally until cloud credentials are linked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun EmailAuthFormCard(
    state: AuthUiState,
    onModeChange: (AuthMode) -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HorizontalDivider(modifier = Modifier.weight(1f))
            SectionLabel("Or with email")
            HorizontalDivider(modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf(AuthMode.SIGN_IN to "Sign In", AuthMode.CREATE_ACCOUNT to "Create Account")
                .forEachIndexed { idx, (mode, label) ->
                    SegmentedButton(
                        selected = state.mode == mode,
                        onClick = { onModeChange(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                    ) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
        }
        Spacer(Modifier.height(12.dp))
        EmailPasswordFields(
            state = state,
            onNameChange = onNameChange,
            onEmailChange = onEmailChange,
            onPasswordChange = onPasswordChange,
            onTogglePassword = onTogglePassword,
            onSubmit = onSubmit,
        )
        if (state.mode == AuthMode.SIGN_IN) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onForgotPassword,
                    enabled = !state.busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Forgot Password?") }
            }
        } else {
            Spacer(Modifier.height(10.dp))
        }
        state.bannerMessage?.let { msg ->
            AuthStatusBanner(message = msg, isError = state.bannerIsError)
            Spacer(Modifier.height(10.dp))
        }
        Button(
            onClick = onSubmit,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        ) {
            Text(if (state.mode == AuthMode.SIGN_IN) "Sign In with Email" else "Create Account")
        }
    }
}

@Composable
private fun EmailPasswordFields(
    state: AuthUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    if (state.mode == AuthMode.CREATE_ACCOUNT) {
        OutlinedTextField(
            value = state.displayName,
            onValueChange = onNameChange,
            label = { Text("Display name (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
    }
    OutlinedTextField(
        value = state.email,
        onValueChange = onEmailChange,
        label = { Text("Email address") },
        isError = state.emailError != null,
        supportingText = state.emailError?.let { msg -> { Text(msg) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(10.dp))
    val passwordTransformation =
        if (state.passwordVisible) VisualTransformation.None else PasswordVisualTransformation()
    OutlinedTextField(
        value = state.password,
        onValueChange = onPasswordChange,
        label = { Text("Password") },
        isError = state.passwordError != null,
        supportingText = state.passwordError?.let { msg -> { Text(msg) } },
        singleLine = true,
        visualTransformation = passwordTransformation,
        trailingIcon = {
            IconButton(onClick = onTogglePassword, modifier = Modifier.size(48.dp)) {
                Icon(
                    if (state.passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (state.passwordVisible) "Hide password" else "Show password",
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun AuthStatusBanner(message: String, isError: Boolean) {
    val container =
        if (isError) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
    val content =
        if (isError) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
    Surface(
        shape = MaterialTheme.shapes.small,
        color = container,
        border = BorderStroke(1.dp, content.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = content,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
private fun ForgotPasswordDialog(initialEmail: String, onDismiss: () -> Unit, onSend: (String) -> Unit) {
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Password", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter your account email and we will send a password reset link.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text("Email address") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(resetEmail) },
                enabled = resetEmail.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Send Reset Link") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
    )
}
