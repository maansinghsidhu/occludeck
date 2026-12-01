package io.appfactory.occludeck.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.text.ClozeEngine

/** Create or edit a Basic or Cloze card with live Markdown + inline LaTeX preview. */
@Composable
fun CardComposerDialog(
    initialType: CardType = CardType.BASIC,
    initialFront: String = "",
    initialBack: String = "",
    isEditing: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (type: CardType, front: String, back: String) -> Unit,
) {
    var type by
        rememberSaveable {
            mutableStateOf(if (initialType == CardType.CLOZE) CardType.CLOZE else CardType.BASIC)
        }
    var front by rememberSaveable { mutableStateOf(initialFront) }
    var back by rememberSaveable { mutableStateOf(initialBack) }
    val clozeValid = type != CardType.CLOZE || ClozeEngine.hasCloze(front)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isEditing) "Edit Index Card" else "New Index Card",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            CardComposerBody(
                type = type,
                isEditing = isEditing,
                front = front,
                back = back,
                clozeValid = clozeValid,
                onTypeChange = { type = it },
                onFrontChange = { front = it },
                onBackChange = { back = it },
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(type, front, back) },
                enabled = front.isNotBlank() && clozeValid,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(if (isEditing) "Update" else "Save Card") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardComposerBody(
    type: CardType,
    isEditing: Boolean,
    front: String,
    back: String,
    clozeValid: Boolean,
    onTypeChange: (CardType) -> Unit,
    onFrontChange: (String) -> Unit,
    onBackChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!isEditing) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf(CardType.BASIC to "Basic Q&A", CardType.CLOZE to "Cloze").forEachIndexed { idx, pair ->
                    SegmentedButton(
                        selected = type == pair.first,
                        onClick = { onTypeChange(pair.first) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                    ) { Text(pair.second, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
        OutlinedTextField(
            value = front,
            onValueChange = onFrontChange,
            label = {
                val hint =
                    if (type == CardType.CLOZE) {
                        "Cloze text ({{c1::term}})"
                    } else {
                        "Front prompt (Markdown & \$LaTeX\$)"
                    }
                Text(hint)
            },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FormatChip("**bold**") { onFrontChange(appendSnippet(front, "**term**")) }
            FormatChip("==highlight==") { onFrontChange(appendSnippet(front, "==key==")) }
            FormatChip("\$math\$") { onFrontChange(appendSnippet(front, "\$E = mc^2\$")) }
            if (type == CardType.CLOZE) {
                FormatChip("{{c1::}}") { onFrontChange(appendSnippet(front, "{{c1::answer}}")) }
            }
        }
        OutlinedTextField(
            value = back,
            onValueChange = onBackChange,
            label = { Text(if (type == CardType.CLOZE) "Extra note (optional)" else "Back answer") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!clozeValid) {
            Text(
                "Add at least one {{c1::answer}} deletion for a Cloze card.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (front.isNotBlank()) {
            SectionLabel("Live Card Preview")
            IndexCard(modifier = Modifier.fillMaxWidth()) {
                val preview =
                    if (type == CardType.CLOZE && ClozeEngine.hasCloze(front)) {
                        ClozeEngine.render(front, ClozeEngine.indices(front).first(), revealed = false)
                    } else {
                        front
                    }
                RichText(preview, style = MaterialTheme.typography.bodyMedium)
                if (back.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    RichText(back, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun FormatChip(label: String, onClick: () -> Unit) {
    FilterChip(
        selected = false,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
    )
}

private fun appendSnippet(existing: String, snippet: String): String =
    if (existing.isBlank()) snippet else "${existing.trimEnd()} $snippet"
