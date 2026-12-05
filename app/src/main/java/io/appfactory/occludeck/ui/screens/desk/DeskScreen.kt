package io.appfactory.occludeck.ui.screens.desk

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.R
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.DeckSummary
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.ui.components.CardComposerDialog
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.SectionLabel
import io.appfactory.occludeck.ui.theme.DeckTheme

@Suppress("LongParameterList")
@Composable
fun DeskScreen(
    controller: DeskViewModel,
    onStudyAll: () -> Unit,
    onStudyDeck: (Long) -> Unit,
    onOpenDeck: (Long) -> Unit,
    onOpenOcclusionStudio: (Long?) -> Unit,
    onOpenSnapNotes: (Long?) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showNewDeck by rememberSaveable { mutableStateOf(false) }
    var renameDeckId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteDeckId by rememberSaveable { mutableStateOf<Long?>(null) }
    val renameTarget = remember(state.decks, renameDeckId) { state.decks.firstOrNull { it.id == renameDeckId } }
    val deleteTarget = remember(state.decks, deleteDeckId) { state.decks.firstOrNull { it.id == deleteDeckId } }
    var showNewCard by rememberSaveable { mutableStateOf(false) }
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

    DeskContentList(
        state = state,
        onStudyAll = onStudyAll,
        onStudyDeck = onStudyDeck,
        onOpenDeck = onOpenDeck,
        onOpenOcclusionStudio = onOpenOcclusionStudio,
        onOpenSnapNotes = onOpenSnapNotes,
        onNewDeck = { showNewDeck = true },
        onNewCard = { showNewCard = true },
        onImportApkg = { importLauncher.launch(arrayOf("application/octet-stream", "*/*")) },
        onRename = { renameDeckId = it.id },
        onDelete = { deleteDeckId = it.id },
        modifier = modifier,
    )

    DeskDialogs(
        showNewDeck = showNewDeck,
        renameTarget = renameTarget,
        deleteTarget = deleteTarget,
        showNewCard = showNewCard,
        onDismissNewDeck = { showNewDeck = false },
        onCreateDeck = { name ->
            controller.mutateDeck(DeckMutation.Create(name))
            showNewDeck = false
        },
        onDismissRename = { renameDeckId = null },
        onRenameDeck = { id, name ->
            controller.mutateDeck(DeckMutation.Rename(id, name))
            renameDeckId = null
        },
        onDismissDelete = { deleteDeckId = null },
        onConfirmDelete = { deck ->
            controller.mutateDeck(DeckMutation.Delete(deck.id))
            deleteDeckId = null
        },
        onDismissNewCard = { showNewCard = false },
        onSaveCard = { type, front, back ->
            controller.mutateCard(CardMutation.Create(state.decks.firstOrNull()?.id, type, front, back))
            showNewCard = false
        },
    )
}

@Suppress("LongParameterList")
@Composable
private fun DeskContentList(
    state: DeskUiState,
    onStudyAll: () -> Unit,
    onStudyDeck: (Long) -> Unit,
    onOpenDeck: (Long) -> Unit,
    onOpenOcclusionStudio: (Long?) -> Unit,
    onOpenSnapNotes: (Long?) -> Unit,
    onNewDeck: () -> Unit,
    onNewCard: () -> Unit,
    onImportApkg: () -> Unit,
    onRename: (DeckSummary) -> Unit,
    onDelete: (DeckSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { DeskHeader(state = state) }
        if (state.busy) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        item {
            HeroStudyCard(
                state = state,
                onStudyAll = onStudyAll,
                onOpenStudio = { onOpenOcclusionStudio(state.decks.firstOrNull()?.id) },
                onOpenSnapNotes = { onOpenSnapNotes(state.decks.firstOrNull()?.id) },
                onNewCard = onNewCard,
                onImportApkg = onImportApkg,
            )
        }
        item { DeskSectionHeader(onNewDeck = onNewDeck) }
        if (state.loading && state.decks.isEmpty()) {
            item {
                IndexCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(stringResource(R.string.desk_preparing), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else if (state.decks.isEmpty()) {
            item { EmptyDeskCard(onCreateDeck = onNewDeck, onOpenStudio = { onOpenOcclusionStudio(null) }) }
        } else {
            items(state.decks, key = { it.id }) { deck ->
                DeckStackCard(
                    deck = deck,
                    onOpen = { onOpenDeck(deck.id) },
                    onStudy = { onStudyDeck(deck.id) },
                    onRename = { onRename(deck) },
                    onDelete = { onDelete(deck) },
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Suppress("LongParameterList")
@Composable
private fun DeskDialogs(
    showNewDeck: Boolean,
    renameTarget: DeckSummary?,
    deleteTarget: DeckSummary?,
    showNewCard: Boolean,
    onDismissNewDeck: () -> Unit,
    onCreateDeck: (String) -> Unit,
    onDismissRename: () -> Unit,
    onRenameDeck: (Long, String) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: (DeckSummary) -> Unit,
    onDismissNewCard: () -> Unit,
    onSaveCard: (CardType, String, String) -> Unit,
) {
    if (showNewDeck) {
        DeckNameDialog(
            stringResource(R.string.desk_new_index_deck),
            "",
            stringResource(R.string.action_create),
            onDismissNewDeck,
            onCreateDeck,
        )
    }
    renameTarget?.let { target ->
        DeckNameDialog(
            stringResource(R.string.desk_rename_deck),
            target.name,
            stringResource(R.string.action_save),
            onDismissRename,
        ) { onRenameDeck(target.id, it) }
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = {
                Text(
                    stringResource(R.string.desk_delete_deck_title, target.name),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    stringResource(R.string.desk_delete_deck_body, target.total),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(onClick = { onConfirmDelete(target) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    if (showNewCard) {
        CardComposerDialog(onDismiss = onDismissNewCard, onSave = onSaveCard)
    }
}

@Composable
private fun DeskHeader(state: DeskUiState) {
    val deckColors = DeckTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.desk_header_subtitle, state.reviewsToday, state.totalCards),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            shape = MaterialTheme.shapes.small,
            color =
            if (state.tier == AppTier.PRO) {
                deckColors.card
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
            border = if (state.tier == AppTier.PRO) BorderStroke(1.dp, deckColors.again.copy(alpha = 0.55f)) else null,
        ) {
            Text(
                stringResource(if (state.tier == AppTier.PRO) R.string.tier_pro else R.string.tier_free),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color =
                if (state.tier == AppTier.PRO) {
                    deckColors.again
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroStudyCard(
    state: DeskUiState,
    onStudyAll: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenSnapNotes: () -> Unit,
    onNewCard: () -> Unit,
    onImportApkg: () -> Unit,
) {
    val ready = state.totalDue + state.totalNew
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.desk_queue_section))
        Spacer(Modifier.height(6.dp))
        Text(
            if (ready > 0) {
                stringResource(R.string.desk_cards_ready, ready)
            } else {
                stringResource(R.string.desk_all_caught_up)
            },
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.desk_queue_counts, state.totalDue, state.totalNew, state.decks.size),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onStudyAll,
            enabled = state.totalCards > 0,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                if (ready > 0) {
                    stringResource(R.string.desk_study_due_cards, ready)
                } else {
                    stringResource(R.string.desk_browse_study_session)
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickToolButton(stringResource(R.string.desk_tool_occlude_diagram), Icons.Outlined.CropFree, onOpenStudio)
            QuickToolButton(stringResource(R.string.desk_tool_snap_notes), Icons.Outlined.AutoAwesome, onOpenSnapNotes)
            QuickToolButton(stringResource(R.string.desk_tool_new_card), Icons.Outlined.Add, onNewCard)
            QuickToolButton(stringResource(R.string.desk_tool_import_apkg), Icons.Outlined.FileOpen, onImportApkg)
        }
    }
}

@Composable
private fun QuickToolButton(label: String, icon: ImageVector, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DeskSectionHeader(onNewDeck: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionLabel(stringResource(R.string.desk_section_card_decks))
        TextButton(onClick = onNewDeck, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.desk_btn_new_deck))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeckStackCard(
    deck: DeckSummary,
    onOpen: () -> Unit,
    onStudy: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = DeckTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    val cardCd = stringResource(R.string.desk_card_cd, deck.name, deck.dueCount, deck.newCount)

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, top = 6.dp).height(72.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {}
        IndexCard(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(end = 6.dp, bottom = 6.dp)
                .clickable(onClick = onOpen)
                .semantics { contentDescription = cardCd },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        deck.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DeckStatBadge(stringResource(R.string.desk_badge_due, deck.dueCount), colors.again)
                        DeckStatBadge(
                            stringResource(R.string.desk_badge_new, deck.newCount),
                            MaterialTheme.colorScheme.primary,
                        )
                        DeckStatBadge(
                            stringResource(R.string.desk_badge_total, deck.total),
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onStudy, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Outlined.PlayArrow,
                            contentDescription = stringResource(R.string.desk_cd_study_deck, deck.name),
                        )
                    }
                    DeckOverflowMenu(
                        deckName = deck.name,
                        menuOpen = menuOpen,
                        onOpenMenu = { menuOpen = true },
                        onDismissMenu = { menuOpen = false },
                        onOpen = onOpen,
                        onRename = onRename,
                        onDelete = onDelete,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckOverflowMenu(
    deckName: String,
    menuOpen: Boolean,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    Box {
        IconButton(onClick = onOpenMenu, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.Outlined.MoreVert,
                contentDescription = "${stringResource(R.string.desk_cd_deck_options)} ($deckName)",
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = onDismissMenu) {
            DropdownMenuItem(text = { Text(stringResource(R.string.desk_menu_browse_edit)) }, onClick = {
                onDismissMenu()
                onOpen()
            })
            DropdownMenuItem(text = { Text(stringResource(R.string.desk_menu_rename)) }, onClick = {
                onDismissMenu()
                onRename()
            })
            DropdownMenuItem(text = { Text(stringResource(R.string.action_delete)) }, onClick = {
                onDismissMenu()
                onDelete()
            })
        }
    }
}

@Composable
private fun DeckStatBadge(text: String, tint: Color) {
    Box(
        modifier =
        Modifier
            .border(1.dp, tint.copy(alpha = 0.28f), MaterialTheme.shapes.extraSmall)
            .background(tint.copy(alpha = 0.08f), MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@Composable
private fun EmptyDeskCard(onCreateDeck: () -> Unit, onOpenStudio: () -> Unit) {
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.desk_empty_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.desk_empty_body),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onCreateDeck, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.desk_btn_create_deck))
            }
            OutlinedButton(onClick = onOpenStudio, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.desk_btn_occlude))
            }
        }
    }
}

@Composable
private fun DeckNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.desk_field_deck_name)) },
                singleLine = true,
                trailingIcon = {
                    if (name.isNotEmpty()) {
                        IconButton(onClick = { name = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_remove))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
