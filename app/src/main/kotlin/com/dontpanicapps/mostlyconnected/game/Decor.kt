package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.engine.Arena
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Marks
import com.dontpanicapps.mostlyconnected.engine.Matrices
import com.dontpanicapps.mostlyconnected.engine.Opinions
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Rule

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
) {
    companion object {
        fun of(level: Level, marks: Marks, active: Int = 0): Decor {
            val s = level.setting
            val vaccine = level.constraints.any { it.type == ConstraintType.CONTAIN }
            val asked = level.constraints.filter { it.type == ConstraintType.INFLUENCE_SET }.map { it.a }
            val base = Decor(times = s.times, sources = s.sources.toSet() + asked, oneTap = Game.oneTap(level), blocked = s.blocked.toSet(), sets = s.sets,
                values = s.thresholds.withIndex().associate { (i, x) -> i + 1 to x.toDouble() })
            return when (level.play) {
                Play.BUILD, Play.PREDICT, Play.TRACE, Play.MATRIX, Play.READ -> base
                Play.ATTACK -> base.copy(removed = marks.nodes.toSet(), cut = marks.edges.toSet())
                Play.COLOUR -> base.copy(groups = Arena.colours(level, marks), before = s.before,
                    values = if (level.constraints.any { it.type == ConstraintType.SPECTRAL_CUT }) Matrices.fiedler(Arena.graph(level)).withIndex().associate { (i, x) -> i + 1 to x } else emptyMap())
                Play.SELECT -> if (vaccine) base.copy(removed = marks.nodes.toSet()) else base.copy(chosen = marks.nodes.toSet(), strong = marks.edges.toSet())
                Play.HYPER -> base.copy(sets = Arena.sets(level, marks), active = active, overGraph = level.given.isNotEmpty())
                Play.ORDER -> when (level.rule) {
                    Rule.CUT -> base.copy(cut = marks.moves.toSet())
                    Rule.SPEAK, Rule.FOLLOW, Rule.RELABEL, Rule.JOIN, Rule.PERSUADE -> base.copy(
                        groups = Opinions.after(level, marks.moves).drop(1).map { it.toInt() },
                        spent = if (level.rule == Rule.SPEAK) marks.moves.map { it.u }.toSet() else emptySet(),
                    )
                    Rule.MEET -> base.copy(opinions = Opinions.after(level, marks.moves).drop(1))
                    else -> base
                }
            }
        }
    }
}

/** A, B, C… per gruppi, opinioni e iperarchi. */
fun letter(i: Int) = ('A' + (i - 1)).toString()
