package io.appfactory.occludeck.platform

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.appfactory.occludeck.MainActivity
import io.appfactory.occludeck.OccluDeckApplication
import io.appfactory.occludeck.R
import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.Rating
import io.appfactory.occludeck.domain.text.CardFaces
import io.appfactory.occludeck.domain.text.MarkdownParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.glance.unit.ColorProvider as GlanceColorProvider

private val FlippedCardKey = longPreferencesKey("flipped_card")
private val CardIdParam = ActionParameters.Key<Long>("card_id")
private val RatingParam = ActionParameters.Key<Int>("rating")

private val CardColor = ColorProvider(day = Color(0xFFFAF7F0), night = Color(0xFF14161A))
private val InkColor = ColorProvider(day = Color(0xFF1E3A5F), night = Color(0xFF9DB9E0))
private val TextColor = ColorProvider(day = Color(0xFF191C20), night = Color(0xFFE6E8EC))
private val CrimsonColor = ColorProvider(day = Color(0xFFC81E3A), night = Color(0xFFFF6B81))
private val OnFill = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF14161A))

/** Interactive Glance micro-review widget: flip and grade due cards straight from the home screen. */
class ReviewWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as? OccluDeckApplication)?.container
        val snapshot =
            withContext(Dispatchers.IO) {
                runCatching {
                    val card = container?.repository?.nextCard()
                    val remaining = container?.repository?.remaining() ?: 0
                    val intervals = card?.let { container.repository.previewIntervals(it) }.orEmpty()
                    val qImg = card?.let { renderImage(container, it, reveal = false) }
                    val aImg = card?.let { renderImage(container, it, reveal = true) }
                    WidgetSnapshot(card, remaining, intervals, qImg, aImg)
                }.getOrDefault(WidgetSnapshot(null, 0, emptyMap(), null, null))
            }
        provideContent {
            val prefs = currentState<Preferences>()
            val flipped = snapshot.card != null && prefs[FlippedCardKey] == snapshot.card.id
            WidgetBody(
                card = snapshot.card,
                remaining = snapshot.remaining,
                flipped = flipped,
                intervals = snapshot.intervals,
                image = if (flipped) snapshot.answerImage else snapshot.questionImage,
            )
        }
    }

    private class WidgetSnapshot(
        val card: Card?,
        val remaining: Int,
        val intervals: Map<Rating, String>,
        val questionImage: Bitmap?,
        val answerImage: Bitmap?,
    )

    private fun renderImage(container: io.appfactory.occludeck.AppContainer, card: Card, reveal: Boolean): Bitmap? {
        val base =
            if (card.type == CardType.OCCLUSION) {
                container.images.load(card.imagePath, WIDGET_IMAGE)
            } else {
                null
            }
        return base?.let {
            val opts = OcclusionRenderOptions(card.activeMask, reveal, WIDGET_IMAGE, card.hideAll)
            OcclusionRenderer.render(it, card.masks, opts)
        }
    }

    private companion object {
        const val WIDGET_IMAGE = 360
    }
}

@androidx.compose.runtime.Composable
private fun WidgetBody(card: Card?, remaining: Int, flipped: Boolean, intervals: Map<Rating, String>, image: Bitmap?) {
    val context = AppLocaleManager.wrapContext(LocalContext.current)
    Column(
        modifier = GlanceModifier.fillMaxSize().background(CardColor).cornerRadius(20.dp).padding(12.dp),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
    ) {
        WidgetHeader(context = context, remaining = remaining)
        Spacer(GlanceModifier.height(6.dp))
        if (card == null) {
            WidgetEmptyState(context = context, modifier = GlanceModifier.fillMaxWidth().defaultWeight())
        } else {
            Column(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            ) {
                if (image != null) {
                    Image(
                        provider = ImageProvider(image),
                        contentDescription = context.getString(R.string.widget_cd_diagram_card),
                        modifier = GlanceModifier.fillMaxWidth().height(110.dp),
                    )
                }
                val shown =
                    if (flipped) {
                        CardFaces.answer(card, context.getString(R.string.card_occlusion_default_label))
                    } else {
                        CardFaces.question(card, context.getString(R.string.card_occlusion_default_prompt))
                    }
                val bodyColor = if (flipped) CrimsonColor else TextColor
                Text(
                    MarkdownParser.toPlainText(shown),
                    maxLines = 4,
                    style = TextStyle(color = bodyColor, fontSize = 15.sp, textAlign = TextAlign.Center),
                )
            }
            Spacer(GlanceModifier.height(6.dp))
            WidgetActionRow(context = context, card = card, flipped = flipped, intervals = intervals)
        }
    }
}

@androidx.compose.runtime.Composable
private fun WidgetHeader(context: Context, remaining: Int) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            context.getString(R.string.app_name),
            style = TextStyle(color = InkColor, fontWeight = FontWeight.Bold, fontSize = 12.sp),
        )
        Spacer(GlanceModifier.defaultWeight())
        Text(
            context.getString(R.string.widget_due_format, remaining),
            style = TextStyle(color = CrimsonColor, fontWeight = FontWeight.Medium, fontSize = 12.sp),
        )
    }
}

@androidx.compose.runtime.Composable
private fun WidgetEmptyState(context: Context, modifier: GlanceModifier = GlanceModifier) {
    Column(
        modifier = modifier.clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
    ) {
        Text(
            context.getString(R.string.widget_all_caught_up),
            style = TextStyle(color = TextColor, fontWeight = FontWeight.Bold, fontSize = 18.sp),
        )
        Text(
            context.getString(R.string.widget_no_cards_due),
            style = TextStyle(color = InkColor, fontSize = 12.sp),
        )
    }
}

@androidx.compose.runtime.Composable
private fun WidgetActionRow(context: Context, card: Card, flipped: Boolean, intervals: Map<Rating, String>) {
    if (!flipped) {
        WidgetButton(
            context.getString(R.string.widget_btn_show_answer),
            InkColor,
            GlanceModifier.fillMaxWidth(),
            actionRunCallback<FlipAction>(actionParametersOf(CardIdParam to card.id)),
        )
    } else {
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Rating.entries.forEach { r ->
                val params = actionParametersOf(CardIdParam to card.id, RatingParam to r.value)
                WidgetButton(
                    "${context.getString(r.labelRes)}\n${intervals[r].orEmpty()}",
                    if (r == Rating.AGAIN) CrimsonColor else InkColor,
                    GlanceModifier.defaultWeight(),
                    actionRunCallback<GradeAction>(params),
                )
                if (r != Rating.EASY) Spacer(GlanceModifier.width(4.dp))
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun WidgetButton(
    label: String,
    color: GlanceColorProvider,
    modifier: GlanceModifier,
    action: androidx.glance.action.Action,
) {
    Column(
        modifier = modifier.background(color).cornerRadius(12.dp).height(48.dp).clickable(action),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
    ) {
        val style =
            TextStyle(
                color = OnFill,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            )
        Text(label, maxLines = 2, style = style)
    }
}

class FlipAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val cardId = parameters[CardIdParam] ?: return
        updateAppWidgetState(context, glanceId) { it[FlippedCardKey] = cardId }
        ReviewWidget().update(context, glanceId)
    }
}

class GradeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val cardId = parameters[CardIdParam] ?: return
        val rating = Rating.fromValue(parameters[RatingParam] ?: Rating.GOOD.value)
        val container = (context.applicationContext as? OccluDeckApplication)?.container ?: return
        container.cards.card(cardId)?.let { container.repository.review(it, rating) }
        updateAppWidgetState(context, glanceId) { it[FlippedCardKey] = -1L }
        ReviewWidget().updateAll(context)
    }
}

class ReviewWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReviewWidget()
}

/** Debounced helper that refreshes every pinned widget after data changes. */
object ReviewWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pendingJob: Job? = null

    fun request(context: Context) {
        val app = context.applicationContext
        pendingJob?.cancel()
        pendingJob =
            scope.launch {
                delay(DEBOUNCE_MS)
                runCatching { ReviewWidget().updateAll(app) }
            }
    }

    private const val DEBOUNCE_MS = 250L
}
