package com.dontpanicapps.mostlyconnected.ui

import androidx.annotation.StringRes
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Metric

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

private fun note(@StringRes title: Int, @StringRes formula: Int) = MetricText(title, formula, formula, formula, formula, formula, formula, emptyList())

val Metric.texts: MetricText
    get() = when (this) {
        Metric.SPAN -> MetricText(
            R.string.tut_span_title, R.string.tut_span_text, R.string.tut_span_live, R.string.tut_span_goal,
            R.string.tut_span_formula, R.string.tut_span_mistake, R.string.tut_span_tip,
            listOf(Metric.TIE_STRENGTH, Metric.SHORTEST_PATH),
        )
        Metric.BALANCE -> MetricText(
            R.string.tut_bal_title, R.string.tut_bal_text, R.string.tut_bal_live, R.string.tut_bal_goal,
            R.string.tut_bal_formula, R.string.tut_bal_mistake, R.string.tut_bal_tip,
            listOf(Metric.TRIANGLES, Metric.FACTIONS),
        )
        Metric.FACTIONS -> MetricText(
            R.string.tut_fac_title, R.string.tut_fac_text, R.string.tut_fac_live, R.string.tut_fac_goal,
            R.string.tut_fac_formula, R.string.tut_fac_mistake, R.string.tut_fac_tip,
            listOf(Metric.BALANCE, Metric.FRUSTRATION),
        )
        Metric.FRUSTRATION -> MetricText(
            R.string.tut_fru_title, R.string.tut_fru_text, R.string.tut_fru_live, R.string.tut_fru_goal,
            R.string.tut_fru_formula, R.string.tut_fru_mistake, R.string.tut_fru_tip,
            listOf(Metric.BALANCE, Metric.FACTIONS),
        )
        Metric.K_CORE -> MetricText(
            R.string.tut_kcore_title, R.string.tut_kcore_text, R.string.tut_kcore_live, R.string.tut_kcore_goal,
            R.string.tut_kcore_formula, R.string.tut_kcore_mistake, R.string.tut_kcore_tip,
            listOf(Metric.DEGREE, Metric.CORENESS),
        )
        Metric.CORENESS -> MetricText(
            R.string.tut_corn_title, R.string.tut_corn_text, R.string.tut_corn_live, R.string.tut_corn_goal,
            R.string.tut_corn_formula, R.string.tut_corn_mistake, R.string.tut_corn_tip,
            listOf(Metric.K_CORE, Metric.DEGREE),
        )
        Metric.OVERLOAD -> MetricText(
            R.string.tut_load_title, R.string.tut_load_text, R.string.tut_load_live, R.string.tut_load_goal,
            R.string.tut_load_formula, R.string.tut_load_mistake, R.string.tut_load_tip,
            listOf(Metric.ATTACK, Metric.K_CORE),
        )
        Metric.TRIAD -> MetricText(
            R.string.tut_mot_title, R.string.tut_mot_text, R.string.tut_mot_live, R.string.tut_mot_goal,
            R.string.tut_mot_formula, R.string.tut_mot_mistake, R.string.tut_mot_tip,
            listOf(Metric.DIRECTED, Metric.FEED_FORWARD),
        )
        Metric.FEED_FORWARD -> MetricText(
            R.string.tut_ffl_title, R.string.tut_ffl_text, R.string.tut_ffl_live, R.string.tut_ffl_goal,
            R.string.tut_ffl_formula, R.string.tut_ffl_mistake, R.string.tut_ffl_tip,
            listOf(Metric.TRIAD, Metric.FEEDBACK),
        )
        Metric.FEEDBACK -> MetricText(
            R.string.tut_fbl_title, R.string.tut_fbl_text, R.string.tut_fbl_live, R.string.tut_fbl_goal,
            R.string.tut_fbl_formula, R.string.tut_fbl_mistake, R.string.tut_fbl_tip,
            listOf(Metric.TRIAD, Metric.STRONG_COMPONENTS),
        )
        Metric.COLOURING -> MetricText(
            R.string.tut_col_title, R.string.tut_col_text, R.string.tut_col_live, R.string.tut_col_goal,
            R.string.tut_col_formula, R.string.tut_col_mistake, R.string.tut_col_tip,
            listOf(Metric.CHROMATIC, Metric.BIPARTITE),
        )
        Metric.CHROMATIC -> MetricText(
            R.string.tut_chi_title, R.string.tut_chi_text, R.string.tut_chi_live, R.string.tut_chi_goal,
            R.string.tut_chi_formula, R.string.tut_chi_mistake, R.string.tut_chi_tip,
            listOf(Metric.COLOURING, Metric.BIPARTITE),
        )
        Metric.PAIRING -> MetricText(
            R.string.tut_nu_title, R.string.tut_nu_text, R.string.tut_nu_live, R.string.tut_nu_goal,
            R.string.tut_nu_formula, R.string.tut_nu_mistake, R.string.tut_nu_tip,
            listOf(Metric.BIPARTITE, Metric.COLOURING),
        )
        Metric.FLOW -> MetricText(
            R.string.tut_flow_title, R.string.tut_flow_text, R.string.tut_flow_live, R.string.tut_flow_goal,
            R.string.tut_flow_formula, R.string.tut_flow_mistake, R.string.tut_flow_tip,
            listOf(Metric.DIRECTED_PATH, Metric.MIN_CUT),
        )
        Metric.MIN_CUT -> MetricText(
            R.string.tut_mcut_title, R.string.tut_mcut_text, R.string.tut_mcut_live, R.string.tut_mcut_goal,
            R.string.tut_mcut_formula, R.string.tut_mcut_mistake, R.string.tut_mcut_tip,
            listOf(Metric.FLOW, Metric.EDGE_FAULTS),
        )
        Metric.CONFIGURATION -> MetricText(
            R.string.tut_cfg_title, R.string.tut_cfg_text, R.string.tut_cfg_live, R.string.tut_cfg_goal,
            R.string.tut_cfg_formula, R.string.tut_cfg_mistake, R.string.tut_cfg_tip,
            listOf(Metric.DEGREE_DISTRIBUTION, Metric.RANDOM_GRAPH),
        )
        Metric.GREEDY -> MetricText(
            R.string.tut_nav_title, R.string.tut_nav_text, R.string.tut_nav_live, R.string.tut_nav_goal,
            R.string.tut_nav_formula, R.string.tut_nav_mistake, R.string.tut_nav_tip,
            listOf(Metric.SMALL_WORLD, Metric.SHORTEST_PATH),
        )
        Metric.EGO -> MetricText(
            R.string.tut_ego_title, R.string.tut_ego_text, R.string.tut_ego_live, R.string.tut_ego_goal,
            R.string.tut_ego_formula, R.string.tut_ego_mistake, R.string.tut_ego_tip,
            listOf(Metric.CLUSTERING, Metric.COMPONENTS),
        )
        Metric.Q_VOTER -> MetricText(
            R.string.tut_qv_title, R.string.tut_qv_text, R.string.tut_qv_live, R.string.tut_qv_goal,
            R.string.tut_qv_formula, R.string.tut_qv_mistake, R.string.tut_qv_tip,
            listOf(Metric.VOTER, Metric.MAJORITY),
        )
        Metric.HERDING -> MetricText(
            R.string.tut_herd_title, R.string.tut_herd_text, R.string.tut_herd_live, R.string.tut_herd_goal,
            R.string.tut_herd_formula, R.string.tut_herd_mistake, R.string.tut_herd_tip,
            listOf(Metric.Q_VOTER, Metric.THRESHOLD),
        )
        Metric.FEED -> MetricText(
            R.string.tut_feed_title, R.string.tut_feed_text, R.string.tut_feed_live, R.string.tut_feed_goal,
            R.string.tut_feed_formula, R.string.tut_feed_mistake, R.string.tut_feed_tip,
            listOf(Metric.BOUNDED_CONFIDENCE, Metric.HOMOPHILY),
        )
        Metric.COEVOLVING -> MetricText(
            R.string.tut_coe_title, R.string.tut_coe_text, R.string.tut_coe_live, R.string.tut_coe_goal,
            R.string.tut_coe_formula, R.string.tut_coe_mistake, R.string.tut_coe_tip,
            listOf(Metric.VOTER, Metric.HOMOPHILY),
        )
        Metric.MULTIPLEX -> MetricText(
            R.string.tut_mux_title, R.string.tut_mux_text, R.string.tut_mux_live, R.string.tut_mux_goal,
            R.string.tut_mux_formula, R.string.tut_mux_mistake, R.string.tut_mux_tip,
            listOf(Metric.COMPONENTS, Metric.LAYER_PATH),
        )
        Metric.LAYER_PATH -> MetricText(
            R.string.tut_lpath_title, R.string.tut_lpath_text, R.string.tut_lpath_live, R.string.tut_lpath_goal,
            R.string.tut_lpath_formula, R.string.tut_lpath_mistake, R.string.tut_lpath_tip,
            listOf(Metric.SHORTEST_PATH, Metric.MULTIPLEX),
        )
        Metric.MUTUAL -> MetricText(
            R.string.tut_mcc_title, R.string.tut_mcc_text, R.string.tut_mcc_live, R.string.tut_mcc_goal,
            R.string.tut_mcc_formula, R.string.tut_mcc_mistake, R.string.tut_mcc_tip,
            listOf(Metric.COMPONENTS, Metric.MULTIPLEX),
        )
        Metric.COMPLEX -> MetricText(
            R.string.tut_cpx_title, R.string.tut_cpx_text, R.string.tut_cpx_live, R.string.tut_cpx_goal,
            R.string.tut_cpx_formula, R.string.tut_cpx_mistake, R.string.tut_cpx_tip,
            listOf(Metric.SIMPLICIAL, Metric.FACES),
        )
        Metric.FACES -> MetricText(
            R.string.tut_fvec_title, R.string.tut_fvec_text, R.string.tut_fvec_live, R.string.tut_fvec_goal,
            R.string.tut_fvec_formula, R.string.tut_fvec_mistake, R.string.tut_fvec_tip,
            listOf(Metric.COMPLEX, Metric.HOLES),
        )
        Metric.HOLES -> MetricText(
            R.string.tut_hole_title, R.string.tut_hole_text, R.string.tut_hole_live, R.string.tut_hole_goal,
            R.string.tut_hole_formula, R.string.tut_hole_mistake, R.string.tut_hole_tip,
            listOf(Metric.COMPLEX, Metric.CYCLE),
        )
        // Le schede da leggere hanno solo titolo e formula.
        Metric.WEIGHTED -> note(R.string.tut_wei_title, R.string.tut_wei_formula)
        Metric.NEIGHBOUR_DEGREE -> note(R.string.tut_knn_title, R.string.tut_knn_formula)
        Metric.CONFORMITY -> note(R.string.tut_conf_title, R.string.tut_conf_formula)
        Metric.SIGNIFICANCE -> note(R.string.tut_zsc_title, R.string.tut_zsc_formula)
        Metric.MULTIGRAPH -> note(R.string.tut_mult_title, R.string.tut_mult_formula)
        Metric.GIANT_TRANSITION -> note(R.string.tut_gc_title, R.string.tut_gc_formula)
        Metric.POWER_LAW -> note(R.string.tut_pow_title, R.string.tut_pow_formula)
        Metric.COPYING -> note(R.string.tut_copy_title, R.string.tut_copy_formula)
        Metric.TRIAD_FORMATION -> note(R.string.tut_hk_title, R.string.tut_hk_formula)
        Metric.DEMON -> note(R.string.tut_demon_title, R.string.tut_demon_formula)
        Metric.INFOMAP -> note(R.string.tut_imap_title, R.string.tut_imap_formula)
        Metric.LFR -> note(R.string.tut_lfr_title, R.string.tut_lfr_formula)
        Metric.REPRODUCTION -> note(R.string.tut_r0_title, R.string.tut_r0_formula)
        Metric.SHUFFLING -> note(R.string.tut_shuf_title, R.string.tut_shuf_formula)
        Metric.ACTIVITY -> note(R.string.tut_act_title, R.string.tut_act_formula)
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
        Metric.STRONG_TIES -> MetricText(
            R.string.tut_stc_title, R.string.tut_stc_text, R.string.tut_stc_live, R.string.tut_stc_goal,
            R.string.tut_stc_formula, R.string.tut_stc_mistake, R.string.tut_stc_tip,
            listOf(Metric.CLOSURE, Metric.TIE_STRENGTH),
        )
        Metric.PARTITION -> MetricText(
            R.string.tut_cden_title, R.string.tut_cden_text, R.string.tut_cden_live, R.string.tut_cden_goal,
            R.string.tut_cden_formula, R.string.tut_cden_mistake, R.string.tut_cden_tip,
            listOf(Metric.DENSITY, Metric.TRIANGLES),
        )
        Metric.CONDUCTANCE -> MetricText(
            R.string.tut_cond_title, R.string.tut_cond_text, R.string.tut_cond_live, R.string.tut_cond_goal,
            R.string.tut_cond_formula, R.string.tut_cond_mistake, R.string.tut_cond_tip,
            listOf(Metric.PARTITION, Metric.EDGE_FAULTS),
        )
        Metric.MODULARITY -> MetricText(
            R.string.tut_mod_title, R.string.tut_mod_text, R.string.tut_mod_live, R.string.tut_mod_goal,
            R.string.tut_mod_formula, R.string.tut_mod_mistake, R.string.tut_mod_tip,
            listOf(Metric.PARTITION, Metric.HOMOPHILY),
        )
        Metric.GIRVAN_NEWMAN -> MetricText(
            R.string.tut_gn_title, R.string.tut_gn_text, R.string.tut_gn_live, R.string.tut_gn_goal,
            R.string.tut_gn_formula, R.string.tut_gn_mistake, R.string.tut_gn_tip,
            listOf(Metric.EDGE_BETWEENNESS, Metric.COMPONENTS),
        )
        Metric.RANDOM_GRAPH -> MetricText(
            R.string.tut_er_title, R.string.tut_er_text, R.string.tut_er_live, R.string.tut_er_goal,
            R.string.tut_er_formula, R.string.tut_er_mistake, R.string.tut_er_tip,
            listOf(Metric.DENSITY, Metric.AVERAGE_DEGREE),
        )
        Metric.DEGREE_DISTRIBUTION -> MetricText(
            R.string.tut_pk_title, R.string.tut_pk_text, R.string.tut_pk_live, R.string.tut_pk_goal,
            R.string.tut_pk_formula, R.string.tut_pk_mistake, R.string.tut_pk_tip,
            listOf(Metric.DEGREE, Metric.AVERAGE_DEGREE),
        )
        Metric.AVERAGE_DISTANCE -> MetricText(
            R.string.tut_apl_title, R.string.tut_apl_text, R.string.tut_apl_live, R.string.tut_apl_goal,
            R.string.tut_apl_formula, R.string.tut_apl_mistake, R.string.tut_apl_tip,
            listOf(Metric.SHORTEST_PATH, Metric.DIAMETER),
        )
        Metric.SMALL_WORLD -> MetricText(
            R.string.tut_ws_title, R.string.tut_ws_text, R.string.tut_ws_live, R.string.tut_ws_goal,
            R.string.tut_ws_formula, R.string.tut_ws_mistake, R.string.tut_ws_tip,
            listOf(Metric.AVERAGE_DISTANCE, Metric.CLUSTERING),
        )
        Metric.ATTACHMENT -> MetricText(
            R.string.tut_ba_title, R.string.tut_ba_text, R.string.tut_ba_live, R.string.tut_ba_goal,
            R.string.tut_ba_formula, R.string.tut_ba_mistake, R.string.tut_ba_tip,
            listOf(Metric.DEGREE_DISTRIBUTION, Metric.DEGREE),
        )
        Metric.SPREADING -> MetricText(
            R.string.tut_si_title, R.string.tut_si_text, R.string.tut_si_live, R.string.tut_si_goal,
            R.string.tut_si_formula, R.string.tut_si_mistake, R.string.tut_si_tip,
            listOf(Metric.ECCENTRICITY, Metric.CLOSENESS),
        )
        Metric.IMMUNITY -> MetricText(
            R.string.tut_vax_title, R.string.tut_vax_text, R.string.tut_vax_live, R.string.tut_vax_goal,
            R.string.tut_vax_formula, R.string.tut_vax_mistake, R.string.tut_vax_tip,
            listOf(Metric.SPREADING, Metric.ATTACK),
        )
        Metric.THRESHOLD -> MetricText(
            R.string.tut_thr_title, R.string.tut_thr_text, R.string.tut_thr_live, R.string.tut_thr_goal,
            R.string.tut_thr_formula, R.string.tut_thr_mistake, R.string.tut_thr_tip,
            listOf(Metric.SPREADING),
        )
        Metric.BLOCKING -> MetricText(
            R.string.tut_clu_title, R.string.tut_clu_text, R.string.tut_clu_live, R.string.tut_clu_goal,
            R.string.tut_clu_formula, R.string.tut_clu_mistake, R.string.tut_clu_tip,
            listOf(Metric.THRESHOLD, Metric.PARTITION),
        )
        Metric.VOTER -> MetricText(
            R.string.tut_vot_title, R.string.tut_vot_text, R.string.tut_vot_live, R.string.tut_vot_goal,
            R.string.tut_vot_formula, R.string.tut_vot_mistake, R.string.tut_vot_tip,
            listOf(Metric.SPREADING),
        )
        Metric.MAJORITY -> MetricText(
            R.string.tut_maj_title, R.string.tut_maj_text, R.string.tut_maj_live, R.string.tut_maj_goal,
            R.string.tut_maj_formula, R.string.tut_maj_mistake, R.string.tut_maj_tip,
            listOf(Metric.VOTER, Metric.THRESHOLD),
        )
        Metric.BOUNDED_CONFIDENCE -> MetricText(
            R.string.tut_def_title, R.string.tut_def_text, R.string.tut_def_live, R.string.tut_def_goal,
            R.string.tut_def_formula, R.string.tut_def_mistake, R.string.tut_def_tip,
            listOf(Metric.VOTER),
        )
        Metric.TIMED_PATH -> MetricText(
            R.string.tut_tpath_title, R.string.tut_tpath_text, R.string.tut_tpath_live, R.string.tut_tpath_goal,
            R.string.tut_tpath_formula, R.string.tut_tpath_mistake, R.string.tut_tpath_tip,
            listOf(Metric.PATH),
        )
        Metric.BEST_TIMED -> MetricText(
            R.string.tut_tbest_title, R.string.tut_tbest_text, R.string.tut_tbest_live, R.string.tut_tbest_goal,
            R.string.tut_tbest_formula, R.string.tut_tbest_mistake, R.string.tut_tbest_tip,
            listOf(Metric.TIMED_PATH, Metric.SHORTEST_PATH),
        )
        Metric.INFLUENCE -> MetricText(
            R.string.tut_treach_title, R.string.tut_treach_text, R.string.tut_treach_live, R.string.tut_treach_goal,
            R.string.tut_treach_formula, R.string.tut_treach_mistake, R.string.tut_treach_tip,
            listOf(Metric.TIMED_PATH, Metric.COMPONENTS),
        )
        Metric.MATCHING -> MetricText(
            R.string.tut_cj_title, R.string.tut_cj_text, R.string.tut_cj_live, R.string.tut_cj_goal,
            R.string.tut_cj_formula, R.string.tut_cj_mistake, R.string.tut_cj_tip,
            listOf(Metric.JACCARD, Metric.PARTITION),
        )
        Metric.EVENTS -> MetricText(
            R.string.tut_ev_title, R.string.tut_ev_text, R.string.tut_ev_live, R.string.tut_ev_goal,
            R.string.tut_ev_formula, R.string.tut_ev_mistake, R.string.tut_ev_tip,
            listOf(Metric.MATCHING),
        )
        Metric.SMOOTHNESS -> MetricText(
            R.string.tut_smo_title, R.string.tut_smo_text, R.string.tut_smo_live, R.string.tut_smo_goal,
            R.string.tut_smo_formula, R.string.tut_smo_mistake, R.string.tut_smo_tip,
            listOf(Metric.MODULARITY, Metric.MATCHING),
        )
        Metric.HYPEREDGE -> MetricText(
            R.string.tut_hyp_title, R.string.tut_hyp_text, R.string.tut_hyp_live, R.string.tut_hyp_goal,
            R.string.tut_hyp_formula, R.string.tut_hyp_mistake, R.string.tut_hyp_tip,
            listOf(Metric.DEGREE),
        )
        Metric.HYPER_OVERLAP -> MetricText(
            R.string.tut_hs_title, R.string.tut_hs_text, R.string.tut_hs_live, R.string.tut_hs_goal,
            R.string.tut_hs_formula, R.string.tut_hs_mistake, R.string.tut_hs_tip,
            listOf(Metric.HYPEREDGE, Metric.COMMON_NEIGHBOURS),
        )
        Metric.CLIQUE_PROJECTION -> MetricText(
            R.string.tut_hproj_title, R.string.tut_hproj_text, R.string.tut_hproj_live, R.string.tut_hproj_goal,
            R.string.tut_hproj_formula, R.string.tut_hproj_mistake, R.string.tut_hproj_tip,
            listOf(Metric.HYPEREDGE, Metric.PROJECTION),
        )
        Metric.HYPER_DISTANCE -> MetricText(
            R.string.tut_hd_title, R.string.tut_hd_text, R.string.tut_hd_live, R.string.tut_hd_goal,
            R.string.tut_hd_formula, R.string.tut_hd_mistake, R.string.tut_hd_tip,
            listOf(Metric.HYPER_OVERLAP, Metric.SHORTEST_PATH),
        )
        Metric.SIMPLICIAL -> MetricText(
            R.string.tut_hsc_title, R.string.tut_hsc_text, R.string.tut_hsc_live, R.string.tut_hsc_goal,
            R.string.tut_hsc_formula, R.string.tut_hsc_mistake, R.string.tut_hsc_tip,
            listOf(Metric.CLIQUE_PROJECTION, Metric.CLOSURE),
        )
        Metric.ADJACENCY -> MetricText(
            R.string.tut_adj_title, R.string.tut_adj_text, R.string.tut_adj_live, R.string.tut_adj_goal,
            R.string.tut_adj_formula, R.string.tut_adj_mistake, R.string.tut_adj_tip,
            listOf(Metric.EDGES, Metric.DEGREE),
        )
        Metric.MATRIX_READING -> MetricText(
            R.string.tut_mread_title, R.string.tut_mread_text, R.string.tut_mread_live, R.string.tut_mread_goal,
            R.string.tut_mread_formula, R.string.tut_mread_mistake, R.string.tut_mread_tip,
            listOf(Metric.ADJACENCY, Metric.DIRECTED),
        )
        Metric.BLOCK_FORM -> MetricText(
            R.string.tut_blk_title, R.string.tut_blk_text, R.string.tut_blk_live, R.string.tut_blk_goal,
            R.string.tut_blk_formula, R.string.tut_blk_mistake, R.string.tut_blk_tip,
            listOf(Metric.ADJACENCY, Metric.COMPONENTS),
        )
        Metric.WALKS -> MetricText(
            R.string.tut_a2_title, R.string.tut_a2_text, R.string.tut_a2_live, R.string.tut_a2_goal,
            R.string.tut_a2_formula, R.string.tut_a2_mistake, R.string.tut_a2_tip,
            listOf(Metric.ADJACENCY, Metric.PATH, Metric.COMMON_NEIGHBOURS),
        )
        Metric.KATZ -> MetricText(
            R.string.tut_katz_title, R.string.tut_katz_text, R.string.tut_katz_live, R.string.tut_katz_goal,
            R.string.tut_katz_formula, R.string.tut_katz_mistake, R.string.tut_katz_tip,
            listOf(Metric.WALKS, Metric.DEGREE_CENTRALITY, Metric.PAGERANK),
        )
        Metric.LAPLACIAN -> MetricText(
            R.string.tut_lap_title, R.string.tut_lap_text, R.string.tut_lap_live, R.string.tut_lap_goal,
            R.string.tut_lap_formula, R.string.tut_lap_mistake, R.string.tut_lap_tip,
            listOf(Metric.ADJACENCY, Metric.DEGREE),
        )
        Metric.SPECTRAL -> MetricText(
            R.string.tut_spec_title, R.string.tut_spec_text, R.string.tut_spec_live, R.string.tut_spec_goal,
            R.string.tut_spec_formula, R.string.tut_spec_mistake, R.string.tut_spec_tip,
            listOf(Metric.LAPLACIAN, Metric.COMPONENTS, Metric.BRIDGE),
        )
        Metric.K_CLIQUE -> MetricText(
            R.string.tut_kcl_title, R.string.tut_kcl_text, R.string.tut_kcl_live, R.string.tut_kcl_goal,
            R.string.tut_kcl_formula, R.string.tut_kcl_mistake, R.string.tut_kcl_tip,
            listOf(Metric.TRIANGLES, Metric.PARTITION),
        )
        Metric.LABEL_PROPAGATION -> MetricText(
            R.string.tut_lpa_title, R.string.tut_lpa_text, R.string.tut_lpa_live, R.string.tut_lpa_goal,
            R.string.tut_lpa_formula, R.string.tut_lpa_mistake, R.string.tut_lpa_tip,
            listOf(Metric.GIRVAN_NEWMAN, Metric.DEGREE),
        )
        Metric.PING_PONG -> MetricText(
            R.string.tut_pp_title, R.string.tut_pp_text, R.string.tut_pp_live, R.string.tut_pp_goal,
            R.string.tut_pp_formula, R.string.tut_pp_mistake, R.string.tut_pp_tip,
            listOf(Metric.LABEL_PROPAGATION),
        )
        Metric.LOUVAIN -> MetricText(
            R.string.tut_lou_title, R.string.tut_lou_text, R.string.tut_lou_live, R.string.tut_lou_goal,
            R.string.tut_lou_formula, R.string.tut_lou_mistake, R.string.tut_lou_tip,
            listOf(Metric.MODULARITY),
        )
        Metric.MUTUAL_INFORMATION -> MetricText(
            R.string.tut_nmi_title, R.string.tut_nmi_text, R.string.tut_nmi_live, R.string.tut_nmi_goal,
            R.string.tut_nmi_formula, R.string.tut_nmi_mistake, R.string.tut_nmi_tip,
            listOf(Metric.PARTITION, Metric.MODULARITY),
        )
        Metric.RECOVERY -> MetricText(
            R.string.tut_sir_title, R.string.tut_sir_text, R.string.tut_sir_live, R.string.tut_sir_goal,
            R.string.tut_sir_formula, R.string.tut_sir_mistake, R.string.tut_sir_tip,
            listOf(Metric.SPREADING, Metric.IMMUNITY),
        )
        Metric.REINFECTION -> MetricText(
            R.string.tut_sis_title, R.string.tut_sis_text, R.string.tut_sis_live, R.string.tut_sis_goal,
            R.string.tut_sis_formula, R.string.tut_sis_mistake, R.string.tut_sis_tip,
            listOf(Metric.RECOVERY),
        )
        Metric.THRESHOLD_NODE -> MetricText(
            R.string.tut_tnode_title, R.string.tut_tnode_text, R.string.tut_tnode_live, R.string.tut_tnode_goal,
            R.string.tut_tnode_formula, R.string.tut_tnode_mistake, R.string.tut_tnode_tip,
            listOf(Metric.THRESHOLD),
        )
        Metric.THRESHOLD_PARITY -> MetricText(
            R.string.tut_tpar_title, R.string.tut_tpar_text, R.string.tut_tpar_live, R.string.tut_tpar_goal,
            R.string.tut_tpar_formula, R.string.tut_tpar_mistake, R.string.tut_tpar_tip,
            listOf(Metric.THRESHOLD_NODE, Metric.DEGREE),
        )
        Metric.THRESHOLD_TIME -> MetricText(
            R.string.tut_ttime_title, R.string.tut_ttime_text, R.string.tut_ttime_live, R.string.tut_ttime_goal,
            R.string.tut_ttime_formula, R.string.tut_ttime_mistake, R.string.tut_ttime_tip,
            listOf(Metric.THRESHOLD),
        )
        Metric.BLOCKED -> MetricText(
            R.string.tut_tblk_title, R.string.tut_tblk_text, R.string.tut_tblk_live, R.string.tut_tblk_goal,
            R.string.tut_tblk_formula, R.string.tut_tblk_mistake, R.string.tut_tblk_tip,
            listOf(Metric.THRESHOLD, Metric.IMMUNITY),
        )
        Metric.COORDINATION -> MetricText(
            R.string.tut_pay_title, R.string.tut_pay_text, R.string.tut_pay_live, R.string.tut_pay_goal,
            R.string.tut_pay_formula, R.string.tut_pay_mistake, R.string.tut_pay_tip,
            listOf(Metric.THRESHOLD),
        )
        Metric.SZNAJD -> MetricText(
            R.string.tut_szn_title, R.string.tut_szn_text, R.string.tut_szn_live, R.string.tut_szn_goal,
            R.string.tut_szn_formula, R.string.tut_szn_mistake, R.string.tut_szn_tip,
            listOf(Metric.VOTER, Metric.MAJORITY),
        )
        Metric.TEMPORAL_DEGREE -> MetricText(
            R.string.tut_tdeg_title, R.string.tut_tdeg_text, R.string.tut_tdeg_live, R.string.tut_tdeg_goal,
            R.string.tut_tdeg_formula, R.string.tut_tdeg_mistake, R.string.tut_tdeg_tip,
            listOf(Metric.TIMED_PATH, Metric.DEGREE),
        )
        Metric.INCIDENCE -> MetricText(
            R.string.tut_inc_title, R.string.tut_inc_text, R.string.tut_inc_live, R.string.tut_inc_goal,
            R.string.tut_inc_formula, R.string.tut_inc_mistake, R.string.tut_inc_tip,
            listOf(Metric.HYPEREDGE, Metric.ADJACENCY),
        )
        Metric.LINE_GRAPH -> MetricText(
            R.string.tut_line_title, R.string.tut_line_text, R.string.tut_line_live, R.string.tut_line_goal,
            R.string.tut_line_formula, R.string.tut_line_mistake, R.string.tut_line_tip,
            listOf(Metric.HYPER_OVERLAP, Metric.INCIDENCE),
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
        "katz" -> R.string.c_katz to R.string.s_katz
        "katzmax" -> R.string.c_katzmax to R.string.s_katzmax
        "prmax" -> R.string.c_prmax to R.string.s_prmax
        "s_stc" -> R.string.c_s_stc to R.string.s_s_stc
        "grp" -> R.string.c_grp to R.string.s_grp
        "cden" -> R.string.c_cden to R.string.s_cden
        "cond" -> R.string.c_cond to R.string.s_cond
        "mod" -> R.string.c_mod to R.string.s_mod
        "o_gn" -> R.string.c_o_gn to R.string.s_o_gn
        "er" -> R.string.c_er to R.string.s_er
        "pk" -> R.string.c_pk to R.string.s_pk
        "apl" -> R.string.c_apl to R.string.s_apl
        "aplmax" -> R.string.c_aplmax to R.string.s_aplmax
        "ccmin" -> R.string.c_ccmin to R.string.s_ccmin
        "rew" -> R.string.c_rew to R.string.s_rew
        "ba" -> R.string.c_ba to R.string.s_ba
        "s_si" -> R.string.c_s_si to R.string.s_s_si
        "s_vax" -> R.string.c_s_vax to R.string.s_s_vax
        "s_thr" -> R.string.c_s_thr to R.string.s_s_thr
        "s_clu" -> R.string.c_s_clu to R.string.s_s_clu
        "o_vot" -> R.string.c_o_vot to R.string.s_o_vot
        "o_maj" -> R.string.c_o_maj to R.string.s_o_maj
        "o_def" -> R.string.c_o_def to R.string.s_o_def
        "o_val" -> R.string.c_o_val to R.string.s_o_val
        "t_time" -> R.string.c_t_time to R.string.s_t_time
        "t_first" -> R.string.c_t_first to R.string.s_t_first
        "t_fast" -> R.string.c_t_fast to R.string.s_t_fast
        "t_short" -> R.string.c_t_short to R.string.s_t_short
        "s_reach" -> R.string.c_s_reach to R.string.s_s_reach
        "o_yes" -> R.string.c_o_yes to R.string.s_o_yes
        "o_no" -> R.string.c_o_no to R.string.s_o_no
        "o_cnt" -> R.string.c_o_cnt to R.string.s_o_cnt
        "cj" -> R.string.c_cj to R.string.s_cj
        "evm" -> R.string.c_evm to R.string.s_evm
        "evs" -> R.string.c_evs to R.string.s_evs
        "evb" -> R.string.c_evb to R.string.s_evb
        "evd" -> R.string.c_evd to R.string.s_evd
        "smo" -> R.string.c_smo to R.string.s_smo
        "h_size" -> R.string.c_h_size to R.string.s_h_size
        "h_deg" -> R.string.c_h_deg to R.string.s_h_deg
        "h_int" -> R.string.c_h_int to R.string.s_h_int
        "h_proj" -> R.string.c_h_proj to R.string.s_h_proj
        "h_dist" -> R.string.c_h_dist to R.string.s_h_dist
        "h_open" -> R.string.c_h_open to R.string.s_h_open
        "h_full" -> R.string.c_h_full to R.string.s_h_full
        "m_from" -> R.string.c_m_from to R.string.s_m_from
        "m_adj" -> R.string.c_m_adj to R.string.s_m_adj
        "m_blk" -> R.string.c_m_blk to R.string.s_m_blk
        "m_sq" -> R.string.c_m_sq to R.string.s_m_sq
        "m_lap" -> R.string.c_m_lap to R.string.s_m_lap
        "m_inc" -> R.string.c_m_inc to R.string.s_m_inc
        "m_line" -> R.string.c_m_line to R.string.s_m_line
        "q_dir" -> R.string.c_q_dir to R.string.s_q_dir
        "q_loop" -> R.string.c_q_loop to R.string.s_q_loop
        "q_iso" -> R.string.c_q_iso to R.string.s_q_iso
        "q_edges" -> R.string.c_q_edges to R.string.s_q_edges
        "q_outmax" -> R.string.c_q_outmax to R.string.s_q_outmax
        "q_outmin" -> R.string.c_q_outmin to R.string.s_q_outmin
        "q_inmax" -> R.string.c_q_inmax to R.string.s_q_inmax
        "q_inmin" -> R.string.c_q_inmin to R.string.s_q_inmin
        "q_totmax" -> R.string.c_q_totmax to R.string.s_q_totmax
        "q_totmin" -> R.string.c_q_totmin to R.string.s_q_totmin
        "q_ldeg" -> R.string.c_q_ldeg to R.string.s_q_ldeg
        "q_ledges" -> R.string.c_q_ledges to R.string.s_q_ledges
        "q_lzero" -> R.string.c_q_lzero to R.string.s_q_lzero
        "fie" -> R.string.c_fie to R.string.s_fie
        "h_kcl" -> R.string.c_h_kcl to R.string.s_h_kcl
        "lpaend" -> R.string.c_lpaend to R.string.s_lpaend
        "o_lpa" -> R.string.c_o_lpa to R.string.s_o_lpa
        "lpasync" -> R.string.c_lpasync to R.string.s_lpasync
        "o_lou" -> R.string.c_o_lou to R.string.s_o_lou
        "nmi" -> R.string.c_nmi to R.string.s_nmi
        "s_sir" -> R.string.c_s_sir to R.string.s_s_sir
        "s_sis" -> R.string.c_s_sis to R.string.s_s_sis
        "s_tnp" -> R.string.c_s_tnp to R.string.s_s_tnp
        "s_tns" -> R.string.c_s_tns to R.string.s_s_tns
        "s_tpp" -> R.string.c_s_tpp to R.string.s_s_tpp
        "s_tps" -> R.string.c_s_tps to R.string.s_s_tps
        "s_ttp" -> R.string.c_s_ttp to R.string.s_s_ttp
        "s_tts" -> R.string.c_s_tts to R.string.s_s_tts
        "s_tbp" -> R.string.c_s_tbp to R.string.s_s_tbp
        "s_tbs" -> R.string.c_s_tbs to R.string.s_s_tbs
        "s_tap" -> R.string.c_s_tap to R.string.s_s_tap
        "s_tas" -> R.string.c_s_tas to R.string.s_s_tas
        "o_szn" -> R.string.c_o_szn to R.string.s_o_szn
        "s_tdeg" -> R.string.c_s_tdeg to R.string.s_s_tdeg
        "span" -> R.string.c_span to R.string.s_span
        "s_bal" -> R.string.c_s_bal to R.string.s_s_bal
        "s_neg" -> R.string.c_s_neg to R.string.s_s_neg
        "s_unb" -> R.string.c_s_unb to R.string.s_s_unb
        "fac" -> R.string.c_fac to R.string.s_fac
        "s_fru" -> R.string.c_s_fru to R.string.s_s_fru
        "ksize" -> R.string.c_ksize to R.string.s_ksize
        "s_core" -> R.string.c_s_core to R.string.s_s_core
        "cor1" -> R.string.c_cor1 to R.string.s_cor1
        "kmax" -> R.string.c_kmax to R.string.s_kmax
        "s_fall" -> R.string.c_s_fall to R.string.s_s_fall
        "s_save" -> R.string.c_s_save to R.string.s_s_save
        "s_hit" -> R.string.c_s_hit to R.string.s_s_hit
        "mch" -> R.string.c_mch to R.string.s_mch
        "mout" -> R.string.c_mout to R.string.s_mout
        "mjoin" -> R.string.c_mjoin to R.string.s_mjoin
        "ffl" -> R.string.c_ffl to R.string.s_ffl
        "s_ffl" -> R.string.c_s_ffl to R.string.s_s_ffl
        "fbl" -> R.string.c_fbl to R.string.s_fbl
        "s_fbl" -> R.string.c_s_fbl to R.string.s_s_fbl
        "col" -> R.string.c_col to R.string.s_col
        "ncol" -> R.string.c_ncol to R.string.s_ncol
        "chi" -> R.string.c_chi to R.string.s_chi
        "nu" -> R.string.c_nu to R.string.s_nu
        "s_mat" -> R.string.c_s_mat to R.string.s_s_mat
        "o_flow" -> R.string.c_o_flow to R.string.s_o_flow
        "s_cut" -> R.string.c_s_cut to R.string.s_s_cut
        "cfg" -> R.string.c_cfg to R.string.s_cfg
        "nav" -> R.string.c_nav to R.string.s_nav
        "t_nav" -> R.string.c_t_nav to R.string.s_t_nav
        "egoe" -> R.string.c_egoe to R.string.s_egoe
        "egog" -> R.string.c_egog to R.string.s_egog
        "s_ego" -> R.string.c_s_ego to R.string.s_s_ego
        "o_qv" -> R.string.c_o_qv to R.string.s_o_qv
        "s_herd" -> R.string.c_s_herd to R.string.s_s_herd
        "s_sway" -> R.string.c_s_sway to R.string.s_s_sway
        "o_feed" -> R.string.c_o_feed to R.string.s_o_feed
        "o_coe" -> R.string.c_o_coe to R.string.s_o_coe
        "o_cop" -> R.string.c_o_cop to R.string.s_o_cop
        "s_lcon" -> R.string.c_s_lcon to R.string.s_s_lcon
        "s_ldeg" -> R.string.c_s_ldeg to R.string.s_s_ldeg
        "t_lay" -> R.string.c_t_lay to R.string.s_t_lay
        "t_chg" -> R.string.c_t_chg to R.string.s_t_chg
        "s_mut" -> R.string.c_s_mut to R.string.s_s_mut
        "h_cpx" -> R.string.c_h_cpx to R.string.s_h_cpx
        "h_fac" -> R.string.c_h_fac to R.string.s_h_fac
        "h_hol" -> R.string.c_h_hol to R.string.s_h_hol
        else -> error("Vincolo senza testo: $key")
    }
