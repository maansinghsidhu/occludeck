package io.appfactory.occludeck.ui.screens.studio

import android.database.sqlite.SQLiteException
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.occludeck.AppContainer
import io.appfactory.occludeck.R
import io.appfactory.occludeck.domain.model.DeckSummary
import io.appfactory.occludeck.domain.model.MaskJson
import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.domain.vision.LabelMerger
import io.appfactory.occludeck.platform.AppLocaleManager
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.DemoDiagram
import io.appfactory.occludeck.platform.DemoDiagrams
import io.appfactory.occludeck.platform.VisionMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

data class OcclusionStudioUiState(
    val imagePath: String? = null,
    val bitmap: Bitmap? = null,
    val title: String = "",
    val masks: List<OcclusionMask> = emptyList(),
    val undoStack: List<List<OcclusionMask>> = emptyList(),
    val selectedMaskId: Int? = null,
    val hideAll: Boolean = false,
    val drawMode: Boolean = true,
    val decks: List<DeckSummary> = emptyList(),
    val targetDeckId: Long? = null,
    val tier: AppTier = AppTier.FREE,
    val busy: Boolean = false,
    val statusMessage: String? = null,
)

sealed interface StudioMaskAction {
    data class Add(val mask: OcclusionMask) : StudioMaskAction

    data class Update(val mask: OcclusionMask) : StudioMaskAction

    data class Select(val id: Int?) : StudioMaskAction

    data object DeleteSelected : StudioMaskAction

    data object Undo : StudioMaskAction

    data object ClearAll : StudioMaskAction

    data class SetDrawMode(val enabled: Boolean) : StudioMaskAction

    data class SetHideAll(val hideAll: Boolean) : StudioMaskAction

    data class SetTitle(val title: String) : StudioMaskAction

    data class SelectDeck(val deckId: Long?) : StudioMaskAction
}

/** State holder for interactive diagram masking, pinch-zoom editing, and Pro auto-occlusion. */
class OcclusionStudioViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val restoredMasks = MaskJson.decode(savedStateHandle.get<String>(KEY_MASKS))
    private val restoredPath = savedStateHandle.get<String>(KEY_IMAGE_PATH)
    private val _state =
        MutableStateFlow(
            OcclusionStudioUiState(
                imagePath = restoredPath,
                title = savedStateHandle.get<String>(KEY_TITLE).orEmpty(),
                masks = restoredMasks,
                selectedMaskId = restoredMasks.firstOrNull()?.id,
                hideAll = savedStateHandle.get<Boolean>(KEY_HIDE_ALL) == true,
                targetDeckId = savedStateHandle.get<Long>(KEY_DECK_ID),
            ),
        )
    val state: StateFlow<OcclusionStudioUiState> = _state.asStateFlow()

    init {
        if (!savedStateHandle.contains(KEY_HIDE_ALL)) {
            viewModelScope.launch {
                val prefs = container.settings.settings.first()
                _state.update { it.copy(hideAll = prefs.defaultHideAll) }
                savedStateHandle[KEY_HIDE_ALL] = prefs.defaultHideAll
            }
        }
        if (restoredPath != null) {
            viewModelScope.launch {
                val bmp = withContext(Dispatchers.IO) { container.images.load(restoredPath) }
                if (bmp != null) _state.update { it.copy(bitmap = bmp) }
            }
        }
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

    private fun str(@StringRes id: Int, vararg args: Any): String =
        AppLocaleManager.wrapContext(container.context).getString(id, *args)

    fun loadImagePath(path: String, suggestedTitle: String = "") {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                val bmp = withContext(Dispatchers.IO) { container.images.load(path) }
                _state.update {
                    it.copy(
                        imagePath = if (bmp != null) path else null,
                        bitmap = bmp,
                        title = suggestedTitle.ifBlank { it.title },
                        masks = emptyList(),
                        undoStack = emptyList(),
                        selectedMaskId = null,
                        busy = false,
                        statusMessage = if (bmp == null) str(R.string.studio_msg_load_failed) else null,
                    )
                }
                persistSavedState()
            } catch (e: CancellationException) {
                throw e
            } catch (_: OutOfMemoryError) {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_load_failed)) }
            } catch (_: IOException) {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_load_failed)) }
            } catch (_: RuntimeException) {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_load_failed)) }
            }
        }
    }

    fun importUri(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val path = runCatching { container.images.importUri(uri) }.getOrNull()
            if (path != null) {
                loadImagePath(path)
            } else {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_import_failed)) }
            }
        }
    }

    fun loadDemo(diagram: DemoDiagram) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                val (path, bmp) =
                    withContext(Dispatchers.IO) {
                        val (rendered, _) = DemoDiagrams.render(diagram)
                        container.images.saveBitmap(rendered) to rendered
                    }
                val localizedTitle = str(diagram.titleRes)
                _state.update {
                    it.copy(
                        imagePath = path,
                        bitmap = bmp,
                        title = localizedTitle,
                        masks = emptyList(),
                        undoStack = emptyList(),
                        selectedMaskId = null,
                        busy = false,
                        statusMessage = str(R.string.studio_msg_demo_loaded, localizedTitle),
                    )
                }
                persistSavedState()
            } catch (e: CancellationException) {
                throw e
            } catch (_: OutOfMemoryError) {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_load_failed)) }
            } catch (_: IOException) {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_load_failed)) }
            } catch (_: RuntimeException) {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_load_failed)) }
            }
        }
    }

    fun runAutoOcclude() {
        val cur = _state.value
        val bmp = cur.bitmap ?: return
        if (cur.tier != AppTier.PRO) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, statusMessage = str(R.string.studio_msg_scanning)) }
            try {
                val result = withContext(Dispatchers.Default) { container.vision.analyze(bmp, VisionMode.DIAGRAM) }
                val detected = LabelMerger.toMasks(result.words, merge = true)
                _state.update { s ->
                    if (detected.isEmpty()) {
                        s.copy(busy = false, statusMessage = str(R.string.studio_msg_no_boxes, result.engineName))
                    } else {
                        s.copy(
                            undoStack = s.undoStack + listOf(s.masks),
                            masks = detected,
                            selectedMaskId = detected.firstOrNull()?.id,
                            busy = false,
                            statusMessage = str(R.string.studio_msg_auto_occluded, detected.size, result.engineName),
                        )
                    }
                }
                persistSavedState()
            } catch (e: CancellationException) {
                throw e
            } catch (_: OutOfMemoryError) {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_load_failed)) }
            } catch (_: RuntimeException) {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_load_failed)) }
            }
        }
    }

    fun onMaskAction(action: StudioMaskAction) {
        _state.update { reduceMaskState(it, action) }
        persistSavedState()
    }

    fun saveCards(onSaved: (Int) -> Unit) {
        val cur = _state.value
        val path = cur.imagePath ?: return
        if (cur.masks.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                val created =
                    withContext(Dispatchers.IO) {
                        val defaultDeckName = str(R.string.studio_default_deck)
                        val deckId = cur.targetDeckId ?: container.decks.getOrCreateDeck(defaultDeckName)
                        container.cards.addOcclusion(
                            deckId = deckId,
                            imagePath = path,
                            masks = cur.masks,
                            title = cur.title.ifBlank { str(R.string.studio_msg_default_title) },
                            hideAll = cur.hideAll,
                        )
                    }
                _state.update {
                    it.copy(busy = false, statusMessage = str(R.string.studio_msg_saved_cards, created.size))
                }
                onSaved(created.size)
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_load_failed)) }
            } catch (_: RuntimeException) {
                _state.update { it.copy(busy = false, statusMessage = str(R.string.studio_msg_load_failed)) }
            }
        }
    }

    fun clearStatus() {
        _state.update { it.copy(statusMessage = null) }
    }

    private fun persistSavedState() {
        val s = _state.value
        savedStateHandle[KEY_IMAGE_PATH] = s.imagePath
        savedStateHandle[KEY_TITLE] = s.title
        savedStateHandle[KEY_MASKS] = MaskJson.encode(s.masks)
        savedStateHandle[KEY_HIDE_ALL] = s.hideAll
        savedStateHandle[KEY_DECK_ID] = s.targetDeckId
    }

    private companion object {
        const val KEY_IMAGE_PATH = "studio_image_path"
        const val KEY_TITLE = "studio_title"
        const val KEY_MASKS = "studio_masks"
        const val KEY_HIDE_ALL = "studio_hide_all"
        const val KEY_DECK_ID = "studio_deck_id"
    }
}

private fun reduceMaskState(s: OcclusionStudioUiState, action: StudioMaskAction): OcclusionStudioUiState =
    when (action) {
        is StudioMaskAction.Add,
        is StudioMaskAction.Update,
        is StudioMaskAction.Select,
        StudioMaskAction.DeleteSelected,
        StudioMaskAction.Undo,
        StudioMaskAction.ClearAll,
        -> reduceMaskList(s, action)
        else -> reduceStudioSetting(s, action)
    }

private fun reduceMaskList(s: OcclusionStudioUiState, action: StudioMaskAction): OcclusionStudioUiState =
    when (action) {
        is StudioMaskAction.Add ->
            s.copy(
                undoStack = s.undoStack + listOf(s.masks),
                masks = s.masks + action.mask,
                selectedMaskId = action.mask.id,
            )
        is StudioMaskAction.Update ->
            s.copy(masks = s.masks.map { if (it.id == action.mask.id) action.mask else it })
        is StudioMaskAction.Select -> s.copy(selectedMaskId = action.id)
        StudioMaskAction.DeleteSelected -> {
            val sel = s.selectedMaskId
            if (sel == null) {
                s
            } else {
                val next = s.masks.filterNot { it.id == sel }
                s.copy(undoStack = s.undoStack + listOf(s.masks), masks = next, selectedMaskId = next.lastOrNull()?.id)
            }
        }
        StudioMaskAction.Undo -> {
            val prev = s.undoStack.lastOrNull()
            if (prev == null) {
                s
            } else {
                s.copy(masks = prev, undoStack = s.undoStack.dropLast(1), selectedMaskId = prev.lastOrNull()?.id)
            }
        }
        StudioMaskAction.ClearAll ->
            if (s.masks.isEmpty()) {
                s
            } else {
                s.copy(undoStack = s.undoStack + listOf(s.masks), masks = emptyList(), selectedMaskId = null)
            }
        else -> s
    }

private fun reduceStudioSetting(s: OcclusionStudioUiState, action: StudioMaskAction): OcclusionStudioUiState =
    when (action) {
        is StudioMaskAction.SetDrawMode -> s.copy(drawMode = action.enabled)
        is StudioMaskAction.SetHideAll -> s.copy(hideAll = action.hideAll)
        is StudioMaskAction.SetTitle -> s.copy(title = action.title)
        is StudioMaskAction.SelectDeck -> if (action.deckId != null) s.copy(targetDeckId = action.deckId) else s
        else -> s
    }
