package com.dontpanicapps.graphsudoku.game

import com.dontpanicapps.graphsudoku.content.Content
import com.dontpanicapps.graphsudoku.engine.Check
import com.dontpanicapps.graphsudoku.engine.Checker
import com.dontpanicapps.graphsudoku.engine.Edge
import com.dontpanicapps.graphsudoku.engine.Graph
import com.dontpanicapps.graphsudoku.engine.Level

enum class Mode { CAMPAIGN, SERIES, DAILY, REVIEW }
enum class Status { PLAYING, WON, OUT_OF_ATTEMPTS, OUT_OF_TIME }

/** Aiuti in ordine crescente di quanto svelano. */
sealed interface Hint {
    /** Il vincolo da affrontare per primo. */
    data class Focus(val index: Int) : Hint
    /** Una proprietà utile della metrica di quel vincolo. */
    data class Tip(val index: Int) : Hint
    /** Un arco da aggiungere o togliere, verso la soluzione [plan]. */
    data class Move(val edge: Edge, val add: Boolean, val plan: List<Edge> = emptyList()) : Hint
}

/** Stato completo di una partita: tutto ciò che serve a riprenderla dopo la chiusura del processo. */
data class GameState(
    val mode: Mode,
    val level: Level,
    val positions: List<Point>,
    val edges: List<Edge> = emptyList(),
    /** Ogni voce è l'insieme di archi invertiti da una mossa. */
    val undo: List<List<Edge>> = emptyList(),
    val redo: List<List<Edge>> = emptyList(),
    val elapsed: Double = 0.0,
    val timeLimit: Int? = null,
    val timeGoal: Int = 0,
    val attemptsLeft: Int = Game.ATTEMPTS,
    val probe: Boolean = false,
    val hint: Hint? = null,
    val hintsUsed: Int = 0,
    /** Soluzione verso cui puntano gli aiuti: evita che suggerimenti successivi si contraddicano. */
    val plan: List<Edge> = emptyList(),
    /** Esito dell'ultima verifica; null dopo ogni modifica al grafo. */
    val checks: List<Check>? = null,
    val selected: Int = -1,
    val status: Status = Status.PLAYING,
    /** Data della sfida (aaaammgg) o difficoltà della serie. */
    val tag: Int = 0,
) {
    val graph: Graph get() = Graph(level.shape, edges)
    val playing get() = status == Status.PLAYING
    val timeLeft: Double? get() = timeLimit?.let { (it - elapsed).coerceAtLeast(0.0) }
    val firstTry get() = attemptsLeft == Game.ATTEMPTS
    /** Sonda e terzo aiuto limitano il livello a due stelle. */
    val assisted get() = probe || hintsUsed >= 3
}

enum class Move { LINKED, UNLINKED, OVER_BUDGET, SAME_SIDE, NONE }

/** Regole del gioco, senza dipendenze da Android. */
object Game {
    const val ATTEMPTS = 3
    const val PROBE_COST = 30
    const val HINT_COST = 30
    const val DAILY_LIMIT = 300

    fun timeGoal(level: Level): Int =
        20 + level.constraints.size * (minOf(Content.worldOf(level.id) - 1, 3) + 2) * 8

    fun campaign(level: Level) = GameState(Mode.CAMPAIGN, level, Layout.initial(level.shape), timeGoal = timeGoal(level))
    fun series(level: Level, tier: Int) =
        GameState(Mode.SERIES, level, Layout.initial(level.shape), timeLimit = 90 + level.constraints.size * 25, tag = tier)
    fun daily(level: Level, date: Int) =
        GameState(Mode.DAILY, level, Layout.initial(level.shape), timeLimit = DAILY_LIMIT, tag = date)
    fun review(level: Level) = GameState(Mode.REVIEW, level, Layout.initial(level.shape))

    fun toggle(s: GameState, a: Int, b: Int): Pair<GameState, Move> {
        if (!s.playing || a == b) return s to Move.NONE
        if (!s.level.shape.allows(a, b)) return s to Move.SAME_SIDE
        val e = s.level.shape.edge(a, b)
        val adding = e !in s.edges
        if (adding && s.edges.size >= s.level.maxEdges) return s to Move.OVER_BUDGET
        return edit(s, listOf(e)) to if (adding) Move.LINKED else Move.UNLINKED
    }

    fun clear(s: GameState) = if (s.playing && s.edges.isNotEmpty()) edit(s, s.edges) else s

    private fun edit(s: GameState, flipped: List<Edge>) = apply(s, flipped).copy(undo = s.undo + listOf(flipped), redo = emptyList())

    private fun apply(s: GameState, flipped: List<Edge>) = s.copy(
        edges = s.edges.filterNot { it in flipped } + flipped.filterNot { it in s.edges },
        checks = null,
        hint = s.hint.takeUnless { it is Hint.Move },
    )

    fun undo(s: GameState): GameState {
        val last = s.undo.lastOrNull() ?: return s
        return if (!s.playing) s else apply(s, last).copy(undo = s.undo.dropLast(1), redo = s.redo + listOf(last))
    }

    fun redo(s: GameState): GameState {
        val last = s.redo.lastOrNull() ?: return s
        return if (!s.playing) s else apply(s, last).copy(redo = s.redo.dropLast(1), undo = s.undo + listOf(last))
    }

    fun move(s: GameState, node: Int, to: Point) =
        s.copy(positions = s.positions.mapIndexed { i, p -> if (i == node - 1) Point(to.x.coerceIn(0f, 1f), to.y.coerceIn(0f, 1f)) else p })

    fun arrange(s: GameState) = s.copy(positions = Layout.arrange(s.level.shape, s.edges))

    fun select(s: GameState, index: Int) = s.copy(selected = if (index == s.selected) -1 else index)

    fun probe(s: GameState): GameState {
        if (!s.playing || s.probe) return s
        return expire(s.copy(probe = true, elapsed = s.elapsed + if (s.timeLimit != null) PROBE_COST else 0))
    }

    /** Applica un aiuto. Solo dal terzo in poi c'è un costo: una stella, oppure tempo nelle sfide. */
    fun hint(s: GameState, hint: Hint): GameState {
        if (!s.playing) return s
        val next = s.copy(
            hint = hint,
            hintsUsed = minOf(3, s.hintsUsed + 1),
            plan = (hint as? Hint.Move)?.plan ?: s.plan,
            selected = when (hint) {
                is Hint.Focus -> hint.index
                is Hint.Tip -> hint.index
                is Hint.Move -> -1
            },
        )
        return if (hint is Hint.Move && s.timeLimit != null) expire(next.copy(elapsed = s.elapsed + HINT_COST)) else next
    }

    fun verify(s: GameState): GameState {
        if (!s.playing) return s
        val checks = Checker.checkAll(s.graph, s.level)
        if (checks.all { it.ok } && s.edges.size <= s.level.maxEdges)
            return s.copy(checks = checks, status = Status.WON, selected = -1, hint = null)
        val left = s.attemptsLeft - 1
        return s.copy(
            checks = checks,
            attemptsLeft = left,
            selected = checks.indexOfFirst { !it.ok },
            status = if (left == 0) Status.OUT_OF_ATTEMPTS else Status.PLAYING,
        )
    }

    fun tick(s: GameState, seconds: Double) = if (s.playing) expire(s.copy(elapsed = s.elapsed + seconds)) else s

    private fun expire(s: GameState) =
        if (s.timeLimit != null && s.elapsed >= s.timeLimit)
            s.copy(status = Status.OUT_OF_TIME, checks = Checker.checkAll(s.graph, s.level), selected = -1)
        else s

    /** Mostra una soluzione possibile dopo una sconfitta. */
    fun reveal(s: GameState): GameState {
        val solved = s.copy(edges = s.level.solution, undo = emptyList(), redo = emptyList(), selected = -1)
        return solved.copy(positions = Layout.arrange(s.level.shape, s.level.solution), checks = Checker.checkAll(solved.graph, s.level))
    }

    /** Criteri delle tre stelle: risolto, alla prima verifica, entro il tempo (o senza aiuti, se il tempo è disattivato). */
    fun starCriteria(s: GameState, noTimer: Boolean): List<Boolean> = listOf(
        s.status == Status.WON,
        s.firstTry,
        if (noTimer) s.hintsUsed == 0 && !s.probe else s.elapsed <= s.timeGoal,
    )

    fun stars(s: GameState, noTimer: Boolean): Int {
        if (s.status != Status.WON) return 0
        return minOf(starCriteria(s, noTimer).count { it }, if (s.assisted) 2 else 3)
    }
}
