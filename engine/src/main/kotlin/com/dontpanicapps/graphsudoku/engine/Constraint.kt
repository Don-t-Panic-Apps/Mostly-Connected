package com.dontpanicapps.graphsudoku.engine

/** Metriche insegnate dal gioco: ognuna ha una scheda interattiva. L'ordine è quello della campagna. */
enum class Metric(val key: String, val world: Int) {
    EDGES("edges", 1), DEGREE("deg", 1), AVERAGE_DEGREE("kavg", 1), DENSITY("dens", 1),
    SHORTEST_PATH("dist", 2), PATH("path", 2), COMPONENTS("comps", 2), SHORTEST_COUNT("nsp", 2), ECCENTRICITY("ecc", 2), DIAMETER("diam", 2),
    CYCLE("cyc", 3), TREE("tree", 3), EULER("euler", 3), HAMILTON("ham", 3),
    TRIANGLES("tri", 4), CLUSTERING("cc", 4), BRIDGE("bridge", 4), ARTICULATION("cut", 4),
    DEGREE_CENTRALITY("cdeg", 5), CLOSENESS("clo", 5), BETWEENNESS("bet", 5), EDGE_BETWEENNESS("ebet", 5), HARMONIC("har", 5),
    HOMOPHILY("hom", 6), TIE_STRENGTH("tie", 6), CLOSURE("closure", 6), ASSORTATIVITY("assort", 6),
    EDGE_FAULTS("econn", 7), NODE_FAULTS("nconn", 7), ATTACK("giant", 7),
    COMMON_NEIGHBOURS("cn", 8), JACCARD("jac", 8), PREFERENTIAL("pa", 8), ADAMIC_ADAR("aa", 8),
    DIRECTED("dir", 9), DIRECTED_PATH("dpath", 9), STRONG_COMPONENTS("scc", 9), RECIPROCITY("rec", 9), ACYCLIC("dag", 9), PAGERANK("pr", 9),
    BIPARTITE("bip", 10), FOUR_CYCLES("sq", 10), PROJECTION("proj", 10);

    companion object {
        private val byKey = entries.associateBy { it.key }
        fun of(key: String) = byKey[key] ?: error("Metrica sconosciuta: $key")
    }
}

/**
 * I modi di giocare un livello.
 * - [BUILD]: si costruisce un grafo che rispetti i vincoli.
 * - [TRACE]: il grafo è dato e si percorre senza staccare il dito.
 * - [ATTACK]: il grafo è dato e si tolgono pochi nodi o archi per frammentarlo.
 * - [PREDICT]: il grafo è dato e si indica l'arco mancante che ogni misura prevede.
 */
enum class Play { BUILD, TRACE, ATTACK, PREDICT }

/** Tipi di vincolo. [key] è il nome usato nei file dei livelli. */
enum class ConstraintType(val key: String, val metric: Metric, val play: Play = Play.BUILD) {
    EDGES("edges", Metric.EDGES),
    DEGREE("deg", Metric.DEGREE),
    AVERAGE_DEGREE("kavg", Metric.AVERAGE_DEGREE),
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
    HARMONIC_MAX("harmax", Metric.HARMONIC),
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
    PAGERANK_MAX("prmax", Metric.PAGERANK),
    IS_BIPARTITE("isbip", Metric.BIPARTITE),
    FOUR_CYCLES("sq", Metric.FOUR_CYCLES),
    PROJECTED_EDGES("proj", Metric.PROJECTION),
    PROJECTED_DEGREE("pdeg", Metric.PROJECTION),

    HAS_CYCLE("cyc", Metric.CYCLE),
    IS_TREE("tree", Metric.TREE),
    LEAVES("leaves", Metric.TREE),
    EULER_PATH("eupath", Metric.EULER),
    EULER_CYCLE("eucyc", Metric.EULER),
    HAMILTON_PATH("hampath", Metric.HAMILTON),
    HAMILTON_CYCLE("hamcyc", Metric.HAMILTON),
    SAME_TYPE("hom", Metric.HOMOPHILY),
    HOMOPHILIC("homhi", Metric.HOMOPHILY),
    HETEROPHILIC("homlo", Metric.HOMOPHILY),
    OVERLAP("ovl", Metric.TIE_STRENGTH),
    IS_LOCAL_BRIDGE("lbridge", Metric.TIE_STRENGTH),
    LOCAL_BRIDGES("lbridges", Metric.TIE_STRENGTH),
    TRANSITIVITY("trans", Metric.CLOSURE),
    ASSORTATIVE("asspos", Metric.ASSORTATIVITY),
    DISASSORTATIVE("assneg", Metric.ASSORTATIVITY),
    EDGE_CONNECTIVITY("econn", Metric.EDGE_FAULTS),
    NODE_CONNECTIVITY("nconn", Metric.NODE_FAULTS),
    GIANT_WITHOUT("giant", Metric.ATTACK),
    ROBUST("robust", Metric.ATTACK),
    COMMON_NEIGHBOURS("cn", Metric.COMMON_NEIGHBOURS),
    COMMON_MAX("cnmax", Metric.COMMON_NEIGHBOURS),
    JACCARD("jac", Metric.JACCARD),
    JACCARD_MAX("jacmax", Metric.JACCARD),
    PREFERENTIAL("pa", Metric.PREFERENTIAL),
    PREFERENTIAL_MAX("pamax", Metric.PREFERENTIAL),
    ADAMIC_MAX("aamax", Metric.ADAMIC_ADAR),

    TRACE_EVERY_EDGE("t_euler", Metric.EULER, Play.TRACE),
    TRACE_EVERY_NODE("t_ham", Metric.HAMILTON, Play.TRACE),
    TRACE_CYCLE("t_cyc", Metric.CYCLE, Play.TRACE),
    TRACE_CLOSED("t_closed", Metric.CYCLE, Play.TRACE),
    TRACE_FROM("t_from", Metric.PATH, Play.TRACE),
    TRACE_TO("t_to", Metric.PATH, Play.TRACE),
    ATTACK_GIANT("a_giant", Metric.ATTACK, Play.ATTACK),
    ATTACK_SEPARATE("a_sep", Metric.ATTACK, Play.ATTACK),
    PREDICT_COMMON("p_cn", Metric.COMMON_NEIGHBOURS, Play.PREDICT),
    PREDICT_JACCARD("p_jac", Metric.JACCARD, Play.PREDICT),
    PREDICT_PREFERENTIAL("p_pa", Metric.PREFERENTIAL, Play.PREDICT),
    PREDICT_ADAMIC("p_aa", Metric.ADAMIC_ADAR, Play.PREDICT);

    /** Punteggio di previsione a cui si riferisce il vincolo. */
    val score: Metrics.Score?
        get() = when (metric) {
            Metric.COMMON_NEIGHBOURS -> Metrics.Score.COMMON_NEIGHBOURS
            Metric.JACCARD -> Metrics.Score.JACCARD
            Metric.PREFERENTIAL -> Metrics.Score.PREFERENTIAL
            Metric.ADAMIC_ADAR -> Metrics.Score.ADAMIC_ADAR
            else -> null
        }

    /** "La coppia a-b ha il punteggio più alto tra quelle non collegate". */
    val isPairMax: Boolean get() = this == COMMON_MAX || this == JACCARD_MAX || this == PREFERENTIAL_MAX || this == ADAMIC_MAX

    /** Vincoli di massimo o minimo, che ammettono la parità. */
    val isRanking: Boolean
        get() = this in RANKINGS

    companion object {
        private val byKey = entries.associateBy { it.key }
        fun of(key: String) = byKey[key] ?: error("Vincolo sconosciuto: $key")
        private val RANKINGS by lazy {
            setOf(
                DEGREE_MAX, DEGREE_MIN, CLOSENESS_MAX, CLOSENESS_MIN, BETWEENNESS_MAX,
                EDGE_BETWEENNESS_MAX, EDGE_BETWEENNESS_MIN, IN_DEGREE_MAX, HARMONIC_MAX, PAGERANK_MAX,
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

/** Le mosse del giocatore quando il grafo è dato. */
data class Marks(
    /** [Play.TRACE]: i nodi toccati, in ordine. */
    val trail: List<Int> = emptyList(),
    /** [Play.ATTACK]: nodi tolti. */
    val nodes: List<Int> = emptyList(),
    /** [Play.ATTACK]: archi tolti. */
    val edges: List<Edge> = emptyList(),
    /** [Play.PREDICT]: per ogni vincolo, la coppia indicata. */
    val pairs: Map<Int, Edge> = emptyMap(),
)

/** Un livello. [solution] e [answer] dimostrano solo che è risolvibile: non servono mai a giudicare il giocatore. */
data class Level(
    val id: String,
    val shape: Shape,
    /** Archi disponibili; con [Play.ATTACK], quante rimozioni sono concesse. */
    val maxEdges: Int,
    val constraints: List<Constraint>,
    val solution: List<Edge>,
    val play: Play = Play.BUILD,
    /** Il grafo di partenza, quando è dato. */
    val given: List<Edge> = emptyList(),
    val answer: Marks = Marks(),
    /** Con [Play.ATTACK]: si tolgono archi invece di nodi. */
    val cutsEdges: Boolean = false,
    /** Posizioni consigliate, da 0 a 1; vuoto per la disposizione automatica. */
    val layout: List<Pair<Float, Float>> = emptyList(),
) {
    init {
        require((solution + given).all { it == shape.edge(it.u, it.v) }) { "$id: archi non normalizzati" }
        require(constraints.all { it.type.play == play }) { "$id: vincoli di un altro gioco" }
        require(layout.isEmpty() || layout.size == shape.n) { "$id: posizioni incomplete" }
    }

    val metrics: List<Metric> get() = constraints.map { it.metric }.distinct()
}
