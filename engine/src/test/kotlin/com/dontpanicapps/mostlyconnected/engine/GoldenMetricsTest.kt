package com.dontpanicapps.mostlyconnected.engine

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1200 grafi casuali con valori verificati contro networkx. */
class GoldenMetricsTest {
    @Test
    fun `tutte le metriche coincidono con i valori di riferimento`() {
        val text = checkNotNull(javaClass.getResource("/golden_metrics.json")).readText()
        val cases = Json.parseToJsonElement(text).jsonArray
        assertEquals(1200, cases.size)
        val covered = mutableSetOf<String>()
        for (case in cases) {
            val o = case.jsonObject
            val side = (o["sideA"] as? JsonArray)?.map { it.jsonPrimitive.int }?.toSet().orEmpty()
            val shape = Shape(o.getValue("nodes").jsonPrimitive.int, o.getValue("mode").jsonPrimitive.content == "dir", side)
            val g = Graph(shape, o.getValue("edges").jsonArray.map { e -> Edge(e.jsonArray[0].jsonPrimitive.int, e.jsonArray[1].jsonPrimitive.int) })
            for ((key, expected) in o.getValue("values").jsonObject) {
                covered += key
                val actual = Checker.value(g, Constraint(ConstraintType.of(key), a = 1, b = 2, v = 3))
                assertEquals("$key su ${g.edges()}", expected.jsonPrimitive.double, if (actual.isInfinite()) -1.0 else actual, 1e-9)
            }
        }
        assertTrue(covered.isNotEmpty())
        assertEquals(ConstraintType.entries.filter { it.play == Play.BUILD }.map { it.key }.toSet(), covered + newMeasures() + setOf("prmax", "er", "pk", "apl", "aplmax", "ccmin", "rew", "ba", "m_from", "katz", "katzmax") +
            // Verificate in StructuresTest.
            setOf("span", "ksize", "cor1", "kmax", "mch", "mout", "mjoin", "ffl", "fbl", "chi", "nu", "cfg", "nav", "egoe", "egog"))
    }

    private fun cases(name: String) = Json.parseToJsonElement(checkNotNull(javaClass.getResource("/$name")).readText()).jsonArray.map { it.jsonObject }
    private fun newMeasures() = cases("golden_new_metrics.json").flatMap { it.getValue("values").jsonObject.keys }.toSet() - setOf("cyc4", "cyc5")

    /** Cicli, percorsi, affinità, resilienza e previsioni: valori calcolati direttamente con networkx. */
    @Test
    fun `le nuove misure coincidono con networkx`() {
        val all = cases("golden_new_metrics.json")
        assertEquals(500, all.size)
        for (o in all) {
            val n = o.getValue("nodes").jsonPrimitive.int
            val g = Graph(Shape(n, typeB = o.getValue("typeB").jsonArray.map { it.jsonPrimitive.int }.toSet()), o.getValue("edges").jsonArray.map { e -> Edge(e.jsonArray[0].jsonPrimitive.int, e.jsonArray[1].jsonPrimitive.int) })
            for ((key, expected) in o.getValue("values").jsonObject) {
                val c = Constraint(ConstraintType.of(if (key.startsWith("cyc")) "cyc" else key), 1, 2, v = key.removePrefix("cyc").toIntOrNull() ?: 3)
                assertEquals("$key su ${g.edges()}", expected.jsonPrimitive.double, Checker.value(g, c), 1e-9)
            }
        }
    }

    private fun JsonObject.ints(key: String) = getValue(key).jsonArray.map { it.jsonPrimitive.int }
    private fun JsonObject.num(key: String) = getValue(key).jsonPrimitive.double

    /** k-clique da networkx, spettro da numpy, il resto da una seconda implementazione in Python. */
    @Test
    fun `matrici, algoritmi ed epidemie coincidono con Python`() {
        for (c in cases("golden_twenty.json")) {
            val g = Graph(Shape(c.getValue("n").jsonPrimitive.int), c.getValue("edges").jsonArray.map { e -> e.jsonArray.map { it.jsonPrimitive.int }.let { Edge(minOf(it[0], it[1]), maxOf(it[0], it[1])) } })
            fun table(key: String) = c.getValue(key).jsonArray.map { r -> r.jsonArray.map { it.jsonPrimitive.int } }
            fun check(name: String, expected: Any, actual: Any) = org.junit.Assert.assertEquals("$name ${g.edges()}", expected, actual)
            check("k-clique", table("kcl").toSet(), Communities.kCliques(g, 3).map { it.sorted() }.toSet())
            check("A2", table("a2"), Matrices.square(Matrices.adjacency(g)))
            // Katz a due passi: la somma pesata delle passeggiate, lette dalle matrici di numpy.
            val a1 = Matrices.adjacency(g)
            for (i in 1..g.n) org.junit.Assert.assertEquals(a1[i - 1].sum() / 2.0 + table("a2")[i - 1].sum() / 4.0, Checker.value(g, Constraint(ConstraintType.KATZ, a = i)), 1e-9)
            check("L", table("lap"), Matrices.laplacian(g))
            val spectrum = Matrices.spectrum(g)
            c.getValue("spectrum").jsonArray.forEachIndexed { i, v -> org.junit.Assert.assertEquals(v.jsonPrimitive.content.toDouble(), spectrum[i].first, 1e-6) }
            // Ogni autovettore soddisfa Lx = λx.
            val l = Matrices.laplacian(g)
            for ((value, x) in spectrum) for (i in l.indices) org.junit.Assert.assertEquals(value * x[i], l[i].indices.sumOf { l[i][it] * x[it] }, 1e-6)
            check("LPA", c.ints("lpa"), Communities.propagate(g, c.ints("start")))
            check("sincrona", c.ints("sync"), Communities.together(g, c.ints("start"), 3))
            org.junit.Assert.assertEquals(c.num("nmi"), Communities.nmi(c.ints("start"), c.ints("other")), 1e-9)
            check("SIR", c.ints("sir"), Contagion.infectedAt(g, listOf(1), 3, 2, again = false).sorted())
            check("SIS", c.ints("sis"), Contagion.infectedAt(g, listOf(1), 3, 1, again = true).sorted())
        }
    }

    /** Gruppi, modelli, contagi, tempo e ipergrafi: valori calcolati in Python, con networkx dove esiste. */
    @Test
    fun `le misure dei mondi avanzati coincidono con i valori di riferimento`() {
        val all = cases("golden_worlds.json")
        assertTrue(all.size > 250)
        for (o in all) {
            val n = o.ints("colours").size
            val edges = o.getValue("edges").jsonArray.map { e -> Edge(e.jsonArray[0].jsonPrimitive.int, e.jsonArray[1].jsonPrimitive.int) }
            val g = Graph(Shape(n), edges)
            val colours = o.ints("colours")
            assertEquals(o.num("modularity"), Communities.modularity(g, colours), 1e-9)
            val groups = Communities.groups(g, colours)
            o.getValue("conductance").jsonArray.forEachIndexed { i, x -> assertEquals(x.jsonPrimitive.double, Communities.conductance(groups[i]).let { it.p.toDouble() / it.q }, 1e-9) }
            fun value(t: ConstraintType, a: Int = 0, v: Int = 0) = Checker.value(g, Constraint(t, a, v = v))
            assertEquals(o.num("apl"), value(ConstraintType.AVERAGE_DISTANCE).let { if (it.isInfinite()) -1.0 else it }, 1e-9)
            assertEquals(o.num("acc"), value(ConstraintType.AVERAGE_CLUSTERING_MIN), 1e-9)
            assertEquals(o.num("pk2"), value(ConstraintType.DEGREE_SHARE, v = 2), 1e-9)
            assertEquals(o.num("ba1"), value(ConstraintType.ATTACHMENT, a = 1), 1e-9)
            assertEquals(o.getValue("busiest").jsonArray.map { it.jsonArray.map { x -> x.jsonPrimitive.int } }, Communities.busiest(g).map { listOf(it.u, it.v) }.sortedWith(compareBy({ it[0] }, { it[1] })))
            val times = edges.zip(o.ints("times")).toMap()
            val timed = o.getValue("timed").jsonObject
            assertEquals(timed.keys.map { it.toInt() }.sorted(), Temporal.reached(n, times, 1))
            for ((b, best) in timed) {
                val paths = Temporal.paths(times, 1, b.toInt()).map { p -> p.zipWithNext { x, y -> g.shape.edge(x, y) } }
                assertEquals(best.jsonArray.map { it.jsonPrimitive.int }, listOf(ConstraintType.FOREMOST, ConstraintType.FASTEST, ConstraintType.FEWEST_STEPS).map { t -> paths.minOf { Temporal.cost(times, it, t) } })
            }
            val (p, q) = o.ints("quota")
            assertEquals(o.ints("cascade"), Contagion.threshold(g, listOf(1), p, q).let { t -> (1..n).filter { t[it] != INFINITE } })
            val sets = o.getValue("sets").jsonArray.map { it.jsonArray.map { x -> x.jsonPrimitive.int } }
            for (s in 1..2) assertEquals(o.num("d$s").toInt(), Hypergraph.distance(sets, 1, 2, s).let { if (it == INFINITE) -1 else it })
            assertEquals(o.num("projection").toInt(), Hypergraph.projection(sets).size)
            assertEquals(o.num("open").toInt(), Hypergraph.triples(sets, closed = false).size)
            assertEquals(o.num("closed").toInt(), Hypergraph.triples(sets, closed = true).size)
        }
    }

    @Test
    fun `il PageRank coincide con networkx`() {
        for (o in cases("golden_pagerank.json")) {
            val n = o.getValue("nodes").jsonPrimitive.int
            val g = Graph(Shape(n, directed = true), o.getValue("edges").jsonArray.map { e -> Edge(e.jsonArray[0].jsonPrimitive.int, e.jsonArray[1].jsonPrimitive.int) })
            val expected = o.getValue("rank").jsonArray.map { it.jsonPrimitive.double }
            val actual = Metrics.pageRank(g)
            for (i in 1..n) assertEquals("nodo $i su ${g.edges()}", expected[i - 1], actual[i], 1e-10)
            assertEquals(expected.max() - expected[0], Checker.value(g, Constraint(ConstraintType.PAGERANK_MAX, 1)), 1e-10)
        }
    }

    /** L'esempio del corso: r = (Σe_ii − Σa_i²) / (1 − Σa_i²). */
    @Test
    fun `omofilia con l'indice di Newman`() {
        val shape = Shape(6, typeB = setOf(4, 5, 6))
        val split = Graph(shape, listOf(Edge(1, 2), Edge(2, 3), Edge(4, 5), Edge(5, 6)))
        assertEquals("Solo archi tra simili", 1.0, Metrics.mixing(split).let { (p, q) -> p.toDouble() / q }, 1e-12)
        val mixed = Graph(shape, listOf(Edge(1, 4), Edge(2, 5), Edge(3, 6)))
        assertEquals("Solo archi tra diversi, in parti uguali", -1.0, Metrics.mixing(mixed).let { (p, q) -> p.toDouble() / q }, 1e-12)
        assertEquals("Un solo tipo collegato", 0, Metrics.mixing(Graph(shape, listOf(Edge(1, 2)))).second)
    }
}
