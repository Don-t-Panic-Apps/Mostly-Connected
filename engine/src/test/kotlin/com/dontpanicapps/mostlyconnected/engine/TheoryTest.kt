package com.dontpanicapps.mostlyconnected.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** I conti degli esercizi confrontati con le definizioni standard riportate nelle schede. */
class TheoryTest {
    private val nets = (1..300).map { s ->
        val rng = Prng(s * 7919)
        val n = 4 + rng.int(6)
        val edges = (1..n).flatMap { a -> (a + 1..n).filter { rng.int(100) < 45 }.map { Edge(a, it) } }
        Graph(Shape(n), edges) to List(n) { 1 + rng.int(3) }
    }.filter { it.first.edgeCount > 1 }

    private fun degree(g: Graph, i: Int) = g.adj[i].countOneBits()
    private fun linked(g: Graph, i: Int, j: Int) = g.edges().any { it.u == minOf(i, j) && it.v == maxOf(i, j) }

    /** Somma su tutte le coppie, con il delta di Kronecker. */
    private fun modularity(g: Graph, c: List<Int>): Double {
        val m2 = 2.0 * g.edgeCount
        return (1..g.n).sumOf { i -> (1..g.n).sumOf { j -> if (c[i - 1] == c[j - 1]) (if (linked(g, i, j)) 1.0 else 0.0) - degree(g, i) * degree(g, j) / m2 else 0.0 } } / m2
    }

    @Test
    fun `la modularita per gruppi e quella standard`() {
        for ((g, c) in nets) assertEquals(modularity(g, c), Communities.modularity(g, c), 1e-9)
    }

    @Test
    fun `con due gruppi la conduttanza piu alta e quella standard`() {
        var checked = 0
        for ((g, c) in nets) {
            val two = c.map { if (it == 3) 1 else it }
            val inside = (1..g.n).filter { two[it - 1] == 1 }.sumOf { degree(g, it) }
            val smaller = minOf(inside, 2 * g.edgeCount - inside)
            if (smaller == 0) continue
            val cut = g.edges().count { two[it.u - 1] != two[it.v - 1] }
            val shown = Communities.groups(g, two).map(Communities::conductance).maxOf { it.p.toDouble() / it.q }
            assertEquals(cut.toDouble() / smaller, shown, 1e-9); checked++
        }
        assertTrue(checked > 100)
    }

    /** ΔQ = k(i→C)/m − k(i)·K(C)/(2m²), per un nodo ancora da solo. */
    @Test
    fun `il guadagno di Louvain e quello della scheda`() {
        for ((g, _) in nets) {
            val alone = (1..g.n).toList()
            val e = g.edges().first()
            val m = g.edgeCount.toDouble()
            val joined = alone.map { if (it == e.u) e.v else it }
            assertEquals(1 / m - degree(g, e.u) * degree(g, e.v) / (2 * m * m), Communities.modularity(g, joined) - Communities.modularity(g, alone), 1e-9)
        }
    }
}
