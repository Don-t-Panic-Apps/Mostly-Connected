package com.dontpanicapps.mostlyconnected.engine

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StructuresTest {
    private fun JsonElement.ints() = jsonArray.map { it.jsonPrimitive.int }
    private fun JsonElement.rows() = jsonArray.map { it.ints() }

    /** Valori calcolati in Python con networkx, o per esaustione. */
    @Test
    fun `segni, nuclei, colori, flussi, strati e buchi coincidono con networkx`() {
        val cases = Json.parseToJsonElement(checkNotNull(javaClass.getResource("/golden_structures.json")).readText()).jsonArray.map { it.jsonObject }
        assertEquals(150, cases.size)
        for (c in cases) {
            val n = c.getValue("n").jsonPrimitive.int
            fun num(k: String) = c.getValue(k).jsonPrimitive.int
            fun edges(k: String) = c.getValue(k).rows().map { Edge(it[0], it[1]) }
            val g = Graph(Shape(n), edges("edges"))
            fun of(t: ConstraintType, a: Int = 0, b: Int = 0) = Checker.value(g, Constraint(t, a, b))
            assertEquals("frustrazione $c", num("fr"), Signed.best(n, g.edges(), edges("neg").toSet()).first)
            assertEquals("cromatico $c", num("chi").toDouble(), of(ConstraintType.CHROMATIC), 0.0)
            assertEquals("accoppiamento $c", num("nu").toDouble(), of(ConstraintType.PAIRING_SIZE), 0.0)
            assertEquals("nucleo $c", c.getValue("core").ints(), Cores.numbers(g).drop(1))
            c.getValue("span").ints().let { (a, b, x) -> assertEquals("span $c", if (x < 0) Double.POSITIVE_INFINITY else x.toDouble(), of(ConstraintType.SPAN, a, b), 0.0) }
            assertEquals("buchi $c", num("b1"), Complexes.holes(g, c.getValue("fill").rows()))
            val load = (1..n).map { 6 * Metrics.degree(g, it) }
            c.getValue("casc").jsonArray.let { (s, down) -> assertEquals("crollo $c", down.ints(), Cores.collapse(g, load, load.map { it + it / 2 }, listOf(s.jsonPrimitive.int)).first.let { t -> (1..n).filter { t[it] != INFINITE } }) }
            val other = edges("other")
            val layers = (g.edges() + other).distinct().associateWith { (if (it in g.edges()) 1 else 0) + (if (it in other) 2 else 0) }
            assertEquals("mutua $c", c.getValue("mutual").ints(), Layers.mutual(n, layers).map { it.size })
            val d = Graph(Shape(n, directed = true), edges("arcs"))
            assertEquals("triadi $c", c.getValue("census").ints(), listOf(ConstraintType.MOTIF_CHAIN, ConstraintType.MOTIF_OUT, ConstraintType.MOTIF_IN, ConstraintType.FEED_FORWARD, ConstraintType.FEEDBACK).map { Motifs.count(d, it) })
            val cap = c.getValue("pipes").rows().associate { (a, b, w) -> Edge(a, b) to w }
            assertEquals("flusso $c", num("flow"), Matchings.maxFlow(n, cap, 1, n))
            assertEquals("rete personale $c", c.getValue("ego").ints(), listOf(of(ConstraintType.EGO_EDGES, 1).toInt(), of(ConstraintType.EGO_CIRCLES, 1).toInt()))
        }
    }

    @Test
    fun `ogni ricetta da un livello risolvibile, non gia risolto e sempre uguale`() {
        val all = Metric.PLAYED.toSet()
        for (m in Scenarios.METRICS.filter { it.world in setOf(7, 9, 12, 14, 17, 23, 26, 28) }) for (seed in 1..25) {
            val l = Scenarios.make(m, seed * 7, seed % 7, all)
            assertTrue("$m $seed", m in l.metrics)
            if (l.play == Play.BUILD) assertTrue("$m $seed", Checker.isSolved(Graph(l.shape, l.solution), l)) else {
                assertTrue("$m $seed", Puzzle.isSolved(l, l.answer))
                assertFalse("$m $seed", Puzzle.isSolved(l, Marks()))
            }
            assertEquals(l, Scenarios.make(m, seed * 7, seed % 7, all))
        }
    }

    @Test
    fun `da ogni punto della soluzione si puo ancora finire`() {
        val all = Metric.PLAYED.toSet()
        for (m in listOf(Metric.FLOW, Metric.Q_VOTER, Metric.FEED, Metric.COEVOLVING)) for (seed in 1..6) {
            val l = Scenarios.make(m, seed, 2, all)
            for (k in l.answer.moves.indices) {
                val end = Arena.finish(l, l.answer.moves.take(k))
                assertTrue("$m $seed $k", end != null && Puzzle.isSolved(l, Marks(moves = end)) && end.take(k) == l.answer.moves.take(k))
            }
        }
        for (m in listOf(Metric.GREEDY, Metric.LAYER_PATH)) for (seed in 1..6) Scenarios.make(m, seed, 2, all, 0).let { l -> assertTrue("$m $seed", Puzzle.finishTrail(l, emptyList()) != null) }
    }

    @Test
    fun `chi lascia un vicino in disaccordo si lega a chi la pensa uguale`() {
        val l = Level("t", Shape(4), 2, listOf(Constraint(ConstraintType.SETTLED)), emptyList(), Play.ORDER, listOf(Edge(1, 2), Edge(2, 3), Edge(3, 4)), setting = Setting(opinions = listOf(1, 1, 2, 1)))
        assertEquals(listOf(Edge(2, 3), Edge(3, 4)), Opinions.discordant(l, emptyList()))
        assertEquals(listOf(Edge(1, 2), Edge(2, 4), Edge(3, 4)), Arena.drawn(l, Marks(moves = listOf(Edge(2, 4)))))
        assertEquals("Chi la pensa diversamente non si può scegliere", Puzzle.Refusal.DISAGREE, Arena.refuseMove(l, emptyList(), Edge(1, 3)))
    }
}
