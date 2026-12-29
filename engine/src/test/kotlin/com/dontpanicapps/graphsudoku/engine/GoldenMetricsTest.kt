package com.dontpanicapps.graphsudoku.engine

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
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
        assertEquals(ConstraintType.entries.map { it.key }.toSet(), covered)
        assertTrue(covered.isNotEmpty())
    }
}
