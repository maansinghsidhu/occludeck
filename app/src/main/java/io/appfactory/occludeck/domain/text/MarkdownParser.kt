package io.appfactory.occludeck.domain.text

/** One styled run of inline text. */
data class RichSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val code: Boolean = false,
    val highlight: Boolean = false,
    val math: Boolean = false,
)

enum class LineKind { PARAGRAPH, HEADING, BULLET, RULE }

data class RichLine(val kind: LineKind, val spans: List<RichSpan>) {
    val plainText: String get() = spans.joinToString("") { it.text }
}

/**
 * Tiny dependency-free Markdown subset: `# headings`, `- bullets`, `**bold**`, `*italic*`,
 * `` `code` ``, `==highlight==` and `$inline$` / `$$display$$` LaTeX (rendered with [LatexToUnicode]).
 */
object MarkdownParser {
    fun parse(markdown: String): List<RichLine> = markdown.replace("\r\n", "\n").split('\n').map { parseLine(it) }

    fun toPlainText(markdown: String): String = parse(markdown).joinToString("\n") { it.plainText }

    private fun parseLine(raw: String): RichLine {
        val trimmed = raw.trimStart()
        return when {
            trimmed.startsWith("---") && trimmed.all { it == '-' } -> RichLine(LineKind.RULE, emptyList())
            trimmed.startsWith("# ") || trimmed.startsWith("## ") || trimmed.startsWith("### ") ->
                RichLine(LineKind.HEADING, parseInline(trimmed.trimStart('#').trim(), bold = true))
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") ->
                RichLine(LineKind.BULLET, parseInline(trimmed.drop(2)))
            else -> RichLine(LineKind.PARAGRAPH, parseInline(raw))
        }
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod")
    fun parseInline(text: String, bold: Boolean = false): List<RichSpan> {
        val spans = mutableListOf<RichSpan>()
        val buf = StringBuilder()
        var isBold = bold
        var isItalic = false
        var isHighlight = false
        var i = 0

        fun flush() {
            if (buf.isNotEmpty()) {
                spans += RichSpan(buf.toString(), bold = isBold, italic = isItalic, highlight = isHighlight)
                buf.clear()
            }
        }

        while (i < text.length) {
            val c = text[i]
            when {
                c == '\\' && i + 1 < text.length && text[i + 1] in "*$`=\\_" -> {
                    buf.append(text[i + 1])
                    i += 2
                }
                text.startsWith("**", i) -> {
                    flush()
                    isBold = !isBold
                    i += 2
                }
                text.startsWith("==", i) -> {
                    flush()
                    isHighlight = !isHighlight
                    i += 2
                }
                c == '*' -> {
                    flush()
                    isItalic = !isItalic
                    i++
                }
                c == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end > i) {
                        flush()
                        spans += RichSpan(text.substring(i + 1, end), code = true, bold = isBold)
                        i = end + 1
                    } else {
                        buf.append(c)
                        i++
                    }
                }
                c == '$' -> {
                    val display = text.startsWith("$$", i)
                    val open = if (display) 2 else 1
                    val closer = if (display) "$$" else "$"
                    val end = text.indexOf(closer, i + open)
                    if (end > i + open) {
                        flush()
                        val body = text.substring(i + open, end)
                        spans += RichSpan(LatexToUnicode.convert(body), math = true, italic = false, bold = isBold)
                        i = end + closer.length
                    } else {
                        buf.append(c)
                        i++
                    }
                }
                else -> {
                    buf.append(c)
                    i++
                }
            }
        }
        flush()
        return spans
    }
}
