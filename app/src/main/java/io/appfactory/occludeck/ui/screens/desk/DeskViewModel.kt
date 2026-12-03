package io.appfactory.occludeck.ui.screens.desk

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.occludeck.AppContainer
import io.appfactory.occludeck.R
import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.DeckSummary
import io.appfactory.occludeck.platform.AppLocaleManager
import io.appfactory.occludeck.platform.AppTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DeskUiState(
    val decks: List<DeckSummary> = emptyList(),
    val reviewsToday: Int = 0,
    val tier: AppTier = AppTier.FREE,
    val loading: Boolean = true,
    val busy: Boolean = false,
    val statusMessage: String? = null,
) {
    val totalDue: Int get() = decks.sumOf { it.dueCount }
    val totalNew: Int get() = decks.sumOf { it.newCount }
    val totalCards: Int get() = decks.sumOf { it.total }
}

sealed interface DeckMutation {
    data class Create(val name: String) : DeckMutation

    data class Rename(val id: Long, val name: String) : DeckMutation

    data class Delete(val id: Long) : DeckMutation
}

sealed interface CardMutation {
    data class Create(val deckId: Long?, val type: CardType, val front: String, val back: String) : CardMutation

    data class Update(val cardId: Long, val front: String, val back: String) : CardMutation

    data class Delete(val cardId: Long) : CardMutation

    data class ToggleHideAll(val groupId: String, val hideAll: Boolean) : CardMutation
}

/** Coordinates the Desk overview, deck/card edits, and Anki .apkg import/export. */
class DeskViewModel(private val container: AppContainer) : ViewModel() {
    private val busy = MutableStateFlow(false)
    private val status = MutableStateFlow<String?>(null)

    private val deckSnapshots =
        container.decks.observeSummaries()
            .map { true to it }
            .onStart { emit(false to emptyList()) }

    val state: StateFlow<DeskUiState> =
        combine(
            deckSnapshots,
            container.repository.observeReviewsToday(),
            container.entitlements.tier,
            combine(container.seeding, busy, status) { seeding, isBusy, msg -> Triple(seeding, isBusy, msg) },
        ) { snapshot, today, tier, flags ->
            val (loaded, decks) = snapshot
            val (seeding, isBusy, msg) = flags
            DeskUiState(
                decks = decks,
                reviewsToday = today,
                tier = tier,
                loading = seeding || !loaded,
                busy = isBusy,
                statusMessage = msg,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeskUiState())

    private fun str(@StringRes id: Int, vararg args: Any): String =
        AppLocaleManager.wrapContext(container.context).getString(id, *args)

    fun observeDeckCards(deckId: Long): Flow<List<Card>> = container.cards.observeCards(deckId)

    fun mutateDeck(mutation: DeckMutation) {
        viewModelScope.launch {
            runCatching {
                when (mutation) {
                    is DeckMutation.Create -> {
                        container.decks.createDeck(mutation.name)
                        val cleanName = mutation.name.trim().ifBlank { str(R.string.desk_msg_untitled_deck) }
                        status.value = str(R.string.desk_msg_created_deck, cleanName)
                    }
                    is DeckMutation.Rename -> {
                        container.decks.renameDeck(mutation.id, mutation.name)
                        status.value = str(R.string.desk_msg_renamed_deck)
                    }
                    is DeckMutation.Delete -> {
                        container.decks.deleteDeck(mutation.id)
                        status.value = str(R.string.desk_msg_deleted_deck)
                    }
                }
            }.onFailure { status.value = it.message ?: str(R.string.desk_msg_deck_failed) }
        }
    }

    fun mutateCard(mutation: CardMutation) {
        viewModelScope.launch {
            runCatching {
                when (mutation) {
                    is CardMutation.Create -> saveNewCard(mutation)
                    is CardMutation.Update -> {
                        container.cards.updateCardContent(mutation.cardId, mutation.front, mutation.back)
                        status.value = str(R.string.desk_msg_card_updated)
                    }
                    is CardMutation.Delete -> {
                        container.repository.deleteCard(mutation.cardId)
                        status.value = str(R.string.desk_msg_card_deleted)
                    }
                    is CardMutation.ToggleHideAll -> {
                        container.repository.setGroupHideAll(mutation.groupId, mutation.hideAll)
                    }
                }
            }.onFailure { status.value = it.message ?: str(R.string.desk_msg_card_failed) }
        }
    }

    private suspend fun saveNewCard(cmd: CardMutation.Create) {
        val targetId =
            cmd.deckId ?: container.decks.decks().firstOrNull()?.id
                ?: container.decks.createDeck(str(R.string.desk_msg_default_deck))
        if (cmd.type == CardType.CLOZE) {
            val created = container.cards.addCloze(targetId, cmd.front, cmd.back)
            status.value = str(R.string.desk_msg_added_cloze, created.size)
        } else {
            container.cards.addBasic(targetId, cmd.front, cmd.back)
            status.value = str(R.string.desk_msg_added_card)
        }
    }

    fun importApkg(context: Context, uri: Uri) {
        viewModelScope.launch {
            busy.value = true
            val result =
                withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            container.apkgImporter.import(stream).getOrThrow()
                        } ?: error(str(R.string.desk_msg_import_unreadable))
                    }
                }
            busy.value = false
            status.value =
                result.fold(
                    onSuccess = { r -> str(R.string.desk_msg_imported_apkg, r.cards, r.decks, r.images) },
                    onFailure = { e -> e.message ?: str(R.string.settings_msg_import_failed) },
                )
        }
    }

    fun exportApkg(context: Context, uri: Uri, deckId: Long? = null) {
        viewModelScope.launch {
            busy.value = true
            val result =
                runCatching {
                    val cards =
                        if (deckId == null) container.cards.allCards() else container.cards.cards(deckId)
                    val names = container.decks.decks().associate { it.id to it.name }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            container.apkgExporter.export(cards, names, out)
                        } ?: error(str(R.string.desk_msg_export_stream_error))
                    }
                }
            busy.value = false
            status.value =
                result.fold(
                    onSuccess = { count -> str(R.string.settings_msg_exported_apkg, count) },
                    onFailure = { e -> e.message ?: str(R.string.settings_msg_export_failed) },
                )
        }
    }

    fun clearStatus() {
        status.value = null
    }
}
