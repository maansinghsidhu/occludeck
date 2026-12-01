package io.appfactory.occludeck.domain.vision

import io.appfactory.occludeck.domain.model.CardType
import io.appfactory.occludeck.domain.model.Rating
import io.appfactory.occludeck.domain.text.ClozeEngine
import kotlin.math.min

data class DraftCard(val type: CardType, val front: String, val back: String, val duplicateOf: String? = null) {
    val isDuplicate: Boolean get() = duplicateOf != null
}

object DuplicateDetector {
    private val stop = setOf("the", "a", "an", "of", "is", "are", "what", "to", "in", "and", "for", "define", "does")

    fun tokens(text: String): Set<String> = ClozeEngine.flatten(text)
        .lowercase()
        .split(Regex("[^a-z0-9]+"))
        .filter { it.isNotBlank() && it !in stop }
        .toSet()

    fun similarity(a: String, b: String): Double {
        val ta = tokens(a)
        val tb = tokens(b)
        if (ta.isEmpty() || tb.isEmpty()) return 0.0
        return ta.intersect(tb).size.toDouble() / ta.union(tb).size
    }

    /** Flags drafts that are near-duplicates of [existing] fronts or of an earlier draft in the batch. */
    fun markDuplicates(drafts: List<DraftCard>, existing: List<String>, threshold: Double = 0.75): List<DraftCard> {
        val seen = existing.toMutableList()
        return drafts.map { draft ->
            val dup = seen.firstOrNull { similarity(it, draft.front) >= threshold }
            if (dup == null) seen += draft.front
            draft.copy(duplicateOf = dup)
        }
    }
}

/** Offline "Snap-Notes-to-Atomic-Cards": turns raw notes into concise Q&A and cloze cards. */
object AtomicCardGenerator {
    private val bullet = Regex("""^\s*(?:[-*•–]|\d+[.)])\s+""")
    private val definition = Regex("""^(.{2,60}?)\s*(?::|—|–|\s-\s|=)\s+(.{3,})$""")
    private val isPattern = Regex("""^(.{2,60}?)\s+(is|are|means|refers to)\s+(.{3,})$""", RegexOption.IGNORE_CASE)
    private val verbPattern =
        Regex(
            """^(.{2,60}?)\s+(causes|produces|consists of|contains|carries|stores)\s+(.{3,})$""",
            RegexOption.IGNORE_CASE,
        )
    private val boldTerm = Regex("""\*\*(.+?)\*\*""")
    private val numberTerm = Regex("""\b(1[0-9]{3}|20[0-9]{2}|\d+(?:\.\d+)?\s?(?:%|mg|kg|cm|mm|ml|km|Hz|V|A|Ω)?)\b""")
    private val capsTerm = Regex("""\b[A-Z][A-Z0-9]{1,}\b""")
    private val properTerm = Regex("""(?<=[a-z,;]\s)[A-Z][a-z]{3,}""")

    fun generate(raw: String, maxBack: Int = 200): List<DraftCard> {
        val out = mutableListOf<DraftCard>()
        for (line in raw.replace("\r", "").lines()) {
            val cleaned = line.replace(bullet, "").trim()
            if (cleaned.length < 6) continue
            for (sentence in cleaned.split(Regex("(?<=[.!?])\\s+(?=[A-Z0-9])"))) {
                toCard(sentence.trim().trimEnd('.'), maxBack)?.let { out += it }
            }
        }
        return out
    }

    private fun toCard(sentence: String, maxBack: Int): DraftCard? {
        if (sentence.split(' ').size < 3 && !definition.matches(sentence)) return null
        val plain = sentence.replace("**", "")
        return matchQaCard(plain, maxBack) ?: buildClozeCard(sentence, plain, maxBack)
    }

    private fun matchQaCard(plain: String, maxBack: Int): DraftCard? {
        val defMatch = definition.matchEntire(plain)
        val isMatch = isPattern.matchEntire(plain)
        val verbMatch = verbPattern.matchEntire(plain)
        return when {
            defMatch != null ->
                DraftCard(
                    CardType.BASIC,
                    "Define: ${defMatch.groupValues[1].trim()}",
                    concise(defMatch.groupValues[2], maxBack),
                )
            isMatch != null -> {
                val term = isMatch.groupValues[1].trim()
                val front =
                    when (isMatch.groupValues[2].lowercase()) {
                        "are" -> "What are $term?"
                        "means" -> "What does $term mean?"
                        "refers to" -> "What does $term refer to?"
                        else -> "What is $term?"
                    }
                DraftCard(CardType.BASIC, front, concise(isMatch.groupValues[3], maxBack))
            }
            verbMatch != null -> {
                val verb = verbMatch.groupValues[2].lowercase()
                DraftCard(
                    CardType.BASIC,
                    "What does ${verbMatch.groupValues[1].trim()} $verb?",
                    concise(verbMatch.groupValues[3], maxBack),
                )
            }
            else -> null
        }
    }

    private fun buildClozeCard(sentence: String, plain: String, maxBack: Int): DraftCard? {
        val key =
            boldTerm.find(sentence)?.groupValues?.get(1)
                ?: numberTerm.find(plain)?.value
                ?: capsTerm.find(plain)?.value
                ?: properTerm.find(plain)?.value
                ?: plain.split(' ').map { it.trim(',', ';', ':') }.filter { it.length >= 8 }.maxByOrNull { it.length }
        val cloze = if (key.isNullOrBlank()) plain else plain.replaceFirst(key, "{{c1::$key}}")
        return if (cloze == plain) null else DraftCard(CardType.CLOZE, concise(cloze, maxBack + 40), "")
    }

    private fun concise(text: String, max: Int): String {
        val t = text.trim().trimEnd('.')
        if (t.length <= max) return t
        val firstSentence = t.split(Regex("(?<=[.;])\\s+")).first()
        return if (firstSentence.length in 8..max) firstSentence else t.take(min(max, t.length)).trimEnd() + "…"
    }
}

/** Hands-free voice recall: grades a spoken answer against the card's expected answer. */
object VoiceGrader {
    private val stop = setOf("the", "a", "an", "of", "is", "are", "and", "to", "in", "it", "its", "that", "this", "was")

    fun parseCommand(spoken: String): Rating? {
        val t = spoken.lowercase().replace(Regex("[^a-z ]"), " ").trim().replace(Regex("\\s+"), " ")
        return when (t.removePrefix("grade ").removePrefix("rate ").removePrefix("mark ")) {
            "again", "forgot", "i forgot", "repeat" -> Rating.AGAIN
            "hard" -> Rating.HARD
            "good" -> Rating.GOOD
            "easy" -> Rating.EASY
            else -> null
        }
    }

    fun grade(expected: String, spoken: String): Rating {
        val cmd = parseCommand(spoken)
        val exp = keyTokens(expected)
        val said = keyTokens(spoken)
        return when {
            cmd != null -> cmd
            said.isEmpty() || exp.isEmpty() -> Rating.AGAIN
            else -> {
                val hits = exp.count { e -> said.any { s -> matches(e, s) } }
                val coverage = hits.toDouble() / exp.size
                val extra = said.size - hits
                when {
                    coverage >= 0.97 && extra <= 1 -> Rating.EASY
                    coverage >= 0.8 -> Rating.GOOD
                    coverage >= 0.45 -> Rating.HARD
                    else -> Rating.AGAIN
                }
            }
        }
    }

    fun keyTokens(text: String): List<String> = ClozeEngine.flatten(text)
        .lowercase()
        .replace(Regex("[^a-z0-9 ]"), " ")
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() && it !in stop }

    private fun matches(a: String, b: String): Boolean = when {
        a == b -> true
        a.length < 5 || b.length < 5 -> false
        else -> levenshtein(a, b) <= 1
    }

    private fun levenshtein(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            prev = cur
        }
        return prev[b.length]
    }
}
