package com.dontpanicapps.mostlyconnected.ui

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.game.Challenges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Nessun testo può nominare una misura che il giocatore non ha ancora incontrato. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProgressionTest {
    private val app: Context = ApplicationProvider.getApplicationContext()
    private fun inLanguage(tag: String) = app.createConfigurationContext(Configuration(app.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) })

    /** Ogni regola vale in tutte e due le lingue. */
    private fun each(check: (Context) -> Unit) = listOf("it", "en").forEach { check(inLanguage(it)) }

    /** Ordine in cui le misure compaiono nella campagna. */
    private val order = Content.levels.flatMap { it.metrics.sorted() }.distinct()

    /** Radici di parole tecniche e scheda che le introduce. */
    private val italian = mapOf(
        "grado" to Metric.DEGREE, "densit" to Metric.DENSITY, "component" to Metric.COMPONENTS, "conness" to Metric.COMPONENTS,
        "cammin" to Metric.SHORTEST_PATH, "distanz" to Metric.SHORTEST_PATH, "eccentric" to Metric.ECCENTRICITY, "diametr" to Metric.DIAMETER,
        "triangol" to Metric.TRIANGLES, "clustering" to Metric.CLUSTERING, "ponte" to Metric.BRIDGE, "ponti" to Metric.BRIDGE,
        "cicl" to Metric.CYCLE, "alber" to Metric.TREE, "fogli" to Metric.TREE, "eulerian" to Metric.EULER, "Eulero" to Metric.EULER,
        "hamiltonian" to Metric.HAMILTON, "Hamilton" to Metric.HAMILTON, "omofil" to Metric.HOMOPHILY, "eterofil" to Metric.HOMOPHILY,
        "ponte local" to Metric.TIE_STRENGTH, "ponti local" to Metric.TIE_STRENGTH, "triadic" to Metric.CLOSURE, "assortativ" to Metric.ASSORTATIVITY,
        "jaccard" to Metric.JACCARD, "attaccamento preferenziale" to Metric.PREFERENTIAL, "adamic" to Metric.ADAMIC_ADAR,
        "articolazione" to Metric.ARTICULATION, "centralit" to Metric.DEGREE_CENTRALITY, "closeness" to Metric.CLOSENESS,
        "betweenness" to Metric.BETWEENNESS, "dirett" to Metric.DIRECTED, "frecc" to Metric.DIRECTED, "reciproc" to Metric.RECIPROCITY,
        "aciclic" to Metric.ACYCLIC, "bipartit" to Metric.BIPARTITE, "tondi" to Metric.BIPARTITE, "proiezion" to Metric.PROJECTION,
        "matric" to Metric.ADJACENCY, "self-loop" to Metric.MATRIX_READING, "Katz" to Metric.KATZ, "laplacian" to Metric.LAPLACIAN, "autovettor" to Metric.SPECTRAL, "autovalor" to Metric.LAPLACIAN,
        "label propagation" to Metric.LABEL_PROPAGATION, "louvain" to Metric.LOUVAIN, "informazione mutua" to Metric.MUTUAL_INFORMATION, "immun" to Metric.RECOVERY, "line graph" to Metric.LINE_GRAPH,
        "comunit" to Metric.PARTITION, "conduttanz" to Metric.CONDUCTANCE, "modularit" to Metric.MODULARITY, "contagi" to Metric.SPREADING,
        "vaccin" to Metric.IMMUNITY, "influenz" to Metric.INFLUENCE, "iperarc" to Metric.HYPEREDGE, "ipergraf" to Metric.HYPEREDGE, "clique" to Metric.K_CLIQUE,
        "simplicial" to Metric.SIMPLICIAL, "simpliciali" to Metric.COMPLEX, "nemic" to Metric.BALANCE, "fazion" to Metric.FACTIONS, "k-core" to Metric.K_CORE, "numero di nucleo" to Metric.CORENESS,
        "feed-forward" to Metric.FEED_FORWARD, "cromatic" to Metric.CHROMATIC, "accoppiament" to Metric.PAIRING, "flusso" to Metric.FLOW, "rete personale" to Metric.EGO,
        "multiplex" to Metric.MULTIPLEX, "strat[oi]\\b" to Metric.MULTIPLEX, "component\\w mutu" to Metric.MUTUAL,
    )

    private val english = mapOf(
        "degree" to Metric.DEGREE, "densit" to Metric.DENSITY, "component" to Metric.COMPONENTS, "graph is connected" to Metric.COMPONENTS, "disconnected" to Metric.COMPONENTS,
        "path" to Metric.SHORTEST_PATH, "distance" to Metric.SHORTEST_PATH, "eccentric" to Metric.ECCENTRICITY, "diameter" to Metric.DIAMETER,
        "triangle" to Metric.TRIANGLES, "clustering" to Metric.CLUSTERING, "bridge" to Metric.BRIDGE, "cycle" to Metric.CYCLE, "tree" to Metric.TREE,
        "Euler" to Metric.EULER, "Hamilton" to Metric.HAMILTON, "homophil" to Metric.HOMOPHILY, "heterophil" to Metric.HOMOPHILY,
        "local bridge" to Metric.TIE_STRENGTH, "triadic" to Metric.CLOSURE, "assortativ" to Metric.ASSORTATIVITY, "jaccard" to Metric.JACCARD,
        "preferential attachment" to Metric.PREFERENTIAL, "adamic" to Metric.ADAMIC_ADAR, "articulation" to Metric.ARTICULATION,
        "centralit" to Metric.DEGREE_CENTRALITY, "closeness" to Metric.CLOSENESS, "betweenness" to Metric.BETWEENNESS, "directed" to Metric.DIRECTED,
        "arrow" to Metric.DIRECTED, "reciproc" to Metric.RECIPROCITY, "acyclic" to Metric.ACYCLIC, "bipartite" to Metric.BIPARTITE, "circle" to Metric.BIPARTITE,
        "projection" to Metric.PROJECTION, "matri" to Metric.ADJACENCY, "self-loop" to Metric.MATRIX_READING, "laplacian" to Metric.LAPLACIAN,
        "eigenvector" to Metric.SPECTRAL, "eigenvalue" to Metric.LAPLACIAN, "label propagation" to Metric.LABEL_PROPAGATION, "louvain" to Metric.LOUVAIN,
        "mutual information" to Metric.MUTUAL_INFORMATION, "immun" to Metric.RECOVERY, "line graph" to Metric.LINE_GRAPH, "communit" to Metric.PARTITION,
        "conductance" to Metric.CONDUCTANCE, "modularity" to Metric.MODULARITY, "contagion" to Metric.SPREADING, "vaccin" to Metric.IMMUNITY,
        "influence" to Metric.INFLUENCE, "hyperedge" to Metric.HYPEREDGE, "hypergraph" to Metric.HYPEREDGE, "clique" to Metric.K_CLIQUE, "simplicial" to Metric.SIMPLICIAL,
        "simplicial complex" to Metric.COMPLEX, "enem" to Metric.BALANCE, "faction" to Metric.FACTIONS, "k-core" to Metric.K_CORE, "core number" to Metric.CORENESS,
        "feed-forward" to Metric.FEED_FORWARD, "chromatic" to Metric.CHROMATIC, "maximum matching" to Metric.PAIRING, "flow" to Metric.FLOW, "ego network" to Metric.EGO,
        "multiplex" to Metric.MULTIPLEX, "layers?\\b" to Metric.MULTIPLEX, "mutual component" to Metric.MUTUAL,
    )

    private fun violations(text: String, known: Set<Metric>) =
        (italian + english).filter { (word, metric) -> Regex("\\b$word", RegexOption.IGNORE_CASE).containsMatchIn(text) && metric !in known }.keys

    @Test
    fun `le schede parlano solo di misure gia incontrate`() = each { context ->
        assertEquals(Metric.PLAYED.toSet(), order.toSet())
        for ((i, m) in order.withIndex()) {
            val known = order.take(i + 1).toSet()
            val t = m.texts
            for (id in listOf(t.title, t.text, t.live, t.goal, t.mistake, t.tip)) {
                val text = context.getString(id)
                assertTrue("$m: ${violations(text, known)} in \"$text\"", violations(text, known).isEmpty())
            }
        }
    }

    @Test
    fun `i vincoli di ogni livello parlano solo di misure gia incontrate`() = each { context ->
        val known = mutableSetOf<Metric>()
        for (l in Content.levels) {
            known += l.metrics
            for (c in l.constraints) for (id in c.type.texts.toList()) {
                val text = context.getString(id)
                assertTrue("${l.id}: ${violations(text, known)} in \"$text\"", violations(text, known).isEmpty())
            }
        }
    }

    @Test
    fun `le osservazioni comuni usano parole del primo mondo`() = each { context ->
        val known = Metric.entries.filter { it.world == 1 }.toSet()
        for (id in listOf(R.string.insight_tree, R.string.insight_spare, R.string.insight_handshake)) {
            val text = context.getString(id)
            assertTrue("${violations(text, known)} in \"$text\"", violations(text, known).isEmpty())
        }
    }

    @Test
    fun `la sfida del giorno rispetta il mondo raggiunto`() {
        for (world in 1..Content.worlds.size) for (day in 20270101..20270131)
            assertTrue(Challenges.dailyLevel(day, world).metrics.all { it.world <= world })
    }

    @Test
    fun `l'arrivo in un mondo usa solo le parole di quel mondo`() = each { context ->
        assertEquals((2..Content.worlds.size).toList(), com.dontpanicapps.mostlyconnected.ui.arrival.ArrivalWorlds.toList())
        for (w in 2..Content.worlds.size) {
            val text = context.getString(com.dontpanicapps.mostlyconnected.ui.arrival.arrivalLine(w))
            val found = violations(text, Metric.entries.filter { it.world <= w }.toSet())
            assertTrue("Mondo $w: $found in \"$text\"", found.isEmpty())
        }
    }

    @Test
    fun `ogni mondo, traguardo e vincolo ha il suo testo`() = each { context ->
        for (w in Content.worlds.indices) assertTrue(context.getString(com.dontpanicapps.mostlyconnected.ui.screens.worldName(w + 1)).isNotBlank())
        assertEquals(Metric.entries.size, Metric.entries.map { context.getString(it.texts.title) }.toSet().size)
        for (t in com.dontpanicapps.mostlyconnected.engine.ConstraintType.entries) assertTrue(context.getString(t.texts.first).isNotBlank())
        assertTrue(context.getString(R.string.ach_all_cards_d).contains("${Metric.entries.size}"))
    }
}
