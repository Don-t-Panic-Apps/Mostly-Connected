package com.dontpanicapps.mostlyconnected.engine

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

    fun components(g: Graph, skip: Int = 0): List<Int> {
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

    /** Media degli inversi delle distanze da tutti gli altri nodi; chi non è raggiungibile conta zero. Vale per tutta la rete. */
    fun harmonic(g: Graph) = DoubleArray(g.n + 1) { i ->
        if (i == 0 || g.n < 2) 0.0 else distances(g, i).let { d -> (1..g.n).sumOf { if (it == i || d[it] == INFINITE) 0.0 else 1.0 / d[it] } / (g.n - 1) }
    }

    /**
     * Centralità di Katz fermata a due passi, con α = 1/2: metà del grado più un quarto dei gradi dei vicini.
     * Restituisce il numeratore, con denominatore 4: tutti i valori sono frazioni esatte.
     */
    fun katzQuarters(g: Graph, i: Int): Int = 2 * degree(g, i) + g.adj[i].bits().sumOf { degree(g, it) }

    fun katz(g: Graph) = DoubleArray(g.n + 1) { i -> if (i == 0) 0.0 else katzQuarters(g, i) / 4.0 }

    const val DAMPING = 0.85

    /**
     * PageRank con ripartenza: x = (1-d)/n + d·Σ x_j/uscite_j. Chi non ha uscite distribuisce a tutti.
     * Si risolve il sistema lineare: a differenza delle iterazioni, il risultato è lo stesso fino all'ultima cifra utile.
     */
    fun pageRank(g: Graph): DoubleArray {
        val n = g.n
        val a = Array(n) { i -> DoubleArray(n + 1) { j -> if (j == n) (1 - DAMPING) / n else if (i == j) 1.0 else 0.0 } }
        for (j in 0 until n) {
            val out = degree(g, j + 1)
            for (i in 0 until n) a[i][j] -= if (out == 0) DAMPING / n else if (g.has(j + 1, i + 1)) DAMPING / out else 0.0
        }
        for (k in 0 until n) {
            val pivot = (k until n).maxBy { StrictMath.abs(a[it][k]) }
            val t = a[k]; a[k] = a[pivot]; a[pivot] = t
            for (i in 0 until n) if (i != k) {
                val f = a[i][k] / a[k][k]
                if (f != 0.0) for (j in k..n) a[i][j] -= f * a[k][j]
            }
        }
        return DoubleArray(n + 1) { if (it == 0) 0.0 else a[it - 1][n] / a[it - 1][it - 1] }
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

    /** Quanti cammini minimi passano da ogni arco, senza normalizzare: si può confrontare anche tra componenti. */
    fun edgeTraffic(g: Graph): Map<Edge, Double> = brandes(g).second.let { raw -> g.edges().associateWith { raw[it.u][it.v] } }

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

    // --- Cicli e percorsi -------------------------------------------------------------------

    /** Un ciclo semplice con esattamente [k] archi: nodi in ordine, con il primo ripetuto alla fine. */
    fun cycleOf(g: Graph, k: Int): List<Int>? {
        if (k < 3) return null
        // Il nodo più piccolo del ciclo fa da partenza: ogni ciclo si cerca una volta sola.
        for (s in 1..g.n) {
            val lower = (1 shl s) - 1
            g.adj[s].forEachBit { v ->
                if (v > s) simplePath(g, v, s, k - 1, lower or (1 shl v))?.let { return listOf(s) + it }
            }
        }
        return null
    }

    fun anyCycle(g: Graph): List<Int>? = (3..g.n).firstNotNullOfOrNull { cycleOf(g, it) }

    fun isTree(g: Graph) = g.edgeCount == g.n - 1 && components(g).size == 1

    fun leaves(g: Graph) = (1..g.n).filter { degree(g, it) == 1 }

    fun oddNodes(g: Graph) = (1..g.n).filter { degree(g, it) % 2 == 1 }

    /** Archi tutti nella stessa componente: i nodi isolati non contano. */
    private fun edgesTogether(g: Graph) = g.edgeCount > 0 && components(g).count { it.countOneBits() > 1 } == 1

    fun hasEulerPath(g: Graph) = edgesTogether(g) && oddNodes(g).size <= 2
    fun hasEulerCycle(g: Graph) = edgesTogether(g) && oddNodes(g).isEmpty()

    /** Un percorso che usa ogni arco una volta sola (Hierholzer), oppure null. */
    fun eulerPath(g: Graph, from: Int = 0): List<Int>? {
        if (!hasEulerPath(g)) return null
        val odd = oddNodes(g)
        val start = if (from > 0) from else odd.firstOrNull() ?: (1..g.n).first { degree(g, it) > 0 }
        if (degree(g, start) == 0 || (odd.isNotEmpty() && start !in odd)) return null
        val left = g.adj.copyOf()
        val stack = ArrayDeque(listOf(start))
        val out = ArrayList<Int>()
        while (stack.isNotEmpty()) {
            val u = stack.last()
            if (left[u] == 0) out.add(stack.removeLast())
            else {
                val v = left[u].countTrailingZeroBits()
                left[u] = left[u] and (1 shl v).inv()
                left[v] = left[v] and (1 shl u).inv()
                stack.addLast(v)
            }
        }
        return out.reversed()
    }

    /** `ends[insieme]` = nodi in cui può finire un cammino che visita esattamente quell'insieme partendo da [from]. */
    private fun hamiltonTable(g: Graph, from: Int): IntArray {
        val ends = IntArray(1 shl g.n)
        for (i in 1..g.n) if (from == 0 || i == from) ends[1 shl (i - 1)] = 1 shl i
        for (set in 1 until ends.size) ends[set].forEachBit { u ->
            (g.adj[u] and (set shl 1).inv()).forEachBit { v -> ends[set or (1 shl (v - 1))] = ends[set or (1 shl (v - 1))] or (1 shl v) }
        }
        return ends
    }

    /** Un cammino che visita ogni nodo una volta sola, con estremi facoltativi, oppure null. */
    fun hamiltonPath(g: Graph, from: Int = 0, to: Int = 0): List<Int>? {
        val ends = hamiltonTable(g, from)
        var set = ends.size - 1
        val last = if (to > 0) ends[set] and (1 shl to) else ends[set]
        if (last == 0) return null
        var v = last.countTrailingZeroBits()
        val out = mutableListOf(v)
        while (set.countOneBits() > 1) {
            set = set and (1 shl (v - 1)).inv()
            v = (ends[set] and g.adj[v]).countTrailingZeroBits()
            out.add(v)
        }
        return out.reversed()
    }

    fun hasHamiltonPath(g: Graph) = hamiltonTable(g, 0).last() != 0
    fun hasHamiltonCycle(g: Graph) = g.n >= 3 && hamiltonTable(g, 1).last() and g.adj[1] != 0

    /** Un ciclo che visita ogni nodo, con il primo ripetuto alla fine. */
    fun hamiltonCycle(g: Graph): List<Int>? = if (!hasHamiltonCycle(g)) null else cycleOf(g, g.n)

    // --- Affinità e legami ------------------------------------------------------------------

    internal fun sameType(shape: Shape, e: Edge) = (e.u in shape.typeB) == (e.v in shape.typeB)
    fun sameTypeEdges(g: Graph) = g.edges().filter { sameType(g.shape, it) }

    /**
     * Indice di mescolanza di Newman per i due tipi: r = (Σe_ii − Σa_i²) / (1 − Σa_i²), con e_ii quota di archi
     * interni al tipo i e a_i quota di estremi di arco sul tipo i. Numeratore e denominatore sono interi; denominatore
     * zero se tutti gli archi toccano un solo tipo.
     */
    fun mixing(g: Graph): Pair<Int, Int> {
        val ends = 2 * g.edgeCount
        val b = (1..g.n).filter { it in g.shape.typeB }.sumOf { degree(g, it) }
        val chance = b * b + (ends - b) * (ends - b)
        return 2 * sameTypeEdges(g).size * ends - chance to ends * ends - chance
    }

    /** Correlazione tra i gradi agli estremi degli archi; null se tutti gli estremi hanno lo stesso grado. */
    fun assortativity(g: Graph): Double? {
        val m = g.edgeCount
        if (m == 0) return null
        var product = 0L
        var sum = 0L
        var squares = 0L
        for (e in g.edges()) {
            val x = degree(g, e.u).toLong()
            val y = degree(g, e.v).toLong()
            product += x * y; sum += x + y; squares += x * x + y * y
        }
        // Tutto in interi fino all'ultimo: la varianza nulla si riconosce esattamente.
        val spread = 2L * m * squares - sum * sum
        return if (spread == 0L) null else (4L * m * product - sum * sum).toDouble() / spread
    }

    internal fun common(g: Graph, a: Int, b: Int) = g.adj[a] and g.adj[b]

    /** Amici in comune sul totale degli amici, esclusi i due estremi: la forza di un legame. */
    internal fun overlap(g: Graph, a: Int, b: Int): Pair<Int, Int> {
        val all = (g.adj[a] or g.adj[b]) and ((1 shl a) or (1 shl b)).inv()
        return common(g, a, b).countOneBits() to all.countOneBits()
    }

    fun isLocalBridge(g: Graph, e: Edge) = g.has(e) && common(g, e.u, e.v) == 0
    fun localBridges(g: Graph) = g.edges().filter { isLocalBridge(g, it) }

    /** Coppie di vicini di uno stesso nodo. */
    internal fun openAndClosedTriples(g: Graph): Int = (1..g.n).sumOf { degree(g, it).let { d -> d * (d - 1) / 2 } }

    // --- Resilienza -------------------------------------------------------------------------

    /** La componente più grande tolti i nodi in [removed] (maschera). */
    internal fun giant(g: Graph, removed: Int = 0): Int {
        var best = 0
        var done = removed
        for (i in 1..g.n) if (!(done hasBit i)) {
            var seen = 1 shl i
            var front = seen
            while (front != 0) {
                var next = 0
                front.forEachBit { next = next or g.adj[it] }
                front = next and seen.inv() and removed.inv()
                seen = seen or front
            }
            done = done or seen
            best = maxOf(best, seen.countOneBits())
        }
        return best
    }

    fun giantWithout(g: Graph, node: Int) = giant(g, 1 shl node)

    /** Il guasto singolo peggiore: quanto resta della componente più grande. */
    fun worstLoss(g: Graph) = (1..g.n).minOf { giantWithout(g, it) }

    /** Il più piccolo insieme di nodi che, tolto, disconnette il resto. Null se il grafo è completo. */
    fun nodeCut(g: Graph): List<Int>? {
        for (k in 0..g.n - 2) subsets(g.n, k) { set -> if (giant(g, set) < g.n - k) return set.bits() }
        return null
    }

    fun nodeConnectivity(g: Graph) = nodeCut(g)?.size ?: (g.n - 1)

    /** Il più piccolo insieme di archi che, tolto, disconnette il grafo: prova ogni divisione in due gruppi. */
    fun edgeCut(g: Graph): List<Edge> {
        var best = Int.MAX_VALUE
        var side = 0
        for (half in 0 until (1 shl (g.n - 1)) - 1) {
            val s = (half shl 2) or 2
            var k = 0
            s.forEachBit { k += (g.adj[it] and s.inv()).countOneBits() }
            if (k < best) { best = k; side = s }
        }
        return g.edges().filter { (side hasBit it.u) != (side hasBit it.v) }
    }

    fun edgeConnectivity(g: Graph) = if (g.n < 2) 0 else edgeCut(g).size

    internal inline fun subsets(n: Int, k: Int, f: (Int) -> Unit) {
        if (k == 0) return f(0)
        var x = (1 shl k) - 1
        val end = 1 shl n
        while (x < end) {
            f(x shl 1)
            // Prossima maschera con lo stesso numero di bit (Gosper).
            val low = x and -x
            val up = x + low
            x = (((up xor x) ushr 2) / low) or up
        }
    }

    /** Quanto distano a e b senza l'arco che li unisce: almeno 3 se è un ponte locale, infinito se è un ponte. */
    fun span(g: Graph, a: Int, b: Int): Int = distances(Graph(g.shape, g.edges() - g.shape.edge(a, b)), a)[b]

    // --- Previsione di legami ---------------------------------------------------------------

    enum class Score { COMMON_NEIGHBOURS, JACCARD, PREFERENTIAL, ADAMIC_ADAR }

    fun score(g: Graph, s: Score, a: Int, b: Int): Double = when (s) {
        Score.COMMON_NEIGHBOURS -> common(g, a, b).countOneBits().toDouble()
        Score.JACCARD -> (g.adj[a] or g.adj[b]).countOneBits().let { if (it == 0) 0.0 else common(g, a, b).countOneBits().toDouble() / it }
        Score.PREFERENTIAL -> (degree(g, a) * degree(g, b)).toDouble()
        Score.ADAMIC_ADAR -> {
            var x = 0.0
            common(g, a, b).forEachBit { x += 1 / StrictMath.log(degree(g, it).toDouble()) }
            x
        }
    }

    /** Punteggio di tutte le coppie non collegate. */
    fun scores(g: Graph, s: Score): Map<Edge, Double> =
        g.shape.allowedEdges.filterNot { g.has(it) }.associateWith { score(g, s, it.u, it.v) }

    /** Somma delle distanze tra tutte le coppie, oppure [INFINITE] se il grafo non è connesso. */
    fun totalDistance(g: Graph): Int {
        var sum = 0
        for (u in 1..g.n) {
            val d = distances(g, u)
            for (v in (if (g.directed) 1 else u + 1)..g.n) if (d[v] == INFINITE) return INFINITE else sum += d[v]
        }
        return sum
    }

    /** L'anello di partenza di Watts e Strogatz: ogni nodo legato ai [k] più vicini, metà per lato. */
    fun ring(n: Int, k: Int): List<Edge> =
        (1..n).flatMap { i -> (1..k / 2).map { s -> val j = (i + s - 1) % n + 1; Edge(minOf(i, j), maxOf(i, j)) } }.distinct()
}
