package com.dontpanicapps.mostlyconnected.content

import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.Constraint
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Generator
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.GraphKind
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Prng
import com.dontpanicapps.mostlyconnected.engine.Puzzle
import com.dontpanicapps.mostlyconnected.engine.Shape
import com.dontpanicapps.mostlyconnected.engine.Solver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentTest {
    @Test
    fun `ventotto mondi da dieci livelli con identificativi ordinati`() {
        assertEquals((1..28).toList(), Content.worlds.map { it.id })
        for (w in Content.worlds) assertEquals((1..10).map { "${w.id}-$it" }, w.levels.map { it.id })
    }

    @Test
    fun `ogni livello ha una soluzione valida entro il budget`() {
        for (l in Content.levels) assertTrue(l.id, if (l.play == Play.BUILD) Checker.isSolved(Graph(l.shape, l.solution), l) else Puzzle.isSolved(l, l.answer))
    }

    @Test
    fun `ogni metrica usata ha una scheda e compare nel suo mondo`() {
        assertEquals(Metric.PLAYED.toSet(), Content.tutorials.keys)
        for (w in Content.worlds) for (l in w.levels) for (m in l.metrics) {
            assertNotNull("${l.id} $m", Content.tutorials[m])
            assertTrue("${l.id} usa $m troppo presto", m.world <= w.id)
        }
        assertEquals("Ogni metrica compare in campagna", Metric.PLAYED.toSet(), Content.levels.flatMap { it.metrics }.toSet())
    }

    @Test
    fun `nessun livello introduce piu di due metriche nuove`() {
        val seen = mutableSetOf<Metric>()
        for (l in Content.levels) {
            val fresh = l.metrics - seen
            assertTrue("${l.id}: $fresh", fresh.size <= 2)
            seen += fresh
        }
    }

    @Test
    fun `le schede partono irrisolte e si possono risolvere`() {
        for (t in Content.tutorials.values) {
            t.level?.let { l ->
                assertFalse(t.metric.name, Puzzle.isSolved(l, com.dontpanicapps.mostlyconnected.engine.Marks()))
                assertTrue(t.metric.name, Puzzle.isSolved(l, l.answer))
                assertTrue(t.metric.name, t.goal in l.constraints)
            }
            if (t.level != null) continue
            assertFalse(t.metric.name, Checker.isSatisfied(Graph(t.shape, t.edges), t.goal))
            val level = com.dontpanicapps.mostlyconnected.engine.Level("t", t.shape, t.shape.allowedEdges.size, listOf(t.goal), emptyList())
            assertNotNull(t.metric.name, Solver.solve(level, Prng(1), start = t.edges))
        }
    }

    @Test
    fun `gli archi di schede e soluzioni sono normalizzati e senza doppioni`() {
        val all = Content.tutorials.values.map { Triple(it.metric.name, it.shape, it.edges) } + Content.levels.map { Triple(it.id, it.shape, it.solution) }
        for ((name, shape, edges) in all) {
            assertEquals(name, edges, edges.map { shape.edge(it.u, it.v) })
            assertEquals(name, edges.size, edges.toSet().size)
            assertTrue(name, edges.all { shape.allows(it.u, it.v) })
        }
    }

    /** L'interfaccia colora un arco solo se compare identico tra quelli disegnati. */
    @Test
    fun `ogni evidenza usa archi disegnati sulla tavola`() {
        fun check(name: String, shape: Shape, edges: List<Edge>, c: Constraint) {
            val e = Checker.evidence(Graph(shape, edges), c)
            assertTrue("$name ${c.type}: ${e.edges - edges.toSet()}", edges.containsAll(e.edges + e.steps.keys + e.edgeValues.keys))
        }
        for (t in Content.tutorials.values.filter { it.level == null }) {
            check(t.metric.name, t.shape, t.edges, t.goal)
            for (e in t.edges) check(t.metric.name, t.shape, t.edges - e, t.goal)
        }
        for (l in Content.levels.filter { it.play == Play.BUILD }) for (c in l.constraints) for (k in 0..l.solution.size) check(l.id, l.shape, l.solution.take(k), c)
    }

    @Test
    fun `i livelli con il grafo dato non sono gia risolti e hanno risposte ammesse`() {
        val special = Content.levels.filter { it.play != Play.BUILD }
        assertEquals(Play.entries.toSet() - Play.BUILD, special.map { it.play }.toSet())
        for (l in special) {
            assertFalse(l.id, Puzzle.isSolved(l, com.dontpanicapps.mostlyconnected.engine.Marks()))
            assertTrue(l.id, (l.given.isNotEmpty() || l.play == Play.HYPER || l.play == Play.READ || l.play == Play.MATRIX) && l.solution.isEmpty())
            for (i in l.answer.trail.indices) assertEquals(l.id, null, Puzzle.refuseStep(l, l.answer.trail.take(i), l.answer.trail[i]))
        }
    }

    @Test
    fun `dal secondo mondo nessun livello e banale, tranne quelli di esordio`() {
        val allowed = setOf("2-4", "8-1", "15-2") // l'anello è proprio la scoperta richiesta; una matrice dice già tutto
        for (l in Content.levels) if (l.play == Play.BUILD && Content.worldOf(l.id) > 1 && l.id !in allowed) assertFalse(l.id, Generator.isTrivial(l))
    }

    @Test
    fun `stima della difficolta della campagna`() {
        for (w in Content.worlds) println("Mondo ${w.id}: " + w.levels.filter { it.play == Play.BUILD }.joinToString(" ") { "%.1f".format(Solver.difficulty(it)) })
    }

    /** Le mosse suggerite nel testo delle schede nuove portano davvero all'obiettivo. */
    @Test
    fun `i suggerimenti delle schede raggiungono l'obiettivo`() {
        val moves = mapOf(
            Metric.CYCLE to listOf(1 to 4), Metric.TREE to listOf(1 to 2, 1 to 6), Metric.EULER to listOf(1 to 2), Metric.ASSORTATIVITY to listOf(2 to 3, 2 to 4, 3 to 4),
            Metric.CLOSURE to listOf(4 to 5), Metric.EDGE_FAULTS to listOf(1 to 5), Metric.NODE_FAULTS to listOf(1 to 5), Metric.JACCARD to listOf(1 to 5), Metric.ADAMIC_ADAR to listOf(3 to 5), Metric.KATZ to listOf(1 to 3), Metric.HARMONIC to listOf(1 to 4), Metric.PAGERANK to listOf(2 to 1),
            Metric.RANDOM_GRAPH to listOf(1 to 3, 1 to 4), Metric.AVERAGE_DISTANCE to listOf(1 to 4), Metric.SMALL_WORLD to listOf(1 to 5), Metric.ATTACHMENT to listOf(1 to 3, 1 to 4, 2 to 3, 3 to 4),
            Metric.SPAN to listOf(1 to 4, 1 to 5), Metric.CORENESS to listOf(1 to 3), Metric.TRIAD to listOf(1 to 4), Metric.FEED_FORWARD to listOf(1 to 3), Metric.FEEDBACK to listOf(3 to 1),
            Metric.CHROMATIC to listOf(1 to 3), Metric.CONFIGURATION to listOf(1 to 4, 2 to 3, 4 to 5), Metric.EGO to listOf(4 to 5),
        )
        for ((m, pairs) in moves) {
            val t = Content.tutorials.getValue(m)
            val g = Graph(t.shape, t.edges)
            assertFalse("$m", Checker.isSatisfied(g, t.goal))
            for ((a, b) in pairs) g.flip(t.shape.edge(a, b))
            assertTrue("$m", Checker.isSatisfied(g, t.goal))
        }
    }

    @Test
    fun `ogni misura ha una scheda, con un esempio vero e una formula leggibile`() {
        assertEquals(Metric.entries.toSet(), Content.flashcards.keys)
        val digits = Regex("[0-9]+")
        for ((m, en) in Content.flashcards("en")) {
            val it = Content.flashcards("it").getValue(m)
            for ((a, b) in listOf(it.definition to en.definition, it.simple to en.simple, it.example to en.example)) {
                assertTrue("$m non tradotta", a != b)
                assertEquals("$m: numeri diversi", digits.findAll(a).map { d -> d.value }.sorted().toList(), digits.findAll(b).map { d -> d.value }.sorted().toList())
            }
        }
        for (c in Content.flashcards.values) {
            for (k in c.checks) assertTrue("${c.metric} ${k.type}: ${Checker.reading(Graph(c.shape, c.edges), k)}", Checker.isSatisfied(Graph(c.shape, c.edges), k))
            c.level?.let { assertTrue("${c.metric}", Puzzle.isSolved(it, it.answer)) }
            assertTrue(c.metric.name, Formula.parse(c.formula).parts.isNotEmpty())
            assertTrue(c.metric.name, c.layers.isNotEmpty() && c.layers.all { it.path.startsWith("M") })
            assertTrue("${c.metric}: testo lungo", c.definition.length < 420 && c.simple.length < 170 && c.example.length < 170)
        }
    }

    /** Una regola del tema che le altre soddisfano già da sole non insegna nulla. Nei bipartiti il tema è anche la tavola. */
    @Test
    fun `in ogni livello conta almeno una regola del suo mondo`() {
        for (w in Content.worlds) for (l in w.levels) {
            val own = l.constraints.indices.filter { l.constraints[it].metric.world == w.id }
            if (own.isEmpty()) { assertTrue("${l.id} è fuori tema", l.shape.kind == GraphKind.BIPARTITE && w.id == 13); continue }
            if (l.play != Play.BUILD) continue
            assertTrue("${l.id}: le regole del tema sono superflue", own.any { i ->
                (1..60).any { s -> Solver.solve(l, Prng(s * 7919), 12000, violate = i, start = if (s % 2 == 0) l.solution else null) != null }
            })
        }
    }

    /** Le lettere usate da una formula, a qualunque profondità. */
    private fun letters(f: Formula?): Set<String> = when (f) {
        null -> emptySet()
        is Formula.Text -> if (f.italic) setOf(f.text) else emptySet()
        is Formula.Line -> f.parts.flatMap { letters(it) }.toSet()
        is Formula.Fraction -> letters(f.top) + letters(f.bottom)
        is Formula.Sum -> letters(f.below) + letters(f.above)
        is Formula.Script -> letters(f.base) + letters(f.below) + letters(f.above)
    }

    /** Chi legge non deve mai trovare un simbolo che nessuno gli ha spiegato. */
    @Test
    fun `ogni lettera e ogni segno delle formule e spiegato`() {
        val signs = listOf("∑" to "\\sum", "∈" to "∈", "∩" to "∩", "∪" to "∪", "∖" to "∖", "∅" to "∅", "⊆" to "⊆", "⟺" to "⟺", "⇒" to "⇒", "⟹" to "⟹", "←" to "←", "≫" to "≫", "∼" to "∼", "∞" to "∞", "argmax" to "argmax", "|" to "|", "⟨" to "⟨", "×" to " × ", "∀" to "∀", "≠" to "≠", "∝" to "∝", "≃" to "≃", "≅" to "≅", "∉" to "∉")
        for (language in listOf("it", "en")) for (c in Content.flashcards(language).values) for ((formula, legend) in listOfNotNull(c.formula to c.legend, c.exercise?.let { it.formula to it.legend })) {
            val keys = legend.map { it.first }
            val known = keys.flatMap { letters(Formula.parse(it)) }.toSet()
            assertEquals("${c.metric} $language: lettere senza spiegazione", emptySet<String>(), letters(Formula.parse(formula)) - known)
            for ((sign, source) in signs) if (source in formula && !(sign == "×" && "\\frac" in formula)) assertTrue("${c.metric} $language: manca $sign", keys.any { sign in it })
            assertTrue("${c.metric} $language", legend.isNotEmpty() && legend.all { it.second.isNotBlank() && it.second.length < 90 })
            assertTrue("${c.metric} $language", (c.exercise?.text?.length ?: 1) in 1..419)
        }
    }

    /** La teoria sta nella formula della scheda, il conto semplificato a parte: le due non si devono confondere. */
    @Test
    fun `modularita e conduttanza riportano la definizione standard`() {
        val mod = Content.flashcards.getValue(Metric.MODULARITY)
        val cond = Content.flashcards.getValue(Metric.CONDUCTANCE)
        assertTrue("δ(c_{i}, c_{j})" in mod.formula && "A_{ij}" in mod.formula)
        assertTrue("\\t{min}(\\t{vol}(C), \\t{vol}(V ∖ C))" in cond.formula)
        assertTrue(mod.exercise != null && cond.exercise != null)
    }

    @Test
    fun `lettura delle formule`() {
        assertEquals(
            Formula.Line(listOf(Formula.Fraction(Formula.Line(listOf(Formula.Text("2", false), Formula.Text("m", true))), Formula.Line(listOf(Formula.Script(Formula.Text("k", true), Formula.Line(listOf(Formula.Text("i", true))), null)))))),
            Formula.parse("\\frac{2m}{k_{i}}"),
        )
        assertTrue(runCatching { Formula.parse("\\frac{2m}{k") }.isFailure)
    }
}
