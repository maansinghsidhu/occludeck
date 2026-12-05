package io.appfactory.occludeck.ui.screens.desk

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.R
import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.text.CardFaces
import io.appfactory.occludeck.ui.components.CardComposerDialog
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.RichText
import java.util.Locale

@Suppress("LongParameterList")
@Composable
fun DeckDetailScreen(
    deckId: Long,
    deckName: String,
    controller: DeskViewModel,
    onBack: () -> Unit,
    onStudyDeck: () -> Unit,
    onOccludeInDeck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cards by controller.observeDeckCards(deckId).collectAsStateWithLifecycle(emptyList())
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf<CardType?>(null) }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var editingCardId by rememberSaveable { mutableStateOf<Long?>(null) }
    val editingCard = remember(cards, editingCardId) { cards.firstOrNull { it.id == editingCardId } }
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            if (uri != null) controller.exportApkg(context, uri, deckId)
        }
    val filtered = remember(cards, query, filter) { filterCards(cards, query, filter) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            DeckDetailHeader(
                deckName = deckName,
                cardCount = cards.size,
                onBack = onBack,
                onStudyDeck = onStudyDeck,
                onExport = {
                    val slug = deckName.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-')
                    exportLauncher.launch("${slug.ifBlank { "deck" }}.apkg")
                },
            )
        }
        item {
            DeckSearchAndFilters(
                query = query,
                filter = filter,
                onQueryChange = { query = it },
                onFilterChange = { filter = it },
                onNewCard = { showCreate = true },
                onOcclude = onOccludeInDeck,
            )
        }
        if (filtered.isEmpty()) {
            item { EmptyDeckDetailCard() }
        } else {
            items(filtered, key = { it.id }) { card ->
                CardBrowserItem(
                    card = card,
                    onEdit = { editingCardId = card.id },
                    onToggleHideAll = {
                        controller.mutateCard(CardMutation.ToggleHideAll(card.groupId, !card.hideAll))
                    },
                    onDelete = { controller.mutateCard(CardMutation.Delete(card.id)) },
                )
            }
        }
    }

    DeckDetailDialogs(
        deckId = deckId,
        showCreate = showCreate,
        editingCard = editingCard,
        onDismissCreate = { showCreate = false },
        onDismissEdit = { editingCardId = null },
        controller = controller,
    )
}

private fun filterCards(cards: List<Card>, query: String, filter: CardType?): List<Card> {
    val q = query.trim().lowercase(Locale.US)
    return cards.filter { card ->
        val matchesType = filter == null || card.type == filter
        val matchesQuery =
            q.isEmpty() ||
                card.front.lowercase(Locale.US).contains(q) ||
                card.back.lowercase(Locale.US).contains(q) ||
                (card.activeMaskOrNull?.label?.lowercase(Locale.US)?.contains(q) == true)
        matchesType && matchesQuery
    }
}

@Composable
private fun EmptyDeckDetailCard() {
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.deck_detail_empty_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.deck_detail_empty_body),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun DeckDetailDialogs(
    deckId: Long,
    showCreate: Boolean,
    editingCard: Card?,
    onDismissCreate: () -> Unit,
    onDismissEdit: () -> Unit,
    controller: DeskViewModel,
) {
    if (showCreate) {
        CardComposerDialog(
            onDismiss = onDismissCreate,
            onSave = { type, front, back ->
                controller.mutateCard(CardMutation.Create(deckId, type, front, back))
                onDismissCreate()
            },
        )
    }
    editingCard?.let { card ->
        CardComposerDialog(
            initialType = card.type,
            initialFront = card.front,
            initialBack = card.back,
            isEditing = true,
            onDismiss = onDismissEdit,
            onSave = { _, front, back ->
                controller.mutateCard(CardMutation.Update(card.id, front, back))
                onDismissEdit()
            },
        )
    }
}

@Composable
private fun DeckDetailHeader(
    deckName: String,
    cardCount: Int,
    onBack: () -> Unit,
    onStudyDeck: () -> Unit,
    onExport: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.deck_detail_cd_back),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        deckName,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(R.string.deck_detail_card_count, cardCount),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            IconButton(onClick = onExport, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.FileDownload, contentDescription = stringResource(R.string.deck_detail_cd_export))
            }
        }
        Button(
            onClick = onStudyDeck,
            enabled = cardCount > 0,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.deck_detail_btn_study))
        }
    }
}

@Composable
private fun DeckSearchAndFilters(
    query: String,
    filter: CardType?,
    onQueryChange: (String) -> Unit,
    onFilterChange: (CardType?) -> Unit,
    onNewCard: () -> Unit,
    onOcclude: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text(stringResource(R.string.deck_detail_search_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_remove))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = filter == null,
                    onClick = { onFilterChange(null) },
                    label = { Text(stringResource(R.string.deck_detail_filter_all)) },
                )
            }
            items(CardType.entries) { type ->
                FilterChip(
                    selected = filter == type,
                    onClick = { onFilterChange(if (filter == type) null else type) },
                    label = { Text(stringResource(type.labelRes)) },
                )
            }
            item {
                TextButton(onClick = onNewCard, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.deck_detail_btn_card))
                }
            }
            item {
                TextButton(onClick = onOcclude, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.deck_detail_btn_occlude))
                }
            }
        }
    }
}

@Composable
private fun CardBrowserItem(card: Card, onEdit: () -> Unit, onToggleHideAll: () -> Unit, onDelete: () -> Unit) {
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tag =
                when (card.type) {
                    CardType.OCCLUSION ->
                        stringResource(
                            R.string.deck_detail_tag_occlusion,
                            card.activeMask,
                            stringResource(
                                if (card.hideAll) R.string.occlusion_hide_all else R.string.occlusion_hide_one,
                            ),
                        )
                    CardType.CLOZE -> stringResource(R.string.deck_detail_tag_cloze, card.clozeIndex)
                    CardType.BASIC -> stringResource(R.string.card_type_basic)
                }
            val stateLabel = stringResource(card.state.labelRes)
            val stabilityStr = "%.1f".format(Locale.US, card.stability)
            Text(
                stringResource(R.string.deck_detail_tag_meta, tag, stateLabel, stabilityStr),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row {
                if (card.type == CardType.OCCLUSION) {
                    IconButton(onClick = onToggleHideAll, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Outlined.VisibilityOff,
                            contentDescription = stringResource(R.string.deck_detail_cd_toggle_hide_all),
                        )
                    }
                } else {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.deck_detail_cd_edit_card),
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.deck_detail_cd_delete_card),
                    )
                }
            }
        }
        val defaultPrompt = stringResource(R.string.card_occlusion_default_prompt)
        val defaultLabel = stringResource(R.string.card_occlusion_default_label)
        RichText(CardFaces.question(card, defaultPrompt), style = MaterialTheme.typography.bodyMedium)
        val answer = CardFaces.answer(card, defaultLabel)
        if (answer.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            RichText(
                answer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
