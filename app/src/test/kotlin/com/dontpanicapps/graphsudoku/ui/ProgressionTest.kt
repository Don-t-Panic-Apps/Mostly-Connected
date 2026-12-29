package com.dontpanicapps.graphsudoku.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.dontpanicapps.graphsudoku.R
import com.dontpanicapps.graphsudoku.content.Content
import com.dontpanicapps.graphsudoku.engine.Metric
import com.dontpanicapps.graphsudoku.game.Challenges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Nessun testo può nominare una misura che il giocatore non ha ancora incontrato. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ProgressionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Ordine in cui le misure compaiono nella campagna. */
    private val order = Content.levels.flatMap { it.metrics.sorted() }.distinct()

    /** Radici di parole tecniche e scheda che le introduce. */
    private val terms = mapOf(
        "grado" to Metric.DEGREE, "densit" to Metric.DENSITY, "component" to Metric.COMPONENTS, "conness" to Metric.COMPONENTS,
        "cammin" to Metric.SHORTEST_PATH, "distanz" to Metric.SHORTEST_PATH, "eccentric" to Metric.ECCENTRICITY, "diametr" to Metric.DIAMETER,
        "triangol" to Metric.TRIANGLES, "clustering" to Metric.CLUSTERING, "ponte" to Metric.BRIDGE, "ponti" to Metric.BRIDGE, "cicl" to Metric.BRIDGE,
        "articolazione" to Metric.ARTICULATION, "centralit" to Metric.DEGREE_CENTRALITY, "closeness" to Metric.CLOSENESS,
        "betweenness" to Metric.BETWEENNESS, "dirett" to Metric.DIRECTED, "frecc" to Metric.DIRECTED, "reciproc" to Metric.RECIPROCITY,
        "aciclic" to Metric.ACYCLIC, "bipartit" to Metric.BIPARTITE, "tondi" to Metric.BIPARTITE, "proiezion" to Metric.PROJECTION,
    )

    private fun violations(text: String, known: Set<Metric>) =
        terms.filter { (word, metric) -> Regex("\\b$word", RegexOption.IGNORE_CASE).containsMatchIn(text) && metric !in known }.keys

    @Test
    fun `le schede parlano solo di misure gia incontrate`() {
        assertEquals(Metric.entries.toSet(), order.toSet())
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
    fun `i vincoli di ogni livello parlano solo di misure gia incontrate`() {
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
    fun `le osservazioni comuni usano parole del primo mondo`() {
        val known = Metric.entries.filter { it.world == 1 }.toSet()
        for (id in listOf(R.string.insight_tree, R.string.insight_spare, R.string.insight_handshake)) {
            val text = context.getString(id)
            assertTrue("${violations(text, known)} in \"$text\"", violations(text, known).isEmpty())
        }
    }

    @Test
    fun `la sfida del giorno rispetta il mondo raggiunto`() {
        for (world in 1..6) for (day in 20270101..20270131) {
            val kind = Challenges.dailyKind(day, world)
            val l = com.dontpanicapps.graphsudoku.engine.Generator.generate(
                Challenges.dailySeed(day, world), Challenges.dailyTier(world), Challenges.dailyMetrics(world), kind,
            )
            assertTrue(l.metrics.all { it.world <= world })
        }
    }
}
