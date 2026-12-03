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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.occludeck.R
import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.platform.AppTier
import io.appfactory.occludeck.platform.DemoDiagram
import io.appfactory.occludeck.platform.DemoDiagrams
import io.appfactory.occludeck.platform.ImageStore
import io.appfactory.occludeck.ui.components.CameraCaptureDialog
import io.appfactory.occludeck.ui.components.IndexCard
import io.appfactory.occludeck.ui.components.InteractiveOcclusionEditorCanvas
import io.appfactory.occludeck.ui.components.SectionLabel

@Suppress("LongParameterList")
@Composable
fun OcclusionStudioScreen(
    controller: OcclusionStudioViewModel,
    imageStore: ImageStore,
    initialDeckId: Long?,
    initialImagePath: String?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onOpenProSettings: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    var showCamera by rememberSaveable { mutableStateOf(false) }
    var showProDialog by rememberSaveable { mutableStateOf(false) }

    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) controller.importUri(uri)
        }

    LaunchedEffect(initialDeckId) { controller.onMaskAction(StudioMaskAction.SelectDeck(initialDeckId)) }
    LaunchedEffect(initialImagePath) {
        if (!initialImagePath.isNullOrBlank() && state.imagePath != initialImagePath) {
            controller.loadImagePath(initialImagePath)
        }
    }
    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            onShowMessage(it)
            controller.clearStatus()
        }
    }

    StudioEditorColumn(
        state = state,
        controller = controller,
        onBack = onBack,
        onCamera = { showCamera = true },
        onGallery = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onProBlocked = { showProDialog = true },
        onSaved = onSaved,
        modifier = modifier,
    )

    StudioDialogs(
        showCamera = showCamera,
        showProDialog = showProDialog,
        imageStore = imageStore,
        onCaptured = { path ->
            showCamera = false
            controller.loadImagePath(path)
        },
        onDismissCamera = { showCamera = false },
        onDismissPro = { showProDialog = false },
        onOpenSettings = {
            showProDialog = false
            onOpenProSettings()
        },
    )
}

@Suppress("LongParameterList")
@Composable
private fun StudioEditorColumn(
    state: OcclusionStudioUiState,
    controller: OcclusionStudioViewModel,
    onBack: () -> Unit,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onProBlocked: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var zoomScale by rememberSaveable { mutableFloatStateOf(1f) }
    var panX by rememberSaveable { mutableFloatStateOf(0f) }
    var panY by rememberSaveable { mutableFloatStateOf(0f) }
    val panOffset = Offset(panX, panY)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { StudioHeader(onBack = onBack, maskCount = state.masks.size) }
        if (state.busy) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        item {
            SourcePickerRow(
                onCamera = onCamera,
                onGallery = onGallery,
                onSelectDemo = {
                    zoomScale = 1f
                    panX = 0f
                    panY = 0f
                    controller.loadDemo(it)
                },
            )
        }
        val bmp = state.bitmap
        if (bmp == null) {
            item { EmptyStudioPrompt() }
        } else {
            studioLoadedItems(
                bmp = bmp,
                state = state,
                controller = controller,
                zoomScale = zoomScale,
                panOffset = panOffset,
                onResetZoom = {
                    zoomScale = 1f
                    panX = 0f
                    panY = 0f
                },
                onTransform = { z, p ->
                    zoomScale = z
                    panX = p.x
                    panY = p.y
                },
                onProBlocked = onProBlocked,
                onSaved = onSaved,
            )
        }
    }
}

@Suppress("LongParameterList")
private fun LazyListScope.studioLoadedItems(
    bmp: android.graphics.Bitmap,
    state: OcclusionStudioUiState,
    controller: OcclusionStudioViewModel,
    zoomScale: Float,
    panOffset: Offset,
    onResetZoom: () -> Unit,
    onTransform: (Float, Offset) -> Unit,
    onProBlocked: () -> Unit,
    onSaved: () -> Unit,
) {
    item {
        StudioToolbar(
            state = state,
            zoomScale = zoomScale,
            onToggleDraw = { controller.onMaskAction(StudioMaskAction.SetDrawMode(it)) },
            onResetZoom = onResetZoom,
            onToggleHideAll = { controller.onMaskAction(StudioMaskAction.SetHideAll(!state.hideAll)) },
            onUndo = { controller.onMaskAction(StudioMaskAction.Undo) },
            onAutoOcclude = {
                if (state.tier == AppTier.PRO) controller.runAutoOcclude() else onProBlocked()
            },
        )
    }
    item {
        InteractiveOcclusionEditorCanvas(
            bitmap = bmp,
            masks = state.masks,
            selectedMaskId = state.selectedMaskId,
            drawMode = state.drawMode,
            hideAll = state.hideAll,
            zoomScale = zoomScale,
            panOffset = panOffset,
            onTransform = onTransform,
            onSelectMask = { controller.onMaskAction(StudioMaskAction.Select(it)) },
            onAddMask = { controller.onMaskAction(StudioMaskAction.Add(it)) },
            onUpdateMask = { controller.onMaskAction(StudioMaskAction.Update(it)) },
        )
    }
    item {
        MaskInspectorCard(
            state = state,
            onSelectMask = { controller.onMaskAction(StudioMaskAction.Select(it)) },
            onUpdateMask = { controller.onMaskAction(StudioMaskAction.Update(it)) },
            onDeleteSelected = { controller.onMaskAction(StudioMaskAction.DeleteSelected) },
            onClearAll = { controller.onMaskAction(StudioMaskAction.ClearAll) },
        )
    }
    item {
        SaveOcclusionCard(
            state = state,
            onTitleChange = { controller.onMaskAction(StudioMaskAction.SetTitle(it)) },
            onSelectDeck = { controller.onMaskAction(StudioMaskAction.SelectDeck(it)) },
            onSave = { controller.saveCards { onSaved() } },
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun StudioDialogs(
    showCamera: Boolean,
    showProDialog: Boolean,
    imageStore: ImageStore,
    onCaptured: (String) -> Unit,
    onDismissCamera: () -> Unit,
    onDismissPro: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    if (showCamera) {
        CameraCaptureDialog(
            imageStore = imageStore,
            title = stringResource(R.string.studio_camera_title),
            onCaptured = onCaptured,
            onDismiss = onDismissCamera,
        )
    }
    if (showProDialog) {
        AutoOccludeProDialog(onDismiss = onDismissPro, onOpenSettings = onOpenSettings)
    }
}

@Composable
private fun StudioHeader(onBack: () -> Unit, maskCount: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Column {
                Text(stringResource(R.string.studio_title), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.studio_subtitle, maskCount),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun SourcePickerRow(onCamera: () -> Unit, onGallery: () -> Unit, onSelectDemo: (DemoDiagram) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilledTonalButton(onClick = onCamera, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.studio_btn_camera))
            }
        }
        item {
            FilledTonalButton(onClick = onGallery, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.studio_btn_gallery))
            }
        }
        items(DemoDiagrams.all, key = { it.id }) { demo ->
            OutlinedButton(onClick = { onSelectDemo(demo) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.studio_demo_chip, stringResource(demo.titleRes)))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioToolbar(
    state: OcclusionStudioUiState,
    zoomScale: Float,
    onToggleDraw: (Boolean) -> Unit,
    onResetZoom: () -> Unit,
    onToggleHideAll: () -> Unit,
    onUndo: () -> Unit,
    onAutoOcclude: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterChip(
            selected = state.drawMode,
            onClick = { onToggleDraw(true) },
            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(stringResource(R.string.studio_tool_draw_box)) },
        )
        FilterChip(
            selected = !state.drawMode,
            onClick = { onToggleDraw(false) },
            leadingIcon = { Icon(Icons.Outlined.PanTool, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(stringResource(R.string.studio_tool_pinch_zoom)) },
        )
        if (zoomScale > 1.05f) {
            OutlinedButton(onClick = onResetZoom, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.ZoomOutMap, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("1.0x")
            }
        }
        FilterChip(
            selected = state.hideAll,
            onClick = onToggleHideAll,
            leadingIcon = {
                Icon(
                    if (state.hideAll) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            label = {
                Text(stringResource(if (state.hideAll) R.string.occlusion_hide_all else R.string.occlusion_hide_one))
            },
        )
        IconButton(onClick = onUndo, enabled = state.undoStack.isNotEmpty(), modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = stringResource(R.string.studio_cd_undo))
        }
        Button(onClick = onAutoOcclude, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(
                    if (state.tier == AppTier.PRO) {
                        R.string.studio_btn_auto_occlude
                    } else {
                        R.string.studio_btn_auto_occlude_pro
                    },
                ),
            )
        }
    }
}

@Composable
private fun MaskInspectorCard(
    state: OcclusionStudioUiState,
    onSelectMask: (Int?) -> Unit,
    onUpdateMask: (OcclusionMask) -> Unit,
    onDeleteSelected: () -> Unit,
    onClearAll: () -> Unit,
) {
    val selected = state.masks.firstOrNull { it.id == state.selectedMaskId }
    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(stringResource(R.string.studio_masks_section, state.masks.size))
            if (state.masks.isNotEmpty()) {
                TextButton(onClick = onClearAll, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.studio_btn_clear_all))
                }
            }
        }
        if (state.masks.isEmpty()) {
            Text(
                stringResource(R.string.studio_masks_empty_hint),
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.masks, key = { it.id }) { m ->
                    FilterChip(
                        selected = m.id == state.selectedMaskId,
                        onClick = { onSelectMask(m.id) },
                        label = {
                            val suffix = m.label.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()
                            Text("#${m.id}$suffix", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                    )
                }
            }
        }
        if (selected != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = selected.label,
                    onValueChange = { onUpdateMask(selected.copy(label = it)) },
                    label = { Text(stringResource(R.string.studio_mask_label_hint, selected.id)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDeleteSelected, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.studio_cd_delete_mask, selected.id),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SaveOcclusionCard(
    state: OcclusionStudioUiState,
    onTitleChange: (String) -> Unit,
    onSelectDeck: (Long) -> Unit,
    onSave: () -> Unit,
) {
    var deckMenu by remember { mutableStateOf(false) }
    val deckName =
        state.decks.firstOrNull { it.id == state.targetDeckId }?.name
            ?: stringResource(R.string.studio_default_deck)

    IndexCard(ruled = false, modifier = Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.studio_save_section))
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = state.title,
            onValueChange = onTitleChange,
            label = { Text(stringResource(R.string.studio_field_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box {
                OutlinedButton(onClick = { deckMenu = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(
                        stringResource(R.string.studio_deck_button, deckName),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                DropdownMenu(expanded = deckMenu, onDismissRequest = { deckMenu = false }) {
                    state.decks.forEach { d ->
                        DropdownMenuItem(text = { Text(d.name) }, onClick = {
                            deckMenu = false
                            onSelectDeck(d.id)
                        })
                    }
                }
            }
            Button(
                onClick = onSave,
                enabled = state.masks.isNotEmpty() && !state.busy,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.studio_btn_save_cards, state.masks.size),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EmptyStudioPrompt() {
    IndexCard(modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.studio_empty_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.studio_empty_body),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun AutoOccludeProDialog(onDismiss: () -> Unit, onOpenSettings: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
        title = {
            Text(stringResource(R.string.studio_pro_dialog_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Text(
                stringResource(R.string.studio_pro_dialog_body),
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
                Text(stringResource(R.string.studio_pro_dialog_dismiss))
            }
        },
    )
}
