package io.appfactory.occludeck.domain.text

/** Offline LaTeX-subset to Unicode renderer (no WebView, no network, no fonts beyond Unicode). */
object LatexToUnicode {
    private val symbols: Map<String, String> =
        mapOf(
            "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ", "epsilon" to "ε",
            "varepsilon" to "ε", "zeta" to "ζ", "eta" to "η", "theta" to "θ", "iota" to "ι",
            "kappa" to "κ", "lambda" to "λ", "mu" to "μ", "nu" to "ν", "xi" to "ξ", "pi" to "π",
            "rho" to "ρ", "sigma" to "σ", "tau" to "τ", "upsilon" to "υ", "phi" to "φ", "varphi" to "φ",
            "chi" to "χ", "psi" to "ψ", "omega" to "ω", "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ",
            "Lambda" to "Λ", "Xi" to "Ξ", "Pi" to "Π", "Sigma" to "Σ", "Phi" to "Φ", "Psi" to "Ψ",
            "Omega" to "Ω", "times" to "×", "cdot" to "·", "div" to "÷", "pm" to "±", "mp" to "∓",
            "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥", "neq" to "≠", "ne" to "≠",
            "approx" to "≈", "equiv" to "≡", "sim" to "∼", "propto" to "∝", "infty" to "∞",
            "partial" to "∂", "nabla" to "∇", "sum" to "∑", "prod" to "∏", "int" to "∫", "oint" to "∮",
            "to" to "→", "rightarrow" to "→", "leftarrow" to "←", "leftrightarrow" to "↔",
            "Rightarrow" to "⇒", "Leftarrow" to "⇐", "Leftrightarrow" to "⇔", "implies" to "⇒",
            "iff" to "⇔", "in" to "∈", "notin" to "∉", "subset" to "⊂", "subseteq" to "⊆",
            "cup" to "∪", "cap" to "∩", "emptyset" to "∅", "forall" to "∀", "exists" to "∃",
            "neg" to "¬", "land" to "∧", "lor" to "∨", "degree" to "°", "circ" to "∘", "ldots" to "…",
            "dots" to "…", "cdots" to "⋯", "hbar" to "ℏ", "angle" to "∠", "perp" to "⊥",
            "parallel" to "∥", "langle" to "⟨", "rangle" to "⟩", "quad" to " ", "qquad" to "  ",
            "," to " ", ";" to " ", "!" to "", "{" to "{", "}" to "}", "%" to "%", "&" to "&", "_" to "_",
        )

    private val superscripts: Map<Char, Char> =
        mapOf(
            '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴', '5' to '⁵', '6' to '⁶',
            '7' to '⁷', '8' to '⁸', '9' to '⁹', '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽',
            ')' to '⁾', 'n' to 'ⁿ', 'i' to 'ⁱ',
        )

    private val subscripts: Map<Char, Char> =
        mapOf(
            '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄', '5' to '₅', '6' to '₆',
            '7' to '₇', '8' to '₈', '9' to '₉', '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍',
            ')' to '₎', 'a' to 'ₐ', 'e' to 'ₑ', 'o' to 'ₒ', 'x' to 'ₓ', 'i' to 'ᵢ', 'j' to 'ⱼ',
            'n' to 'ₙ', 'm' to 'ₘ', 'k' to 'ₖ', 't' to 'ₜ',
        )

    fun convert(latex: String): String = Parser(latex).parseSequence(untilClose = false).trim()

    private class Parser(private val s: String) {
        var i = 0

        fun parseSequence(untilClose: Boolean, depth: Int = 0): String {
            val out = StringBuilder()
            while (i < s.length) {
                val c = s[i]
                when {
                    c == '}' && untilClose -> {
                        i++
                        return out.toString()
                    }
                    c == '{' -> {
                        i++
                        if (depth < MAX_DEPTH) {
                            out.append(parseSequence(untilClose = true, depth = depth + 1))
                        }
                    }
                    c == '\\' -> out.append(parseCommand(depth))
                    c == '^' -> {
                        i++
                        out.append(script(superscripts, "^", depth))
                    }
                    c == '_' -> {
                        i++
                        out.append(script(subscripts, "_", depth))
                    }
                    else -> {
                        out.append(c)
                        i++
                    }
                }
            }
            return out.toString()
        }

        private fun readArgument(depth: Int): String {
            while (i < s.length && s[i] == ' ') i++
            if (i >= s.length) return ""
            return if (s[i] == '{') {
                i++
                if (depth < MAX_DEPTH) parseSequence(untilClose = true, depth = depth + 1) else ""
            } else if (s[i] == '\\') {
                parseCommand(depth)
            } else {
                s[i++].toString()
            }
        }

        private fun script(map: Map<Char, Char>, fallbackPrefix: String, depth: Int): String {
            val arg = readArgument(depth)
            if (arg.isEmpty()) return ""
            val mapped = arg.map { map[it] }
            return if (mapped.all { it != null }) {
                mapped.joinToString("") { it.toString() }
            } else if (arg.length == 1) {
                "$fallbackPrefix$arg"
            } else {
                "$fallbackPrefix($arg)"
            }
        }

        private fun parseCommand(depth: Int): String {
            i++ // backslash
            if (i >= s.length) return ""
            val start = i
            return if (!s[i].isLetter()) {
                i++
                symbols[s[start].toString()] ?: s[start].toString()
            } else {
                while (i < s.length && s[i].isLetter()) i++
                resolveNamedCommand(s.substring(start, i), depth)
            }
        }

        private fun resolveNamedCommand(name: String, depth: Int): String = when (name) {
            "frac", "dfrac", "tfrac" -> {
                val a = readArgument(depth)
                val b = readArgument(depth)
                "${wrap(a)}⁄${wrap(b)}"
            }
            "sqrt" -> {
                val a = readArgument(depth)
                if (a.length <= 1) "√$a" else "√($a)"
            }
            "text", "mathrm", "mathbf", "mathit", "operatorname", "mathbb", "mathcal", "boldsymbol" ->
                readArgument(depth)
            "left", "right", "big", "Big", "bigg" -> ""
            "sin", "cos", "tan", "log", "ln", "exp", "lim", "max", "min", "det", "sup", "inf" -> name
            else -> symbols[name] ?: name
        }

        private fun wrap(text: String): String =
            if (text.length <= 1 || text.all { it.isLetterOrDigit() }) text else "($text)"
    }

    private const val MAX_DEPTH = 32
}
