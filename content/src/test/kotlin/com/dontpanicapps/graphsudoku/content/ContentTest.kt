package com.dontpanicapps.graphsudoku.content

import com.dontpanicapps.graphsudoku.engine.Checker
import com.dontpanicapps.graphsudoku.engine.Constraint
import com.dontpanicapps.graphsudoku.engine.Edge
import com.dontpanicapps.graphsudoku.engine.Generator
import com.dontpanicapps.graphsudoku.engine.Graph
import com.dontpanicapps.graphsudoku.engine.Metric
import com.dontpanicapps.graphsudoku.engine.Prng
import com.dontpanicapps.graphsudoku.engine.Shape
import com.dontpanicapps.graphsudoku.engine.Solver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentTest {
    @Test
    fun `sei mondi da dieci livelli con identificativi ordinati`() {
        assertEquals((1..6).toList(), Content.worlds.map { it.id })
        for (w in Content.worlds) assertEquals((1..10).map { "${w.id}-$it" }, w.levels.map { it.id })
    }

    @Test
    fun `ogni livello ha una soluzione valida entro il budget`() {
        for (l in Content.levels) assertTrue(l.id, Checker.isSolved(Graph(l.shape, l.solution), l))
    }

    @Test
    fun `ogni metrica usata ha una scheda e compare nel suo mondo`() {
        assertEquals(Metric.entries.toSet(), Content.tutorials.keys)
        for (w in Content.worlds) for (l in w.levels) for (m in l.metrics) {
            assertNotNull("${l.id} $m", Content.tutorials[m])
            assertTrue("${l.id} usa $m troppo presto", m.world <= w.id)
        }
        assertEquals("Ogni metrica compare in campagna", Metric.entries.toSet(), Content.levels.flatMap { it.metrics }.toSet())
    }

    @Test
    fun `nessun livello introduce piu di due metriche nuove`() {
        val seen = mutableSetOf<Metric>()
        for (l in Content.levels) {
            val fresh = l.metrics - seen
            assertTrue("${l.id}: $fresh", fresh.size <= 2)
            seen += fresh
        }
    }

    @Test
    fun `le schede partono irrisolte e si possono risolvere`() {
        for (t in Content.tutorials.values) {
            assertFalse(t.metric.name, Checker.isSatisfied(Graph(t.shape, t.edges), t.goal))
            val level = com.dontpanicapps.graphsudoku.engine.Level("t", t.shape, t.shape.allowedEdges.size, listOf(t.goal), emptyList())
            assertNotNull(t.metric.name, Solver.solve(level, Prng(1), start = t.edges))
        }
    }

    @Test
    fun `gli archi di schede e soluzioni sono normalizzati e senza doppioni`() {
        val all = Content.tutorials.values.map { Triple(it.metric.name, it.shape, it.edges) } + Content.levels.map { Triple(it.id, it.shape, it.solution) }
        for ((name, shape, edges) in all) {
            assertEquals(name, edges, edges.map { shape.edge(it.u, it.v) })
            assertEquals(name, edges.size, edges.toSet().size)
            assertTrue(name, edges.all { shape.allows(it.u, it.v) })
        }
    }

    /** L'interfaccia colora un arco solo se compare identico tra quelli disegnati. */
    @Test
    fun `ogni evidenza usa archi disegnati sulla tavola`() {
        fun check(name: String, shape: Shape, edges: List<Edge>, c: Constraint) {
            val e = Checker.evidence(Graph(shape, edges), c)
            assertTrue("$name ${c.type}: ${e.edges - edges.toSet()}", edges.containsAll(e.edges + e.steps.keys + e.edgeValues.keys))
        }
        for (t in Content.tutorials.values) {
            check(t.metric.name, t.shape, t.edges, t.goal)
            for (e in t.edges) check(t.metric.name, t.shape, t.edges - e, t.goal)
        }
        for (l in Content.levels) for (c in l.constraints) for (k in 0..l.solution.size) check(l.id, l.shape, l.solution.take(k), c)
    }

    @Test
    fun `dal secondo mondo nessun livello e banale, tranne quelli di esordio`() {
        val allowed = setOf("2-4") // l'anello è proprio la scoperta richiesta
        for (l in Content.levels) if (Content.worldOf(l.id) > 1 && l.id !in allowed) assertFalse(l.id, Generator.isTrivial(l))
    }

    @Test
    fun `stima della difficolta della campagna`() {
        for (w in Content.worlds) println("Mondo ${w.id}: " + w.levels.joinToString(" ") { "%.1f".format(Solver.difficulty(it)) })
    }
}
