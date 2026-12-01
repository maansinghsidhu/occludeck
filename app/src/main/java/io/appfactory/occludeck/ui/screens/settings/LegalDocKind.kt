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
import androidx.compose.ui.unit.dp

enum class LegalDocKind {
    PRIVACY,
    TERMS,
    LICENSES,
}

@Composable
fun LegalDocumentDialog(kind: LegalDocKind, supportsCloudAuth: Boolean, onDismiss: () -> Unit) {
    val title =
        when (kind) {
            LegalDocKind.PRIVACY -> "Privacy Policy"
            LegalDocKind.TERMS -> "Terms of Service"
            LegalDocKind.LICENSES -> "Open-Source Licenses"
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
                Text("Close")
            }
        },
    )
}

private fun privacySections(supportsCloudAuth: Boolean): List<Pair<String, String>> = listOf(
    "1. Local-First Ownership" to
        "OccluDeck stores all flashcards, diagram images, occlusion masks, and FSRS-5 review logs locally on " +
        "your device using Room and DataStore. Zero ads, zero ad SDKs, and zero behavioral analytics are included.",
    "2. On-Device Camera, OCR & Voice" to
        "Diagram text detection and speech-recall grading run locally on your device. Camera photos stay in " +
        "app-private storage and are never uploaded automatically.",
    "3. Optional Cloud Account & Sync" to
        if (supportsCloudAuth) {
            "Sign-In (Google or Email/Password) is strictly optional. When you tap Sync Now, only your deck " +
                "snapshot and app preferences are stored in OccluDeck's isolated cloud database under your user ID."
        } else {
            "The FOSS edition declares no internet permission and excludes all Google Play Services and Firebase SDKs."
        },
    "4. Account & Data Deletion" to
        if (supportsCloudAuth) {
            "You can permanently delete your cloud account and all synced cloud backups anytime via Settings → " +
                "Account → Delete Account. Local on-device decks can be exported to Anki .apkg or deleted anytime."
        } else {
            "You retain full control over local backups through .apkg and JSON export."
        },
)

private fun termsSections(): List<Pair<String, String>> = listOf(
    "1. Software License" to
        "OccluDeck is open-source software licensed under the Apache License, Version 2.0. You may inspect, " +
        "build, and export your study content without proprietary lock-in.",
    "2. Your Content" to
        "You own all study notes, diagrams, and decks you import or create. Please ensure you have rights to " +
        "textbooks or lecture material you capture.",
    "3. Optional Plans" to
        "Core FSRS-5 study, manual occlusion, Markdown/LaTeX, Glance widget, and .apkg portability remain free. " +
        "Optional Pro upgrades on Google Play unlock advanced on-device automation.",
)

private fun licenseSections(supportsCloudAuth: Boolean): List<Pair<String, String>> = buildList {
    add(
        "Bundled Typefaces (SIL OFL 1.1)" to
            "Young Serif, IBM Plex Sans, and IBM Plex Mono are bundled in res/font/ with zero network font requests.",
    )
    add(
        "Android & Jetpack Libraries (Apache-2.0)" to
            "Jetpack Compose, Material 3, Room, DataStore, CameraX, Jetpack Glance, and Kotlinx Serialization.",
    )
    add(
        "Spaced Repetition Algorithm" to
            "FSRS-5 (Free Spaced Repetition Scheduler) open-source scheduling equations implemented in pure Kotlin.",
    )
    add(
        if (supportsCloudAuth) {
            "Vision & Auth SDKs (Play Edition)" to
                "Google ML Kit Text Recognition (bundled on-device), Android Credential Manager, " +
                "Firebase Auth & Firestore."
        } else {
            "OCR Engine (FOSS Edition)" to
                "Tesseract4Android 4.9.0 (Apache-2.0) with bundled English tessdata."
        },
    )
}
