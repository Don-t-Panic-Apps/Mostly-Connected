package com.dontpanicapps.graphsudoku.ui

import androidx.annotation.StringRes
import com.dontpanicapps.graphsudoku.R
import com.dontpanicapps.graphsudoku.engine.ConstraintType
import com.dontpanicapps.graphsudoku.engine.Metric

/** Testi di una metrica: scheda, glossario e aiuti. */
class MetricText(
    @param:StringRes val title: Int,
    @param:StringRes val text: Int,
    @param:StringRes val live: Int,
    @param:StringRes val goal: Int,
    @param:StringRes val formula: Int,
    @param:StringRes val mistake: Int,
    @param:StringRes val tip: Int,
    val related: List<Metric>,
)

val Metric.texts: MetricText
    get() = when (this) {
        Metric.AVERAGE_DEGREE -> MetricText(
            R.string.tut_kavg_title, R.string.tut_kavg_text, R.string.tut_kavg_live, R.string.tut_kavg_goal,
            R.string.tut_kavg_formula, R.string.tut_kavg_mistake, R.string.tut_kavg_tip,
            listOf(Metric.DEGREE, Metric.DENSITY),
        )
        Metric.HARMONIC -> MetricText(
            R.string.tut_har_title, R.string.tut_har_text, R.string.tut_har_live, R.string.tut_har_goal,
            R.string.tut_har_formula, R.string.tut_har_mistake, R.string.tut_har_tip,
            listOf(Metric.CLOSENESS, Metric.COMPONENTS),
        )
        Metric.PAGERANK -> MetricText(
            R.string.tut_pr_title, R.string.tut_pr_text, R.string.tut_pr_live, R.string.tut_pr_goal,
            R.string.tut_pr_formula, R.string.tut_pr_mistake, R.string.tut_pr_tip,
            listOf(Metric.DIRECTED, Metric.DEGREE_CENTRALITY),
        )
        Metric.CYCLE -> MetricText(
            R.string.tut_cyc_title, R.string.tut_cyc_text, R.string.tut_cyc_live, R.string.tut_cyc_goal,
            R.string.tut_cyc_formula, R.string.tut_cyc_mistake, R.string.tut_cyc_tip,
            listOf(Metric.PATH, Metric.TREE),
        )
        Metric.TREE -> MetricText(
            R.string.tut_tree_title, R.string.tut_tree_text, R.string.tut_tree_live, R.string.tut_tree_goal,
            R.string.tut_tree_formula, R.string.tut_tree_mistake, R.string.tut_tree_tip,
            listOf(Metric.CYCLE, Metric.COMPONENTS),
        )
        Metric.EULER -> MetricText(
            R.string.tut_euler_title, R.string.tut_euler_text, R.string.tut_euler_live, R.string.tut_euler_goal,
            R.string.tut_euler_formula, R.string.tut_euler_mistake, R.string.tut_euler_tip,
            listOf(Metric.DEGREE, Metric.HAMILTON),
        )
        Metric.HAMILTON -> MetricText(
            R.string.tut_ham_title, R.string.tut_ham_text, R.string.tut_ham_live, R.string.tut_ham_goal,
            R.string.tut_ham_formula, R.string.tut_ham_mistake, R.string.tut_ham_tip,
            listOf(Metric.EULER, Metric.PATH),
        )
        Metric.HOMOPHILY -> MetricText(
            R.string.tut_hom_title, R.string.tut_hom_text, R.string.tut_hom_live, R.string.tut_hom_goal,
            R.string.tut_hom_formula, R.string.tut_hom_mistake, R.string.tut_hom_tip,
            listOf(Metric.ASSORTATIVITY, Metric.CLOSURE),
        )
        Metric.TIE_STRENGTH -> MetricText(
            R.string.tut_tie_title, R.string.tut_tie_text, R.string.tut_tie_live, R.string.tut_tie_goal,
            R.string.tut_tie_formula, R.string.tut_tie_mistake, R.string.tut_tie_tip,
            listOf(Metric.CLOSURE, Metric.BRIDGE, Metric.HOMOPHILY),
        )
        Metric.CLOSURE -> MetricText(
            R.string.tut_closure_title, R.string.tut_closure_text, R.string.tut_closure_live, R.string.tut_closure_goal,
            R.string.tut_closure_formula, R.string.tut_closure_mistake, R.string.tut_closure_tip,
            listOf(Metric.TRIANGLES, Metric.CLUSTERING, Metric.TIE_STRENGTH),
        )
        Metric.ASSORTATIVITY -> MetricText(
            R.string.tut_assort_title, R.string.tut_assort_text, R.string.tut_assort_live, R.string.tut_assort_goal,
            R.string.tut_assort_formula, R.string.tut_assort_mistake, R.string.tut_assort_tip,
            listOf(Metric.DEGREE, Metric.HOMOPHILY),
        )
        Metric.EDGE_FAULTS -> MetricText(
            R.string.tut_econn_title, R.string.tut_econn_text, R.string.tut_econn_live, R.string.tut_econn_goal,
            R.string.tut_econn_formula, R.string.tut_econn_mistake, R.string.tut_econn_tip,
            listOf(Metric.BRIDGE, Metric.NODE_FAULTS),
        )
        Metric.NODE_FAULTS -> MetricText(
            R.string.tut_nconn_title, R.string.tut_nconn_text, R.string.tut_nconn_live, R.string.tut_nconn_goal,
            R.string.tut_nconn_formula, R.string.tut_nconn_mistake, R.string.tut_nconn_tip,
            listOf(Metric.ARTICULATION, Metric.EDGE_FAULTS, Metric.ATTACK),
        )
        Metric.ATTACK -> MetricText(
            R.string.tut_giant_title, R.string.tut_giant_text, R.string.tut_giant_live, R.string.tut_giant_goal,
            R.string.tut_giant_formula, R.string.tut_giant_mistake, R.string.tut_giant_tip,
            listOf(Metric.NODE_FAULTS, Metric.BETWEENNESS),
        )
        Metric.COMMON_NEIGHBOURS -> MetricText(
            R.string.tut_cn_title, R.string.tut_cn_text, R.string.tut_cn_live, R.string.tut_cn_goal,
            R.string.tut_cn_formula, R.string.tut_cn_mistake, R.string.tut_cn_tip,
            listOf(Metric.CLOSURE, Metric.JACCARD),
        )
        Metric.JACCARD -> MetricText(
            R.string.tut_jac_title, R.string.tut_jac_text, R.string.tut_jac_live, R.string.tut_jac_goal,
            R.string.tut_jac_formula, R.string.tut_jac_mistake, R.string.tut_jac_tip,
            listOf(Metric.COMMON_NEIGHBOURS, Metric.ADAMIC_ADAR),
        )
        Metric.PREFERENTIAL -> MetricText(
            R.string.tut_pa_title, R.string.tut_pa_text, R.string.tut_pa_live, R.string.tut_pa_goal,
            R.string.tut_pa_formula, R.string.tut_pa_mistake, R.string.tut_pa_tip,
            listOf(Metric.DEGREE, Metric.COMMON_NEIGHBOURS),
        )
        Metric.ADAMIC_ADAR -> MetricText(
            R.string.tut_aa_title, R.string.tut_aa_text, R.string.tut_aa_live, R.string.tut_aa_goal,
            R.string.tut_aa_formula, R.string.tut_aa_mistake, R.string.tut_aa_tip,
            listOf(Metric.COMMON_NEIGHBOURS, Metric.JACCARD),
        )
        Metric.EDGES -> MetricText(
            R.string.tut_edges_title, R.string.tut_edges_text, R.string.tut_edges_live, R.string.tut_edges_goal,
            R.string.tut_edges_formula, R.string.tut_edges_mistake, R.string.tut_edges_tip,
            listOf(Metric.DEGREE, Metric.DENSITY),
        )
        Metric.DEGREE -> MetricText(
            R.string.tut_deg_title, R.string.tut_deg_text, R.string.tut_deg_live, R.string.tut_deg_goal,
            R.string.tut_deg_formula, R.string.tut_deg_mistake, R.string.tut_deg_tip,
            listOf(Metric.EDGES, Metric.DEGREE_CENTRALITY),
        )
        Metric.DENSITY -> MetricText(
            R.string.tut_dens_title, R.string.tut_dens_text, R.string.tut_dens_live, R.string.tut_dens_goal,
            R.string.tut_dens_formula, R.string.tut_dens_mistake, R.string.tut_dens_tip,
            listOf(Metric.EDGES, Metric.CLUSTERING),
        )
        Metric.COMPONENTS -> MetricText(
            R.string.tut_comps_title, R.string.tut_comps_text, R.string.tut_comps_live, R.string.tut_comps_goal,
            R.string.tut_comps_formula, R.string.tut_comps_mistake, R.string.tut_comps_tip,
            listOf(Metric.SHORTEST_PATH, Metric.BRIDGE),
        )
        Metric.SHORTEST_PATH -> MetricText(
            R.string.tut_dist_title, R.string.tut_dist_text, R.string.tut_dist_live, R.string.tut_dist_goal,
            R.string.tut_dist_formula, R.string.tut_dist_mistake, R.string.tut_dist_tip,
            listOf(Metric.PATH, Metric.ECCENTRICITY, Metric.CLOSENESS),
        )
        Metric.PATH -> MetricText(
            R.string.tut_path_title, R.string.tut_path_text, R.string.tut_path_live, R.string.tut_path_goal,
            R.string.tut_path_formula, R.string.tut_path_mistake, R.string.tut_path_tip,
            listOf(Metric.SHORTEST_PATH, Metric.SHORTEST_COUNT),
        )
        Metric.SHORTEST_COUNT -> MetricText(
            R.string.tut_nsp_title, R.string.tut_nsp_text, R.string.tut_nsp_live, R.string.tut_nsp_goal,
            R.string.tut_nsp_formula, R.string.tut_nsp_mistake, R.string.tut_nsp_tip,
            listOf(Metric.SHORTEST_PATH, Metric.BETWEENNESS),
        )
        Metric.ECCENTRICITY -> MetricText(
            R.string.tut_ecc_title, R.string.tut_ecc_text, R.string.tut_ecc_live, R.string.tut_ecc_goal,
            R.string.tut_ecc_formula, R.string.tut_ecc_mistake, R.string.tut_ecc_tip,
            listOf(Metric.DIAMETER, Metric.CLOSENESS),
        )
        Metric.DIAMETER -> MetricText(
            R.string.tut_diam_title, R.string.tut_diam_text, R.string.tut_diam_live, R.string.tut_diam_goal,
            R.string.tut_diam_formula, R.string.tut_diam_mistake, R.string.tut_diam_tip,
            listOf(Metric.ECCENTRICITY, Metric.SHORTEST_PATH),
        )
        Metric.TRIANGLES -> MetricText(
            R.string.tut_tri_title, R.string.tut_tri_text, R.string.tut_tri_live, R.string.tut_tri_goal,
            R.string.tut_tri_formula, R.string.tut_tri_mistake, R.string.tut_tri_tip,
            listOf(Metric.CLUSTERING),
        )
        Metric.CLUSTERING -> MetricText(
            R.string.tut_cc_title, R.string.tut_cc_text, R.string.tut_cc_live, R.string.tut_cc_goal,
            R.string.tut_cc_formula, R.string.tut_cc_mistake, R.string.tut_cc_tip,
            listOf(Metric.TRIANGLES, Metric.DENSITY),
        )
        Metric.BRIDGE -> MetricText(
            R.string.tut_bridge_title, R.string.tut_bridge_text, R.string.tut_bridge_live, R.string.tut_bridge_goal,
            R.string.tut_bridge_formula, R.string.tut_bridge_mistake, R.string.tut_bridge_tip,
            listOf(Metric.ARTICULATION, Metric.EDGE_BETWEENNESS),
        )
        Metric.ARTICULATION -> MetricText(
            R.string.tut_cut_title, R.string.tut_cut_text, R.string.tut_cut_live, R.string.tut_cut_goal,
            R.string.tut_cut_formula, R.string.tut_cut_mistake, R.string.tut_cut_tip,
            listOf(Metric.BRIDGE, Metric.BETWEENNESS),
        )
        Metric.DEGREE_CENTRALITY -> MetricText(
            R.string.tut_cdeg_title, R.string.tut_cdeg_text, R.string.tut_cdeg_live, R.string.tut_cdeg_goal,
            R.string.tut_cdeg_formula, R.string.tut_cdeg_mistake, R.string.tut_cdeg_tip,
            listOf(Metric.DEGREE, Metric.CLOSENESS),
        )
        Metric.CLOSENESS -> MetricText(
            R.string.tut_clo_title, R.string.tut_clo_text, R.string.tut_clo_live, R.string.tut_clo_goal,
            R.string.tut_clo_formula, R.string.tut_clo_mistake, R.string.tut_clo_tip,
            listOf(Metric.SHORTEST_PATH, Metric.DEGREE_CENTRALITY, Metric.BETWEENNESS),
        )
        Metric.BETWEENNESS -> MetricText(
            R.string.tut_bet_title, R.string.tut_bet_text, R.string.tut_bet_live, R.string.tut_bet_goal,
            R.string.tut_bet_formula, R.string.tut_bet_mistake, R.string.tut_bet_tip,
            listOf(Metric.SHORTEST_COUNT, Metric.EDGE_BETWEENNESS, Metric.ARTICULATION),
        )
        Metric.EDGE_BETWEENNESS -> MetricText(
            R.string.tut_ebet_title, R.string.tut_ebet_text, R.string.tut_ebet_live, R.string.tut_ebet_goal,
            R.string.tut_ebet_formula, R.string.tut_ebet_mistake, R.string.tut_ebet_tip,
            listOf(Metric.BETWEENNESS, Metric.BRIDGE),
        )
        Metric.DIRECTED -> MetricText(
            R.string.tut_dir_title, R.string.tut_dir_text, R.string.tut_dir_live, R.string.tut_dir_goal,
            R.string.tut_dir_formula, R.string.tut_dir_mistake, R.string.tut_dir_tip,
            listOf(Metric.DIRECTED_PATH, Metric.RECIPROCITY),
        )
        Metric.DIRECTED_PATH -> MetricText(
            R.string.tut_dpath_title, R.string.tut_dpath_text, R.string.tut_dpath_live, R.string.tut_dpath_goal,
            R.string.tut_dpath_formula, R.string.tut_dpath_mistake, R.string.tut_dpath_tip,
            listOf(Metric.DIRECTED, Metric.STRONG_COMPONENTS),
        )
        Metric.STRONG_COMPONENTS -> MetricText(
            R.string.tut_scc_title, R.string.tut_scc_text, R.string.tut_scc_live, R.string.tut_scc_goal,
            R.string.tut_scc_formula, R.string.tut_scc_mistake, R.string.tut_scc_tip,
            listOf(Metric.DIRECTED_PATH, Metric.ACYCLIC),
        )
        Metric.RECIPROCITY -> MetricText(
            R.string.tut_rec_title, R.string.tut_rec_text, R.string.tut_rec_live, R.string.tut_rec_goal,
            R.string.tut_rec_formula, R.string.tut_rec_mistake, R.string.tut_rec_tip,
            listOf(Metric.DIRECTED, Metric.STRONG_COMPONENTS),
        )
        Metric.ACYCLIC -> MetricText(
            R.string.tut_dag_title, R.string.tut_dag_text, R.string.tut_dag_live, R.string.tut_dag_goal,
            R.string.tut_dag_formula, R.string.tut_dag_mistake, R.string.tut_dag_tip,
            listOf(Metric.STRONG_COMPONENTS, Metric.DIRECTED_PATH),
        )
        Metric.BIPARTITE -> MetricText(
            R.string.tut_bip_title, R.string.tut_bip_text, R.string.tut_bip_live, R.string.tut_bip_goal,
            R.string.tut_bip_formula, R.string.tut_bip_mistake, R.string.tut_bip_tip,
            listOf(Metric.FOUR_CYCLES, Metric.TRIANGLES),
        )
        Metric.FOUR_CYCLES -> MetricText(
            R.string.tut_sq_title, R.string.tut_sq_text, R.string.tut_sq_live, R.string.tut_sq_goal,
            R.string.tut_sq_formula, R.string.tut_sq_mistake, R.string.tut_sq_tip,
            listOf(Metric.BIPARTITE, Metric.PROJECTION),
        )
        Metric.PROJECTION -> MetricText(
            R.string.tut_proj_title, R.string.tut_proj_text, R.string.tut_proj_live, R.string.tut_proj_goal,
            R.string.tut_proj_formula, R.string.tut_proj_mistake, R.string.tut_proj_tip,
            listOf(Metric.BIPARTITE, Metric.FOUR_CYCLES),
        )
    }

/** Frase completa e versione breve di un vincolo. */
val ConstraintType.texts: Pair<Int, Int>
    get() = when (key) {
        "edges" -> R.string.c_edges to R.string.s_edges
        "deg" -> R.string.c_deg to R.string.s_deg
        "dens" -> R.string.c_dens to R.string.s_dens
        "comps" -> R.string.c_comps to R.string.s_comps
        "sep" -> R.string.c_sep to R.string.s_sep
        "dist" -> R.string.c_dist to R.string.s_dist
        "path" -> R.string.c_path to R.string.s_path
        "nsp" -> R.string.c_nsp to R.string.s_nsp
        "ecc" -> R.string.c_ecc to R.string.s_ecc
        "diam" -> R.string.c_diam to R.string.s_diam
        "tri" -> R.string.c_tri to R.string.s_tri
        "cc" -> R.string.c_cc to R.string.s_cc
        "bridge" -> R.string.c_bridge to R.string.s_bridge
        "bridges" -> R.string.c_bridges to R.string.s_bridges
        "cut" -> R.string.c_cut to R.string.s_cut
        "cuts" -> R.string.c_cuts to R.string.s_cuts
        "cdegmax" -> R.string.c_cdegmax to R.string.s_cdegmax
        "cdegmin" -> R.string.c_cdegmin to R.string.s_cdegmin
        "clomax" -> R.string.c_clomax to R.string.s_clomax
        "clomin" -> R.string.c_clomin to R.string.s_clomin
        "clo1" -> R.string.c_clo1 to R.string.s_clo1
        "betmax" -> R.string.c_betmax to R.string.s_betmax
        "bet0" -> R.string.c_bet0 to R.string.s_bet0
        "ebetmax" -> R.string.c_ebetmax to R.string.s_ebetmax
        "ebetmin" -> R.string.c_ebetmin to R.string.s_ebetmin
        "dout" -> R.string.c_dout to R.string.s_dout
        "din" -> R.string.c_din to R.string.s_din
        "dinmax" -> R.string.c_dinmax to R.string.s_dinmax
        "ddist" -> R.string.c_ddist to R.string.s_ddist
        "dpath" -> R.string.c_dpath to R.string.s_dpath
        "nor" -> R.string.c_nor to R.string.s_nor
        "wcc" -> R.string.c_wcc to R.string.s_wcc
        "scc" -> R.string.c_scc to R.string.s_scc
        "same" -> R.string.c_same to R.string.s_same
        "rec" -> R.string.c_rec to R.string.s_rec
        "dag" -> R.string.c_dag to R.string.s_dag
        "isbip" -> R.string.c_isbip to R.string.s_isbip
        "sq" -> R.string.c_sq to R.string.s_sq
        "proj" -> R.string.c_proj to R.string.s_proj
        "pdeg" -> R.string.c_pdeg to R.string.s_pdeg
        "cyc" -> R.string.c_cyc to R.string.s_cyc
        "tree" -> R.string.c_tree to R.string.s_tree
        "leaves" -> R.string.c_leaves to R.string.s_leaves
        "eupath" -> R.string.c_eupath to R.string.s_eupath
        "eucyc" -> R.string.c_eucyc to R.string.s_eucyc
        "hampath" -> R.string.c_hampath to R.string.s_hampath
        "hamcyc" -> R.string.c_hamcyc to R.string.s_hamcyc
        "hom" -> R.string.c_hom to R.string.s_hom
        "homhi" -> R.string.c_homhi to R.string.s_homhi
        "homlo" -> R.string.c_homlo to R.string.s_homlo
        "ovl" -> R.string.c_ovl to R.string.s_ovl
        "lbridge" -> R.string.c_lbridge to R.string.s_lbridge
        "lbridges" -> R.string.c_lbridges to R.string.s_lbridges
        "trans" -> R.string.c_trans to R.string.s_trans
        "asspos" -> R.string.c_asspos to R.string.s_asspos
        "assneg" -> R.string.c_assneg to R.string.s_assneg
        "econn" -> R.string.c_econn to R.string.s_econn
        "nconn" -> R.string.c_nconn to R.string.s_nconn
        "giant" -> R.string.c_giant to R.string.s_giant
        "robust" -> R.string.c_robust to R.string.s_robust
        "cn" -> R.string.c_cn to R.string.s_cn
        "cnmax" -> R.string.c_cnmax to R.string.s_cnmax
        "jac" -> R.string.c_jac to R.string.s_jac
        "jacmax" -> R.string.c_jacmax to R.string.s_jacmax
        "pa" -> R.string.c_pa to R.string.s_pa
        "pamax" -> R.string.c_pamax to R.string.s_pamax
        "aamax" -> R.string.c_aamax to R.string.s_aamax
        "t_euler" -> R.string.c_t_euler to R.string.s_t_euler
        "t_ham" -> R.string.c_t_ham to R.string.s_t_ham
        "t_cyc" -> R.string.c_t_cyc to R.string.s_t_cyc
        "t_closed" -> R.string.c_t_closed to R.string.s_t_closed
        "t_from" -> R.string.c_t_from to R.string.s_t_from
        "t_to" -> R.string.c_t_to to R.string.s_t_to
        "a_giant" -> R.string.c_a_giant to R.string.s_a_giant
        "a_sep" -> R.string.c_a_sep to R.string.s_a_sep
        "p_cn" -> R.string.c_p_cn to R.string.s_p_cn
        "p_jac" -> R.string.c_p_jac to R.string.s_p_jac
        "p_pa" -> R.string.c_p_pa to R.string.s_p_pa
        "p_aa" -> R.string.c_p_aa to R.string.s_p_aa
        "kavg" -> R.string.c_kavg to R.string.s_kavg
        "harmax" -> R.string.c_harmax to R.string.s_harmax
        "prmax" -> R.string.c_prmax to R.string.s_prmax
        else -> error("Vincolo senza testo: $key")
    }
