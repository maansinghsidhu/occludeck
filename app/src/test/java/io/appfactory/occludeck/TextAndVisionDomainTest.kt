package io.appfactory.occludeck

import io.appfactory.occludeck.domain.model.Card
import io.appfactory.occludeck.domain.model.CardState
import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.OcclusionMask
import io.appfactory.occludeck.domain.model.OcrWord
import io.appfactory.occludeck.domain.model.Rating
import io.appfactory.occludeck.domain.text.CardFaces
import io.appfactory.occludeck.domain.text.ClozeEngine
import io.appfactory.occludeck.domain.text.LatexToUnicode
import io.appfactory.occludeck.domain.text.LineKind
import io.appfactory.occludeck.domain.text.MarkdownParser
import io.appfactory.occludeck.domain.vision.AtomicCardGenerator
import io.appfactory.occludeck.domain.vision.DraftCard
import io.appfactory.occludeck.domain.vision.DuplicateDetector
import io.appfactory.occludeck.domain.vision.LabelMerger
import io.appfactory.occludeck.domain.vision.TextRegionDetector
import io.appfactory.occludeck.domain.vision.VoiceGrader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextAndVisionDomainTest {
    @Test
    fun clozeEngine_andCardFaces_handleIndicesRenderFlattenAndSpokenText() {
        val text = "The {{c1::Ebbinghaus::psychologist}} curve uses {{c2::S}} and {{c1::retention}}."
        assertTrue(ClozeEngine.hasCloze(text))
        assertFalse(ClozeEngine.hasCloze("Plain front"))
        assertEquals(listOf(1, 2), ClozeEngine.indices(text))
        assertEquals(listOf("Ebbinghaus", "retention"), ClozeEngine.answersFor(text, 1))
        assertEquals(
            "The ==[psychologist]== curve uses S and ==[…]==.",
            ClozeEngine.render(text, active = 1, revealed = false),
        )
        assertEquals(
            "The ==Ebbinghaus== curve uses S and ==retention==.",
            ClozeEngine.render(text, active = 1, revealed = true),
        )
        assertEquals("The Ebbinghaus curve uses S and retention.", ClozeEngine.flatten(text))

        val occCard =
            Card(
                id = 1L,
                deckId = 1L,
                type = CardType.OCCLUSION,
                front = "",
                back = "",
                imagePath = null,
                masks = listOf(OcclusionMask(1, 0.1f, 0.1f, 0.2f, 0.1f, "Aorta")),
                activeMask = 1,
                hideAll = false,
                clozeIndex = 0,
                groupId = "occ",
                state = CardState.NEW,
                due = 0L,
                stability = 0.0,
                difficulty = 0.0,
                reps = 0,
                lapses = 0,
                lastReview = null,
            )
        assertEquals("What is hidden under the mask?", CardFaces.question(occCard))
        assertEquals("==Aorta==", CardFaces.answer(occCard))
        assertEquals("Aorta", CardFaces.expected(occCard))
        assertEquals("Name the highlighted label, number 1.", CardFaces.spokenQuestion(occCard))
    }

    @Test
    fun markdownParser_andLatexToUnicode_convertSpansAndFormulas() {
        assertEquals("α ≤ β ⇒ ∞", LatexToUnicode.convert("\\alpha \\leq \\beta \\implies \\infty"))
        assertEquals("(a+b)⁄2", LatexToUnicode.convert("\\frac{a+b}{2}"))
        assertEquals("√(16) + x² + H₂O", LatexToUnicode.convert("\\sqrt{16} + x^2 + H_2O"))

        val md = "# Heading\n- **Bold** *italic* `code` ==hit==\n---\n\$E=mc^2\$"
        val lines = MarkdownParser.parse(md)
        assertEquals(4, lines.size)
        assertEquals(LineKind.HEADING, lines[0].kind)
        assertTrue(lines[0].spans.first().bold)
        assertEquals(LineKind.BULLET, lines[1].kind)
        assertTrue(lines[1].spans.any { it.bold && it.text == "Bold" })
        assertTrue(lines[1].spans.any { it.italic && it.text == "italic" })
        assertTrue(lines[1].spans.any { it.code && it.text == "code" })
        assertTrue(lines[1].spans.any { it.highlight && it.text == "hit" })
        assertEquals(LineKind.RULE, lines[2].kind)
        assertEquals(LineKind.PARAGRAPH, lines[3].kind)
        assertTrue(lines[3].spans.single().math)
        assertEquals("E=mc²", lines[3].plainText)
        assertTrue(MarkdownParser.toPlainText(md).contains("Heading"))
    }

    @Test
    fun labelMerger_mergesSameLineWordsFiltersLowConfidenceAndDedupsByIou() {
        val words =
            listOf(
                OcrWord("Right", left = 0.10f, top = 0.20f, width = 0.08f, height = 0.04f, confidence = 0.9f),
                OcrWord("atrium", left = 0.19f, top = 0.20f, width = 0.09f, height = 0.04f, confidence = 0.8f),
                OcrWord("noise", left = 0.50f, top = 0.50f, width = 0.08f, height = 0.04f, confidence = 0.2f),
                OcrWord("Aorta", left = 0.70f, top = 0.60f, width = 0.10f, height = 0.04f, confidence = 0.95f),
            )

        val merged = LabelMerger.mergeWords(words)
        assertEquals(2, merged.size)
        assertEquals("Right atrium", merged[0].text)
        assertEquals(0.8f, merged[0].confidence, 1e-4f)
        assertEquals("Aorta", merged[1].text)

        val overlapping =
            listOf(
                OcrWord("Aorta", left = 0.20f, top = 0.20f, width = 0.12f, height = 0.05f, confidence = 0.9f),
                OcrWord("AortaDup", left = 0.21f, top = 0.20f, width = 0.12f, height = 0.05f, confidence = 0.9f),
                OcrWord("Valve", left = 0.60f, top = 0.50f, width = 0.12f, height = 0.05f, confidence = 0.9f),
            )
        assertEquals(1f, LabelMerger.iou(overlapping[0], overlapping[0]), 1e-4f)
        assertEquals(0f, LabelMerger.iou(overlapping[0], overlapping[2]), 1e-4f)

        val masks = LabelMerger.toMasks(overlapping, merge = false)
        assertEquals(2, masks.size)
        assertEquals(listOf("Aorta", "Valve"), masks.map { it.label })
    }

    @Test
    fun textRegionDetector_findsSyntheticTextBandsAndRejectsInvalidInput() {
        assertTrue(TextRegionDetector.detect(IntArray(0), 0, 0).isEmpty())
        assertTrue(TextRegionDetector.detect(IntArray(10), 20, 20).isEmpty())

        val width = 200
        val height = 120
        val luma = IntArray(width * height) { 255 }
        for (y in 20 until 32) {
            for (x in 20 until 70) luma[y * width + x] = 20
        }
        for (y in 70 until 82) {
            for (x in 40 until 100) luma[y * width + x] = 20
        }

        val detected = TextRegionDetector.detect(luma, width, height)
        assertEquals(2, detected.size)
        assertTrue(detected.all { it.width in 0.2f..0.4f && it.height in 0.08f..0.15f })
    }

    @Test
    fun atomicCardGenerator_handlesDefinitionIsVerbAndClozeFallback() {
        val raw =
            """
            - FSRS-5: Predicts recall probability using stability.
            - Mitochondria are organelles that generate ATP.
            - Insulin causes cellular glucose uptake.
            - Action potential depolarization uses **sodium** channels.
            - short
            """.trimIndent()

        val cards = AtomicCardGenerator.generate(raw)
        assertEquals(4, cards.size)

        assertEquals(CardType.BASIC, cards[0].type)
        assertEquals("Define: FSRS-5", cards[0].front)
        assertEquals("Predicts recall probability using stability", cards[0].back)

        assertEquals(CardType.BASIC, cards[1].type)
        assertEquals("What are Mitochondria?", cards[1].front)
        assertEquals("organelles that generate ATP", cards[1].back)

        assertEquals(CardType.BASIC, cards[2].type)
        assertEquals("What does Insulin causes?", cards[2].front)

        assertEquals(CardType.CLOZE, cards[3].type)
        assertTrue(cards[3].front.contains("{{c1::sodium}}"))
    }

    @Test
    fun duplicateDetector_flagsNearDuplicatesFromExistingAndPriorDrafts() {
        val existing = listOf("Define: FSRS-5 scheduler")
        val drafts =
            listOf(
                DraftCard(CardType.BASIC, "What is FSRS-5 scheduler?", "Algo"),
                DraftCard(CardType.BASIC, "What is mitral valve?", "Heart valve"),
                DraftCard(CardType.BASIC, "Define: mitral valve", "Left AV valve"),
            )

        val marked = DuplicateDetector.markDuplicates(drafts, existing, threshold = 0.7)
        assertTrue(marked[0].isDuplicate)
        assertEquals("Define: FSRS-5 scheduler", marked[0].duplicateOf)
        assertFalse(marked[1].isDuplicate)
        assertNull(marked[1].duplicateOf)
        assertTrue(marked[2].isDuplicate)
        assertEquals("What is mitral valve?", marked[2].duplicateOf)
    }

    @Test
    fun voiceGrader_parsesCommandsAndGradesFuzzyRecall() {
        assertEquals(Rating.AGAIN, VoiceGrader.parseCommand("I forgot"))
        assertEquals(Rating.HARD, VoiceGrader.parseCommand("rate hard"))
        assertEquals(Rating.GOOD, VoiceGrader.parseCommand("grade good"))
        assertEquals(Rating.EASY, VoiceGrader.parseCommand("mark easy"))
        assertNull(VoiceGrader.parseCommand("superior vena cava"))

        assertEquals(Rating.AGAIN, VoiceGrader.grade("Superior vena cava", "again"))
        assertEquals(Rating.AGAIN, VoiceGrader.grade("Superior vena cava", ""))
        assertEquals(Rating.EASY, VoiceGrader.grade("Superior vena cava", "superior vena cava"))
        assertEquals(Rating.EASY, VoiceGrader.grade("Superior vena cava", "superor vena cava"))
        assertEquals(Rating.AGAIN, VoiceGrader.grade("ATP", "ATB"))
        assertEquals(
            Rating.GOOD,
            VoiceGrader.grade("Right atrium and ventricle", "right atrium ventricle extra1 extra2"),
        )
        assertEquals(Rating.HARD, VoiceGrader.grade("Right atrium", "right"))
    }

    @Test
    fun clozeEngine_handlesExtremeOverflowAboveCapAndZeroIndices() {
        val invalidOnly = "{{c999999999999999999::term}} {{c1500::out}} {{c0::zero}}"
        assertFalse(ClozeEngine.hasCloze(invalidOnly))
        assertEquals(emptyList<Int>(), ClozeEngine.indices(invalidOnly))
        assertEquals(emptyList<String>(), ClozeEngine.answersFor(invalidOnly, 0))

        val mixed = "$invalidOnly {{c1::valid}} {{c999::max}}"
        assertTrue(ClozeEngine.hasCloze(mixed))
        assertEquals(listOf(1, 999), ClozeEngine.indices(mixed))
        assertEquals(listOf("valid"), ClozeEngine.answersFor(mixed, 1))
        assertEquals(listOf("max"), ClozeEngine.answersFor(mixed, 999))
        assertEquals(
            "$invalidOnly ==[…]== max",
            ClozeEngine.render(mixed, active = 1, revealed = false),
        )
        assertEquals(
            "$invalidOnly ==valid== max",
            ClozeEngine.render(mixed, active = 1, revealed = true),
        )
    }

    @Test
    fun latexToUnicode_deeplyNestedBracesCompletesWithoutStackOverflow() {
        val deepLatex = "${"{".repeat(120)}\\alpha${"}".repeat(120)}"
        val rendered = LatexToUnicode.convert(deepLatex)
        assertTrue(rendered.contains("α"))
    }

    @Test
    fun occlusionMask_clampedSanitizesNanAndInfiniteCoordinates() {
        val cases =
            listOf(
                OcclusionMask(1, Float.NaN, Float.NaN, Float.NaN, Float.NaN, "NaN"),
                OcclusionMask(
                    2,
                    Float.POSITIVE_INFINITY,
                    Float.POSITIVE_INFINITY,
                    Float.POSITIVE_INFINITY,
                    Float.POSITIVE_INFINITY,
                    "PosInf",
                ),
                OcclusionMask(
                    3,
                    Float.NEGATIVE_INFINITY,
                    Float.NEGATIVE_INFINITY,
                    Float.NEGATIVE_INFINITY,
                    Float.NEGATIVE_INFINITY,
                    "NegInf",
                ),
                OcclusionMask(4, Float.NaN, 2.5f, -3f, Float.POSITIVE_INFINITY, "Mixed"),
            )

        cases.forEach { raw ->
            val clamped = raw.clamped()
            assertTrue(clamped.left.isFinite())
            assertTrue(clamped.top.isFinite())
            assertTrue(clamped.width.isFinite())
            assertTrue(clamped.height.isFinite())
            assertTrue(clamped.width in OcclusionMask.MIN_SIZE..1f)
            assertTrue(clamped.height in OcclusionMask.MIN_SIZE..1f)
            assertTrue(clamped.left in 0f..(1f - clamped.width))
            assertTrue(clamped.top in 0f..(1f - clamped.height))
        }
    }
}
