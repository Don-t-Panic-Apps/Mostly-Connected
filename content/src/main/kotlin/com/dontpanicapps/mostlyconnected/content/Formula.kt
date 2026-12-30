package com.dontpanicapps.mostlyconnected.content

/**
 * Formule delle schede, in un sottoinsieme di LaTeX: `\\frac{a}{b}`, `\\sum_{sotto}^{sopra}`, `x_{i}`, `x^{2}` e
 * `\\t{testo}` per le parole. Gli altri simboli si scrivono direttamente.
 */
sealed interface Formula {
    /** [italic] per le variabili di una lettera, come si usa in matematica. */
    data class Text(val text: String, val italic: Boolean) : Formula
    data class Fraction(val top: Line, val bottom: Line) : Formula
    data class Sum(val below: Line?, val above: Line?) : Formula
    data class Script(val base: Formula, val below: Line?, val above: Line?) : Formula
    data class Line(val parts: List<Formula>) : Formula

    companion object {
        fun parse(source: String): Line = Parser(source).run { line().also { require(at == source.length) { "Formula non chiusa: $source" } } }
    }

    private class Parser(val s: String) {
        var at = 0

        fun line(): Line {
            val out = mutableListOf<Formula>()
            while (at < s.length && s[at] != '}') out += scripts(atom())
            return Line(out)
        }

        private fun group(): Line {
            require(at < s.length && s[at] == '{') { "Manca una graffa in: $s" }
            at++
            val inside = line()
            require(at < s.length && s[at] == '}') { "Graffa non chiusa in: $s" }
            at++
            return inside
        }

        private fun atom(): Formula = when {
            s.startsWith("\\frac", at) -> { at += 5; Fraction(group(), group()) }
            s.startsWith("\\sum", at) -> { at += 4; Sum(null, null) }
            s.startsWith("\\t{", at) -> {
                val end = s.indexOf('}', at)
                Text(s.substring(at + 3, end), italic = false).also { at = end + 1 }
            }
            // Le graffe di un insieme si scrivono \\{ e \\}: quelle semplici raggruppano.
            s.startsWith("\\{", at) || s.startsWith("\\}", at) -> Text(s[at + 1].toString(), italic = false).also { at += 2 }
            s[at] == '{' -> error("Graffa senza barra in: $s")
            else -> s[at++].let { Text(it.toString(), it.isLetter()) }
        }

        private fun scripts(base: Formula): Formula {
            var below: Line? = null
            var above: Line? = null
            while (at < s.length && (s[at] == '_' || s[at] == '^')) if (s[at++] == '_') below = group() else above = group()
            return when {
                base is Sum -> Sum(below, above)
                below == null && above == null -> base
                else -> Script(base, below, above)
            }
        }
    }
}
