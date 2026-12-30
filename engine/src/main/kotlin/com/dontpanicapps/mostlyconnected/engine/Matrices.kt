package com.dontpanicapps.mostlyconnected.engine

import kotlin.math.abs

/** Matrici di una rete. Righe e colonne partono da zero: la riga i riguarda il nodo i + 1. */
object Matrices {
    fun adjacency(g: Graph): List<List<Int>> = List(g.n) { i -> List(g.n) { j -> if (i != j && g.has(i + 1, j + 1)) 1 else 0 } }

    fun laplacian(g: Graph): List<List<Int>> = adjacency(g).mapIndexed { i, row -> row.mapIndexed { j, x -> if (i == j) row.sum() else -x } }

    /** Le passeggiate di due passi tra ogni coppia. */
    fun square(m: List<List<Int>>): List<List<Int>> = m.map { row -> m.indices.map { j -> row.indices.sumOf { row[it] * m[it][j] } } }

    /** Nodi sulle righe, iperarchi sulle colonne. */
    fun incidence(n: Int, sets: List<List<Int>>): List<List<Int>> = List(n) { i -> sets.map { if (i + 1 in it) 1 else 0 } }

    /** Due iperarchi sono collegati se hanno almeno un nodo in comune. */
    fun line(sets: List<List<Int>>): List<List<Int>> =
        sets.indices.map { i -> sets.indices.map { j -> if (i != j && sets[i].any { it in sets[j] }) 1 else 0 } }

    /** Il grafo scritto nei bit di [mask], un bit per ogni arco ammesso. */
    fun unpack(shape: Shape, mask: Int): Graph = Graph(shape, shape.allowedEdges.filterIndexed { i, _ -> mask hasBit i })
    fun pack(g: Graph): Int = g.shape.allowedEdges.foldIndexed(0) { i, m, e -> if (g.has(e)) m or (1 shl i) else m }

    /** Componenti i cui nodi non sono vicini nell'ordine dato. */
    fun broken(g: Graph, order: List<Int>): Int = Metrics.components(g).count { c ->
        val at = c.bits().map { order.indexOf(it) }
        at.max() - at.min() != at.size - 1
    }

    /** Autovalori e autovettori del laplaciano, dal più piccolo. Metodo di Jacobi: bastano poche passate su matrici così piccole. */
    fun spectrum(g: Graph): List<Pair<Double, List<Double>>> {
        val n = g.n
        val a = Array(n) { i -> DoubleArray(n) { j -> laplacian(g)[i][j].toDouble() } }
        val v = Array(n) { i -> DoubleArray(n) { j -> if (i == j) 1.0 else 0.0 } }
        repeat(30) {
            for (p in 0 until n) for (q in p + 1 until n) {
                if (abs(a[p][q]) < 1e-14) continue
                val theta = (a[q][q] - a[p][p]) / (2 * a[p][q])
                val t = (if (theta >= 0) 1 else -1) / (abs(theta) + StrictMath.sqrt(theta * theta + 1))
                val c = 1 / StrictMath.sqrt(t * t + 1)
                val s = t * c
                for (k in 0 until n) { val x = a[k][p]; val y = a[k][q]; a[k][p] = c * x - s * y; a[k][q] = s * x + c * y }
                for (k in 0 until n) { val x = a[p][k]; val y = a[q][k]; a[p][k] = c * x - s * y; a[q][k] = s * x + c * y }
                for (k in 0 until n) { val x = v[k][p]; val y = v[k][q]; v[k][p] = c * x - s * y; v[k][q] = s * x + c * y }
            }
        }
        return (0 until n).sortedBy { a[it][it] }.map { j -> a[j][j] to List(n) { v[it][j] } }
    }

    /** Il secondo autovettore, con il nodo 1 dalla parte positiva: il segno complessivo è arbitrario. */
    fun fiedler(g: Graph): List<Double> = spectrum(g)[1].second.let { x -> if (x[0] < 0) x.map { -it } else x }

    // --- Domande su una matrice già scritta -------------------------------------------------

    enum class Answer { YES_NO, NODE, NUMBER }

    fun kind(t: ConstraintType): Answer = when (t) {
        ConstraintType.ASK_DIRECTED, ConstraintType.ASK_LOOPS, ConstraintType.ASK_ISOLATED -> Answer.YES_NO
        ConstraintType.ASK_EDGES, ConstraintType.ASK_LAPLACIAN_DEGREE, ConstraintType.ASK_LAPLACIAN_EDGES, ConstraintType.ASK_ZERO_EIGENVALUES -> Answer.NUMBER
        else -> Answer.NODE
    }

    /** Le risposte giuste: più di una se c'è parità. Un self-loop conta una volta in entrata e una in uscita. */
    fun answers(m: List<List<Int>>, c: Constraint): Set<Int> {
        val n = m.size
        val rows = m.map { it.sum() }
        val cols = List(n) { j -> m.sumOf { it[j] } }
        fun yes(b: Boolean) = setOf(if (b) 1 else 0)
        fun top(x: List<Int>) = x.indices.filter { x[it] == x.max() }.map { it + 1 }.toSet()
        fun low(x: List<Int>) = x.indices.filter { x[it] == x.min() }.map { it + 1 }.toSet()
        val total = rows.zip(cols) { a, b -> a + b }
        return when (c.type) {
            ConstraintType.ASK_DIRECTED -> yes((0 until n).any { i -> (0 until n).any { m[i][it] != m[it][i] } })
            ConstraintType.ASK_LOOPS -> yes((0 until n).any { m[it][it] != 0 })
            ConstraintType.ASK_ISOLATED -> yes(total.any { it == 0 })
            ConstraintType.ASK_EDGES -> setOf(if (0 in answers(m, Constraint(ConstraintType.ASK_DIRECTED))) rows.sum() / 2 else rows.sum())
            ConstraintType.ASK_OUT_MAX -> top(rows)
            ConstraintType.ASK_OUT_MIN -> low(rows)
            ConstraintType.ASK_IN_MAX -> top(cols)
            ConstraintType.ASK_IN_MIN -> low(cols)
            ConstraintType.ASK_TOTAL_MAX -> top(total)
            ConstraintType.ASK_TOTAL_MIN -> low(total)
            ConstraintType.ASK_LAPLACIAN_DEGREE -> setOf(m[c.a - 1][c.a - 1])
            ConstraintType.ASK_LAPLACIAN_EDGES -> setOf((0 until n).sumOf { m[it][it] } / 2)
            else -> {
                val shape = Shape(n)
                setOf(Metrics.components(Graph(shape, shape.allowedEdges.filter { m[it.u - 1][it.v - 1] != 0 })).size)
            }
        }
    }

    // --- Caselle da riempire ----------------------------------------------------------------

    /** La matrice che il giocatore deve scrivere. */
    fun target(level: Level): List<List<Int>> {
        val g = Graph(level.shape, level.given)
        return when (level.constraints.first().type) {
            ConstraintType.WRITE_LAPLACIAN -> laplacian(g)
            ConstraintType.WRITE_SQUARE -> square(adjacency(g))
            ConstraintType.WRITE_INCIDENCE -> incidence(level.shape.n, level.setting.sets)
            ConstraintType.WRITE_LINE -> line(level.setting.sets)
            else -> adjacency(g)
        }
    }

    /** I valori che una casella può assumere, in ordine di tocco. */
    fun values(level: Level, row: Int, col: Int): List<Int> = when (level.constraints.first().type) {
        ConstraintType.WRITE_LAPLACIAN -> if (row == col) (0 until level.shape.n).toList() else listOf(0, -1)
        ConstraintType.WRITE_SQUARE -> (0 until level.shape.n).toList()
        else -> listOf(0, 1)
    }
}
