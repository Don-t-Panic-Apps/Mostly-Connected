package com.dontpanicapps.mostlyconnected.engine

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

    /**
     * Archi che escono dal gruppo sul totale dei gradi dei suoi nodi. È la forma semplificata degli esercizi: la definizione
     * standard divide per il minore tra i gradi del gruppo e quelli del resto. Con due gruppi il massimo delle due coincide.
     */
    fun conductance(c: Group): Reading.Ratio = Checker.ratio(c.outside, 2 * c.inside + c.outside)

    /** Modularità di Newman, raccolta per gruppi: dà lo stesso valore della somma su tutte le coppie. Il calcolo è in interi, così due divisioni uguali danno lo stesso numero. */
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

    // --- k-clique ---------------------------------------------------------------------------

    /** Clique di [k] nodi collegate se ne condividono k - 1: ogni gruppo di clique è una comunità. Possono sovrapporsi. */
    fun kCliques(g: Graph, k: Int): List<List<Int>> {
        val cliques = ArrayList<Int>()
        Metrics.subsets(g.n, k) { s -> if (s.bits().all { i -> (s and (1 shl i).inv() and g.adj[i].inv()) == 0 }) cliques += s }
        val left = cliques.toMutableList()
        val out = ArrayList<List<Int>>()
        while (left.isNotEmpty()) {
            val group = mutableListOf(left.removeAt(0))
            var i = 0
            while (i < group.size) {
                val near = left.filter { (it and group[i]).countOneBits() == k - 1 }
                left -= near.toSet()
                group += near
                i++
            }
            out += group.fold(0) { a, b -> a or b }.bits()
        }
        return out.sortedBy { it.joinToString("") { x -> "%02d".format(x) } }
    }

    // --- Label propagation ------------------------------------------------------------------

    /** L'etichetta più diffusa tra i vicini. In parità resta la propria, se è tra le più diffuse; altrimenti la prima in ordine alfabetico. */
    fun relabel(g: Graph, labels: List<Int>, i: Int): Int {
        val count = g.adj[i].bits().groupingBy { labels[it - 1] }.eachCount()
        val top = count.values.maxOrNull() ?: return labels[i - 1]
        val best = count.filterValues { it == top }.keys
        return if (labels[i - 1] in best) labels[i - 1] else best.min()
    }

    /** I nodi si aggiornano uno alla volta, in ordine di numero, finché nessuno cambia. Ogni cambio aumenta gli archi concordi: si finisce sempre. */
    fun propagate(g: Graph, start: List<Int>): List<Int> {
        val now = start.toMutableList()
        do {
            var moved = false
            for (i in 1..g.n) relabel(g, now, i).let { if (it != now[i - 1]) { now[i - 1] = it; moved = true } }
        } while (moved)
        return now
    }

    /** Tutti insieme: qui le etichette possono rimbalzare per sempre. */
    fun together(g: Graph, start: List<Int>, steps: Int): List<Int> {
        var now = start
        repeat(steps) { now = (1..g.n).map { relabel(g, now, it) } }
        return now
    }

    // --- Confronto tra divisioni ------------------------------------------------------------

    /** Informazione mutua normalizzata sulla media delle entropie: 1 se le divisioni coincidono, 0 se sono indipendenti. */
    fun nmi(a: List<Int>, b: List<Int>): Double {
        val n = a.size.toDouble()
        fun entropy(x: List<Any>) = -x.groupingBy { it }.eachCount().values.sumOf { (it / n) * StrictMath.log(it / n) }
        val ha = entropy(a)
        val hb = entropy(b)
        if (ha + hb < Checker.EPS) return 1.0
        return (2 * (ha + hb - entropy(a.zip(b))) / (ha + hb)).coerceIn(0.0, 1.0)
    }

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
