package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Flashcard
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Prng
import kotlin.math.abs

/** Cosa chiede una domanda del quiz. */
enum class Ask {
    /** Dalle parole semplici al nome. */
    NAME,
    /** Dalla formula al nome. */
    NAME_OF_FORMULA,
    /** Dal nome alla formula. */
    FORMULA,
    /** Il significato di un simbolo della formula. */
    SYMBOL,
    /** Dal nome all'esempio. */
    EXAMPLE,
}

/** Una domanda a scelta multipla. [options] sono misure, tranne in [Ask.SYMBOL], dove valgono i [meanings]. */
data class Question(val metric: Metric, val ask: Ask, val options: List<Metric>, val right: Int, val symbol: String = "", val meanings: List<String> = emptyList()) {
    val size get() = if (ask == Ask.SYMBOL) meanings.size else options.size
}

object Quiz {
    const val OPTIONS = 4

    /**
     * Una domanda su [metric], con risposte sbagliate prese dalle schede già note e più vicine nel percorso. Null se le
     * schede sono troppo poche. A parità di [seed] la domanda è la stessa. [title] serve a non dare la risposta nel testo.
     */
    fun question(metric: Metric, pool: Set<Metric>, cards: Map<Metric, Flashcard>, seed: Int, title: (Metric) -> String): Question? {
        val rng = Prng(seed * 31 + metric.ordinal)
        val card = cards.getValue(metric)
        val near = (pool - metric).sortedBy { abs(it.ordinal - metric.ordinal) }
        fun others(distinct: (Metric) -> Any): List<Metric> {
            val taken = mutableSetOf(distinct(metric))
            // Tra le sei più vicine se ne prendono tre: difficili, ma non sempre le stesse.
            return near.filter { taken.add(distinct(it)) }.take(6).let { l -> shuffled(l, rng).take(OPTIONS - 1) }
        }
        val words = Regex("\\p{L}{4,}").findAll(title(metric).lowercase()).map { it.value.take(5) }.toList()
        fun gives(text: String) = text.lowercase().let { t -> words.any { it in t } }
        val asks = Ask.entries.filter { a ->
            when (a) {
                Ask.NAME -> !gives(card.simple)
                Ask.EXAMPLE -> !gives(card.example)
                Ask.SYMBOL -> card.legend.any { asks(it.first) }
                else -> true
            }
        }
        for (ask in shuffled(asks, rng)) {
            if (ask == Ask.SYMBOL) {
                val (symbol, meaning) = rng.pick(card.legend.filter { asks(it.first) })
                val wrong = shuffled((near.take(8).flatMap { cards.getValue(it).legend } + card.legend).filter { asks(it.first) && it.first != symbol && it.second != meaning }.map { it.second }.distinct(), rng).take(OPTIONS - 1)
                if (wrong.size < OPTIONS - 1) continue
                val all = shuffled(wrong + meaning, rng)
                return Question(metric, ask, emptyList(), all.indexOf(meaning), symbol, all)
            }
            val wrong = others { if (ask == Ask.NAME || ask == Ask.EXAMPLE) it else cards.getValue(it).formula }
            if (wrong.isEmpty()) continue
            val all = shuffled(wrong + metric, rng)
            return Question(metric, ask, all, all.indexOf(metric))
        }
        return null
    }

    /** Somme, insiemi e confronti valgono per ogni formula: si chiedono solo i simboli con un nome. |E| direbbe la stessa cosa di m. */
    internal fun asks(symbol: String) = !symbol.startsWith("|") && Regex("\\\\t\\{[^}]*\\}|\\\\[a-z]+").replace(symbol, "").any { it.isLetter() }

    private fun <T> shuffled(l: List<T>, rng: Prng): List<T> = l.toMutableList().also { x -> for (i in x.indices.reversed()) { val j = rng.int(i + 1); val t = x[i]; x[i] = x[j]; x[j] = t } }
}
