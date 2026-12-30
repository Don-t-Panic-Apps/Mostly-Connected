package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Shape
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/** Posizione sulla tavola, da 0 a 1 in entrambe le direzioni. */
data class Point(val x: Float, val y: Float)

object Layout {
    /** Nodi in cerchio, oppure in due colonne se bipartito. */
    fun initial(shape: Shape): List<Point> {
        if (shape.sideA.isNotEmpty()) return columns(shape, shape.sideA.sorted(), (1..shape.n).filter { it !in shape.sideA })
        return (0 until shape.n).map {
            val a = -PI / 2 + it * 2 * PI / shape.n
            Point((0.5 + 0.5 * cos(a)).toFloat(), (0.5 + 0.5 * sin(a)).toFloat())
        }
    }

    private fun columns(shape: Shape, left: List<Int>, right: List<Int>) = (1..shape.n).map { i ->
        val side = if (i in left) left else right
        Point(if (side === left) 0.1f else 0.9f, (side.indexOf(i) + 0.5f) / side.size)
    }

    /** Riordina il disegno: molle sugli archi e repulsione tra i nodi; per i bipartiti riduce gli incroci. */
    fun arrange(shape: Shape, edges: List<Edge>): List<Point> {
        if (shape.sideA.isNotEmpty()) return untangle(shape, edges)
        val n = shape.n
        val start = initial(shape)
        val x = DoubleArray(n) { start[it].x.toDouble() }
        val y = DoubleArray(n) { start[it].y.toDouble() }
        val k = 0.9 / kotlin.math.sqrt(n.toDouble())
        val rounds = 300
        for (r in 0 until rounds) {
            val dx = DoubleArray(n)
            val dy = DoubleArray(n)
            for (i in 0 until n) for (j in 0 until n) if (i != j) {
                val ux = x[i] - x[j]
                val uy = y[i] - y[j]
                val d = max(0.01, hypot(ux, uy))
                val f = k * k / (d * d)
                dx[i] += ux * f; dy[i] += uy * f
            }
            for (e in edges) {
                val i = e.u - 1
                val j = e.v - 1
                val ux = x[i] - x[j]
                val uy = y[i] - y[j]
                val f = hypot(ux, uy) / k
                dx[i] -= ux * f; dy[i] -= uy * f
                dx[j] += ux * f; dy[j] += uy * f
            }
            val heat = 0.1 * (1 - r / rounds.toDouble())
            for (i in 0 until n) {
                // Una lieve attrazione al centro tiene vicine le componenti separate.
                dx[i] -= (x[i] - 0.5) * 0.6; dy[i] -= (y[i] - 0.5) * 0.6
                val d = max(1e-6, hypot(dx[i], dy[i]))
                val step = minOf(d, heat)
                x[i] += dx[i] / d * step; y[i] += dy[i] / d * step
            }
        }
        val w = max(1e-6, x.max() - x.min())
        val h = max(1e-6, y.max() - y.min())
        return (0 until n).map { Point(((x[it] - x.min()) / w).toFloat(), ((y[it] - y.min()) / h).toFloat()) }
    }

    private fun untangle(shape: Shape, edges: List<Edge>): List<Point> {
        var left = shape.sideA.sorted()
        var right = (1..shape.n).filter { it !in shape.sideA }
        fun order(side: List<Int>, other: List<Int>) = side.sortedBy { v ->
            val near = edges.filter { it.touches(v) }.map { other.indexOf(if (it.u == v) it.v else it.u) }
            if (near.isEmpty()) Double.MAX_VALUE else near.average()
        }
        repeat(6) {
            right = order(right, left)
            left = order(left, right)
        }
        return columns(shape, left, right)
    }
}
