package io.appfactory.occludeck.ui.screens.study

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.R
import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.Rating
import io.appfactory.occludeck.domain.text.CardFaces
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.Haptics
import io.appfactory.occludeck.platform.rememberHaptics
import io.appfactory.occludeck.ui.components.FlipCard
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.RichText
import io.appfactory.occludeck.ui.components.SectionLabel
import io.appfactory.occludeck.ui.components.StudyOcclusionDiagram
import io.appfactory.occludeck.ui.components.findActivity
import io.appfactory.occludeck.ui.theme.DeckTheme

@Composable
fun StudyScreen(
    controller: StudyViewModel,
    initialDeckId: Long?,
    onGoToDesk: () -> Unit,
    onGoToStats: () -> Unit,
    onOpenProSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val haptics = rememberHaptics(state.hapticsEnabled)
    val activity = LocalContext.current.findActivity()
    var showProVoiceDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(initialDeckId) {
        controller.ensureLoaded(initialDeckId)
    }
    DisposableEffect(controller, activity) {
        onDispose {
            if (activity?.isChangingConfigurations != true) {
                controller.handleVoice(VoiceAction.SetEnabled(false))
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        StudyTopControls(
            state = state,
            onSelectDeck = { controller.selectDeck(it) },
            onToggleHideAll = { controller.toggleHideAll() },
            onToggleVoice = {
                if (state.tier == AppTier.PRO) {
                    controller.handleVoice(VoiceAction.SetEnabled(!state.voice.active))
                } else {
                    showProVoiceDialog = true
                }
            },
        )
        if (state.loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        StudyActiveArea(
            state = state,
            haptics = haptics,
            controller = controller,
            onGoToDesk = onGoToDesk,
            onGoToStats = onGoToStats,
            modifier = Modifier.weight(1f),
        )
    }

    if (showProVoiceDialog) {
        ProVoiceUpgradeDialog(
            onDismiss = { showProVoiceDialog = false },
            onOpenSettings = {
                showProVoiceDialog = false
                onOpenProSettings()
            },
        )
    }
}

@Composable
private fun StudyActiveArea(
    state: StudyUiState,
    haptics: Haptics,
    controller: StudyViewModel,
    onGoToDesk: () -> Unit,
    onGoToStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = state.currentCard
    if (card == null && !state.loading) {
        StudyCompletePane(state = state, onGoToDesk = onGoToDesk, onGoToStats = onGoToStats, modifier = modifier)
        return
    }
    if (card == null) {
        Spacer(modifier)
        return
    }
    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "${card.id}_${state.reviewedInSession}") {
                key(card.id, state.reviewedInSession) {
                    StudyCardHost(
                        card = card,
                        bitmap = state.cardBitmap,
                        flipped = state.flipped,
                        haptics = haptics,
                        onFlip = {
                            if (!state.flipped) haptics.reveal()
                            controller.flip()
                        },
                    )
                }
            }
            if (state.voice.active) {
                item {
                    VoiceRecallBar(
                        voice = state.voice,
                        onSpeak = { controller.handleVoice(VoiceAction.SpeakQuestion) },
                        onListen = { controller.handleVoice(VoiceAction.Listen) },
                        onSubmitText = { controller.handleVoice(VoiceAction.SubmitTranscript(it)) },
                    )
                }
            }
        }
        StudyRatingBar(
            flipped = state.flipped,
            intervals = state.intervals,
            suggestedRating = state.voice.suggestedRating,
            onFlip = {
                haptics.reveal()
                controller.flip(true)
            },
            onRate = { rating ->
                if (rating == Rating.AGAIN) haptics.reject() else haptics.confirm()
                controller.rate(rating)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyTopControls(
    state: StudyUiState,
    onSelectDeck: (Long?) -> Unit,
    onToggleHideAll: () -> Unit,
    onToggleVoice: () -> Unit,
) {
    var deckMenuOpen by remember { mutableStateOf(false) }
    val selectedName =
        state.decks.firstOrNull { it.id == state.selectedDeckId }?.name
            ?: stringResource(R.string.study_all_decks)

    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box {
            FilterChip(
                selected = state.selectedDeckId != null,
                onClick = { deckMenuOpen = true },
                label = {
                    Text(
                        stringResource(R.string.study_deck_remaining, selectedName, state.remaining),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            DropdownMenu(expanded = deckMenuOpen, onDismissRequest = { deckMenuOpen = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.study_all_decks)) }, onClick = {
                    deckMenuOpen = false
                    onSelectDeck(null)
                })
                state.decks.forEach { d ->
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.study_deck_menu_item, d.name, d.dueCount + d.newCount)) },
                        onClick = {
                            deckMenuOpen = false
                            onSelectDeck(d.id)
                        },
                    )
                }
            }
        }
        val card = state.currentCard
        if (card?.type == CardType.OCCLUSION) {
            FilterChip(
                selected = card.hideAll,
                onClick = onToggleHideAll,
                leadingIcon = {
                    Icon(
                        if (card.hideAll) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = {
                    Text(
                        stringResource(if (card.hideAll) R.string.occlusion_hide_all else R.string.occlusion_hide_one),
                        maxLines = 1,
                    )
                },
            )
        }
        FilterChip(
            selected = state.voice.active,
            onClick = onToggleVoice,
            leadingIcon = {
                Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = {
                Text(
                    stringResource(if (state.tier == AppTier.PRO) R.string.study_voice else R.string.study_voice_pro),
                    maxLines = 1,
                )
            },
        )
    }
}

@Composable
private fun StudyCardHost(
    card: Card,
    bitmap: android.graphics.Bitmap?,
    flipped: Boolean,
    haptics: Haptics,
    onFlip: () -> Unit,
) {
    val stateLabel = stringResource(card.state.labelRes)
    val label =
        when (card.type) {
            CardType.BASIC -> stringResource(R.string.study_label_basic, stateLabel)
            CardType.CLOZE -> stringResource(R.string.study_label_cloze, card.clozeIndex, stateLabel)
            CardType.OCCLUSION ->
                stringResource(
                    R.string.study_label_occlusion,
                    card.activeMask,
                    stringResource(if (card.hideAll) R.string.occlusion_hide_all else R.string.occlusion_hide_one),
                )
        }
    val defaultPrompt = stringResource(R.string.card_occlusion_default_prompt)
    val defaultLabel = stringResource(R.string.card_occlusion_default_label)
    FlipCard(
        flipped = flipped,
        onMidpoint = { haptics.flipMidpoint() },
        modifier = Modifier.fillMaxWidth(),
        front = {
            IndexCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onFlip)) {
                SectionLabel(stringResource(R.string.study_prompt_section, label))
                Spacer(Modifier.height(10.dp))
                if (card.type == CardType.OCCLUSION && bitmap != null) {
                    StudyOcclusionDiagram(bitmap, card.masks, card.activeMask, card.hideAll, false, onFlip)
                    Spacer(Modifier.height(10.dp))
                } else if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.study_cd_diagram),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(180.dp).clip(MaterialTheme.shapes.small),
                    )
                    Spacer(Modifier.height(10.dp))
                }
                RichText(CardFaces.question(card, defaultPrompt), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.study_tap_to_flip),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        back = {
            IndexCard(modifier = Modifier.fillMaxWidth()) {
                SectionLabel(stringResource(R.string.study_answer_section, label))
                Spacer(Modifier.height(10.dp))
                if (card.type == CardType.OCCLUSION && bitmap != null) {
                    StudyOcclusionDiagram(bitmap, card.masks, card.activeMask, card.hideAll, true, {})
                    Spacer(Modifier.height(10.dp))
                }
                RichText(CardFaces.question(card, defaultPrompt), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                RichText(CardFaces.answer(card, defaultLabel), style = MaterialTheme.typography.headlineSmall)
            }
        },
    )
}

@Composable
private fun VoiceRecallBar(
    voice: VoiceRecallState,
    onSpeak: () -> Unit,
    onListen: () -> Unit,
    onSubmitText: (String) -> Unit,
) {
    val context = LocalContext.current
    var manualPhrase by rememberSaveable { mutableStateOf("") }
    val audioLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) onListen()
        }

    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(stringResource(R.string.study_voice_section))
            Row {
                IconButton(onClick = onSpeak, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = stringResource(R.string.study_cd_read_question),
                    )
                }
                IconButton(
                    onClick = {
                        val ok =
                            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                PackageManager.PERMISSION_GRANTED
                        if (ok) onListen() else audioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = stringResource(R.string.study_cd_speak_answer))
                }
            }
        }
        voice.notice?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (voice.transcript.isNotBlank()) {
            Text(
                stringResource(R.string.study_voice_heard, voice.transcript),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (!voice.recognizerAvailable) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = manualPhrase,
                    onValueChange = { manualPhrase = it },
                    label = { Text(stringResource(R.string.study_voice_field_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        onSubmitText(manualPhrase)
                        manualPhrase = ""
                    },
                    enabled = manualPhrase.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.study_voice_btn_grade)) }
            }
        }
    }
}

@Composable
private fun StudyRatingBar(
    flipped: Boolean,
    intervals: Map<Rating, String>,
    suggestedRating: Rating?,
    onFlip: () -> Unit,
    onRate: (Rating) -> Unit,
) {
    val colors = DeckTheme.colors
    Surface(
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            if (!flipped) {
                Button(onClick = onFlip, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.study_btn_show_answer))
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Rating.entries.forEach { rating ->
                        val bg =
                            when (rating) {
                                Rating.AGAIN -> colors.again
                                Rating.HARD -> colors.hard
                                Rating.GOOD -> colors.good
                                Rating.EASY -> colors.easy
                            }
                        val border =
                            if (suggestedRating == rating) {
                                BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
                            } else {
                                null
                            }
                        Button(
                            onClick = { onRate(rating) },
                            colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = colors.onRating),
                            border = border,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    stringResource(rating.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    intervals[rating].orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyCompletePane(
    state: StudyUiState,
    onGoToDesk: () -> Unit,
    onGoToStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IndexCard(modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.study_complete_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                if (state.reviewedInSession > 0) {
                    stringResource(R.string.study_complete_body_reviewed, state.reviewedInSession)
                } else {
                    stringResource(R.string.study_complete_body_empty)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onGoToDesk, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.study_btn_back_to_desk))
                }
                OutlinedButton(onClick = onGoToStats, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.study_btn_retention_stats))
                }
            }
        }
    }
}

@Composable
private fun ProVoiceUpgradeDialog(onDismiss: () -> Unit, onOpenSettings: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
        title = {
            Text(stringResource(R.string.study_pro_voice_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Text(
                stringResource(R.string.study_pro_voice_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.btn_view_pro_plans))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_not_now))
            }
        },
    )
}
