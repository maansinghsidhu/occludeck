package io.appfactory.occludeck.ui.screens.study

import android.content.Context
import android.database.sqlite.SQLiteException
import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.occludeck.AppContainer
import io.appfactory.occludeck.R
import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.DeckSummary
import io.appfactory.occludeck.domain.model.Rating
import io.appfactory.occludeck.domain.text.CardFaces
import io.appfactory.occludeck.domain.vision.VoiceGrader
import io.appfactory.occludeck.platform.AppLocaleManager
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.VoiceIO
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VoiceRecallState(
    val active: Boolean = false,
    val listening: Boolean = false,
    val transcript: String = "",
    val suggestedRating: Rating? = null,
    val recognizerAvailable: Boolean = false,
    val notice: String? = null,
)

data class StudyUiState(
    val selectedDeckId: Long? = null,
    val decks: List<DeckSummary> = emptyList(),
    val currentCard: Card? = null,
    val cardBitmap: Bitmap? = null,
    val flipped: Boolean = false,
    val remaining: Int = 0,
    val reviewedInSession: Int = 0,
    val sessionRatings: Map<Rating, Int> = emptyMap(),
    val intervals: Map<Rating, String> = emptyMap(),
    val tier: AppTier = AppTier.FREE,
    val hapticsEnabled: Boolean = true,
    val voice: VoiceRecallState = VoiceRecallState(),
    val loading: Boolean = true,
)

sealed interface VoiceAction {
    data class SetEnabled(val enabled: Boolean) : VoiceAction

    data object SpeakQuestion : VoiceAction

    data object Listen : VoiceAction

    data class SubmitTranscript(val spoken: String) : VoiceAction
}

private class VoiceRecallHelper(
    private val context: Context,
    private val voiceIO: VoiceIO,
    private val state: MutableStateFlow<StudyUiState>,
    private val onRateCommand: (Rating) -> Unit,
) {
    private fun str(@StringRes id: Int, vararg args: Any): String =
        AppLocaleManager.wrapContext(context).getString(id, *args)

    fun handle(action: VoiceAction, card: Card?) {
        when (action) {
            is VoiceAction.SetEnabled -> toggle(action.enabled, card)
            VoiceAction.SpeakQuestion -> if (card != null) voiceIO.speak(CardFaces.spokenQuestion(card)) { }
            VoiceAction.Listen -> if (card != null) startListening(card)
            is VoiceAction.SubmitTranscript ->
                if (card != null && action.spoken.isNotBlank()) evaluateSpoken(card, action.spoken)
        }
    }

    private fun toggle(enabled: Boolean, card: Card?) {
        if (enabled && state.value.tier != AppTier.PRO) return
        if (!enabled) voiceIO.stop()
        state.update {
            it.copy(
                voice = it.voice.copy(
                    active = enabled,
                    listening = false,
                    transcript = "",
                    suggestedRating = null,
                    notice = null,
                ),
            )
        }
        if (enabled && card != null) voiceIO.speak(CardFaces.spokenQuestion(card)) { }
    }

    private fun startListening(card: Card) {
        if (!voiceIO.available) {
            val msg = str(R.string.study_msg_voice_unavailable)
            state.update { it.copy(voice = it.voice.copy(notice = msg)) }
            return
        }
        state.update {
            it.copy(voice = it.voice.copy(listening = true, notice = str(R.string.study_msg_voice_listening)))
        }
        voiceIO.listen { spoken ->
            val activeCard = state.value.currentCard
            if (activeCard == null || activeCard.id != card.id) return@listen
            if (spoken.isNullOrBlank()) {
                state.update {
                    it.copy(
                        voice = it.voice.copy(listening = false, notice = str(R.string.study_msg_voice_retry)),
                    )
                }
            } else {
                evaluateSpoken(activeCard, spoken)
            }
        }
    }

    private fun evaluateSpoken(card: Card, spoken: String) {
        val cmd = VoiceGrader.parseCommand(spoken)
        if (cmd != null && state.value.flipped) {
            onRateCommand(cmd)
            return
        }
        val grade = VoiceGrader.grade(CardFaces.expected(card), spoken)
        val gradeLabel = str(grade.labelRes)
        state.update {
            it.copy(
                flipped = true,
                voice = it.voice.copy(
                    listening = false,
                    transcript = spoken,
                    suggestedRating = grade,
                    notice = str(R.string.study_msg_voice_suggested, gradeLabel),
                ),
            )
        }
    }

    fun release() = voiceIO.release()
}

/** Drives active recall card loading, FSRS-5 grading, hide-one/hide-all toggling, and Pro voice grading. */
class StudyViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val voiceIO: VoiceIO = container.voiceFactory(container.context)
    private val initialDeckId: Long? = savedStateHandle[KEY_DECK_ID]
    private val initialFlipped: Boolean = savedStateHandle.get<Boolean>(KEY_FLIPPED) == true
    private val _state =
        MutableStateFlow(
            StudyUiState(
                selectedDeckId = initialDeckId,
                flipped = initialFlipped,
                voice = VoiceRecallState(recognizerAvailable = voiceIO.available),
            ),
        )
    val state: StateFlow<StudyUiState> = _state.asStateFlow()
    private val voiceHelper = VoiceRecallHelper(container.context, voiceIO, _state) { rate(it) }
    private var ratingInProgress = false
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            container.entitlements.tier.collect { tier ->
                _state.update { s ->
                    s.copy(
                        tier = tier,
                        voice = if (tier == AppTier.FREE) s.voice.copy(active = false, listening = false) else s.voice,
                    )
                }
            }
        }
        viewModelScope.launch {
            container.settings.settings.collect { prefs ->
                _state.update { it.copy(hapticsEnabled = prefs.haptics) }
            }
        }
        viewModelScope.launch {
            container.decks.observeSummaries().collect { decks ->
                _state.update { it.copy(decks = decks) }
                if (_state.value.currentCard == null && !_state.value.loading) {
                    loadNext(_state.value.selectedDeckId)
                }
            }
        }
        loadNext(initialDeckId, preserveFlipped = initialFlipped)
    }

    fun selectDeck(deckId: Long?) {
        savedStateHandle[KEY_DECK_ID] = deckId
        savedStateHandle[KEY_FLIPPED] = false
        _state.update { it.copy(selectedDeckId = deckId, flipped = false) }
        loadNext(deckId)
    }

    fun ensureLoaded(deckId: Long?) {
        val cur = _state.value
        if (deckId != null && deckId != cur.selectedDeckId) {
            selectDeck(deckId)
        } else if (cur.currentCard == null && !cur.loading) {
            loadNext(cur.selectedDeckId)
        }
    }

    private fun loadNext(deckId: Long?, preserveFlipped: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { loadNextSuspend(deckId, preserveFlipped) }
    }

    private suspend fun loadNextSuspend(deckId: Long?, preserveFlipped: Boolean = false) {
        _state.update { it.copy(loading = true) }
        try {
            val next = withContext(Dispatchers.IO) { container.repository.nextCard(deckId) }
            val remaining = withContext(Dispatchers.IO) { container.repository.remaining(deckId) }
            val bmp = next?.imagePath?.let { path -> withContext(Dispatchers.IO) { container.images.load(path) } }
            val intervals = next?.let { container.repository.previewIntervals(it) }.orEmpty()
            val showFlipped = preserveFlipped && next != null
            savedStateHandle[KEY_FLIPPED] = showFlipped
            _state.update { cur ->
                cur.copy(
                    currentCard = next,
                    cardBitmap = bmp,
                    flipped = showFlipped,
                    remaining = remaining,
                    intervals = intervals,
                    loading = false,
                    voice = cur.voice.copy(listening = false, transcript = "", suggestedRating = null, notice = null),
                )
            }
            if (_state.value.voice.active && next != null) {
                voiceIO.speak(CardFaces.spokenQuestion(next)) { }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SQLiteException) {
            _state.update { it.copy(loading = false) }
        } catch (_: RuntimeException) {
            _state.update { it.copy(loading = false) }
        }
    }

    fun flip(flipped: Boolean = !_state.value.flipped) {
        savedStateHandle[KEY_FLIPPED] = flipped
        _state.update { it.copy(flipped = flipped) }
    }

    fun rate(rating: Rating) {
        if (ratingInProgress || _state.value.loading) return
        val card = _state.value.currentCard ?: return
        ratingInProgress = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { container.repository.review(card, rating) }
                savedStateHandle[KEY_FLIPPED] = false
                _state.update { cur ->
                    val updatedMap = cur.sessionRatings.toMutableMap()
                    updatedMap[rating] = (updatedMap[rating] ?: 0) + 1
                    cur.copy(
                        flipped = false,
                        reviewedInSession = cur.reviewedInSession + 1,
                        sessionRatings = updatedMap,
                    )
                }
                loadNextSuspend(_state.value.selectedDeckId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                _state.update { it.copy(loading = false) }
            } catch (_: RuntimeException) {
                _state.update { it.copy(loading = false) }
            } finally {
                ratingInProgress = false
            }
        }
    }

    fun toggleHideAll() {
        val card = _state.value.currentCard ?: return
        if (card.type != CardType.OCCLUSION) return
        val nextHideAll = !card.hideAll
        _state.update { it.copy(currentCard = card.copy(hideAll = nextHideAll)) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { container.repository.setGroupHideAll(card.groupId, nextHideAll) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: SQLiteException) {
                // Keep UI responsive; DB write failed safely
            } catch (_: RuntimeException) {
                // Ignore unexpected persistence error safely
            }
        }
    }

    fun handleVoice(action: VoiceAction) = voiceHelper.handle(action, _state.value.currentCard)

    override fun onCleared() {
        voiceHelper.release()
        super.onCleared()
    }

    private companion object {
        const val KEY_DECK_ID = "study_deck_id"
        const val KEY_FLIPPED = "study_flipped"
    }
}
