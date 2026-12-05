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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.appfactory.occludeck.R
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
        modifier = Modifier.imePadding(),
        properties = DialogProperties(decorFitsSystemWindows = false),
        title = {
            Text(
                stringResource(if (isEditing) R.string.composer_title_edit else R.string.composer_title_new),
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
            ) { Text(stringResource(if (isEditing) R.string.action_update else R.string.composer_btn_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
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
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!isEditing) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val typeOptions =
                    listOf(
                        CardType.BASIC to stringResource(R.string.composer_type_basic),
                        CardType.CLOZE to stringResource(R.string.card_type_cloze),
                    )
                typeOptions.forEachIndexed { idx, pair ->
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
                val hintRes =
                    if (type == CardType.CLOZE) {
                        R.string.composer_hint_cloze
                    } else {
                        R.string.composer_hint_front
                    }
                Text(stringResource(hintRes))
            },
            minLines = 3,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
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
            label = {
                Text(
                    stringResource(
                        if (type == CardType.CLOZE) R.string.composer_label_extra else R.string.composer_label_back,
                    ),
                )
            },
            minLines = 2,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
            trailingIcon = {
                if (back.isNotEmpty()) {
                    IconButton(onClick = { onBackChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_remove))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (!clozeValid) {
            Text(
                stringResource(R.string.composer_cloze_error),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (front.isNotBlank()) {
            CardPreviewSection(type = type, front = front, back = back)
        }
    }
}

@Composable
private fun CardPreviewSection(type: CardType, front: String, back: String) {
    SectionLabel(stringResource(R.string.composer_preview_section))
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
