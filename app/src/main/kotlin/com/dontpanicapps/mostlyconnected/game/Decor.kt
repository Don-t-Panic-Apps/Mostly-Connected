package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.engine.Arena
import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.Constraint
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Marks
import com.dontpanicapps.mostlyconnected.engine.Matchings
import com.dontpanicapps.mostlyconnected.engine.Matrices
import com.dontpanicapps.mostlyconnected.engine.Opinions
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Rule
import com.dontpanicapps.mostlyconnected.engine.Signed

/** Ciò che un gioco aggiunge al disegno del grafo. Tutto si riconosce anche senza colori: lettere, numeri, spessori. */
data class Decor(
    /** Il gruppo o l'opinione di ogni nodo, da 1: tinta e lettera. */
    val groups: List<Int> = emptyList(),
    /** Il gruppo all'istante precedente: una lettera più piccola. */
    val before: List<Int> = emptyList(),
    /** Opinioni da 0 a 100. */
    val opinions: List<Double> = emptyList(),
    val times: Map<Edge, Int> = emptyMap(),
    val chosen: Set<Int> = emptySet(),
    /** Da chi parte il contagio, o la notizia. */
    val sources: Set<Int> = emptySet(),
    val strong: Set<Edge> = emptySet(),
    /** Chi ha già parlato e non può più farlo. */
    val spent: Set<Int> = emptySet(),
    val sets: List<List<Int>> = emptyList(),
    val active: Int = 0,
    /** Basta toccare un nodo: trascinare non serve. */
    val oneTap: Boolean = false,
    val removed: Set<Int> = emptySet(),
    /** Gli insiemi si indicano con lettere accanto ai nodi: c'è già un grafo da vedere. */
    val overGraph: Boolean = false,
    /** Numeri da mostrare sempre: quanti vicini servono, o il secondo autovettore. */
    val values: Map<Int, Double> = emptyMap(),
    /** Chi non adotta mai. */
    val blocked: Set<Int> = emptySet(),
    val cut: Set<Edge> = emptySet(),
    /** Rete con segni: il segno di ogni arco, vero se ostile. */
    val signs: Map<Edge, Boolean> = emptyMap(),
    /** Segni già decisi. */
    val fixed: Set<Edge> = emptySet(),
    /** Strato di ogni arco: 1, 2, oppure 3 per entrambi. */
    val layers: Map<Edge, Int> = emptyMap(),
    /** Scritte sugli archi e sotto i nodi. */
    val flows: Map<Edge, String> = emptyMap(),
    val labels: Map<Int, String> = emptyMap(),
    /** Gli insiemi sono facce: si riempiono. */
    val faces: Boolean = false,
) {
    companion object {
        private val SIGNED = setOf(ConstraintType.BALANCE, ConstraintType.NEGATIVES, ConstraintType.TENSE_TRIANGLES, ConstraintType.FLIPS, ConstraintType.FACTIONS)

                /** Quanti mezzi archi restano a ogni nodo, se il livello assegna i gradi. */
        fun stubs(rule: Constraint?, n: Int, edges: List<Edge>): Map<Int, String> = if (rule?.type != ConstraintType.DEGREE_SEQUENCE) emptyMap()
        else (1..n).associateWith { i -> (Checker.digit(rule.v, i) - edges.count { it.touches(i) }).let { if (it < 0) "−${-it}" else "$it" } }

        fun of(level: Level, marks: Marks, active: Int = 0, edges: List<Edge> = level.given): Decor {
            val s = level.setting
            val vaccine = level.constraints.any { it.type == ConstraintType.CONTAIN }
            val asked = level.constraints.filter { it.type == ConstraintType.INFLUENCE_SET }.map { it.a }
            val base = Decor(times = s.times, sources = s.sources.toSet() + asked, oneTap = Game.oneTap(level), blocked = s.blocked.toSet(), sets = s.sets, layers = Arena.layers(level, marks), fixed = s.fixed.toSet(),
                labels = if (s.loads.isNotEmpty()) s.loads.indices.associate { it + 1 to "${s.loads[it]}/${s.limits[it]}" } else stubs(level.constraints.firstOrNull { it.type == ConstraintType.DEGREE_SEQUENCE }, level.shape.n, edges),
                flows = if (level.rule == Rule.PUSH) Matchings.pushed(marks.moves).let { f -> s.weights.mapValues { (e, c) -> "${f[e] ?: 0}/$c" } } else s.weights.mapValues { "${it.value}" },
                signs = if (s.signs.isNotEmpty() || level.constraints.any { it.type in SIGNED }) Signed.after(level, marks).let { neg -> level.given.associateWith { it in neg } } else emptyMap(),
                values = s.thresholds.withIndex().associate { (i, x) -> i + 1 to x.toDouble() })
            return when (level.play) {
                Play.BUILD, Play.PREDICT, Play.TRACE, Play.MATRIX, Play.READ -> base
                Play.ATTACK -> base.copy(removed = marks.nodes.toSet(), cut = marks.edges.toSet())
                Play.COLOUR -> base.copy(groups = Arena.colours(level, marks), before = s.before,
                    values = if (level.constraints.any { it.type == ConstraintType.SPECTRAL_CUT }) Matrices.fiedler(Arena.graph(level)).withIndex().associate { (i, x) -> i + 1 to x } else emptyMap())
                Play.SELECT -> if (vaccine) base.copy(removed = marks.nodes.toSet()) else if (level.constraints.any { it.type == ConstraintType.MIN_CUT }) base.copy(cut = marks.edges.toSet())
                    else if (base.signs.isNotEmpty() || level.constraints.any { it.type == ConstraintType.LAYERS_CONNECTED }) base
                    else if (level.constraints.any { it.type == ConstraintType.HERD || it.type == ConstraintType.HERD_SEEDS }) base.copy(groups = s.opinions, chosen = marks.nodes.toSet()) else base.copy(chosen = marks.nodes.toSet(), strong = marks.edges.toSet())
                Play.HYPER -> base.copy(sets = Arena.sets(level, marks), active = active, overGraph = level.given.isNotEmpty(), faces = level.constraints.any { it.type == ConstraintType.COMPLEX })
                Play.ORDER -> when (level.rule) {
                    Rule.CUT -> base.copy(cut = marks.moves.toSet())
                    Rule.SPEAK, Rule.FOLLOW, Rule.RELABEL, Rule.JOIN, Rule.PERSUADE, Rule.QUORUM, Rule.REWIRE -> base.copy(
                        groups = Opinions.after(level, marks.moves).drop(1).map { it.toInt() },
                        spent = if (level.rule == Rule.SPEAK) marks.moves.map { it.u }.toSet() else emptySet(),
                    )
                    Rule.MEET, Rule.FEED -> base.copy(opinions = Opinions.after(level, marks.moves).drop(1))
                    else -> base
                }
            }
        }
    }
}

/** A, B, C… per gruppi, opinioni e iperarchi. */
fun letter(i: Int) = ('A' + (i - 1)).toString()
