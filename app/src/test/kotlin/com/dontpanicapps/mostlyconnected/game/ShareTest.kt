package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.data.Codec
import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.Generator
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Prng
import com.dontpanicapps.mostlyconnected.engine.Shape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareTest {
    private fun own(seed: Int, shape: Shape = Shape(6)): Level {
        val rng = Prng(seed)
        val g = Graph(shape, shape.allowedEdges.filter { rng.chance(0.45) }.ifEmpty { shape.allowedEdges.take(4) })
        return Workshelf.level(shape, g.edges(), Generator.proposals(g, Metric.entries.toSet(), seed).shuffled(java.util.Random(seed.toLong())).take(4).ifEmpty { Generator.proposals(g, setOf(Metric.EDGES), seed) }, seed % 3)
    }
    private val shapes = listOf(Shape(6), Shape(10), Shape(3), Shape(8, typeB = setOf(6, 7, 8)), Shape(9, directed = true), Shape(10, sideA = setOf(1, 2, 3, 4, 5)))
    private fun arrived(p: Pack, text: String = Share.link(p)) = (Share.read(text) as Received.Levels).pack

    @Test
    fun `una raccolta arriva identica`() {
        val everything = Content.levels.chunked(20).map { Pack("Però · 2/3 🎈", it, report = true) }
        val mine = shapes.flatMapIndexed { k, s -> (1..12).map { Pack("", listOf(own(it + 40 * k, s))) } }
        for (p in everything + mine) {
            assertTrue(p.levels.all { !Workshelf.isOwn(it) || Workshelf.isValid(it) })
            val q = arrived(p)
            assertEquals(p, q); assertEquals(p.id, q.id); assertFalse(q.mine)
        }
    }

    @Test
    fun `il link resta corto e si trova dentro un messaggio`() {
        val levels = (1..10).map { own(it, Shape(10)) }
        assertTrue("${Share.link(Pack("Compito", levels)).length}", Share.link(Pack("Compito", levels)).length < 1200)
        assertTrue(Share.link(Pack("Compito", Content.levels.take(10))).length < 120)
        val p = Pack("Compito", levels.take(2))
        assertEquals(p, arrived(p, "Ciao!\nEcco i livelli: ${Share.link(p)}\nBuon lavoro"))
        assertEquals(p, arrived(p, "mostlyconnected://apri#" + Share.link(p).substringAfter('#')))
        assertEquals(p, arrived(p, "  " + Share.link(p).substringAfter('#') + "\n"))
        assertNull(Share.read("Ci vediamo domani alle nove"))
        assertNull(Share.read("https://example.com/#abcdefghijkl"))
    }

    @Test
    fun `un testo rovinato o ritoccato si rifiuta`() {
        val p = Pack("Compito", listOf(own(3), Content.levels[4]))
        val link = Share.link(p)
        val start = link.indexOf('#') + 1
        for (i in start until link.length) {
            val bad = link.replaceRange(i, i + 1, if (link[i] == 'A') "B" else "A")
            val r = Share.read(bad)
            // Gli ultimi bit del base64 possono non contare: allora il contenuto è lo stesso.
            assertTrue("$i: $r", r !is Received.Levels || r.pack == p)
            assertTrue(Share.read(link.take(i)) !is Received.Levels)
        }
        val rng = Prng(5)
        repeat(3000) { Share.read(Share.BASE + "#" + (1..20 + rng.int(60)).map { "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"[rng.int(64)] }.joinToString("")).let { assertTrue(it == Received.Broken || it == null) } }
    }

    @Test
    fun `un livello irrisolvibile o troppo grande non passa`() {
        val good = own(4)
        assertTrue(Workshelf.isValid(good))
        val broken = good.copy(constraints = listOf(com.dontpanicapps.mostlyconnected.engine.Constraint(com.dontpanicapps.mostlyconnected.engine.ConstraintType.EDGES, v = good.solution.size - 1)))
        assertFalse(Checker.isSolved(Graph(broken.shape, broken.solution), broken) || Workshelf.isValid(broken))
        assertEquals(Received.Broken, Share.read(Share.link(Pack("", listOf(broken)))))
        assertFalse(Workshelf.isValid(good.copy(solution = emptyList())))
        assertFalse(Workshelf.isValid(good.copy(constraints = emptyList())))
        assertFalse(Workshelf.isValid(Content.levels.first { it.play == Play.TRACE }))
        assertFalse(Workshelf.isValid(good.copy(maxEdges = 1)))
        assertFalse(Workshelf.isValid(good.copy(constraints = good.constraints.map { it.copy(a = 99) })))
    }

    @Test
    fun `il risultato torna a chi ha creato la raccolta`() {
        val p = Pack("Compito", Content.levels.take(3), report = true)
        var student = Progress().withPack(arrived(p))
        val lost = Game.pack(student.packs[0], 1).copy(elapsed = 40.0, status = Status.OUT_OF_ATTEMPTS, attemptsLeft = 0, hintsUsed = 2)
        val won = Game.verify(Game.pack(student.packs[0], 1).copy(edges = p.levels[1].solution, elapsed = 25.0))
        student = Scoring.record(student, lost).first
        assertEquals(Attempt(false, 40, 3, 2), student.packs[0].results[1])
        student = Scoring.record(student, won).first
        assertEquals("Le prove si sommano", Attempt(true, 65, 4, 2), student.packs[0].results[1])
        student = Scoring.record(student, won.copy(elapsed = 3.0)).first
        assertEquals("Dopo la vittoria non cambia", Attempt(true, 65, 4, 2), student.packs[0].results[1])
        assertTrue("Il viaggio non avanza", student.stars.isEmpty())

        val mine = student.packs[0]
        val report = Report("Ada", p.levels.indices.map { mine.results[it] ?: Attempt() })
        val back = Share.read(Share.link(mine, report)) as Received.Result
        assertEquals(p.id, back.packId); assertEquals(report, back.report)
        assertNull("Senza la raccolta non si sa cosa farne", Progress().withReport(back.packId, back.report))
        val teacher = Progress().withPack(p.copy(mine = true)).withReport(back.packId, back.report)!!
        assertEquals(1, teacher.packs[0].received.single().won)
        assertEquals("Un secondo invio sostituisce il primo", 1, teacher.withReport(p.id, report.copy(results = List(3) { Attempt(true) }))!!.packs[0].received.size)
        assertEquals(teacher.packs, Codec.progress(Codec.encode(teacher)).packs)
        assertEquals(student.packs, Codec.progress(Codec.encode(student)).packs)
    }

    @Test
    fun `ricevere due volte la stessa raccolta non cancella nulla`() {
        val p = Pack("Compito", Content.levels.take(2))
        val a = Progress().withPack(p.copy(mine = true, results = mapOf(0 to Attempt(true))))
        val b = a.withPack(Pack("Altra", Content.levels.take(1))).withPack(arrived(p))
        assertEquals(listOf("Compito", "Altra"), b.packs.map { it.title })
        assertTrue(b.packs[0].mine); assertEquals(1, b.packs[0].won)
        assertNotEquals(p.id, p.copy(title = "Compito 2").id)
    }

    @Test
    fun `provare un proprio livello non da nulla`() {
        val l = own(7)
        val p = Progress().withLevel(l)
        assertEquals(p to 0, Scoring.record(p, Game.verify(Game.trial(l).copy(edges = l.solution))).let { it.first to it.second.points })
        assertEquals(listOf(l), Codec.progress(Codec.encode(p)).ownLevels)
        assertTrue(Achievement.AUTHOR in p.achievements)
    }
}
