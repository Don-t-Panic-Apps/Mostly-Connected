package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.Arena
import com.dontpanicapps.mostlyconnected.engine.Check
import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Marks
import com.dontpanicapps.mostlyconnected.engine.Matrices
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Puzzle
import com.dontpanicapps.mostlyconnected.engine.Rule

/** PACK: un livello di una raccolta. TRIAL: un livello appena creato, provato dal suo autore. */
enum class Mode { CAMPAIGN, SERIES, DAILY, REVIEW, PACK, TRIAL, EXAM }
enum class Status { PLAYING, WON, OUT_OF_ATTEMPTS, OUT_OF_TIME }

/** Aiuti in ordine crescente di quanto svelano. */
sealed interface Hint {
    /** Il vincolo da affrontare per primo. */
    data class Focus(val index: Int) : Hint
    /** Una proprietà utile della metrica di quel vincolo. */
    data class Tip(val index: Int) : Hint
    /** Un arco da aggiungere o togliere, verso la soluzione [plan]. */
    data class Move(val edge: Edge, val add: Boolean, val plan: List<Edge> = emptyList()) : Hint
    /** Percorsi: il prossimo nodo, oppure null se da qui non si può più finire. */
    data class Next(val node: Int?) : Hint
    /** Attacchi: un nodo o un arco da togliere. */
    data class Remove(val node: Int) : Hint
    data class Cut(val edge: Edge) : Hint
    /** Previsioni: la coppia giusta per il vincolo [index]. */
    data class Guess(val index: Int, val edge: Edge) : Hint
    /** Gruppi: a quale gruppo assegnare un nodo. */
    data class Paint(val node: Int, val group: Int) : Hint
    /** Scelte: un nodo o un arco da scegliere, o da lasciare. */
    data class Pick(val node: Int, val add: Boolean) : Hint
    data class PickEdge(val edge: Edge, val add: Boolean) : Hint
    /** Sequenze: la prossima mossa, oppure null se da qui non si può più finire. */
    data class Step(val move: Edge?) : Hint
    /** Matrici: il valore di una casella, oppure due nodi da scambiare. */
    data class Cell(val row: Int, val col: Int, val value: Int) : Hint
    data class Swap(val a: Int, val b: Int) : Hint
    /** Domande: la risposta giusta. */
    data class Answer(val index: Int, val value: Int) : Hint
    /** Ipergrafi: un nodo da mettere in un iperarco, o da togliere. */
    data class Member(val set: Int, val node: Int, val add: Boolean) : Hint

    /** I primi due aiuti orientano e sono gratuiti; gli altri svelano una mossa. */
    val reveals: Boolean get() = this !is Focus && this !is Tip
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
    /** Data della sfida (aaaammgg) o livelli già vinti nella serie. */
    val tag: Int = 0,
    /** Mosse nei giochi con il grafo dato, con la loro cronologia. */
    val marks: Marks = Marks(),
    val past: List<Marks> = emptyList(),
    val future: List<Marks> = emptyList(),
    /** Ipergrafi: l'iperarco su cui si lavora, da 1. */
    val active: Int = 1,
    /** La raccolta da cui viene il livello; [tag] è la posizione. */
    val pack: String = "",
    /** I punti in palio in un livello della serie. */
    val worth: Int = 0,
    /** Nella sfida del giorno, l'ultimo istante contato (ms): il tempo passato fuori dalla partita si aggiunge al rientro. */
    val seenAt: Long = 0,
) {
    val graph: Graph get() = Graph(level.shape, edges)
    val play: Play get() = level.play
    val canUndo get() = undo.isNotEmpty() || past.isNotEmpty()
    val canRedo get() = redo.isNotEmpty() || future.isNotEmpty()

    /** Il giocatore ha fatto almeno una mossa; nelle previsioni, ha risposto a tutto. */
    val started get() = if (play == Play.BUILD) edges.toSet() != level.given.toSet() else marks != Marks()
    val ready get() = if (play == Play.PREDICT || play == Play.READ) used == total else if (level.usesAll) used == total else if (play == Play.BUILD) edges.isNotEmpty() else started

    /** Quanto è stato usato e quanto è disponibile: archi, passi, rimozioni o risposte. */
    val used: Int
        get() = when (play) {
            Play.BUILD -> edges.size
            Play.TRACE -> if (countsNodes) marks.trail.toSet().size else maxOf(0, marks.trail.size - 1)
            Play.ATTACK -> marks.nodes.size + marks.edges.size
            Play.PREDICT -> marks.pairs.size
            Play.COLOUR, Play.SELECT, Play.ORDER, Play.HYPER, Play.MATRIX, Play.READ -> Arena.used(level, marks)
        }
    val total: Int
        get() = when {
            play != Play.TRACE -> level.maxEdges
            countsNodes -> level.shape.n
            level.setting.times.isNotEmpty() -> level.maxEdges
            else -> level.constraints.firstOrNull { it.type == ConstraintType.TRACE_CYCLE }?.v ?: level.given.size
        }
    val countsNodes get() = level.constraints.any { it.type == ConstraintType.TRACE_EVERY_NODE }

    fun evaluate(): List<Check> = if (play == Play.BUILD) Checker.checkAll(graph, level) else Puzzle.check(level, marks)
    val playing get() = status == Status.PLAYING
    val timeLeft: Double? get() = timeLimit?.let { (it - elapsed).coerceAtLeast(0.0) }
    val firstTry get() = attemptsLeft == Game.ATTEMPTS
    /** Sonda e terzo aiuto limitano il livello a due stelle. */
    val assisted get() = probe || hintsUsed >= 3
}

enum class Move { LINKED, UNLINKED, OVER_BUDGET, SAME_SIDE, NONE, DONE, UNDONE, REFUSED }

/** Regole del gioco, senza dipendenze da Android. */
object Game {
    const val ATTEMPTS = 3
    const val PROBE_COST = 30
    const val HINT_COST = 30
    const val DAILY_LIMIT = 300

    fun timeGoal(level: Level): Int =
        20 + level.constraints.size * (minOf(Content.worldOf(level.id) - 1, 3) + 2) * 8

    private fun new(mode: Mode, level: Level) = GameState(
        mode, level,
        positions = when {
            level.layout.isNotEmpty() -> level.layout.map { Point(it.first, it.second) }
            level.given.isEmpty() || level.play == Play.BUILD || level.play == Play.MATRIX -> Layout.initial(level.shape) // accanto alla matrice la tavola è bassa: il cerchio ci sta
            else -> Layout.arrange(level.shape, level.given)
        },
        edges = level.given,
        selected = if (level.play == Play.PREDICT || level.play == Play.READ) 0 else -1,
    )

    fun campaign(level: Level) = new(Mode.CAMPAIGN, level).copy(timeGoal = timeGoal(level))
    fun series(level: Level, run: Int, worth: Int = Points.SERIES) =
        new(Mode.SERIES, level).copy(timeLimit = 90 + level.constraints.size * 25, tag = run, worth = worth)
    fun daily(level: Level, date: Int, now: Long = 0) =
        new(Mode.DAILY, level).copy(timeLimit = DAILY_LIMIT, tag = date, seenAt = now)
    fun review(level: Level) = new(Mode.REVIEW, level)
    fun pack(pack: Pack, index: Int) = new(Mode.PACK, pack.levels[index]).copy(tag = index, pack = pack.id)
    fun trial(level: Level) = new(Mode.TRIAL, level)
    fun exam(level: Level) = new(Mode.EXAM, level)

    fun toggle(s: GameState, a: Int, b: Int): Pair<GameState, Move> {
        if (!s.playing || a == b || s.play != Play.BUILD) return s to Move.NONE
        if (!s.level.shape.allows(a, b)) return s to Move.SAME_SIDE
        val e = s.level.shape.edge(a, b)
        val adding = e !in s.edges
        if (adding && s.edges.size >= s.level.maxEdges) return s to Move.OVER_BUDGET
        return edit(s, listOf(e)) to if (adding) Move.LINKED else Move.UNLINKED
    }

    // --- Giochi con il grafo dato -----------------------------------------------------------

    /** Un tocco su un nodo: prosegue il percorso o toglie il nodo. Il motivo di un rifiuto è il terzo valore. */
    fun touch(s: GameState, node: Int): Triple<GameState, Move, Puzzle.Refusal?> {
        if (!s.playing) return Triple(s, Move.NONE, null)
        val m = s.marks
        return when (s.play) {
            Play.TRACE -> when {
                // Ritoccare l'ultimo nodo torna indietro di un passo.
                m.trail.isNotEmpty() && m.trail.last() == node -> Triple(mark(s, m.copy(trail = m.trail.dropLast(1))), Move.UNDONE, null)
                else -> Puzzle.refuseStep(s.level, m.trail, node)?.let { Triple(s, Move.REFUSED, it) } ?: Triple(mark(s, m.copy(trail = m.trail + node)), Move.DONE, null)
            }
            Play.ATTACK -> when {
                s.level.cutsEdges -> Triple(s, Move.NONE, null)
                node in m.nodes -> Triple(mark(s, m.copy(nodes = m.nodes - node)), Move.UNDONE, null)
                else -> Puzzle.refuseRemoval(s.level, m, node)?.let { Triple(s, Move.REFUSED, it) } ?: Triple(mark(s, m.copy(nodes = m.nodes + node)), Move.DONE, null)
            }
            Play.COLOUR -> {
                // Un tocco passa al gruppo successivo, in cerchio.
                val now = Arena.colours(s.level, m)
                Triple(mark(s, m.copy(colours = now.mapIndexed { i, k -> if (i == node - 1) k % s.level.setting.groups + 1 else k })), Move.DONE, null)
            }
            Play.SELECT -> when {
                s.level.cutsEdges -> Triple(s, Move.NONE, null)
                node in m.nodes -> Triple(mark(s, m.copy(nodes = m.nodes - node)), Move.UNDONE, null)
                else -> Arena.refusePick(s.level, m, node)?.let { Triple(s, Move.REFUSED, it) } ?: Triple(mark(s, m.copy(nodes = m.nodes + node)), Move.DONE, null)
            }
            Play.ORDER -> if (s.level.rule?.single == true) step(s, Edge(node, node)) else Triple(s, Move.NONE, null)
            Play.HYPER -> {
                val now = Arena.sets(s.level, m)
                val inside = node in now[s.active - 1]
                if (!inside && now.sumOf { it.size } >= s.level.maxEdges) Triple(s, Move.REFUSED, Puzzle.Refusal.NO_MOVES_LEFT)
                else Triple(mark(s, m.copy(sets = now.mapIndexed { i, e -> if (i != s.active - 1) e else if (inside) e - node else (e + node).sorted() })), if (inside) Move.UNDONE else Move.DONE, null)
            }
            Play.BUILD, Play.PREDICT, Play.MATRIX, Play.READ -> Triple(s, Move.NONE, null)
        }
    }

    /** Aggiunge una mossa a una sequenza. Ritoccare l'ultimo arco la annulla. */
    private fun step(s: GameState, move: Edge): Triple<GameState, Move, Puzzle.Refusal?> {
        val m = s.marks
        if (s.level.cutsEdges && m.moves.lastOrNull() == move) return Triple(mark(s, m.copy(moves = m.moves.dropLast(1))), Move.UNDONE, null)
        return Arena.refuseMove(s.level, m.moves, move)?.let { Triple(s, Move.REFUSED, it) } ?: Triple(mark(s, m.copy(moves = m.moves + move)), Move.DONE, null)
    }

    /** Vero se basta toccare un nodo, senza sceglierne un secondo. */
    fun oneTap(level: Level) = when (level.play) {
        Play.TRACE, Play.COLOUR, Play.HYPER -> true
        Play.ATTACK, Play.SELECT -> !level.cutsEdges
        Play.ORDER -> level.rule?.single == true
        Play.MATRIX, Play.READ -> true
        Play.BUILD, Play.PREDICT -> false
    }

    /** Un tocco su una casella: passa al valore successivo. Riga e colonna partono da zero. */
    fun cell(s: GameState, row: Int, col: Int): GameState {
        if (!s.playing || s.play != Play.MATRIX || Arena.reorders(s.level)) return s
        val now = Arena.cells(s.level, s.marks)
        val values = Matrices.values(s.level, row, col)
        val next = values[(values.indexOf(now[row][col]) + 1) % values.size]
        return mark(s, s.marks.copy(cells = now.flatMapIndexed { i, r -> r.mapIndexed { j, x -> if (i == row && j == col) next else x } }))
    }

    /** Scambia due nodi nell'ordine di righe e colonne. */
    fun swap(s: GameState, a: Int, b: Int): GameState {
        if (!s.playing || s.play != Play.MATRIX || !Arena.reorders(s.level) || a == b) return s
        return mark(s, s.marks.copy(order = Arena.order(s.level, s.marks).map { if (it == a) b else if (it == b) a else it }))
    }

    /** Risponde alla domanda scelta e passa alla prossima senza risposta. */
    fun answer(s: GameState, value: Int): GameState {
        if (!s.playing || s.play != Play.READ) return s
        val i = s.selected.coerceAtLeast(0)
        val next = mark(s, s.marks.copy(answers = s.marks.answers + (i to value)))
        return next.copy(selected = s.level.constraints.indices.firstOrNull { it !in next.marks.answers } ?: i)
    }

    fun activate(s: GameState, set: Int) = s.copy(active = set.coerceIn(1, maxOf(1, s.level.setting.groups)))

    /** Una coppia di nodi: taglia un arco, indica una previsione o prosegue il percorso. */
    fun pair(s: GameState, a: Int, b: Int): Triple<GameState, Move, Puzzle.Refusal?> {
        if (!s.playing || a == b) return Triple(s, Move.NONE, null)
        val m = s.marks
        val e = s.level.shape.edge(a, b)
        return when (s.play) {
            Play.TRACE -> when (m.trail.lastOrNull()) {
                null -> touch(s, a).let { (next, move, why) -> if (move == Move.DONE) touch(next, b).let { r -> if (r.second == Move.DONE) r else Triple(next, move, why) } else Triple(s, move, why) }
                a -> touch(s, b)
                b -> touch(s, a)
                else -> Triple(s, Move.NONE, null)
            }
            Play.ATTACK -> when {
                !s.level.cutsEdges -> Triple(s, Move.NONE, null)
                e in m.edges -> Triple(mark(s, m.copy(edges = m.edges - e)), Move.UNDONE, null)
                else -> Puzzle.refuseCut(s.level, m, e)?.let { Triple(s, Move.REFUSED, it) } ?: Triple(mark(s, m.copy(edges = m.edges + e)), Move.DONE, null)
            }
            Play.PREDICT -> {
                val i = s.selected.coerceAtLeast(0)
                if (e in s.level.given) Triple(s, Move.REFUSED, Puzzle.Refusal.ALREADY_LINKED)
                else {
                    val next = mark(s, m.copy(pairs = m.pairs + (i to e)))
                    // Passa alla prima domanda ancora senza risposta.
                    val open = s.level.constraints.indices.firstOrNull { it !in next.marks.pairs }
                    Triple(next.copy(selected = open ?: i), Move.DONE, null)
                }
            }
            Play.SELECT -> when {
                !s.level.cutsEdges -> Triple(s, Move.NONE, null)
                e in m.edges -> Triple(mark(s, m.copy(edges = m.edges - e)), Move.UNDONE, null)
                else -> Arena.refuseEdge(s.level, m, e)?.let { Triple(s, Move.REFUSED, it) } ?: Triple(mark(s, m.copy(edges = m.edges + e)), Move.DONE, null)
            }
            Play.ORDER -> when (s.level.rule) {
                Rule.FOLLOW, Rule.RELABEL, Rule.QUORUM, Rule.FEED -> Triple(s, Move.NONE, null)
                // Un tubo pieno si svuota.
                Rule.PUSH -> if (e in s.level.given && m.moves.count { it == e } >= s.level.setting.weights.getValue(e)) Triple(mark(s, m.copy(moves = m.moves.filter { it != e })), Move.UNDONE, null) else step(s, e)
                // Il primo nodo è chi parla.
                Rule.SPEAK, Rule.JOIN, Rule.REWIRE -> step(s, Edge(a, b))
                else -> step(s, e)
            }
            Play.BUILD, Play.COLOUR, Play.HYPER, Play.MATRIX, Play.READ -> Triple(s, Move.NONE, null)
        }
    }

    private fun mark(s: GameState, m: Marks) = s.copy(
        marks = m, past = s.past + s.marks, future = emptyList(), checks = null, hint = s.hint.takeUnless { it?.reveals == true },
    )

    fun clear(s: GameState) = when {
        !s.playing || !s.started -> s
        s.play == Play.BUILD -> edit(s, s.edges.filter { it !in s.level.given } + s.level.given.filter { it !in s.edges })
        else -> mark(s, Marks())
    }

    private fun edit(s: GameState, flipped: List<Edge>) = apply(s, flipped).copy(undo = s.undo + listOf(flipped), redo = emptyList())

    private fun apply(s: GameState, flipped: List<Edge>) = s.copy(
        edges = s.edges.filterNot { it in flipped } + flipped.filterNot { it in s.edges },
        checks = null,
        hint = s.hint.takeUnless { it?.reveals == true },
    )

    fun undo(s: GameState): GameState {
        if (s.playing && s.past.isNotEmpty()) return s.copy(marks = s.past.last(), past = s.past.dropLast(1), future = s.future + s.marks, checks = null)
        val last = s.undo.lastOrNull() ?: return s
        return if (!s.playing) s else apply(s, last).copy(undo = s.undo.dropLast(1), redo = s.redo + listOf(last))
    }

    fun redo(s: GameState): GameState {
        if (s.playing && s.future.isNotEmpty()) return s.copy(marks = s.future.last(), future = s.future.dropLast(1), past = s.past + s.marks, checks = null)
        val last = s.redo.lastOrNull() ?: return s
        return if (!s.playing) s else apply(s, last).copy(redo = s.redo.dropLast(1), undo = s.undo + listOf(last))
    }

    fun move(s: GameState, node: Int, to: Point) =
        s.copy(positions = s.positions.mapIndexed { i, p -> if (i == node - 1) Point(to.x.coerceIn(0f, 1f), to.y.coerceIn(0f, 1f)) else p })

    fun arrange(s: GameState) = s.copy(positions = if (s.level.play == Play.MATRIX) Layout.initial(s.level.shape) else Layout.arrange(s.level.shape, s.edges))

    fun select(s: GameState, index: Int) = s.copy(selected = if (index == s.selected && s.play != Play.PREDICT && s.play != Play.READ) -1 else index)

    /** La sonda serve dove il valore cambia mentre si gioca e non è già la risposta. */
    fun canProbe(s: GameState) = s.play != Play.TRACE && s.play != Play.PREDICT && s.play != Play.READ && s.play != Play.MATRIX && s.level.constraints.none { it.type.isPrediction || it.type in HIDDEN }

    /** Contare gli errori porterebbe alla risposta per tentativi. */
    private val HIDDEN = setOf(ConstraintType.FROM_MATRIX, ConstraintType.LABELS_FINAL, ConstraintType.LABELS_TOGETHER, ConstraintType.SPECTRAL_CUT, ConstraintType.CLIQUE_COMMUNITIES, ConstraintType.FIND_FORWARD, ConstraintType.FIND_BACK, ConstraintType.EGO_NET)

    fun probe(s: GameState): GameState {
        // Nei percorsi non serve, nelle previsioni darebbe la risposta.
        if (!s.playing || s.probe || !canProbe(s)) return s
        return expire(s.copy(probe = true, elapsed = s.elapsed + if (s.timeLimit != null) PROBE_COST else 0))
    }

    /** Applica un aiuto. Solo dal terzo in poi c'è un costo: una stella, oppure tempo nelle sfide. */
    fun hint(s: GameState, hint: Hint): GameState {
        if (!s.playing) return s
        val next = s.copy(
            hint = hint,
            hintsUsed = minOf(3, s.hintsUsed + 1),
            plan = (hint as? Hint.Move)?.plan ?: s.plan,
            active = (hint as? Hint.Member)?.set ?: s.active,
            selected = when (hint) {
                is Hint.Focus -> hint.index
                is Hint.Tip -> hint.index
                is Hint.Guess -> hint.index
                is Hint.Answer -> hint.index
                else -> -1
            },
        )
        return if (hint.reveals && s.timeLimit != null) expire(next.copy(elapsed = s.elapsed + HINT_COST)) else next
    }

    fun verify(s: GameState): GameState {
        if (!s.playing) return s
        val checks = s.evaluate()
        if (checks.all { it.ok } && s.used <= s.total)
            return s.copy(checks = checks, status = Status.WON, selected = -1, hint = null)
        val left = s.attemptsLeft - 1
        return s.copy(
            checks = checks,
            attemptsLeft = left,
            selected = checks.indexOfFirst { !it.ok },
            status = if (left == 0) Status.OUT_OF_ATTEMPTS else Status.PLAYING,
        )
    }

    /**
     * Fa passare il tempo. Con [now] conta anche quello trascorso dall'ultima volta, se la partita non va in pausa.
     * Un orologio spostato indietro non restituisce nulla.
     */
    fun tick(s: GameState, seconds: Double, now: Long = 0): GameState {
        if (!s.playing) return s
        if (s.seenAt == 0L || now == 0L) return expire(s.copy(elapsed = s.elapsed + seconds))
        return expire(s.copy(elapsed = s.elapsed + maxOf(seconds, (now - s.seenAt) / 1000.0), seenAt = now))
    }

    private fun expire(s: GameState) =
        if (s.timeLimit != null && s.elapsed >= s.timeLimit)
            s.copy(status = Status.OUT_OF_TIME, checks = s.evaluate(), selected = -1)
        else s

    /** Mostra una soluzione possibile dopo una sconfitta. */
    fun reveal(s: GameState): GameState {
        if (s.play != Play.BUILD) return s.copy(marks = s.level.answer, past = emptyList(), future = emptyList(), selected = if (s.play == Play.PREDICT || s.play == Play.READ) 0 else -1).let { it.copy(checks = it.evaluate()) }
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
