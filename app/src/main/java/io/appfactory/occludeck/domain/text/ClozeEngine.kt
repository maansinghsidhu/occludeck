package io.appfactory.occludeck.domain.text

/** Anki-compatible cloze deletion helper: `{{c1::answer::hint}}`. */
object ClozeEngine {
    private val pattern = Regex("""\{\{c(\d+)::(.*?)(?:::(.*?))?\}\}""", RegexOption.DOT_MATCHES_ALL)

    fun indices(text: String): List<Int> =
        pattern.findAll(text).mapNotNull { it.groupValues[1].toClozeIndexOrNull() }.distinct().sorted().toList()

    fun hasCloze(text: String): Boolean = pattern.findAll(text).any { it.groupValues[1].toClozeIndexOrNull() != null }

    /**
     * Renders [text] for cloze [active].
     * - hidden: active deletions become `[…]` (or `[hint]`), others show their answer.
     * - revealed: active deletions show `==answer==` so the UI paints the crimson study highlight.
     */
    fun render(text: String, active: Int, revealed: Boolean): String = pattern.replace(text) { m ->
        val index = m.groupValues[1].toClozeIndexOrNull()
        val answer = m.groupValues[2]
        val hint = m.groupValues[3]
        when {
            index == null -> m.value
            index != active -> answer
            revealed -> "==$answer=="
            hint.isNotEmpty() -> "==[$hint]=="
            else -> "==[…]=="
        }
    }

    /** Answers of every cloze, flattened to plain text with deletions unwrapped. */
    fun flatten(text: String): String = pattern.replace(text) { it.groupValues[2] }

    fun answersFor(text: String, active: Int): List<String> = pattern.findAll(text)
        .filter { it.groupValues[1].toClozeIndexOrNull() == active }
        .map { it.groupValues[2] }
        .toList()

    private fun String.toClozeIndexOrNull(): Int? = toIntOrNull()?.takeIf { it in 1..MAX_CLOZE_INDEX }

    private const val MAX_CLOZE_INDEX = 999
}

/** Minimal HTML <-> plain text helpers used by the Anki importer / exporter. */
object HtmlText {
    private val imgSrc = Regex("""<img[^>]*?src\s*=\s*["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val tag = Regex("<[^>]+>")
    private val br = Regex("<br\\s*/?>|</div>|</p>", RegexOption.IGNORE_CASE)

    fun escape(text: String): String = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    fun plainToHtml(text: String): String = escape(text).replace("\n", "<br>")

    fun firstImage(html: String): String? = imgSrc.find(html)?.groupValues?.get(1)

    fun strip(html: String): String {
        val withBreaks = br.replace(html, "\n")
        val noImg = imgSrc.replace(withBreaks, "")
        val noTags = tag.replace(noImg, "")
        return noTags
            .replace("&nbsp;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&amp;", "&")
            .lines()
            .joinToString("\n") { it.trimEnd() }
            .trim()
    }
}
