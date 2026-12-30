package com.dontpanicapps.mostlyconnected.engine

/** Arco tra due nodi. Nei grafi non diretti è sempre normalizzato con [u] < [v]. */
data class Edge(val u: Int, val v: Int) {
    fun touches(node: Int) = u == node || v == node
    override fun toString() = "$u-$v"
}

/** Tipo di grafo: cambia gli archi ammessi e le metriche applicabili. */
enum class GraphKind { UNDIRECTED, DIRECTED, BIPARTITE }

/**
 * Descrizione della tavola: numero di nodi (1..n), verso degli archi e, per i bipartiti,
 * i nodi del primo insieme.
 */
data class Shape(
    val n: Int,
    val directed: Boolean = false,
    val sideA: Set<Int> = emptySet(),
    /** Nodi del secondo tipo, per omofilia ed eterofilia. Non limita gli archi ammessi. */
    val typeB: Set<Int> = emptySet(),
) {
    init {
        require(n in 1..MAX_NODES) { "Numero di nodi non valido: $n" }
        require(!directed || sideA.isEmpty()) { "Un grafo diretto non può avere due insiemi" }
        require(sideA.all { it in 1..n } && typeB.all { it in 1..n })
    }

    val kind: GraphKind
        get() = when {
            directed -> GraphKind.DIRECTED
            sideA.isNotEmpty() -> GraphKind.BIPARTITE
            else -> GraphKind.UNDIRECTED
        }

    fun edge(a: Int, b: Int) = if (directed || a < b) Edge(a, b) else Edge(b, a)

    fun allows(a: Int, b: Int) =
        a != b && a in 1..n && b in 1..n && (sideA.isEmpty() || (a in sideA) != (b in sideA))

    /** Archi ammessi, in ordine fisso: da questo ordine dipende il determinismo del generatore. */
    val allowedEdges: List<Edge> by lazy {
        buildList {
            for (u in 1..n) for (v in (if (directed) 1 else u + 1)..n) if (allows(u, v)) add(Edge(u, v))
        }
    }

    companion object {
        const val MAX_NODES = 12
    }
}

/** Grafo semplice con adiacenza a maschere di bit: adatto a pochi nodi e a moltissime valutazioni. */
class Graph(val shape: Shape, edges: Iterable<Edge> = emptyList()) {
    val n get() = shape.n
    val directed get() = shape.directed

    /** `adj[i]` = vicini di i (successori, se diretto). */
    internal val adj = IntArray(shape.n + 1)
    internal val sideMask = shape.sideA.fold(0) { m, i -> m or (1 shl i) }

    init {
        for (e in edges) {
            require(shape.allows(e.u, e.v)) { "Arco non ammesso: $e" }
            if (!has(e.u, e.v)) flip(e.u, e.v)
        }
    }

    fun has(u: Int, v: Int) = adj[u] shr v and 1 == 1
    fun has(e: Edge) = has(e.u, e.v)

    fun flip(u: Int, v: Int) {
        adj[u] = adj[u] xor (1 shl v)
        if (!directed) adj[v] = adj[v] xor (1 shl u)
    }

    fun flip(e: Edge) = flip(e.u, e.v)

    val edgeCount: Int
        get() {
            var s = 0
            for (i in 1..n) s += adj[i].countOneBits()
            return if (directed) s else s / 2
        }

    fun edges(): List<Edge> = shape.allowedEdges.filter { has(it) }

    fun reversed(): Graph =
        if (!directed) this else Graph(shape).also { r -> forEachArc { u, v -> r.adj[v] = r.adj[v] or (1 shl u) } }

    fun undirected(): Graph =
        if (!directed) this
        else Graph(Shape(n)).also { r ->
            forEachArc { u, v ->
                r.adj[u] = r.adj[u] or (1 shl v)
                r.adj[v] = r.adj[v] or (1 shl u)
            }
        }

    private inline fun forEachArc(f: (Int, Int) -> Unit) {
        for (u in 1..n) adj[u].forEachBit { f(u, it) }
    }
}

internal inline fun Int.forEachBit(f: (Int) -> Unit) {
    var x = this
    while (x != 0) {
        f(x.countTrailingZeroBits())
        x = x and (x - 1)
    }
}

internal fun Int.bits(): List<Int> = buildList { this@bits.forEachBit { add(it) } }
internal infix fun Int.hasBit(i: Int) = this shr i and 1 == 1
