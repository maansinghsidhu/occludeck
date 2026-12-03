package io.appfactory.occludeck.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.occludeck.R
import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.ui.theme.ArchivalInk
import io.appfactory.occludeck.ui.theme.CrimsonHighlight
import io.appfactory.occludeck.ui.theme.TabularMono
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Interactive diagram viewer for Study mode with spring-animated occlusion peel and pinch zoom. */
@Composable
fun StudyOcclusionDiagram(
    bitmap: Bitmap,
    masks: List<OcclusionMask>,
    activeMaskId: Int,
    hideAll: Boolean,
    revealed: Boolean,
    onTapDiagram: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val aspect = (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)).coerceIn(0.6f, 2.2f)
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val maskFillAlpha by animateFloatAsState(
        targetValue = if (revealed) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 280f),
        label = "maskRevealAlpha",
    )
    var scale by remember(bitmap, activeMaskId) { mutableFloatStateOf(1f) }
    var pan by remember(bitmap, activeMaskId) { mutableStateOf(Offset.Zero) }
    val onTapDiagramState = rememberUpdatedState(onTapDiagram)
    val activeLabel = masks.firstOrNull { it.id == activeMaskId }?.label.orEmpty()
    val diagramA11y = occlusionDiagramDescription(activeLabel, revealed, masks.size)

    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .semantics {
                contentDescription = diagramA11y
                role = Role.Button
            }
            .pointerInput(bitmap, activeMaskId) {
                detectTransformGestures { _, panDelta, zoomDelta, _ ->
                    val nextScale = (scale * zoomDelta).coerceIn(1f, 4f)
                    scale = nextScale
                    pan = if (nextScale <= 1.02f) Offset.Zero else pan + panDelta
                }
            }
            .pointerInput(bitmap, activeMaskId) {
                detectTapGestures(
                    onTap = { onTapDiagramState.value() },
                    onDoubleTap = {
                        scale = if (scale > 1.2f) 1f else 2.2f
                        if (scale == 1f) pan = Offset.Zero
                    },
                )
            },
    ) {
        Canvas(
            modifier =
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = pan.x
                    translationY = pan.y
                },
        ) {
            drawImage(
                image = imageBitmap,
                dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
            )
            drawStudyMasks(
                masks = masks,
                activeMaskId = activeMaskId,
                hideAll = hideAll,
                maskFillAlpha = maskFillAlpha,
                crimson = CrimsonHighlight,
                ink = ArchivalInk,
                textMeasurer = textMeasurer,
            )
        }
        if (scale > 1.05f) {
            DiagramZoomChip(scale = scale, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
        }
    }
}

@Composable
private fun occlusionDiagramDescription(activeLabel: String, revealed: Boolean, maskCount: Int): String = when {
    revealed && activeLabel.isNotBlank() -> stringResource(R.string.occlusion_a11y_revealed_label, activeLabel)
    revealed -> stringResource(R.string.occlusion_a11y_revealed)
    else -> stringResource(R.string.occlusion_a11y_masked, maskCount)
}

@Composable
private fun DiagramZoomChip(scale: Float, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
    ) {
        Text(
            "%.1fx".format(scale),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawStudyMasks(
    masks: List<OcclusionMask>,
    activeMaskId: Int,
    hideAll: Boolean,
    maskFillAlpha: Float,
    crimson: Color,
    ink: Color,
    textMeasurer: TextMeasurer,
) {
    val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    for (mask in masks) {
        val topLeft = Offset(mask.left * size.width, mask.top * size.height)
        val boxSize = Size(mask.width * size.width, mask.height * size.height)
        if (mask.id == activeMaskId) {
            if (maskFillAlpha > 0.02f) {
                drawRoundRect(
                    color = crimson.copy(alpha = maskFillAlpha),
                    topLeft = topLeft,
                    size = boxSize,
                    cornerRadius = radius,
                )
                drawCenteredLabel(textMeasurer, "?", topLeft, boxSize, Color.White.copy(alpha = maskFillAlpha))
            }
            drawRoundRect(
                color = crimson,
                topLeft = topLeft,
                size = boxSize,
                cornerRadius = radius,
                style = Stroke(width = 2.5.dp.toPx()),
            )
        } else if (hideAll) {
            drawRoundRect(color = ink, topLeft = topLeft, size = boxSize, cornerRadius = radius)
        } else {
            drawRoundRect(
                color = ink.copy(alpha = 0.35f),
                topLeft = topLeft,
                size = boxSize,
                cornerRadius = radius,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
    }
}

/** Editor canvas supporting pinch-zoom, single-finger box drawing, selection, drag, and resize. */
@Suppress("LongParameterList")
@Composable
fun InteractiveOcclusionEditorCanvas(
    bitmap: Bitmap,
    masks: List<OcclusionMask>,
    selectedMaskId: Int?,
    drawMode: Boolean,
    hideAll: Boolean,
    zoomScale: Float,
    panOffset: Offset,
    onTransform: (Float, Offset) -> Unit,
    onSelectMask: (Int?) -> Unit,
    onAddMask: (OcclusionMask) -> Unit,
    onUpdateMask: (OcclusionMask) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textMeasurer = rememberTextMeasurer()
    val aspect = (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)).coerceIn(0.6f, 2.2f)
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    var draftStart by remember { mutableStateOf<Offset?>(null) }
    var draftEnd by remember { mutableStateOf<Offset?>(null) }
    val masksState = rememberUpdatedState(masks)
    val selectedMaskIdState = rememberUpdatedState(selectedMaskId)
    val zoomScaleState = rememberUpdatedState(zoomScale)
    val panOffsetState = rememberUpdatedState(panOffset)
    val onTransformState = rememberUpdatedState(onTransform)
    val onSelectMaskState = rememberUpdatedState(onSelectMask)
    val onAddMaskState = rememberUpdatedState(onAddMask)
    val onUpdateMaskState = rememberUpdatedState(onUpdateMask)

    val gestureMod =
        Modifier
            .editorPanModifier(drawMode, zoomScaleState, panOffsetState, onTransformState)
            .pointerInput(drawMode) {
                detectTapGestures { tap ->
                    val norm =
                        toNormalized(
                            tap,
                            size.width,
                            size.height,
                            zoomScaleState.value,
                            panOffsetState.value,
                        )
                    onSelectMaskState.value(masksState.value.lastOrNull { it.contains(norm.x, norm.y) }?.id)
                }
            }
            .editorDragModifier(
                drawMode = drawMode,
                masksState = masksState,
                selectedMaskIdState = selectedMaskIdState,
                zoomScaleState = zoomScaleState,
                panOffsetState = panOffsetState,
                onSelectMaskState = onSelectMaskState,
                onUpdateMaskState = onUpdateMaskState,
                onAddMaskState = onAddMaskState,
                onDraftChanged = { s, e ->
                    draftStart = s
                    draftEnd = e
                },
            )

    val editorA11y = editorCanvasA11y(drawMode, masks.size)

    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .semantics { contentDescription = editorA11y }
            .then(gestureMod),
    ) {
        EditorDiagramCanvas(
            imageBitmap = imageBitmap,
            masks = masks,
            selectedMaskId = selectedMaskId,
            hideAll = hideAll,
            zoomScale = zoomScale,
            panOffset = panOffset,
            draftStart = draftStart,
            draftEnd = draftEnd,
            textMeasurer = textMeasurer,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun EditorDiagramCanvas(
    imageBitmap: ImageBitmap,
    masks: List<OcclusionMask>,
    selectedMaskId: Int?,
    hideAll: Boolean,
    zoomScale: Float,
    panOffset: Offset,
    draftStart: Offset?,
    draftEnd: Offset?,
    textMeasurer: TextMeasurer,
) {
    Canvas(
        modifier =
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
                translationX = panOffset.x
                translationY = panOffset.y
            },
    ) {
        drawImage(
            image = imageBitmap,
            dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
        )
        drawEditorMasks(
            masks = masks,
            selectedMaskId = selectedMaskId,
            style = EditorMaskStyle(hideAll, CrimsonHighlight, ArchivalInk, textMeasurer),
        )
        drawDraftRect(draftStart, draftEnd, CrimsonHighlight)
    }
}

@Composable
private fun editorCanvasA11y(drawMode: Boolean, maskCount: Int): String = if (drawMode) {
    stringResource(R.string.occlusion_a11y_editor_draw, maskCount)
} else {
    stringResource(R.string.occlusion_a11y_editor_zoom, maskCount)
}

private fun Modifier.editorPanModifier(
    drawMode: Boolean,
    zoomScaleState: State<Float>,
    panOffsetState: State<Offset>,
    onTransformState: State<(Float, Offset) -> Unit>,
): Modifier = if (drawMode) {
    this
} else {
    pointerInput(drawMode) {
        detectTransformGestures { _, panDelta, zoomDelta, _ ->
            val nextScale = (zoomScaleState.value * zoomDelta).coerceIn(1f, 5f)
            val nextPan = if (nextScale <= 1.02f) Offset.Zero else panOffsetState.value + panDelta
            onTransformState.value(nextScale, nextPan)
        }
    }
}

private class DragSession {
    var mode: DragKind = DragKind.NONE
    var activeMask: OcclusionMask? = null
    var draftStart: Offset? = null
    var draftEnd: Offset? = null

    fun reset(onDraftChanged: (Offset?, Offset?) -> Unit) {
        mode = DragKind.NONE
        activeMask = null
        draftStart = null
        draftEnd = null
        onDraftChanged(null, null)
    }
}

@Suppress("LongParameterList")
private fun Modifier.editorDragModifier(
    drawMode: Boolean,
    masksState: State<List<OcclusionMask>>,
    selectedMaskIdState: State<Int?>,
    zoomScaleState: State<Float>,
    panOffsetState: State<Offset>,
    onSelectMaskState: State<(Int?) -> Unit>,
    onUpdateMaskState: State<(OcclusionMask) -> Unit>,
    onAddMaskState: State<(OcclusionMask) -> Unit>,
    onDraftChanged: (Offset?, Offset?) -> Unit,
): Modifier {
    if (!drawMode) return this
    return pointerInput(drawMode) {
        val session = DragSession()
        detectDragGestures(
            onDragStart = { start ->
                val scale = zoomScaleState.value
                if (size.width > 0 && size.height > 0 && scale > 0f) {
                    val norm = toNormalized(start, size.width, size.height, scale, panOffsetState.value)
                    beginDragSession(
                        session = session,
                        norm = norm,
                        masks = masksState.value,
                        selectedMaskId = selectedMaskIdState.value,
                        onSelectMask = onSelectMaskState.value,
                        onDraftChanged = onDraftChanged,
                    )
                }
            },
            onDrag = { change, dragAmount ->
                val scale = zoomScaleState.value
                if (size.width > 0 && size.height > 0 && scale > 0f) {
                    change.consume()
                    val dx = dragAmount.x / (size.width * scale)
                    val dy = dragAmount.y / (size.height * scale)
                    advanceDragSession(session, dx, dy, onUpdateMaskState.value, onDraftChanged)
                }
            },
            onDragEnd = {
                commitDraft(session.mode, session.draftStart, session.draftEnd, masksState.value, onAddMaskState.value)
                session.reset(onDraftChanged)
            },
            onDragCancel = { session.reset(onDraftChanged) },
        )
    }
}

@Suppress("LongParameterList")
private fun beginDragSession(
    session: DragSession,
    norm: Offset,
    masks: List<OcclusionMask>,
    selectedMaskId: Int?,
    onSelectMask: (Int?) -> Unit,
    onDraftChanged: (Offset?, Offset?) -> Unit,
) {
    val selected = masks.firstOrNull { it.id == selectedMaskId }
    val bodyHit = masks.lastOrNull { it.contains(norm.x, norm.y) }
    when {
        selected != null && isNearBottomRight(norm, selected) -> {
            session.mode = DragKind.RESIZE
            session.activeMask = selected
        }
        bodyHit != null -> {
            onSelectMask(bodyHit.id)
            session.mode = DragKind.MOVE
            session.activeMask = bodyHit
        }
        else -> {
            session.mode = DragKind.DRAW
            session.draftStart = norm
            session.draftEnd = norm
            onDraftChanged(norm, norm)
        }
    }
}

private fun advanceDragSession(
    session: DragSession,
    dx: Float,
    dy: Float,
    onUpdateMask: (OcclusionMask) -> Unit,
    onDraftChanged: (Offset?, Offset?) -> Unit,
) {
    when (session.mode) {
        DragKind.DRAW ->
            session.draftEnd?.let { cur ->
                session.draftEnd = Offset((cur.x + dx).coerceIn(0f, 1f), (cur.y + dy).coerceIn(0f, 1f))
                onDraftChanged(session.draftStart, session.draftEnd)
            }
        DragKind.MOVE ->
            session.activeMask?.let { cur ->
                session.activeMask =
                    cur.copy(left = cur.left + dx, top = cur.top + dy).clamped().also(onUpdateMask)
            }
        DragKind.RESIZE ->
            session.activeMask?.let { cur ->
                session.activeMask =
                    cur.copy(width = cur.width + dx, height = cur.height + dy).clamped().also(onUpdateMask)
            }
        DragKind.NONE -> Unit
    }
}

private fun commitDraft(
    mode: DragKind,
    s: Offset?,
    e: Offset?,
    masks: List<OcclusionMask>,
    onAddMask: (OcclusionMask) -> Unit,
) {
    if (mode != DragKind.DRAW || s == null || e == null) return
    val w = abs(e.x - s.x)
    val h = abs(e.y - s.y)
    if (w >= OcclusionMask.MIN_SIZE && h >= OcclusionMask.MIN_SIZE) {
        val nextId = (masks.maxOfOrNull { it.id } ?: 0) + 1
        onAddMask(
            OcclusionMask(
                id = nextId,
                left = min(s.x, e.x),
                top = min(s.y, e.y),
                width = w,
                height = h,
            ).clamped(),
        )
    }
}

private fun DrawScope.drawDraftRect(start: Offset?, end: Offset?, crimson: Color) {
    if (start == null || end == null) return
    val tl = Offset(min(start.x, end.x) * size.width, min(start.y, end.y) * size.height)
    val sz = Size(abs(end.x - start.x) * size.width, abs(end.y - start.y) * size.height)
    val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    drawRoundRect(color = crimson.copy(alpha = 0.25f), topLeft = tl, size = sz, cornerRadius = corner)
    drawRoundRect(
        color = crimson,
        topLeft = tl,
        size = sz,
        cornerRadius = corner,
        style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))),
    )
}

private enum class DragKind { NONE, DRAW, MOVE, RESIZE }

private fun toNormalized(point: Offset, width: Int, height: Int, scale: Float, pan: Offset): Offset {
    val cx = width / 2f
    val cy = height / 2f
    val unscaledX = (point.x - pan.x - cx) / scale + cx
    val unscaledY = (point.y - pan.y - cy) / scale + cy
    return Offset(
        x = (unscaledX / width.coerceAtLeast(1)).coerceIn(0f, 1f),
        y = (unscaledY / height.coerceAtLeast(1)).coerceIn(0f, 1f),
    )
}

private fun isNearBottomRight(point: Offset, mask: OcclusionMask): Boolean {
    val tolerance = 0.06f
    return abs(point.x - mask.right) <= tolerance && abs(point.y - mask.bottom) <= tolerance
}

private data class EditorMaskStyle(
    val hideAll: Boolean,
    val crimson: Color,
    val ink: Color,
    val textMeasurer: TextMeasurer,
)

private fun DrawScope.drawEditorMasks(masks: List<OcclusionMask>, selectedMaskId: Int?, style: EditorMaskStyle) {
    val radius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    for (mask in masks) {
        val selected = mask.id == selectedMaskId
        val tl = Offset(mask.left * size.width, mask.top * size.height)
        val sz = Size(mask.width * size.width, mask.height * size.height)
        val fill =
            when {
                selected -> style.crimson.copy(alpha = 0.85f)
                style.hideAll -> style.ink.copy(alpha = 0.82f)
                else -> style.crimson.copy(alpha = 0.56f)
            }
        drawRoundRect(color = fill, topLeft = tl, size = sz, cornerRadius = radius)
        drawRoundRect(
            color = if (selected) Color.White else style.ink,
            topLeft = tl,
            size = sz,
            cornerRadius = radius,
            style = Stroke(width = if (selected) 2.5.dp.toPx() else 1.5.dp.toPx()),
        )
        drawCenteredLabel(style.textMeasurer, "#${mask.id}", tl, sz, Color.White)
        if (selected) {
            drawCircle(
                color = Color.White,
                radius = max(5.dp.toPx(), min(sz.width, sz.height) * 0.14f),
                center = Offset(tl.x + sz.width, tl.y + sz.height),
            )
            drawCircle(
                color = style.crimson,
                radius = 3.5.dp.toPx(),
                center = Offset(tl.x + sz.width, tl.y + sz.height),
            )
        }
    }
}

private fun DrawScope.drawCenteredLabel(
    textMeasurer: TextMeasurer,
    text: String,
    topLeft: Offset,
    boxSize: Size,
    color: Color,
) {
    val fontSizeSp = (boxSize.height * 0.48f / density).coerceIn(9f, 16f).sp
    val measured =
        textMeasurer.measure(
            text = text,
            style = TextStyle(fontFamily = TabularMono, fontWeight = FontWeight.Medium, fontSize = fontSizeSp),
        )
    val tx = topLeft.x + (boxSize.width - measured.size.width) / 2f
    val ty = topLeft.y + (boxSize.height - measured.size.height) / 2f
    drawText(
        textLayoutResult = measured,
        color = color,
        topLeft = Offset(tx.coerceAtLeast(topLeft.x), ty.coerceAtLeast(topLeft.y)),
    )
}
