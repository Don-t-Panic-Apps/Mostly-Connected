package com.dontpanicapps.mostlyconnected.engine

/**
 * Generatore pseudocasuale con seme (mulberry32). Solo aritmetica intera: stesso seme, stessa
 * sequenza su ogni dispositivo.
 */
class Prng(seed: Int) {
    private var s = seed

    fun next(): Double {
        s += 0x6D2B79F5
        var t = (s xor (s ushr 15)) * (1 or s)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL) / 4294967296.0
    }

    fun int(bound: Int) = (next() * bound).toInt()
    fun chance(p: Double) = next() < p
    fun <T> pick(list: List<T>) = list[int(list.size)]
}

data class Solution(val edges: List<Edge>, val iterations: Int)

/**
 * Ricottura simulata sugli archi ammessi. È limitata in iterazioni e non in tempo, così il
 * risultato non dipende dalla velocità del dispositivo. Serve a generatore, aiuti e test.
 */
object Solver {
    private const val TEMPERATURE = 0.35

    /**
     * @param violate indice di un vincolo da violare rispettando gli altri: se non si trova nulla,
     * quel vincolo è probabilmente ridondante.
     * @param start grafo di partenza, per cercare una soluzione vicina a quella del giocatore.
     */
    fun solve(level: Level, rng: Prng, iterations: Int = 4000, violate: Int = -1, start: List<Edge>? = null): Solution? {
        val allowed = level.shape.allowedEdges
        val g = Graph(level.shape, start.orEmpty())
        if (start == null) {
            val p = 0.65 * level.shape.n / allowed.size * (if (level.shape.directed) 1.4 else 1.0)
            for (e in allowed) if (rng.next() < p) g.flip(e)
        }
        var cost = cost(g, level, violate)
        for (i in 0 until iterations) {
            if (cost < Checker.EPS) return Solution(g.edges(), i)
            val moves = Array(1 + rng.int(3)) { rng.pick(allowed) }
            for (e in moves) g.flip(e)
            val next = cost(g, level, violate)
            if (next <= cost || rng.next() < StrictMath.exp((cost - next) / TEMPERATURE)) cost = next
            else for (e in moves) g.flip(e)
        }
        return if (cost < Checker.EPS) Solution(g.edges(), iterations) else null
    }

    private fun cost(g: Graph, level: Level, violate: Int): Double {
        var s = maxOf(0, g.edgeCount - level.maxEdges).toDouble()
        level.constraints.forEachIndexed { i, c ->
            val d = Checker.violation(g, c)
            if (i == violate) {
                if (d < Checker.EPS) s += 1
            } else if (d >= Checker.EPS) {
                s += 1 + 0.3 * minOf(3.0, d)
            }
        }
        return s
    }

    /** Stima della difficoltà: logaritmo delle iterazioni mediane, corretto per tavola, budget e metriche. */
    fun difficulty(level: Level, samples: Int = 5): Double {
        val runs = (1..samples).map { solve(level, Prng(it * 7919), 6000)?.iterations ?: 9000 }.sorted()
        val slack = level.maxEdges - level.solution.size
        return StrictMath.log(1.0 + runs[samples / 2]) +
            0.25 * (level.shape.n - 5) + 0.3 * level.metrics.size - 0.2 * slack.coerceIn(0, 3)
    }
}
