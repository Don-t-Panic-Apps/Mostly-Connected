package com.dontpanicapps.mostlyconnected.engine

/** Metriche insegnate dal gioco: ognuna ha una scheda interattiva. L'ordine è quello della campagna. */
enum class Metric(val key: String, val world: Int, /** Solo una scheda da leggere, senza lezione né livelli: si apre insieme alla misura che la precede. */ val note: Boolean = false) {
    EDGES("edges", 1), DEGREE("deg", 1), AVERAGE_DEGREE("kavg", 1), DENSITY("dens", 1),
    SHORTEST_PATH("dist", 2), PATH("path", 2), COMPONENTS("comps", 2), SHORTEST_COUNT("nsp", 2), ECCENTRICITY("ecc", 2), DIAMETER("diam", 2),
    CYCLE("cyc", 3), TREE("tree", 3), EULER("euler", 3), HAMILTON("ham", 3),
    TRIANGLES("tri", 4), CLUSTERING("cc", 4), BRIDGE("bridge", 4), ARTICULATION("cut", 4),
    DEGREE_CENTRALITY("cdeg", 5), CLOSENESS("clo", 5), BETWEENNESS("bet", 5), EDGE_BETWEENNESS("ebet", 5), HARMONIC("har", 5),
    HOMOPHILY("hom", 6), CONFORMITY("conf", 6, true), TIE_STRENGTH("tie", 6), WEIGHTED("wei", 6, true), CLOSURE("closure", 6), STRONG_TIES("stc", 6), ASSORTATIVITY("assort", 6), NEIGHBOUR_DEGREE("knn", 6, true),
    SPAN("span", 7), BALANCE("bal", 7), FACTIONS("fac", 7), FRUSTRATION("fru", 7),
    EDGE_FAULTS("econn", 8), NODE_FAULTS("nconn", 8), ATTACK("giant", 8),
    K_CORE("kcore", 9), CORENESS("corn", 9), OVERLOAD("load", 9),
    COMMON_NEIGHBOURS("cn", 10), JACCARD("jac", 10), PREFERENTIAL("pa", 10), ADAMIC_ADAR("aa", 10),
    DIRECTED("dir", 11), DIRECTED_PATH("dpath", 11), STRONG_COMPONENTS("scc", 11), RECIPROCITY("rec", 11), ACYCLIC("dag", 11), PAGERANK("pr", 11),
    TRIAD("mot", 12), FEED_FORWARD("ffl", 12), FEEDBACK("fbl", 12), SIGNIFICANCE("zsc", 12, true),
    BIPARTITE("bip", 13), FOUR_CYCLES("sq", 13), PROJECTION("proj", 13),
    COLOURING("col", 14), CHROMATIC("chi", 14), PAIRING("nu", 14), FLOW("flow", 14), MIN_CUT("mcut", 14),
    ADJACENCY("adj", 15), MULTIGRAPH("mult", 15, true), MATRIX_READING("mread", 15), BLOCK_FORM("blk", 15), WALKS("a2", 15), KATZ("katz", 15), LAPLACIAN("lap", 15), SPECTRAL("spec", 15),
    RANDOM_GRAPH("er", 16), GIANT_TRANSITION("gc", 16, true), DEGREE_DISTRIBUTION("pk", 16), POWER_LAW("pow", 16, true), AVERAGE_DISTANCE("apl", 16), SMALL_WORLD("ws", 16), ATTACHMENT("ba", 16), COPYING("copy", 16, true), TRIAD_FORMATION("hk", 16, true),
    CONFIGURATION("cfg", 17), GREEDY("nav", 17), EGO("ego", 17),
    PARTITION("cden", 18), CONDUCTANCE("cond", 18), MODULARITY("mod", 18),
    GIRVAN_NEWMAN("gn", 19), K_CLIQUE("kcl", 19), LABEL_PROPAGATION("lpa", 19), PING_PONG("pp", 19), DEMON("demon", 19, true), LOUVAIN("lou", 19), INFOMAP("imap", 19, true), MUTUAL_INFORMATION("nmi", 19), LFR("lfr", 19, true),
    SPREADING("si", 20), IMMUNITY("vax", 20), THRESHOLD("thr", 20), BLOCKING("clu", 20), RECOVERY("sir", 20), REPRODUCTION("r0", 20, true), REINFECTION("sis", 20),
    THRESHOLD_NODE("tnode", 21), THRESHOLD_PARITY("tpar", 21), THRESHOLD_TIME("ttime", 21), BLOCKED("tblk", 21), COORDINATION("pay", 21),
    VOTER("vot", 22), MAJORITY("maj", 22), BOUNDED_CONFIDENCE("def", 22), SZNAJD("szn", 22),
    Q_VOTER("qv", 23), HERDING("herd", 23), FEED("feed", 23), COEVOLVING("coe", 23),
    TIMED_PATH("tpath", 24), BEST_TIMED("tbest", 24), INFLUENCE("treach", 24), TEMPORAL_DEGREE("tdeg", 24), SHUFFLING("shuf", 24, true), ACTIVITY("act", 24, true),
    MATCHING("cj", 25), EVENTS("ev", 25), SMOOTHNESS("smo", 25),
    MULTIPLEX("mux", 26), LAYER_PATH("lpath", 26), MUTUAL("mcc", 26),
    HYPEREDGE("hyp", 27), INCIDENCE("inc", 27), HYPER_OVERLAP("hs", 27), LINE_GRAPH("line", 27), CLIQUE_PROJECTION("hproj", 27), HYPER_DISTANCE("hd", 27), SIMPLICIAL("hsc", 27),
    COMPLEX("cpx", 28), FACES("fvec", 28), HOLES("hole", 28);

    /** Per le schede da leggere: la misura con cui si aprono. */
    val opener: Metric get() = if (note) entries.last { it.ordinal < ordinal && !it.note } else this

    companion object {
        /** Le misure che si giocano. */
        val PLAYED by lazy { entries.filter { !it.note } }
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
 * - [COLOUR]: il grafo è dato e si assegna un gruppo a ogni nodo.
 * - [SELECT]: il grafo è dato e si scelgono dei nodi, o degli archi.
 * - [ORDER]: il grafo è dato e conta l'ordine delle mosse: tagli, contatti, conversazioni. Vedi [Rule].
 * - [HYPER]: si costruisce un ipergrafo, decidendo chi sta in ogni iperarco.
 * - [MATRIX]: si riempiono le caselle di una matrice, o se ne riordinano righe e colonne.
 * - [READ]: la matrice è data e si risponde a domande.
 */
enum class Play { BUILD, TRACE, ATTACK, PREDICT, COLOUR, SELECT, ORDER, HYPER, MATRIX, READ }

/** Cosa fa una mossa nei livelli [Play.ORDER]. */
enum class Rule {
    /** Si taglia un arco. */
    CUT,
    /** Un contatto avviene: ogni arco una volta sola. */
    CONTACT,
    /** Un nodo convince un vicino; ognuno parla una volta sola. */
    SPEAK,
    /** Un nodo segue la maggioranza dei vicini. */
    FOLLOW,
    /** Due nodi con opinioni vicine si incontrano a metà strada. */
    MEET,
    /** Un nodo prende l'etichetta più diffusa tra i vicini. */
    RELABEL,
    /** Un nodo entra nel gruppo di un vicino, se la modularità sale. */
    JOIN,
    /** Due vicini d'accordo convincono tutti quelli intorno. */
    PERSUADE,
    /** Un nodo cambia idea se almeno q vicini la pensano tutti al contrario. */
    QUORUM,
    /** Un nodo incontra solo il vicino che la pensa in modo più simile. */
    FEED,
    /** Si convince un vicino, oppure ci si lega a chi la pensa uguale lasciando chi non è d'accordo. */
    REWIRE,
    /** Si spinge un'unità lungo un arco. */
    PUSH;

    /** Basta indicare un nodo. */
    val single get() = this == FOLLOW || this == RELABEL || this == QUORUM || this == FEED
}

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
    KATZ("katz", Metric.KATZ),
    KATZ_MAX("katzmax", Metric.KATZ),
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
    PREDICT_ADAMIC("p_aa", Metric.ADAMIC_ADAR, Play.PREDICT),

    STRONG_CLOSURE("s_stc", Metric.STRONG_TIES, Play.SELECT),
    GROUPS("grp", Metric.PARTITION, Play.COLOUR),
    GROUP_DENSITY("cden", Metric.PARTITION, Play.COLOUR),
    GROUP_CONDUCTANCE("cond", Metric.CONDUCTANCE, Play.COLOUR),
    MODULARITY("mod", Metric.MODULARITY, Play.COLOUR),
    GN_SPLIT("o_gn", Metric.GIRVAN_NEWMAN, Play.ORDER),

    /** Archi quanti se ne attendono in G(n, p). */
    EXPECTED_EDGES("er", Metric.RANDOM_GRAPH),
    /** La frazione di nodi con grado v è p/q. */
    DEGREE_SHARE("pk", Metric.DEGREE_DISTRIBUTION),
    AVERAGE_DISTANCE("apl", Metric.AVERAGE_DISTANCE),
    AVERAGE_DISTANCE_MAX("aplmax", Metric.AVERAGE_DISTANCE),
    AVERAGE_CLUSTERING_MIN("ccmin", Metric.SMALL_WORLD),
    /** Partendo da un anello in cui ognuno è legato ai [Constraint.b] più vicini, quanti archi sono stati spostati. */
    REWIRED_MAX("rew", Metric.SMALL_WORLD),
    ATTACHMENT("ba", Metric.ATTACHMENT),

    SPREAD_TIME("s_si", Metric.SPREADING, Play.SELECT),
    CONTAIN("s_vax", Metric.IMMUNITY, Play.SELECT),
    CASCADE("s_thr", Metric.THRESHOLD, Play.SELECT),
    RESIST("s_clu", Metric.BLOCKING, Play.SELECT),

    CONSENSUS_VOTER("o_vot", Metric.VOTER, Play.ORDER),
    CONSENSUS_MAJORITY("o_maj", Metric.MAJORITY, Play.ORDER),
    OPINION_SPREAD("o_def", Metric.BOUNDED_CONFIDENCE, Play.ORDER),
    OPINION_OF("o_val", Metric.BOUNDED_CONFIDENCE, Play.ORDER),

    TIMED("t_time", Metric.TIMED_PATH, Play.TRACE),
    FOREMOST("t_first", Metric.BEST_TIMED, Play.TRACE),
    FASTEST("t_fast", Metric.BEST_TIMED, Play.TRACE),
    FEWEST_STEPS("t_short", Metric.BEST_TIMED, Play.TRACE),
    INFLUENCE_SET("s_reach", Metric.INFLUENCE, Play.SELECT),
    INFORMS("o_yes", Metric.INFLUENCE, Play.ORDER),
    KEEPS_FROM("o_no", Metric.INFLUENCE, Play.ORDER),
    INFORMS_COUNT("o_cnt", Metric.INFLUENCE, Play.ORDER),

    /** Jaccard tra il gruppo [Constraint.a] di prima e il gruppo [Constraint.b] di adesso. */
    MATCH("cj", Metric.MATCHING, Play.COLOUR),
    MERGES("evm", Metric.EVENTS, Play.COLOUR),
    SPLITS("evs", Metric.EVENTS, Play.COLOUR),
    BIRTHS("evb", Metric.EVENTS, Play.COLOUR),
    DEATHS("evd", Metric.EVENTS, Play.COLOUR),
    CHANGES_MAX("smo", Metric.SMOOTHNESS, Play.COLOUR),

    HYPER_SIZE("h_size", Metric.HYPEREDGE, Play.HYPER),
    HYPER_DEGREE("h_deg", Metric.HYPEREDGE, Play.HYPER),
    HYPER_SHARED("h_int", Metric.HYPER_OVERLAP, Play.HYPER),
    HYPER_PROJECTED("h_proj", Metric.CLIQUE_PROJECTION, Play.HYPER),
    /** Distanza tra gli iperarchi a e b passando per iperarchi che condividono almeno [Constraint.p] nodi. */
    HYPER_DISTANCE("h_dist", Metric.HYPER_DISTANCE, Play.HYPER),
    HYPER_OPEN("h_open", Metric.SIMPLICIAL, Play.HYPER),
    HYPER_CLOSED("h_full", Metric.SIMPLICIAL, Play.HYPER),

    /** Il grafo da costruire è quello di una matrice, scritta nei bit di [Constraint.v]. */
    FROM_MATRIX("m_from", Metric.ADJACENCY),
    WRITE_ADJACENCY("m_adj", Metric.ADJACENCY, Play.MATRIX),
    WRITE_BLOCKS("m_blk", Metric.BLOCK_FORM, Play.MATRIX),
    WRITE_SQUARE("m_sq", Metric.WALKS, Play.MATRIX),
    WRITE_LAPLACIAN("m_lap", Metric.LAPLACIAN, Play.MATRIX),
    WRITE_INCIDENCE("m_inc", Metric.INCIDENCE, Play.MATRIX),
    WRITE_LINE("m_line", Metric.LINE_GRAPH, Play.MATRIX),
    ASK_DIRECTED("q_dir", Metric.MATRIX_READING, Play.READ),
    ASK_LOOPS("q_loop", Metric.MATRIX_READING, Play.READ),
    ASK_ISOLATED("q_iso", Metric.MATRIX_READING, Play.READ),
    ASK_EDGES("q_edges", Metric.MATRIX_READING, Play.READ),
    ASK_OUT_MAX("q_outmax", Metric.MATRIX_READING, Play.READ),
    ASK_OUT_MIN("q_outmin", Metric.MATRIX_READING, Play.READ),
    ASK_IN_MAX("q_inmax", Metric.MATRIX_READING, Play.READ),
    ASK_IN_MIN("q_inmin", Metric.MATRIX_READING, Play.READ),
    ASK_TOTAL_MAX("q_totmax", Metric.MATRIX_READING, Play.READ),
    ASK_TOTAL_MIN("q_totmin", Metric.MATRIX_READING, Play.READ),
    ASK_LAPLACIAN_DEGREE("q_ldeg", Metric.LAPLACIAN, Play.READ),
    ASK_LAPLACIAN_EDGES("q_ledges", Metric.LAPLACIAN, Play.READ),
    ASK_ZERO_EIGENVALUES("q_lzero", Metric.SPECTRAL, Play.READ),
    SPECTRAL_CUT("fie", Metric.SPECTRAL, Play.COLOUR),

    /** Le comunità k-clique con k = [Constraint.v]. */
    CLIQUE_COMMUNITIES("h_kcl", Metric.K_CLIQUE, Play.HYPER),
    /** Le etichette finali aggiornando i nodi in ordine di numero. */
    LABELS_FINAL("lpaend", Metric.LABEL_PROPAGATION, Play.COLOUR),
    LABELS_LEFT("o_lpa", Metric.LABEL_PROPAGATION, Play.ORDER),
    /** Le etichette dopo [Constraint.v] passi in cui tutti si aggiornano insieme. */
    LABELS_TOGETHER("lpasync", Metric.PING_PONG, Play.COLOUR),
    LOUVAIN("o_lou", Metric.LOUVAIN, Play.ORDER),
    /** Informazione mutua normalizzata con la divisione di riferimento, in [Setting.before]. */
    MUTUAL_INFORMATION("nmi", Metric.MUTUAL_INFORMATION, Play.COLOUR),

    /** Chi è infetto al passo [Constraint.v], se l'infezione dura [Constraint.p] passi e poi si è immuni. */
    INFECTED_SIR("s_sir", Metric.RECOVERY, Play.SELECT),
    /** Come sopra, ma dopo un passo si torna suscettibili. */
    INFECTED_SIS("s_sis", Metric.REINFECTION, Play.SELECT),

    // Soglie variabili: chi adotta entro il passo v, oppure da chi partire per convincere tutti in v passi.
    NODE_PREDICT("s_tnp", Metric.THRESHOLD_NODE, Play.SELECT),
    NODE_SEEDS("s_tns", Metric.THRESHOLD_NODE, Play.SELECT),
    /** Quota p/q per i nodi di grado pari, a/b per quelli di grado dispari. */
    PARITY_PREDICT("s_tpp", Metric.THRESHOLD_PARITY, Play.SELECT),
    PARITY_SEEDS("s_tps", Metric.THRESHOLD_PARITY, Play.SELECT),
    /** Quota p/q nei primi due passi, poi a/b. */
    TIME_PREDICT("s_ttp", Metric.THRESHOLD_TIME, Play.SELECT),
    TIME_SEEDS("s_tts", Metric.THRESHOLD_TIME, Play.SELECT),
    BLOCKED_PREDICT("s_tbp", Metric.BLOCKED, Play.SELECT),
    BLOCKED_SEEDS("s_tbs", Metric.BLOCKED, Play.SELECT),
    /** La novità vale p, l'abitudine q: la soglia è q/(p+q). */
    PAYOFF_PREDICT("s_tap", Metric.COORDINATION, Play.SELECT),
    PAYOFF_SEEDS("s_tas", Metric.COORDINATION, Play.SELECT),

    CONSENSUS_SZNAJD("o_szn", Metric.SZNAJD, Play.ORDER),
    /** I nodi con più contatti tra gli istanti a e b. */
    WINDOW_DEGREE("s_tdeg", Metric.TEMPORAL_DEGREE, Play.SELECT),

    /** Distanza tra a e b togliendo l'arco che li unisce. */
    SPAN("span", Metric.SPAN),
    /** Si scelgono gli archi a cui cambiare segno. */
    BALANCE("s_bal", Metric.BALANCE, Play.SELECT),
    NEGATIVES("s_neg", Metric.BALANCE, Play.SELECT),
    TENSE_TRIANGLES("s_unb", Metric.BALANCE, Play.SELECT),
    /** Due fazioni con al più [Constraint.v] legami fuori posto. */
    FACTIONS("fac", Metric.FACTIONS, Play.COLOUR),
    FLIPS("s_fru", Metric.FRUSTRATION, Play.SELECT),

    /** Il p-core ha v nodi. */
    CORE_SIZE("ksize", Metric.K_CORE),
    CORE_NODES("s_core", Metric.K_CORE, Play.SELECT),
    CORENESS("cor1", Metric.CORENESS),
    DEGENERACY("kmax", Metric.CORENESS),
    FALLEN("s_fall", Metric.OVERLOAD, Play.SELECT),
    FALL_MAX("s_save", Metric.OVERLOAD, Play.SELECT),
    FALL_MIN("s_hit", Metric.OVERLOAD, Play.SELECT),

    MOTIF_CHAIN("mch", Metric.TRIAD),
    MOTIF_OUT("mout", Metric.TRIAD),
    MOTIF_IN("mjoin", Metric.TRIAD),
    FEED_FORWARD("ffl", Metric.FEED_FORWARD),
    FIND_FORWARD("s_ffl", Metric.FEED_FORWARD, Play.SELECT),
    FEEDBACK("fbl", Metric.FEEDBACK),
    FIND_BACK("s_fbl", Metric.FEEDBACK, Play.SELECT),

    PROPER("col", Metric.COLOURING, Play.COLOUR),
    COLOURS_MAX("ncol", Metric.COLOURING, Play.COLOUR),
    CHROMATIC("chi", Metric.CHROMATIC),
    PAIRING_SIZE("nu", Metric.PAIRING),
    PAIRING("s_mat", Metric.PAIRING, Play.SELECT),
    FLOW("o_flow", Metric.FLOW, Play.ORDER),
    MIN_CUT("s_cut", Metric.MIN_CUT, Play.SELECT),

    /** I gradi di tutti i nodi, scritti nelle cifre in base otto di [Constraint.v]. */
    DEGREE_SEQUENCE("cfg", Metric.CONFIGURATION),
    GREEDY_STEPS("nav", Metric.GREEDY),
    GREEDY_ROUTE("t_nav", Metric.GREEDY, Play.TRACE),
    EGO_EDGES("egoe", Metric.EGO),
    EGO_CIRCLES("egog", Metric.EGO),
    EGO_NET("s_ego", Metric.EGO, Play.SELECT),

    /** Tutti sull'opinione v, con gruppi di p vicini. */
    CONSENSUS_Q("o_qv", Metric.Q_VOTER, Play.ORDER),
    HERD("s_herd", Metric.HERDING, Play.SELECT),
    HERD_SEEDS("s_sway", Metric.HERDING, Play.SELECT),
    FEED_SPREAD("o_feed", Metric.FEED, Play.ORDER),
    /** Nessun arco unisce più opinioni diverse. */
    SETTLED("o_coe", Metric.COEVOLVING, Play.ORDER),
    SETTLED_PARTS("o_cop", Metric.COEVOLVING, Play.ORDER),

    /** Si sceglie quali archi mettere nello strato B. */
    LAYERS_CONNECTED("s_lcon", Metric.MULTIPLEX, Play.SELECT),
    LAYER_DEGREE("s_ldeg", Metric.MULTIPLEX, Play.SELECT),
    LAYER_ROUTE("t_lay", Metric.LAYER_PATH, Play.TRACE),
    LAYER_CHANGES("t_chg", Metric.LAYER_PATH, Play.TRACE),
    MUTUAL_PART("s_mut", Metric.MUTUAL, Play.SELECT),

    COMPLEX("h_cpx", Metric.COMPLEX, Play.HYPER),
    /** Facce da p nodi. */
    FACE_COUNT("h_fac", Metric.FACES, Play.HYPER),
    HOLES("h_hol", Metric.HOLES, Play.HYPER);

    /** I vincoli in cui a e b non indicano nodi. */
    val plainNumbers: Boolean get() = this in setOf(REWIRED_MAX, PARITY_PREDICT, PARITY_SEEDS, TIME_PREDICT, TIME_SEEDS, WINDOW_DEGREE)

    /** Si sceglie un insieme di nodi che è già determinato: la sonda darebbe la risposta. */
    val isPrediction: Boolean
        get() = this in setOf(INFLUENCE_SET, INFECTED_SIR, INFECTED_SIS, NODE_PREDICT, PARITY_PREDICT, TIME_PREDICT, BLOCKED_PREDICT, PAYOFF_PREDICT, WINDOW_DEGREE, CORE_NODES, FALLEN, HERD, MUTUAL_PART)

    val isThreshold: Boolean get() = metric.world == Metric.THRESHOLD_NODE.world

    val rule: Rule?
        get() = when (this) {
            GN_SPLIT -> Rule.CUT
            CONSENSUS_VOTER -> Rule.SPEAK
            CONSENSUS_MAJORITY -> Rule.FOLLOW
            OPINION_SPREAD, OPINION_OF -> Rule.MEET
            INFORMS, KEEPS_FROM, INFORMS_COUNT -> Rule.CONTACT
            LABELS_LEFT -> Rule.RELABEL
            LOUVAIN -> Rule.JOIN
            CONSENSUS_SZNAJD -> Rule.PERSUADE
            CONSENSUS_Q -> Rule.QUORUM
            FEED_SPREAD -> Rule.FEED
            SETTLED, SETTLED_PARTS -> Rule.REWIRE
            FLOW -> Rule.PUSH
            else -> null
        }

    /** I vincoli in cui a e b sono gruppi o iperarchi, che si indicano con una lettera. */
    val lettersA: Boolean get() = this == MATCH || this == HYPER_SIZE || this == HYPER_SHARED || this == HYPER_DISTANCE
    val lettersB: Boolean get() = this == MATCH || this == LAYER_DEGREE || this == HYPER_SHARED || this == HYPER_DISTANCE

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
                EDGE_BETWEENNESS_MAX, EDGE_BETWEENNESS_MIN, IN_DEGREE_MAX, HARMONIC_MAX, KATZ_MAX, PAGERANK_MAX,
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
    val nodes: List<Int> get() = listOf(if (type.lettersA || type.plainNumbers) 0 else a, if (type.lettersB || type.plainNumbers) 0 else b).filter { it > 0 }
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
    /** [Play.COLOUR]: il gruppo di ogni nodo, da 1. Vuoto finché non si tocca nulla. */
    val colours: List<Int> = emptyList(),
    /** [Play.ORDER]: le mosse in ordine. Qui gli archi non sono normalizzati: il primo nodo è chi parla. */
    val moves: List<Edge> = emptyList(),
    /** [Play.HYPER]: i nodi di ogni iperarco. */
    val sets: List<List<Int>> = emptyList(),
    /** [Play.MATRIX]: i valori delle caselle, riga per riga. */
    val cells: List<Int> = emptyList(),
    /** [Play.MATRIX]: l'ordine di righe e colonne, quando si riordinano. */
    val order: List<Int> = emptyList(),
    /** [Play.READ]: la risposta a ogni domanda. */
    val answers: Map<Int, Int> = emptyMap(),
)

/** Ciò che un livello con il grafo dato aggiunge agli archi. */
data class Setting(
    /** Quando è attivo ogni arco. */
    val times: Map<Edge, Int> = emptyMap(),
    /** I gruppi all'istante precedente. */
    val before: List<Int> = emptyList(),
    /** Quanti gruppi, o iperarchi, si possono usare. */
    val groups: Int = 0,
    /** Le opinioni di partenza: 1 o 2, oppure da 0 a 100. */
    val opinions: List<Int> = emptyList(),
    /** Due nodi si parlano solo se le opinioni distano meno di così. */
    val confidence: Int = 0,
    /** Da chi parte il contagio. */
    val sources: List<Int> = emptyList(),
    /** Quanti vicini servono per convincere ogni nodo. */
    val thresholds: List<Int> = emptyList(),
    /** Nodi che non adottano mai, ma contano tra i vicini. */
    val blocked: List<Int> = emptyList(),
    /** [Play.READ]: la matrice su cui rispondere. */
    val matrix: List<List<Int>> = emptyList(),
    /** Gli iperarchi, quando sono dati. */
    val sets: List<List<Int>> = emptyList(),
    /** Gli archi ostili, nelle reti con segno. */
    val signs: List<Edge> = emptyList(),
    /** Archi che non si possono toccare. */
    val fixed: List<Edge> = emptyList(),
    /** La capacità di ogni arco. */
    val weights: Map<Edge, Int> = emptyMap(),
    /** Lo strato di ogni arco: 1, 2, oppure 3 per entrambi. */
    val layers: Map<Edge, Int> = emptyMap(),
    /** Carico iniziale e limite di ogni nodo. */
    val loads: List<Int> = emptyList(),
    val limits: List<Int> = emptyList(),
)

/** Un livello. [solution] e [answer] dimostrano solo che è risolvibile: non servono mai a giudicare il giocatore. */
data class Level(
    val id: String,
    val shape: Shape,
    /** Archi disponibili; nei livelli con il grafo dato, quante mosse sono concesse. */
    val maxEdges: Int,
    val constraints: List<Constraint>,
    val solution: List<Edge>,
    val play: Play = Play.BUILD,
    /** Il grafo di partenza, quando è dato. */
    val given: List<Edge> = emptyList(),
    val answer: Marks = Marks(),
    /** Con [Play.ATTACK] e [Play.SELECT]: si toccano archi invece di nodi. */
    val cutsEdges: Boolean = false,
    /** Posizioni consigliate, da 0 a 1; vuoto per la disposizione automatica. */
    val layout: List<Pair<Float, Float>> = emptyList(),
    val setting: Setting = Setting(),
) {
    val rule: Rule? get() = constraints.firstNotNullOfOrNull { it.type.rule }
    /** I contatti devono avvenire tutti; nelle altre regole il numero di mosse è solo un limite. */
    val usesAll: Boolean get() = rule == Rule.CONTACT

    init {
        require((solution + given).all { it == shape.edge(it.u, it.v) }) { "$id: archi non normalizzati" }
        require(constraints.all { it.type.play == play }) { "$id: vincoli di un altro gioco" }
        require(layout.isEmpty() || layout.size == shape.n) { "$id: posizioni incomplete" }
    }

    val metrics: List<Metric> get() = constraints.map { it.metric }.distinct()
}
