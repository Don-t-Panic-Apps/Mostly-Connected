package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Prng
import kotlin.math.roundToInt

/**
 * Una prova d'esame: più esercizi con un tempo unico, senza aiuti né verifiche intermedie. Si passa da uno all'altro
 * liberamente e si corregge tutto alla consegna.
 */
data class Exam(val games: List<GameState>, val at: Int = 0, val elapsed: Double = 0.0, val limit: Int, val done: Boolean = false) {
    val current get() = games[at]
    val timeLeft get() = (limit - elapsed).coerceAtLeast(0.0)

    fun with(g: GameState) = copy(games = games.mapIndexed { i, x -> if (i == at) g else x })

    /** Quanta parte di un esercizio è giusta, da 0 a 1: ogni regola vale uguale. */
    fun share(i: Int): Double = games[i].let { g -> if (g.used > g.total) 0.0 else g.evaluate().let { c -> c.count { it.ok } / c.size.toDouble() } }
    val correct get() = games.indices.count { share(it) == 1.0 }
    val perfect get() = correct == games.size
    val grade get() = (TOP * games.indices.sumOf(::share) / games.size).roundToInt()

    fun handIn() = copy(done = true)

    companion object {
        const val TOP = 30
        const val PASS = 18
        const val SHORT = 3
        const val LONG = 6
        /** Con meno misure gli esercizi si somiglierebbero tutti. */
        const val METRICS = 8

        fun isOpen(p: Progress) = p.pool.size >= METRICS

        /** Esercizi di difficoltà crescente su misure già incontrate, il più possibile diverse tra loro. */
        fun make(seed: Int, size: Int, pool: Set<Metric>): Exam {
            val rng = Prng(seed)
            val used = HashSet<Metric>()
            val levels = List(size) { i ->
                val tier = 1 + i * 6 / size
                // Tra più proposte si tiene quella che ripete meno misure.
                List(4) { Challenges.seriesLevel(tier, pool, rng.int(Int.MAX_VALUE)) }.minBy { l -> l.metrics.count { it in used } * 10 - l.metrics.size }.also { used += it.metrics }
            }
            return Exam(levels.map(Game::exam), limit = levels.sumOf { 60 + 30 * it.constraints.size } / 60 * 60)
        }
    }
}
