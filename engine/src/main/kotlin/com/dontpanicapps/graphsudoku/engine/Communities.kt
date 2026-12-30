package com.dontpanicapps.graphsudoku.engine

/** Misure su una divisione in gruppi. `colours[i - 1]` è il gruppo del nodo i, da 1. */
object Communities {
    /** Due gruppi di istanti diversi si corrispondono se il loro Jaccard è almeno 1/3. */
    const val MATCH_P = 1
    const val MATCH_Q = 3

    /** Archi interni, archi verso l'esterno e nodi di un gruppo. */
    data class Group(val id: Int, val nodes: List<Int>, val inside: Int, val outside: Int)

    fun groups(g: Graph, colours: List<Int>): List<Group> = colours.distinct().sorted().map { k ->
        val mask = maskOf(colours, k)
        var inside = 0
        var outside = 0
        mask.forEachBit { inside += (g.adj[it] and mask).countOneBits(); outside += (g.adj[it] and mask.inv()).countOneBits() }
        Group(k, mask.bits(), inside / 2, outside)
    }

    internal fun maskOf(colours: List<Int>, k: Int) = colours.foldIndexed(0) { i, m, c -> if (c == k) m or (1 shl i + 1) else m }

    /** Archi interni su archi interni possibili. Un gruppo di un solo nodo non ne ha: vale 0. */
    fun density(c: Group): Reading.Ratio = c.nodes.size.let { n -> if (n < 2) Reading.Ratio(0, 1) else Checker.ratio(c.inside, n * (n - 1) / 2) }

    /** Archi che escono dal gruppo sul totale dei gradi dei suoi nodi. */
    fun conductance(c: Group): Reading.Ratio = Checker.ratio(c.outside, 2 * c.inside + c.outside)

    /** Modularità di Newman. Il calcolo è in interi, così due divisioni uguali danno lo stesso numero. */
    fun modularity(g: Graph, colours: List<Int>): Double {
        val m = g.edgeCount
        if (m == 0) return 0.0
        var x = 0
        for (k in 1..colours.max()) {
            val mask = maskOf(colours, k)
            var inside = 0
            var degree = 0
            mask.forEachBit { inside += (g.adj[it] and mask).countOneBits(); degree += g.adj[it].countOneBits() }
            x += 2 * m * inside - degree * degree
        }
        return x / (4.0 * m * m)
    }

    /** Tutte le divisioni in al più [k] gruppi, senza contare due volte quelle che differiscono solo per i nomi. */
    fun forEachDivision(n: Int, k: Int, f: (List<Int>) -> Unit) {
        val c = IntArray(n)
        fun go(i: Int, used: Int) {
            if (i == n) return f(c.toList())
            for (x in 1..minOf(k, used + 1)) { c[i] = x; go(i + 1, maxOf(used, x)) }
        }
        go(0, 0)
    }

    /** La divisione con modularità più alta: esaustiva, per grafi piccoli. */
    fun best(g: Graph, k: Int): Pair<Double, List<Int>> {
        var best = -1.0
        var at = List(g.n) { 1 }
        forEachDivision(g.n, k) { c -> modularity(g, c).let { if (it > best + Checker.EPS) { best = it; at = c } } }
        return best to at
    }

    // --- Nel tempo --------------------------------------------------------------------------

    fun jaccard(before: List<Int>, a: Int, after: List<Int>, b: Int): Reading.Ratio {
        val x = maskOf(before, a)
        val y = maskOf(after, b)
        return Checker.ratio((x and y).countOneBits(), (x or y).countOneBits())
    }

    private fun matches(before: List<Int>, a: Int, after: List<Int>, b: Int) =
        jaccard(before, a, after, b).let { it.p * MATCH_Q >= it.q * MATCH_P && it.p > 0 }

    /** Gruppi di adesso che ne continuano almeno due di prima. */
    fun merges(before: List<Int>, after: List<Int>) = after.distinct().filter { b -> before.distinct().count { matches(before, it, after, b) } > 1 }
    /** Gruppi di prima continuati da almeno due di adesso. */
    fun splits(before: List<Int>, after: List<Int>) = before.distinct().filter { a -> after.distinct().count { matches(before, a, after, it) } > 1 }
    fun births(before: List<Int>, after: List<Int>) = after.distinct().filter { b -> before.distinct().none { matches(before, it, after, b) } }
    fun deaths(before: List<Int>, after: List<Int>) = before.distinct().filter { a -> after.distinct().none { matches(before, a, after, it) } }
    fun changed(before: List<Int>, after: List<Int>) = before.indices.filter { before[it] != after[it] }.map { it + 1 }

    // --- Girvan e Newman --------------------------------------------------------------------

    /** Gli archi con betweenness più alta. */
    fun busiest(g: Graph): List<Edge> {
        // Il traffico non è normalizzato: a rete divisa si confrontano archi di componenti diverse.
        val all = Metrics.edgeTraffic(g)
        val best = all.values.maxOrNull() ?: return emptyList()
        return all.filterValues { best - it < Checker.EPS }.keys.toList()
    }

    /** Il primo taglio che non toccava uno degli archi più attraversati in quel momento, oppure -1. */
    fun wrongCut(g: Graph, cuts: List<Edge>): Int {
        val now = Graph(g.shape, g.edges())
        cuts.forEachIndexed { i, e -> if (e !in busiest(now)) return i; now.flip(e) }
        return -1
    }
}
