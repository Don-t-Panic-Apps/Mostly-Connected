package com.dontpanicapps.mostlyconnected.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepsTest {
    /** Reti casuali diverse per dimensione e densità, comprese quelle spezzate. */
    private val graphs = (1..60).map { seed ->
        val rng = Prng(seed)
        val s = Shape(3 + rng.int(8))
        Graph(s, s.allowedEdges.filter { rng.chance(0.15 + 0.05 * (seed % 8)) })
    }

    @Test
    fun `la visita trova le distanze e un albero`() {
        for (g in graphs) for (s in listOf(1, g.n)) {
            val steps = Steps.of(Algorithm.VISIT, g, s)
            val d = Metrics.distances(g, s)
            assertEquals((1..g.n).filter { d[it] != INFINITE }.associateWith { d[it].toDouble() }, steps.last().values)
            assertEquals("Un arco per ogni nodo scoperto", steps.last().values.size - 1, steps.last().lit.size)
            assertEquals("Un passo per nodo, più inizio e fine", steps.last().values.size + 2, steps.size)
            // Una distanza scritta non cambia più.
            steps.zipWithNext { a, b -> assertTrue(b.values.entries.containsAll(a.values.entries)) }
        }
    }

    @Test
    fun `chi viene tolto riceve il suo numero di nucleo`() {
        for (g in graphs) {
            val steps = Steps.of(Algorithm.PEELING, g)
            val numbers = Cores.numbers(g)
            assertEquals((1..g.n).associateWith { numbers[it].toDouble() }, steps.last().values)
            for (s in steps.filter { it.note == StepNote.PEEL_CORE }) assertEquals(Cores.core(g, s.v).toSet(), s.reached)
        }
    }

    @Test
    fun `i colori sono validi e non meno del minimo`() {
        for (g in graphs) Steps.of(Algorithm.COLOURS, g).last().let {
            assertTrue(Matchings.conflicts(g.edges(), it.groups).isEmpty())
            assertEquals(Matchings.chromatic(g), it.b)
            assertTrue(it.v >= it.b)
        }
    }

    @Test
    fun `PageRank si avvicina al valore esatto`() {
        for (g in graphs) {
            val steps = Steps.of(Algorithm.RANK, g)
            for (s in steps) assertEquals(1.0, s.values.values.sum(), 1e-9)
            val exact = Metrics.pageRank(g)
            for ((i, x) in steps.last().values) assertEquals(exact[i], x, 0.02)
        }
    }

    @Test
    fun `Girvan e Newman taglia sempre un arco tra i piu trafficati`() {
        for (g in graphs) {
            val steps = Steps.of(Algorithm.SPLITS, g)
            val cuts = steps.filter { it.note == StepNote.SPLIT_CUT }.map { Edge(it.a, it.b) }
            assertEquals(g.edges().toSet(), cuts.toSet())
            assertEquals(-1, Communities.wrongCut(g, cuts))
            // La divisione scelta ha la modularità più alta tra quelle viste.
            val seen = steps.dropLast(1).map { Communities.modularity(g, it.groups) }
            assertEquals(seen.max(), Communities.modularity(g, steps.last().groups), 1e-9)
        }
    }

    @Test
    fun `le etichette finiscono dove dice la label propagation`() {
        for (g in graphs) assertEquals(Communities.propagate(g, (1..g.n).toList()), Steps.of(Algorithm.LABELS, g).last().groups)
    }

    @Test
    fun `le regole proposte sono vere per la rete disegnata`() {
        val all = Metric.entries.toSet()
        val shapes = listOf(Shape(7), Shape(7, typeB = setOf(5, 6, 7)), Shape(6, directed = true), Shape(8, sideA = setOf(1, 2, 3, 4)))
        for (s in shapes) for (seed in 1..20) {
            val rng = Prng(seed)
            val g = Graph(s, s.allowedEdges.filter { rng.chance(0.4) })
            val rules = Generator.proposals(g, all, seed)
            assertTrue(rules.all { Checker.isSatisfied(g, it) && it.type in Generator.typesFor(s.kind) })
            assertEquals(rules.size, rules.map { it.type }.distinct().size)
            assertTrue("Poche proposte: ${rules.size}", g.edgeCount < 4 || rules.size >= 5)
            assertTrue(Generator.proposals(g, setOf(Metric.EDGES), seed).all { it.metric == Metric.EDGES })
        }
        assertTrue(Generator.proposals(Graph(Shape(5), emptyList()), all, 1).isEmpty())
    }
}
