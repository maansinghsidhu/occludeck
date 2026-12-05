package io.appfactory.occludeck.ui.screens.studio

import android.database.sqlite.SQLiteException
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.occludeck.AppContainer
import io.appfactory.occludeck.R
import io.appfactory.occludeck.data.repository.addDraftsToDeck
import io.appfactory.occludeck.domain.model.DeckSummary
import io.appfactory.occludeck.domain.vision.AtomicCardGenerator
import io.appfactory.occludeck.domain.vision.DraftCard
import io.appfactory.occludeck.domain.vision.DuplicateDetector
import io.appfactory.occludeck.platform.AppLocaleManager
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.VisionMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

data class NotePageItem(val id: Int, val label: String, val imagePath: String)

data class DraftSelection(val id: Int, val draft: DraftCard, val selected: Boolean)

data class SnapNotesUiState(
    val pages: List<NotePageItem> = emptyList(),
    val pastedNotes: String = "",
    val drafts: List<DraftSelection> = emptyList(),
    val decks: List<DeckSummary> = emptyList(),
    val targetDeckId: Long? = null,
    val tier: AppTier = AppTier.FREE,
    val processing: Boolean = false,
    val processedPages: Int = 0,
    val totalPages: Int = 0,
    val statusMessage: String? = null,
)

sealed interface SnapNotesEvent {
    data class SelectDeck(val deckId: Long?) : SnapNotesEvent

    data class UpdateNotes(val text: String) : SnapNotesEvent

    data class RemovePage(val id: Int) : SnapNotesEvent

    data class ToggleDraft(val id: Int) : SnapNotesEvent

    data object ClearStatus : SnapNotesEvent
}

/** Manages Snap-Notes-to-Atomic-Cards & background batch multi-page deck building (2-20 pages). */
class SnapNotesViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val restoredPages = decodePages(savedStateHandle.get<String>(KEY_PAGES))
    private val _state =
        MutableStateFlow(
            SnapNotesUiState(
                pages = restoredPages,
                pastedNotes = savedStateHandle.get<String>(KEY_NOTES).orEmpty(),
                targetDeckId = savedStateHandle.get<Long>(KEY_DECK_ID),
            ),
        )
    val state: StateFlow<SnapNotesUiState> = _state.asStateFlow()
    private var nextPageId = (restoredPages.maxOfOrNull { it.id } ?: 0) + 1
    private var batchJob: Job? = null

    init {
        viewModelScope.launch {
            container.entitlements.tier.collect { tier -> _state.update { it.copy(tier = tier) } }
        }
        viewModelScope.launch {
            container.decks.observeSummaries().collect { decks ->
                _state.update { cur ->
                    val chosen = cur.targetDeckId?.takeIf { id -> decks.any { it.id == id } } ?: decks.firstOrNull()?.id
                    cur.copy(decks = decks, targetDeckId = chosen)
                }
            }
        }
    }

    fun onEvent(event: SnapNotesEvent) {
        _state.update { cur ->
            when (event) {
                is SnapNotesEvent.SelectDeck ->
                    if (event.deckId != null) cur.copy(targetDeckId = event.deckId) else cur
                is SnapNotesEvent.UpdateNotes -> cur.copy(pastedNotes = event.text)
                is SnapNotesEvent.RemovePage -> cur.copy(pages = cur.pages.filterNot { it.id == event.id })
                is SnapNotesEvent.ToggleDraft ->
                    cur.copy(
                        drafts = cur.drafts.map { d -> if (d.id == event.id) d.copy(selected = !d.selected) else d },
                    )
                SnapNotesEvent.ClearStatus -> cur.copy(statusMessage = null)
            }
        }
        persistState()
    }

    private fun str(@StringRes id: Int, vararg args: Any): String =
        AppLocaleManager.wrapContext(container.context).getString(id, *args)

    fun addImagePaths(paths: List<String>) {
        if (paths.isEmpty()) return
        _state.update { cur ->
            val room = (MAX_BATCH_PAGES - cur.pages.size).coerceAtLeast(0)
            val additions =
                paths.take(room).map { path ->
                    val pageNum = nextPageId++
                    NotePageItem(pageNum, str(R.string.snap_msg_page_label, pageNum + 1), path)
                }
            cur.copy(
                pages = cur.pages + additions,
                statusMessage = if (paths.size > room) str(R.string.snap_msg_batch_cap, MAX_BATCH_PAGES) else null,
            )
        }
        persistState()
    }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val saved =
                uris.take(MAX_BATCH_PAGES).mapNotNull {
                    runCatching { container.images.importUri(it) }.getOrNull()
                }
            addImagePaths(saved)
        }
    }

    fun addDemoLectureNote() {
        viewModelScope.launch {
            try {
                val path = withContext(Dispatchers.IO) { container.images.saveBitmap(renderDemoNotesBitmap()) }
                val sampleText =
                    listOf(
                        "FSRS-5: Predicts recall probability using stability and difficulty.",
                        "Mitochondria produces ATP through oxidative phosphorylation.",
                        "Action potential depolarization is driven by rapid **sodium** influx.",
                    ).joinToString("\n")
                _state.update { cur ->
                    val item = NotePageItem(nextPageId++, str(R.string.snap_msg_demo_page_label), path)
                    cur.copy(
                        pages = (cur.pages + item).take(MAX_BATCH_PAGES),
                        pastedNotes = if (cur.pastedNotes.isBlank()) sampleText else cur.pastedNotes,
                    )
                }
                persistState()
            } catch (e: CancellationException) {
                throw e
            } catch (_: OutOfMemoryError) {
                _state.update { it.copy(statusMessage = str(R.string.snap_msg_no_drafts)) }
            } catch (_: IOException) {
                _state.update { it.copy(statusMessage = str(R.string.snap_msg_no_drafts)) }
            } catch (_: RuntimeException) {
                _state.update { it.copy(statusMessage = str(R.string.snap_msg_no_drafts)) }
            }
        }
    }

    fun processBatch() {
        val cur = _state.value
        if (cur.tier != AppTier.PRO || (cur.pages.isEmpty() && cur.pastedNotes.isBlank())) return
        batchJob?.cancel()
        batchJob =
            viewModelScope.launch {
                val pages = cur.pages
                _state.update {
                    it.copy(processing = true, processedPages = 0, totalPages = pages.size, drafts = emptyList())
                }
                try {
                    val rawDrafts = mutableListOf<DraftCard>()
                    if (cur.pastedNotes.isNotBlank()) {
                        rawDrafts += withContext(Dispatchers.Default) { AtomicCardGenerator.generate(cur.pastedNotes) }
                    }
                    pages.forEachIndexed { index, page ->
                        ensureActive()
                        val bmp = withContext(Dispatchers.IO) { container.images.load(page.imagePath) }
                        if (bmp != null) {
                            rawDrafts +=
                                try {
                                    withContext(Dispatchers.Default) {
                                        AtomicCardGenerator.generate(
                                            container.vision.analyze(bmp, VisionMode.NOTES).fullText,
                                        )
                                    }
                                } finally {
                                    if (!bmp.isRecycled) bmp.recycle()
                                }
                        }
                        _state.update { it.copy(processedPages = index + 1) }
                    }
                    val existingFronts = withContext(Dispatchers.IO) { container.cards.allFronts() }
                    val marked =
                        withContext(Dispatchers.Default) {
                            DuplicateDetector.markDuplicates(rawDrafts, existingFronts)
                        }
                    val selections = marked.mapIndexed { idx, d -> DraftSelection(idx + 1, d, !d.isDuplicate) }
                    val dupCount = selections.count { it.draft.isDuplicate }
                    val msg =
                        if (selections.isEmpty()) {
                            str(R.string.snap_msg_no_drafts)
                        } else {
                            str(R.string.snap_msg_generated, selections.size, dupCount)
                        }
                    _state.update { it.copy(processing = false, drafts = selections, statusMessage = msg) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: OutOfMemoryError) {
                    _state.update { it.copy(processing = false, statusMessage = str(R.string.snap_msg_no_drafts)) }
                } catch (_: IOException) {
                    _state.update { it.copy(processing = false, statusMessage = str(R.string.snap_msg_no_drafts)) }
                } catch (_: SQLiteException) {
                    _state.update { it.copy(processing = false, statusMessage = str(R.string.snap_msg_no_drafts)) }
                } catch (_: RuntimeException) {
                    _state.update { it.copy(processing = false, statusMessage = str(R.string.snap_msg_no_drafts)) }
                } finally {
                    _state.update { it.copy(processing = false) }
                }
            }
    }

    fun cancelBatch() {
        batchJob?.cancel()
        _state.update { it.copy(processing = false, statusMessage = str(R.string.snap_msg_cancelled)) }
    }

    fun saveSelectedDrafts(onSaved: () -> Unit) {
        val cur = _state.value
        val chosen = cur.drafts.filter { it.selected }.map { it.draft }
        if (chosen.isEmpty()) return
        viewModelScope.launch {
            try {
                val added =
                    withContext(Dispatchers.IO) {
                        val defaultDeckName = str(R.string.snap_default_deck)
                        val deckId = cur.targetDeckId ?: container.decks.getOrCreateDeck(defaultDeckName)
                        addDraftsToDeck(deckId, chosen, container.cards)
                    }
                _state.update {
                    it.copy(
                        drafts = emptyList(),
                        pages = emptyList(),
                        pastedNotes = "",
                        statusMessage = str(R.string.snap_msg_added_cards, added),
                    )
                }
                persistState()
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                _state.update { it.copy(statusMessage = str(R.string.snap_msg_no_drafts)) }
            } catch (_: RuntimeException) {
                _state.update { it.copy(statusMessage = str(R.string.snap_msg_no_drafts)) }
            }
        }
    }

    private fun persistState() {
        val s = _state.value
        savedStateHandle[KEY_NOTES] = s.pastedNotes.take(MAX_SAVED_NOTES_CHARS)
        savedStateHandle[KEY_DECK_ID] = s.targetDeckId
        val arr = JSONArray()
        s.pages.forEach { p ->
            arr.put(JSONObject().put("id", p.id).put("label", p.label).put("path", p.imagePath))
        }
        savedStateHandle[KEY_PAGES] = arr.toString()
    }

    companion object {
        const val MAX_BATCH_PAGES = 20
        private const val MAX_SAVED_NOTES_CHARS = 32_768
        private const val KEY_PAGES = "snap_pages"
        private const val KEY_NOTES = "snap_notes"
        private const val KEY_DECK_ID = "snap_deck_id"
    }
}

private fun decodePages(raw: String?): List<NotePageItem> = if (raw.isNullOrBlank()) {
    emptyList()
} else {
    runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val obj = arr.getJSONObject(idx)
            NotePageItem(obj.getInt("id"), obj.getString("label"), obj.getString("path"))
        }
    }.getOrElse { emptyList() }
}

private fun renderDemoNotesBitmap(): Bitmap {
    val bmp = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.parseColor("#FAF7F0"))
    val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3A5F")
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
    val lines =
        listOf(
            "Lecture Notes: Neurophysiology",
            "- Resting potential is -70 mV across axon membrane.",
            "- Myelin sheath: Insulating layer that speeds conduction.",
            "- Synaptic cleft contains neurotransmitter receptors.",
        )
    lines.forEachIndexed { idx, line -> canvas.drawText(line, 60f, 140f + idx * 96f, paint) }
    return bmp
}
