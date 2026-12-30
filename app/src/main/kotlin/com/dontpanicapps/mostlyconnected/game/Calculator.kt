package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Level
import java.math.BigInteger

/**
 * Una calcolatrice a quattro operazioni che lavora con frazioni esatte, perché le regole dei livelli
 * sono scritte come frazioni. [text] è ciò che si è battuto; [done] dice che è il risultato di "=".
 */
data class Calculator(val text: String = "", val done: Boolean = false) {
    /** Una frazione ridotta ai minimi termini. */
    data class Value(val p: BigInteger, val q: BigInteger) {
        val whole get() = q == BigInteger.ONE
        fun toDouble() = p.toBigDecimal().divide(q.toBigDecimal(), java.math.MathContext.DECIMAL64).toDouble()
    }

    /** Il valore di ciò che c'è scritto finora; null se manca qualcosa o si divide per zero. */
    val value: Value?
        get() = text.trimEnd { it in OPERATORS || it == OPEN }.takeIf { it.isNotEmpty() }?.let { runCatching { Reader(it).all() }.getOrNull() }

    /** Si sta dividendo per zero. */
    val byZero: Boolean get() = runCatching { Reader(text.trimEnd { it in OPERATORS || it == OPEN }).all() }.exceptionOrNull() is ArithmeticException

    fun press(key: Char): Calculator = when (key) {
        CLEAR -> Calculator()
        BACK -> Calculator(if (done) "" else text.dropLast(1))
        EQUALS -> value?.let { Calculator(if (it.whole) minus(it.p) else minus(it.p) + DIVIDE + it.q, done = true) } ?: this
        in OPERATORS -> when {
            // Il meno può iniziare un numero negativo; gli altri segni vogliono qualcosa prima.
            text.isEmpty() || text.last() == OPEN -> if (key == MINUS) copy(text = text + key, done = false) else this
            text.last() in OPERATORS -> if (text.length == 1 || text[text.length - 2] == OPEN) this else Calculator(text.dropLast(1) + key)
            else -> Calculator(text + key)
        }
        CLOSE -> if (text.count { it == OPEN } > text.count { it == CLOSE } && (text.last().isDigit() || text.last() == CLOSE)) Calculator(text + key) else this
        POINT -> text.takeLastWhile { it.isDigit() || it == POINT }.let { n -> if (done || n.isEmpty() || POINT in n) this else Calculator(text + key) }
        else -> append(key.toString(), joins = key.isDigit())
    }.let { if (it.text.length > LIMIT) this else it }

    /** Inserisce un numero già pronto, come i nodi o gli archi della rete. */
    fun insert(number: Int): Calculator = append("$number", joins = false).let { if (it.text.length > LIMIT) this else it }

    /** Dopo un numero o una parentesi chiusa si sottintende il per, come si fa scrivendo. */
    private fun append(piece: String, joins: Boolean): Calculator {
        if (done && joins) return Calculator(piece)
        val last = text.lastOrNull()
        val times = last != null && (last == CLOSE || (!joins && (last.isDigit() || last == POINT)))
        return Calculator(text + (if (times) "$TIMES" else "") + piece)
    }

    private fun minus(p: BigInteger) = if (p.signum() < 0) "$MINUS${p.negate()}" else "$p"

    /** Precedenze solite: prima per e diviso, poi più e meno. Le parentesi aperte si chiudono da sole. */
    private class Reader(val s: String) {
        var at = 0
        fun all() = sum().also { require(at == s.length) }
        private fun sum(): Value {
            var x = product()
            while (at < s.length && (s[at] == PLUS || s[at] == MINUS)) x = if (s[at++] == PLUS) add(x, product()) else add(x, product().let { Value(it.p.negate(), it.q) })
            return x
        }
        private fun product(): Value {
            var x = atom()
            while (at < s.length && (s[at] == TIMES || s[at] == DIVIDE)) x = if (s[at++] == TIMES) atom().let { of(x.p * it.p, x.q * it.q) } else atom().let { of(x.p * it.q, x.q * it.p) }
            return x
        }
        private fun atom(): Value {
            require(at < s.length)
            if (s[at] == MINUS) { at++; return atom().let { Value(it.p.negate(), it.q) } }
            if (s[at] == OPEN) { at++; return sum().also { if (at < s.length) require(s[at++] == CLOSE) } }
            val start = at
            while (at < s.length && (s[at].isDigit() || s[at] == POINT)) at++
            val n = s.substring(start, at)
            require(n.isNotEmpty())
            val decimals = n.substringAfter(POINT, "").length
            return of(BigInteger(n.filter { it.isDigit() }), BigInteger.TEN.pow(decimals))
        }
        private fun add(a: Value, b: Value) = of(a.p * b.q + b.p * a.q, a.q * b.q)
        private fun of(p: BigInteger, q: BigInteger): Value {
            if (q.signum() == 0) throw ArithmeticException("Divisione per zero")
            val d = p.gcd(q).let { if (q.signum() < 0) it.negate() else it }
            return Value(p / d, q / d)
        }
    }

    companion object {
        const val PLUS = '+'
        const val MINUS = '−'
        const val TIMES = '×'
        const val DIVIDE = '÷'
        const val OPEN = '('
        const val CLOSE = ')'
        const val POINT = '.'
        const val EQUALS = '='
        const val BACK = '⌫'
        const val CLEAR = 'C'
        private const val OPERATORS = "$PLUS$MINUS$TIMES$DIVIDE"
        private const val LIMIT = 40

        /** Le regole che chiedono un conto, non solo di contare. I logaritmi restano fuori: qui non ci sono. */
        fun helps(t: ConstraintType): Boolean = t.isThreshold || t in setOf(
            ConstraintType.AVERAGE_DEGREE, ConstraintType.DENSITY, ConstraintType.EXPECTED_EDGES, ConstraintType.DEGREE_SHARE, ConstraintType.CLUSTERING,
            ConstraintType.CLOSENESS_MAX, ConstraintType.CLOSENESS_MIN, ConstraintType.CLOSENESS_ONE, ConstraintType.HARMONIC_MAX, ConstraintType.KATZ, ConstraintType.KATZ_MAX,
            ConstraintType.RECIPROCITY, ConstraintType.SAME_TYPE, ConstraintType.HOMOPHILIC, ConstraintType.HETEROPHILIC, ConstraintType.OVERLAP, ConstraintType.TRANSITIVITY,
            ConstraintType.JACCARD, ConstraintType.JACCARD_MAX, ConstraintType.PREDICT_JACCARD, ConstraintType.PREFERENTIAL, ConstraintType.PREFERENTIAL_MAX, ConstraintType.PREDICT_PREFERENTIAL,
            ConstraintType.AVERAGE_DISTANCE, ConstraintType.AVERAGE_DISTANCE_MAX, ConstraintType.AVERAGE_CLUSTERING_MIN, ConstraintType.ATTACHMENT,
            ConstraintType.GROUP_DENSITY, ConstraintType.GROUP_CONDUCTANCE, ConstraintType.MODULARITY, ConstraintType.CASCADE, ConstraintType.RESIST,
            ConstraintType.OPINION_SPREAD, ConstraintType.OPINION_OF, ConstraintType.MATCH,
            ConstraintType.FALLEN, ConstraintType.FALL_MAX, ConstraintType.FALL_MIN, ConstraintType.FEED_SPREAD,
        )

        fun helps(l: Level) = l.constraints.any { helps(it.type) }
    }
}
