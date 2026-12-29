package com.dontpanicapps.graphsudoku.engine

/** Metriche insegnate dal gioco: ognuna ha una scheda interattiva. L'ordine è quello della campagna. */
enum class Metric(val key: String, val world: Int) {
    EDGES("edges", 1), DEGREE("deg", 1), DENSITY("dens", 1), COMPONENTS("comps", 1),
    SHORTEST_PATH("dist", 2), PATH("path", 2), SHORTEST_COUNT("nsp", 2), ECCENTRICITY("ecc", 2), DIAMETER("diam", 2),
    TRIANGLES("tri", 3), CLUSTERING("cc", 3), BRIDGE("bridge", 3), ARTICULATION("cut", 3),
    DEGREE_CENTRALITY("cdeg", 4), CLOSENESS("clo", 4), BETWEENNESS("bet", 4), EDGE_BETWEENNESS("ebet", 4),
    DIRECTED("dir", 5), DIRECTED_PATH("dpath", 5), STRONG_COMPONENTS("scc", 5), RECIPROCITY("rec", 5), ACYCLIC("dag", 5),
    BIPARTITE("bip", 6), FOUR_CYCLES("sq", 6), PROJECTION("proj", 6);

    companion object {
        private val byKey = entries.associateBy { it.key }
        fun of(key: String) = byKey[key] ?: error("Metrica sconosciuta: $key")
    }
}

/** Tipi di vincolo. [key] è il nome usato nei file dei livelli. */
enum class ConstraintType(val key: String, val metric: Metric) {
    EDGES("edges", Metric.EDGES),
    DEGREE("deg", Metric.DEGREE),
    DENSITY("dens", Metric.DENSITY),
    COMPONENTS("comps", Metric.COMPONENTS),
    SEPARATED("sep", Metric.COMPONENTS),
    SHORTEST_PATH("dist", Metric.SHORTEST_PATH),
    PATH("path", Metric.PATH),
    SHORTEST_COUNT("nsp", Metric.SHORTEST_COUNT),
    ECCENTRICITY("ecc", Metric.ECCENTRICITY),
    DIAMETER("diam", Metric.DIAMETER),
    TRIANGLES("tri", Metric.TRIANGLES),
    CLUSTERING("cc", Metric.CLUSTERING),
    IS_BRIDGE("bridge", Metric.BRIDGE),
    BRIDGES("bridges", Metric.BRIDGE),
    IS_ARTICULATION("cut", Metric.ARTICULATION),
    ARTICULATIONS("cuts", Metric.ARTICULATION),
    DEGREE_MAX("cdegmax", Metric.DEGREE_CENTRALITY),
    DEGREE_MIN("cdegmin", Metric.DEGREE_CENTRALITY),
    CLOSENESS_MAX("clomax", Metric.CLOSENESS),
    CLOSENESS_MIN("clomin", Metric.CLOSENESS),
    CLOSENESS_ONE("clo1", Metric.CLOSENESS),
    BETWEENNESS_MAX("betmax", Metric.BETWEENNESS),
    BETWEENNESS_ZERO("bet0", Metric.BETWEENNESS),
    EDGE_BETWEENNESS_MAX("ebetmax", Metric.EDGE_BETWEENNESS),
    EDGE_BETWEENNESS_MIN("ebetmin", Metric.EDGE_BETWEENNESS),
    OUT_DEGREE("dout", Metric.DIRECTED),
    IN_DEGREE("din", Metric.DIRECTED),
    IN_DEGREE_MAX("dinmax", Metric.DIRECTED),
    DIRECTED_SHORTEST_PATH("ddist", Metric.DIRECTED_PATH),
    DIRECTED_PATH("dpath", Metric.DIRECTED_PATH),
    UNREACHABLE("nor", Metric.DIRECTED_PATH),
    WEAK_COMPONENTS("wcc", Metric.STRONG_COMPONENTS),
    STRONG_COMPONENTS("scc", Metric.STRONG_COMPONENTS),
    SAME_STRONG("same", Metric.STRONG_COMPONENTS),
    RECIPROCITY("rec", Metric.RECIPROCITY),
    ACYCLIC("dag", Metric.ACYCLIC),
    IS_BIPARTITE("isbip", Metric.BIPARTITE),
    FOUR_CYCLES("sq", Metric.FOUR_CYCLES),
    PROJECTED_EDGES("proj", Metric.PROJECTION),
    PROJECTED_DEGREE("pdeg", Metric.PROJECTION);

    /** Vincoli di massimo o minimo, che ammettono la parità. */
    val isRanking: Boolean
        get() = this in RANKINGS

    companion object {
        private val byKey = entries.associateBy { it.key }
        fun of(key: String) = byKey[key] ?: error("Vincolo sconosciuto: $key")
        private val RANKINGS by lazy {
            setOf(
                DEGREE_MAX, DEGREE_MIN, CLOSENESS_MAX, CLOSENESS_MIN, BETWEENNESS_MAX,
                EDGE_BETWEENNESS_MAX, EDGE_BETWEENNESS_MIN, IN_DEGREE_MAX,
            )
        }
    }
}

/**
 * Un vincolo: tipo, nodi coinvolti ([a], [b], 0 se assenti) e valore richiesto,
 * intero ([v]) oppure frazione ([p]/[q]).
 */
data class Constraint(
    val type: ConstraintType,
    val a: Int = 0,
    val b: Int = 0,
    val v: Int = 0,
    val p: Int = 0,
    val q: Int = 1,
) {
    val nodes: List<Int> get() = listOf(a, b).filter { it > 0 }
    val metric: Metric get() = type.metric
}

/** Un livello. [solution] dimostra solo che il livello è risolvibile: non serve mai a giudicare il giocatore. */
data class Level(
    val id: String,
    val shape: Shape,
    val maxEdges: Int,
    val constraints: List<Constraint>,
    val solution: List<Edge>,
) {
    init {
        require(solution.all { it == shape.edge(it.u, it.v) }) { "$id: archi non normalizzati" }
    }

    val metrics: List<Metric> get() = constraints.map { it.metric }.distinct()
}
