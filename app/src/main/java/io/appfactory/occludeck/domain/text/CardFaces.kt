package io.appfactory.occludeck.domain.text

import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardType

/** Text shown on each side of a card (Markdown), shared by the study screen, widget and voice mode. */
object CardFaces {
    fun question(card: Card, defaultOcclusionPrompt: String = "What is hidden under the mask?"): String =
        when (card.type) {
            CardType.BASIC -> card.front
            CardType.CLOZE -> ClozeEngine.render(card.front, card.clozeIndex, revealed = false)
            CardType.OCCLUSION -> card.front.ifBlank { defaultOcclusionPrompt }
        }

    fun answer(card: Card, defaultLabelPrefix: String = "Label"): String = when (card.type) {
        CardType.BASIC -> card.back
        CardType.CLOZE ->
            ClozeEngine.render(card.front, card.clozeIndex, revealed = true) +
                if (card.back.isNotBlank()) "\n\n${card.back}" else ""
        CardType.OCCLUSION ->
            card.activeMaskOrNull?.label?.takeIf { it.isNotBlank() }?.let { "==$it==" }
                ?: "==$defaultLabelPrefix #${card.activeMask}=="
    }

    /** The bare expected answer used by hands-free voice grading. */
    fun expected(card: Card): String = when (card.type) {
        CardType.BASIC -> MarkdownParser.toPlainText(card.back)
        CardType.CLOZE -> ClozeEngine.answersFor(card.front, card.clozeIndex).joinToString(" ")
        CardType.OCCLUSION -> card.activeMaskOrNull?.label.orEmpty()
    }

    /** Text read aloud in voice mode. */
    fun spokenQuestion(card: Card): String = when (card.type) {
        CardType.OCCLUSION -> "Name the highlighted label, number ${card.activeMask}."
        else -> MarkdownParser.toPlainText(question(card)).replace("[…]", "blank")
    }
}
