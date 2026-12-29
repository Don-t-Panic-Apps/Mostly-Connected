package com.dontpanicapps.graphsudoku.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneratorTest {
    private val all = Metric.entries.toSet()

    @Test
    fun `mille semi per tipo - risolvibili, non banali, senza vincoli falsi`() {
        for (kind in GraphKind.entries) {
            val times = ArrayList<Long>()
            val sizes = sortedMapOf<Int, Int>()
            val metrics = sortedMapOf<Metric, Int>()
            for (seed in 1..1000) {
                val t = System.nanoTime()
                val l = Generator.generate(seed * 31, seed % 12, all, kind)
                times += (System.nanoTime() - t) / 1_000_000
                assertTrue("$kind $seed", Checker.isSolved(Graph(l.shape, l.solution), l))
                assertFalse("$kind $seed banale", Generator.isTrivial(l))
                assertTrue("$kind $seed", l.constraints.size >= 2 && l.maxEdges >= l.solution.size)
                sizes.merge(l.constraints.size, 1, Int::plus)
                l.metrics.forEach { metrics.merge(it, 1, Int::plus) }
            }
            times.sort()
            println("$kind: mediana ${times[500]} ms, 95° ${times[950]} ms, max ${times.last()} ms; vincoli $sizes; metriche $metrics")
        }
    }

    @Test
    fun `stesso seme, stesso livello`() {
        for (kind in GraphKind.entries) for (seed in 1..40)
            assertEquals(Generator.generate(seed, seed % 10, all, kind), Generator.generate(seed, seed % 10, all, kind))
    }

    /** Se questo test cambia, i livelli del giorno cambiano: aumentare [Generator.VERSION]. */
    @Test
    fun `impronta della versione del generatore`() {
        val print = GraphKind.entries.joinToString("|") { k ->
            Generator.generate(20270101, 5, all, k).let { l -> l.constraints.joinToString(",") { "${it.type.key}:${it.a}:${it.b}:${it.v}:${it.p}/${it.q}" } + "#" + l.maxEdges }
        }
        assertEquals(1, Generator.VERSION)
        assertEquals(FINGERPRINT, print)
    }

    @Test
    fun `il ripasso contiene la metrica richiesta`() {
        for (m in Metric.entries - Metric.BIPARTITE) for (seed in 1..8) {
            val l = Generator.generate(seed, 2, all, Generator.kindFor(m), focus = m)
            assertTrue("$m seme $seed", l.constraints.any { it.metric == m })
        }
    }

    @Test
    fun `usa solo le metriche gia incontrate`() {
        val known = setOf(Metric.EDGES, Metric.DEGREE, Metric.COMPONENTS, Metric.DENSITY)
        for (seed in 1..60) assertTrue(known.containsAll(Generator.generate(seed, seed % 8, known).metrics))
    }

    private companion object {
        const val FINGERPRINT =
            "deg:7:0:1:0/1,comps:0:0:2:0/1,dist:5:8:2:0/1,tri:0:0:0:0/1,cuts:0:0:3:0/1#7" +
                "|dens:0:0:0:3/14,dout:1:0:0:0/1,din:5:0:3:0/1,ddist:4:5:2:0/1#14" +
                "|comps:0:0:1:0/1,path:4:7:3:0/1,nsp:1:4:2:0/1,cdegmax:4:0:0:0/1,pdeg:2:0:2:0/1#8"
    }
}
