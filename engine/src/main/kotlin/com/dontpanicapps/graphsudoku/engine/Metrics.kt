package com.dontpanicapps.graphsudoku.engine

/** Distanza tra nodi non collegati, eccentricità e diametro di un grafo non connesso. */
const val INFINITE = Int.MAX_VALUE

/** Tutte le metriche del gioco. Le centralità sono sempre calcolate dentro la componente. */
object Metrics {

    fun possibleEdges(g: Graph): Int = when (g.shape.kind) {
        GraphKind.BIPARTITE -> g.shape.sideA.size * (g.n - g.shape.sideA.size)
        GraphKind.DIRECTED -> g.n * (g.n - 1)
        GraphKind.UNDIRECTED -> g.n * (g.n - 1) / 2
    }

    fun degree(g: Graph, v: Int) = g.adj[v].countOneBits()

    /** Maschera dei nodi raggiungibili da [s], ignorando il nodo [skip]. */
    internal fun reach(g: Graph, s: Int, skip: Int = 0): Int {
        val blocked = if (skip > 0) 1 shl skip else 0
        var seen = 1 shl s
        var front = seen
        while (front != 0) {
            var next = 0
            front.forEachBit { next = next or g.adj[it] }
            front = next and seen.inv() and blocked.inv()
            seen = seen or front
        }
        return seen
    }

    internal fun components(g: Graph, skip: Int = 0): List<Int> {
        val out = ArrayList<Int>()
        var done = if (skip > 0) 1 shl skip else 0
        for (i in 1..g.n) if (!(done hasBit i)) {
            val c = reach(g, i, skip)
            out.add(c)
            done = done or c
        }
        return out
    }

    fun distances(g: Graph, s: Int): IntArray {
        val d = IntArray(g.n + 1) { INFINITE }
        d[s] = 0
        var seen = 1 shl s
        var front = seen
        var k = 0
        while (front != 0) {
            var next = 0
            front.forEachBit { next = next or g.adj[it] }
            front = next and seen.inv()
            seen = seen or front
            k++
            front.forEachBit { d[it] = k }
        }
        return d
    }

    fun eccentricity(g: Graph, v: Int): Int {
        val d = distances(g, v)
        var m = 0
        for (i in 1..g.n) if (d[i] > m) m = d[i]
        return m
    }

    fun diameter(g: Graph): Int {
        var m = 0
        for (v in 1..g.n) {
            m = maxOf(m, eccentricity(g, v))
            if (m == INFINITE) break
        }
        return m
    }

    /** Un cammino semplice con esattamente [k] archi, oppure null. */
    fun simplePath(g: Graph, u: Int, v: Int, k: Int, seen: Int = 1 shl u): List<Int>? {
        if (k == 0) return if (u == v) listOf(u) else null
        if (u == v) return null
        (g.adj[u] and seen.inv()).forEachBit { w ->
            if (w != v || k == 1) simplePath(g, w, v, k - 1, seen or (1 shl w))?.let { return listOf(u) + it }
        }
        return null
    }

    fun shortestPath(g: Graph, u: Int, v: Int): List<Int>? {
        val d = distances(g.reversed(), v)
        if (d[u] == INFINITE) return null
        val p = mutableListOf(u)
        var x = u
        while (x != v) {
            x = g.adj[x].bits().first { d[it] == d[x] - 1 }
            p.add(x)
        }
        return p
    }

    fun shortestPathCount(g: Graph, u: Int, v: Int): Int {
        val d = distances(g, u)
        if (d[v] == INFINITE) return 0
        val s = IntArray(g.n + 1)
        s[u] = 1
        for (k in 0 until d[v]) for (i in 1..g.n) if (d[i] == k) g.adj[i].forEachBit { if (d[it] == k + 1) s[it] += s[i] }
        return s[v]
    }

    fun shortestPathEdges(g: Graph, u: Int, v: Int): List<Edge> {
        val a = distances(g, u)
        val b = distances(g.reversed(), v)
        if (a[v] == INFINITE) return emptyList()
        fun on(x: Int, y: Int) = a[x] != INFINITE && b[y] != INFINITE && a[x] + 1 + b[y] == a[v]
        return g.edges().filter { on(it.u, it.v) || (!g.directed && on(it.v, it.u)) }
    }

    internal fun neighbourLinks(g: Graph, v: Int): Int {
        var s = 0
        g.adj[v].forEachBit { s += (g.adj[it] and g.adj[v]).countOneBits() }
        return s / 2
    }

    fun triangles(g: Graph): Int {
        var s = 0
        for (v in 1..g.n) s += neighbourLinks(g, v)
        return s / 3
    }

    fun clustering(g: Graph, v: Int): Double {
        val d = degree(g, v)
        return if (d < 2) 0.0 else neighbourLinks(g, v) / (d * (d - 1) / 2.0)
    }

    fun isBridge(g: Graph, e: Edge): Boolean {
        if (!g.has(e)) return false
        g.flip(e)
        val split = !(reach(g, e.u) hasBit e.v)
        g.flip(e)
        return split
    }

    fun bridges(g: Graph) = g.edges().filter { isBridge(g, it) }

    fun articulationPoints(g: Graph): List<Int> {
        val base = components(g).size
        return (1..g.n).filter { g.adj[it] != 0 && components(g, it).size > base }
    }

    // --- Centralità -------------------------------------------------------------------------

    fun degreeCentrality(g: Graph): DoubleArray = perNode(g) { i, k -> if (k > 1) degree(g, i) / (k - 1.0) else 0.0 }

    fun closeness(g: Graph): DoubleArray = perNode(g) { i, k ->
        var s = 0
        for (x in distances(g, i)) if (x != INFINITE) s += x
        if (s > 0) (k - 1.0) / s else 0.0
    }

    /** Betweenness normalizzata su (k-1)(k-2)/2, con k nodi nella componente. */
    fun betweenness(g: Graph): DoubleArray {
        val raw = brandes(g).first
        return perNode(g) { i, k -> if (k > 2) raw[i] / ((k - 1) * (k - 2) / 2.0) else 0.0 }
    }

    /** Betweenness degli archi normalizzata su k(k-1)/2. */
    fun edgeBetweenness(g: Graph): Map<Edge, Double> {
        val raw = brandes(g).second
        return g.edges().associateWith { e ->
            val k = reach(g, e.u).countOneBits()
            raw[e.u][e.v] / (k * (k - 1) / 2.0)
        }
    }

    fun inDegreeCentrality(g: Graph): DoubleArray {
        val r = g.reversed()
        return perNode(g.undirected()) { i, k -> if (k > 1) degree(r, i) / (k - 1.0) else 0.0 }
    }

    private inline fun perNode(g: Graph, f: (Int, Int) -> Double): DoubleArray {
        val out = DoubleArray(g.n + 1)
        for (i in 1..g.n) out[i] = f(i, reach(g, i).countOneBits())
        return out
    }

    private fun brandes(g: Graph): Pair<DoubleArray, Array<DoubleArray>> {
        val n = g.n
        val nodes = DoubleArray(n + 1)
        val arcs = Array(n + 1) { DoubleArray(n + 1) }
        val order = IntArray(n)
        for (s in 1..n) {
            val d = distances(g, s)
            var len = 0
            for (k in 0 until n) for (i in 1..n) if (d[i] == k) order[len++] = i
            val sigma = DoubleArray(n + 1)
            val delta = DoubleArray(n + 1)
            sigma[s] = 1.0
            for (i in 0 until len) {
                val u = order[i]
                g.adj[u].forEachBit { if (d[it] == d[u] + 1) sigma[it] += sigma[u] }
            }
            for (i in len - 1 downTo 0) {
                val w = order[i]
                g.adj[w].forEachBit { u ->
                    if (d[u] == d[w] - 1) {
                        val x = sigma[u] / sigma[w] * (1 + delta[w])
                        delta[u] += x
                        arcs[minOf(u, w)][maxOf(u, w)] += x / 2
                    }
                }
                if (w != s) nodes[w] += delta[w] / 2
            }
        }
        return nodes to arcs
    }

    // --- Diretti ----------------------------------------------------------------------------

    internal fun strongComponents(g: Graph): List<Int> {
        val r = g.reversed()
        val out = ArrayList<Int>()
        var done = 0
        for (i in 1..g.n) if (!(done hasBit i)) {
            val c = reach(g, i) and reach(r, i)
            out.add(c)
            done = done or c
        }
        return out
    }

    fun reciprocated(g: Graph) = g.edges().filter { g.has(it.v, it.u) }

    fun isAcyclic(g: Graph) = strongComponents(g).size == g.n

    // --- Bipartiti --------------------------------------------------------------------------

    /** Una bipartizione (0/1 per nodo, indice 0 inutilizzato) oppure null se c'è un ciclo dispari. */
    fun twoColouring(g: Graph): IntArray? {
        val c = IntArray(g.n + 1) { -1 }
        for (s in 1..g.n) if (c[s] < 0) {
            val d = distances(g, s)
            for (i in 1..g.n) if (d[i] != INFINITE) c[i] = d[i] % 2
        }
        for (u in 1..g.n) g.adj[u].forEachBit { if (c[u] == c[it]) return null }
        return c
    }

    fun fourCycles(g: Graph): Int {
        var s = 0
        for (u in 1..g.n) for (v in u + 1..g.n) {
            val k = (g.adj[u] and g.adj[v]).countOneBits()
            s += k * (k - 1) / 2
        }
        return s / 2
    }

    internal fun inFourCycle(g: Graph, e: Edge): Boolean {
        (g.adj[e.u] and (1 shl e.v).inv()).forEachBit { w ->
            if ((g.adj[w] and g.adj[e.v]).countOneBits() > 1) return true
        }
        return false
    }

    /** Vicini di [a] nella proiezione sul suo insieme. */
    internal fun projectedNeighbours(g: Graph, a: Int): Int {
        var x = 0
        g.adj[a].forEachBit { x = x or g.adj[it] }
        return x and (1 shl a).inv()
    }

    fun projectedEdges(g: Graph): List<Edge> = buildList {
        g.sideMask.forEachBit { a -> projectedNeighbours(g, a).forEachBit { if (a < it) add(Edge(a, it)) } }
    }
}
