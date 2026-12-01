package io.appfactory.occludeck.ui.screens.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.ImageStore
import io.appfactory.occludeck.ui.components.CameraCaptureDialog
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.RichText
import io.appfactory.occludeck.ui.components.SectionLabel
import io.appfactory.occludeck.ui.theme.DeckTheme

@Composable
fun SnapNotesScreen(
    controller: SnapNotesViewModel,
    imageStore: ImageStore,
    initialDeckId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onOpenProSettings: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    var showCamera by rememberSaveable { mutableStateOf(false) }

    val multiPicker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia(SnapNotesViewModel.MAX_BATCH_PAGES),
        ) { uris ->
            if (uris.isNotEmpty()) controller.importUris(uris)
        }

    LaunchedEffect(initialDeckId) { controller.onEvent(SnapNotesEvent.SelectDeck(initialDeckId)) }
    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            onShowMessage(it)
            controller.onEvent(SnapNotesEvent.ClearStatus)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SnapNotesHeader(onBack = onBack, pageCount = state.pages.size) }
        if (state.tier != AppTier.PRO) {
            item { ProBannerCard(onOpenProSettings = onOpenProSettings) }
        }
        item {
            BatchInputCard(
                state = state,
                onCamera = { showCamera = true },
                onPickPages = {
                    multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onAddDemo = { controller.addDemoLectureNote() },
                onRemovePage = { controller.onEvent(SnapNotesEvent.RemovePage(it)) },
                onPastedChange = { controller.onEvent(SnapNotesEvent.UpdateNotes(it)) },
                onProcess = { controller.processBatch() },
                onCancel = { controller.cancelBatch() },
            )
        }
        if (state.drafts.isNotEmpty()) {
            item {
                DraftSaveBar(
                    state = state,
                    onSelectDeck = { controller.onEvent(SnapNotesEvent.SelectDeck(it)) },
                    onSave = { controller.saveSelectedDrafts(onSaved) },
                )
            }
            items(state.drafts, key = { it.id }) { item ->
                DraftPreviewCard(item = item, onToggle = { controller.onEvent(SnapNotesEvent.ToggleDraft(item.id)) })
            }
        }
    }

    if (showCamera) {
        CameraCaptureDialog(
            imageStore = imageStore,
            title = "Snap Lecture Page",
            onCaptured = { path ->
                showCamera = false
                controller.addImagePaths(listOf(path))
            },
            onDismiss = { showCamera = false },
        )
    }
}

@Composable
private fun SnapNotesHeader(onBack: () -> Unit, pageCount: Int) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
        }
        Column {
            Text("Snap Notes & Batch Builder", style = MaterialTheme.typography.headlineSmall)
            Text(
                "$pageCount / ${SnapNotesViewModel.MAX_BATCH_PAGES} lecture pages queued",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun ProBannerCard(onOpenProSettings: () -> Unit) {
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Pro On-Device Synthesis")
        Spacer(Modifier.height(6.dp))
        Text(
            "Convert 1–20 whiteboard or notebook pages into concise Q&A and Cloze cards with automatic " +
                "duplicate detection.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        Button(onClick = onOpenProSettings, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("View Pro Plans")
        }
    }
}

@Composable
private fun BatchInputCard(
    state: SnapNotesUiState,
    onCamera: () -> Unit,
    onPickPages: () -> Unit,
    onAddDemo: () -> Unit,
    onRemovePage: (Int) -> Unit,
    onPastedChange: (String) -> Unit,
    onProcess: () -> Unit,
    onCancel: () -> Unit,
) {
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Pages & Notes Input")
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilledTonalButton(onClick = onCamera, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Snap Page")
                }
            }
            item {
                FilledTonalButton(onClick = onPickPages, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick 1–20")
                }
            }
            item {
                OutlinedButton(onClick = onAddDemo, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Demo Note")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        BatchPagesStrip(pages = state.pages, onRemovePage = onRemovePage)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = state.pastedNotes,
            onValueChange = onPastedChange,
            label = { Text("Optional pasted notes or definitions") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        BatchRunFooter(state = state, onProcess = onProcess, onCancel = onCancel)
    }
}

@Composable
private fun BatchPagesStrip(pages: List<NotePageItem>, onRemovePage: (Int) -> Unit) {
    if (pages.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(pages, key = { it.id }) { p ->
            InputChip(
                selected = true,
                onClick = { onRemovePage(p.id) },
                label = { Text(p.label) },
                trailingIcon = {
                    Icon(Icons.Outlined.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                },
            )
        }
    }
}

@Composable
private fun BatchRunFooter(state: SnapNotesUiState, onProcess: () -> Unit, onCancel: () -> Unit) {
    if (state.processing) {
        val total = state.totalPages.coerceAtLeast(1)
        LinearProgressIndicator(
            progress = { state.processedPages.toFloat() / total },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Scanning page ${state.processedPages} / ${state.totalPages}…",
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    } else {
        Button(
            onClick = onProcess,
            enabled = state.tier == AppTier.PRO && (state.pages.isNotEmpty() || state.pastedNotes.isNotBlank()),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Generate Atomic Cards")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DraftSaveBar(state: SnapNotesUiState, onSelectDeck: (Long) -> Unit, onSave: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val selectedCount = state.drafts.count { it.selected }
    val deckName = state.decks.firstOrNull { it.id == state.targetDeckId }?.name ?: "Lecture Notes"

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box {
            OutlinedButton(onClick = { menu = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Deck: $deckName", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                state.decks.forEach { d ->
                    DropdownMenuItem(text = { Text(d.name) }, onClick = {
                        menu = false
                        onSelectDeck(d.id)
                    })
                }
            }
        }
        Button(onClick = onSave, enabled = selectedCount > 0, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add $selectedCount Card(s)", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DraftPreviewCard(item: DraftSelection, onToggle: () -> Unit) {
    val colors = DeckTheme.colors
    IndexCard(
        ruled = false,
        modifier =
        Modifier
            .fillMaxWidth()
            .toggleable(value = item.selected, role = Role.Checkbox, onValueChange = { onToggle() }),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionLabel("${item.draft.type.name} ATOMIC CARD")
            Checkbox(checked = item.selected, onCheckedChange = null)
        }
        if (item.draft.isDuplicate) {
            Text(
                "Possible duplicate of: ${item.draft.duplicateOf}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.again,
            )
            Spacer(Modifier.height(4.dp))
        }
        RichText(item.draft.front, style = MaterialTheme.typography.titleMedium)
        if (item.draft.back.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            RichText(
                item.draft.back,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
