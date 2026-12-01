package io.appfactory.occludeck.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.occludeck.AppContainer
import io.appfactory.occludeck.domain.fsrs.StudyAnalytics
import io.appfactory.occludeck.domain.fsrs.StudyStatsSnapshot
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Exposes reactive FSRS-5 retention curves, streaks, and heatmap analytics. */
class StatsViewModel(container: AppContainer) : ViewModel() {
    val state: StateFlow<StudyStatsSnapshot> =
        container.repository.observeStats().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StudyAnalytics.compute(emptyList(), emptyList(), System.currentTimeMillis()),
        )
}
