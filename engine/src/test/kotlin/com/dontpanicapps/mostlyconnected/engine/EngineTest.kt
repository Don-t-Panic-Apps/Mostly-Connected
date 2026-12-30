package com.dontpanicapps.mostlyconnected.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {
    private fun edges(text: String) = text.split(", ").map { it.split("-").let { (a, b) -> Edge(a.toInt(), b.toInt()) } }

    private fun randomGraph(rng: Prng, kind: GraphKind): Graph {
        val n = 4 + rng.int(7)
        val shape = when (kind) {
            GraphKind.UNDIRECTED -> Shape(n)
            GraphKind.DIRECTED -> Shape(n, directed = true)
            GraphKind.BIPARTITE -> Shape(n, sideA = (1..n / 2).toSet())
        }
        val p = 0.1 + rng.next() * 0.5
        return Graph(shape, shape.allowedEdges.filter { rng.next() < p })
    }

    /** L'esercizio d'esame da cui nasce il gioco. */
    private val exam = Level(
        "esame", Shape(10), 15,
        listOf(
            Constraint(ConstraintType.COMPONENTS, v = 2),
            Constraint(ConstraintType.PATH, 1, 2, v = 4),
            Constraint(ConstraintType.CLUSTERING, 2, p = 2, q = 3),
            Constraint(ConstraintType.SHORTEST_PATH, 3, 1, v = 2),
            Constraint(ConstraintType.DEGREE_MIN, 6),
            Constraint(ConstraintType.CLOSENESS_MAX, 7),
            Constraint(ConstraintType.EDGE_BETWEENNESS_MIN, 8, 10),
        ),
        emptyList(),
    )

    @Test
    fun `la soluzione stampata dell'esercizio viola quattro vincoli`() {
        val g = Graph(exam.shape, edges("1-4, 1-7, 2-3, 2-8, 2-10, 3-5, 3-8, 4-5, 6-9, 8-10"))
        val failed = Checker.checkAll(g, exam).filterNot { it.ok }
        assertEquals(
            listOf(ConstraintType.SHORTEST_PATH, ConstraintType.DEGREE_MIN, ConstraintType.CLOSENESS_MAX, ConstraintType.EDGE_BETWEENNESS_MIN),
            failed.map { it.constraint.type },
        )
        assertEquals(Reading.Count(3), failed[0].reading)
        assertEquals(Reading.ComponentTooSmall, failed[1].reading)
    }

    @Test
    fun `una soluzione corretta dell'esercizio viene accettata`() {
        assertTrue(Checker.isSolved(Graph(exam.shape, edges("1-7, 1-9, 2-3, 2-5, 2-7, 3-5, 3-7, 4-10, 6-7, 6-9, 7-9, 8-10")), exam))
    }

    @Test
    fun `il budget fa parte della soluzione`() {
        val l = Level("x", Shape(4), 2, listOf(Constraint(ConstraintType.COMPONENTS, v = 1)), emptyList())
        assertFalse(Checker.isSolved(Graph(l.shape, edges("1-2, 2-3, 3-4")), l))
        assertTrue(Checker.isSolved(Graph(l.shape, edges("1-2, 2-3, 3-4")), l.copy(maxEdges = 3)))
    }

    @Test
    fun `aggiungere un arco non allunga mai una distanza`() {
        val rng = Prng(1)
        repeat(300) {
            val g = randomGraph(rng, GraphKind.UNDIRECTED)
            val before = (1..g.n).map { Metrics.distances(g, it).toList() }
            val missing = g.shape.allowedEdges.filterNot { g.has(it) }
            if (missing.isEmpty()) return@repeat
            g.flip(rng.pick(missing))
            for (s in 1..g.n) Metrics.distances(g, s).forEachIndexed { i, d -> if (i > 0) assertTrue(d <= before[s - 1][i]) }
        }
    }

    @Test
    fun `aggiungere e togliere un arco riporta allo stato iniziale`() {
        val rng = Prng(2)
        for (kind in GraphKind.entries) repeat(100) {
            val g = randomGraph(rng, kind)
            val before = g.edges()
            val e = rng.pick(g.shape.allowedEdges)
            g.flip(e); g.flip(e)
            assertEquals(before, g.edges())
        }
    }

    @Test
    fun `rinominare i nodi non cambia le metriche globali`() {
        val rng = Prng(3)
        val global = listOf(
            ConstraintType.EDGES, ConstraintType.DENSITY, ConstraintType.COMPONENTS, ConstraintType.DIAMETER, ConstraintType.TRIANGLES,
            ConstraintType.BRIDGES, ConstraintType.ARTICULATIONS, ConstraintType.IS_BIPARTITE, ConstraintType.FOUR_CYCLES,
        )
        val directed = listOf(ConstraintType.STRONG_COMPONENTS, ConstraintType.WEAK_COMPONENTS, ConstraintType.RECIPROCITY, ConstraintType.ACYCLIC)
        for (kind in listOf(GraphKind.UNDIRECTED, GraphKind.DIRECTED)) repeat(150) {
            val g = randomGraph(rng, kind)
            val perm = (1..g.n).toMutableList().also { p -> for (i in p.indices.reversed()) { val j = rng.int(i + 1); val x = p[i]; p[i] = p[j]; p[j] = x } }
            val h = Graph(g.shape, g.edges().map { g.shape.edge(perm[it.u - 1], perm[it.v - 1]) })
            for (t in if (kind == GraphKind.DIRECTED) directed else global)
                assertEquals(t.name, Checker.value(g, Constraint(t)), Checker.value(h, Constraint(t)), 1e-9)
        }
    }

    @Test
    fun `ogni vincolo produce valore ed evidenza coerenti con la tavola`() {
        val rng = Prng(4)
        for (kind in GraphKind.entries) repeat(200) {
            val g = randomGraph(rng, kind)
            for (t in Generator.typesFor(kind)) {
                val e = Checker.evidence(g, Constraint(t, 1, 2, v = 3))
                Checker.reading(g, Constraint(t, 1, 2, v = 3))
                assertTrue("$t", e.edges.all { g.has(it) })
                assertTrue("$t", e.nodes.all { it in 1..g.n })
            }
        }
    }

    /** Un cammino evidenziato deve essere completo, continuo e numerato dal primo all'ultimo arco. */
    @Test
    fun `i cammini evidenziati sono completi e numerati in ordine`() {
        val rng = Prng(6)
        for (directed in listOf(false, true)) repeat(300) {
            val g = randomGraph(rng, if (directed) GraphKind.DIRECTED else GraphKind.UNDIRECTED)
            val a = 1 + rng.int(g.n)
            val b = 1 + (a + rng.int(g.n - 1)) % g.n
            val d = Metrics.distances(g, a)[b]
            val shortest = if (directed) ConstraintType.DIRECTED_SHORTEST_PATH else ConstraintType.SHORTEST_PATH
            val any = if (directed) ConstraintType.DIRECTED_PATH else ConstraintType.PATH
            fun follow(e: Evidence, length: Int) {
                assertEquals(length, e.edges.size)
                assertEquals((1..length).toList(), e.steps.values.sorted())
                var at = a
                for ((edge, _) in e.steps.entries.sortedBy { it.value }) {
                    assertTrue("$edge manca nel grafo", edge in g.edges())
                    assertTrue(edge.u == at || (!directed && edge.v == at))
                    at = if (edge.u == at) edge.v else edge.u
                }
                assertEquals(b, at)
            }
            if (d != INFINITE) follow(Checker.evidence(g, Constraint(shortest, a, b, v = d)), d)
            for (k in 2..4) if (Metrics.simplePath(g, a, b, k) != null) follow(Checker.evidence(g, Constraint(any, a, b, v = k)), k)
            if (!directed && d != INFINITE) {
                val e = Checker.evidence(g, Constraint(ConstraintType.SHORTEST_COUNT, a, b))
                assertEquals(e.edges.toSet(), e.steps.keys)
                assertEquals((1..d).toSet(), e.steps.values.toSet())
            }
        }
    }

    @Test
    fun `una verifica completa resta sotto i 16 millisecondi`() {
        val g = Graph(exam.shape, exam.shape.allowedEdges.filterIndexed { i, _ -> i % 9 < 4 })
        repeat(200) { Checker.checkAll(g, exam) }
        val t = System.nanoTime()
        repeat(100) { Checker.checkAll(g, exam); exam.constraints.forEach { Checker.evidence(g, it) } }
        assertTrue((System.nanoTime() - t) / 100 < 16_000_000)
    }
}
