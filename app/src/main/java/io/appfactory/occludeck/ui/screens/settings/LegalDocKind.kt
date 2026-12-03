package io.appfactory.occludeck.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.occludeck.R

enum class LegalDocKind {
    PRIVACY,
    TERMS,
    LICENSES,
}

@Composable
fun LegalDocumentDialog(kind: LegalDocKind, supportsCloudAuth: Boolean, onDismiss: () -> Unit) {
    val title =
        when (kind) {
            LegalDocKind.PRIVACY -> stringResource(R.string.settings_btn_privacy_policy)
            LegalDocKind.TERMS -> stringResource(R.string.settings_btn_terms)
            LegalDocKind.LICENSES -> stringResource(R.string.legal_licenses_title)
        }
    val sections =
        when (kind) {
            LegalDocKind.PRIVACY -> privacySections(supportsCloudAuth)
            LegalDocKind.TERMS -> termsSections()
            LegalDocKind.LICENSES -> licenseSections(supportsCloudAuth)
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                sections.forEach { (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleSmall)
                        Text(
                            body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
private fun privacySections(supportsCloudAuth: Boolean): List<Pair<String, String>> = listOf(
    stringResource(R.string.legal_privacy_s1_title) to stringResource(R.string.legal_privacy_s1_body),
    stringResource(R.string.legal_privacy_s2_title) to stringResource(R.string.legal_privacy_s2_body),
    stringResource(R.string.legal_privacy_s3_title) to
        stringResource(
            if (supportsCloudAuth) R.string.legal_privacy_s3_body_play else R.string.legal_privacy_s3_body_foss,
        ),
    stringResource(R.string.legal_privacy_s4_title) to
        stringResource(
            if (supportsCloudAuth) R.string.legal_privacy_s4_body_play else R.string.legal_privacy_s4_body_foss,
        ),
)

@Composable
private fun termsSections(): List<Pair<String, String>> = listOf(
    stringResource(R.string.legal_terms_s1_title) to stringResource(R.string.legal_terms_s1_body),
    stringResource(R.string.legal_terms_s2_title) to stringResource(R.string.legal_terms_s2_body),
    stringResource(R.string.legal_terms_s3_title) to stringResource(R.string.legal_terms_s3_body),
)

@Composable
private fun licenseSections(supportsCloudAuth: Boolean): List<Pair<String, String>> = listOf(
    stringResource(R.string.legal_licenses_s1_title) to stringResource(R.string.legal_licenses_s1_body),
    stringResource(R.string.legal_licenses_s2_title) to stringResource(R.string.legal_licenses_s2_body),
    stringResource(R.string.legal_licenses_s3_title) to stringResource(R.string.legal_licenses_s3_body),
    if (supportsCloudAuth) {
        stringResource(R.string.legal_licenses_s4_title_play) to stringResource(R.string.legal_licenses_s4_body_play)
    } else {
        stringResource(R.string.legal_licenses_s4_title_foss) to stringResource(R.string.legal_licenses_s4_body_foss)
    },
)
