package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.data.Codec
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExamTest {
    private fun GameState.solved() = if (play == Play.BUILD) copy(edges = level.solution) else copy(marks = level.answer)

    @Test
    fun `gli esercizi usano solo misure note e sono diversi`() {
        for (known in listOf(8, 20, 60, 122)) for (seed in 1..4) {
            val pool = Metric.PLAYED.take(known).toSet()
            val e = Exam.make(seed, Exam.LONG, pool)
            assertEquals(Exam.LONG, e.games.size)
            assertTrue(e.games.all { pool.containsAll(it.level.metrics) })
            assertEquals(Exam.LONG, e.games.map { it.level.copy(id = "") }.distinct().size)
            assertTrue(e.games.flatMap { it.level.metrics }.distinct().size >= if (known == 8) 5 else 8)
            assertTrue("${e.limit}", e.limit in 300..3600)
        }
        assertFalse(Exam.isOpen(Progress())); assertTrue(Exam.isOpen(Progress(seen = Metric.PLAYED.take(8).toSet())))
    }

    @Test
    fun `il voto conta le regole rispettate`() {
        val blank = Exam.make(3, Exam.LONG, Metric.PLAYED.toSet())
        val full = blank.copy(games = blank.games.map { it.solved() })
        assertEquals(30, full.grade); assertTrue(full.perfect)
        assertTrue(blank.grade < 18)
        val half = full.copy(games = full.games.take(3) + blank.games.drop(3))
        assertTrue("${half.grade}", half.grade in 15..29); assertFalse(half.perfect)
        // Fuori dal limite di archi l'esercizio non vale.
        val i = full.games.indexOfFirst { it.play == Play.BUILD }.takeIf { it >= 0 } ?: return
        val over = full.games[i].let { it.copy(level = it.level.copy(maxEdges = it.edges.size - 1)) }
        assertEquals(0.0, full.copy(games = full.games.mapIndexed { k, g -> if (k == i) over else g }).share(i), 0.0)
    }

    @Test
    fun `la prova si riprende e il voto migliore resta`() {
        val e = Exam.make(9, Exam.SHORT, Metric.PLAYED.take(40).toSet()).copy(at = 1, elapsed = 33.5)
        val p = Progress(openExam = e.with(e.current.solved()))
        assertEquals(p.openExam, Codec.progress(Codec.encode(p)).openExam)
        val all = e.copy(games = e.games.map { it.solved() })
        val done = p.withExam(all)
        assertNull(done.openExam); assertEquals(30, done.bestGrade); assertEquals(1, done.exams)
        assertFalse("La lode chiede la prova lunga", Achievement.HONOURS in done.achievements)
        assertEquals(30, done.withExam(e).bestGrade)
        assertEquals(done, Codec.progress(Codec.encode(done)))
    }

    @Test
    fun `il registro dice com'e andata e nulla su chi gioca`() {
        val l = Content.levels[3]
        val columns = Log.HEADER.split(',').size
        assertNull("Aperto e chiuso", Log.row(Game.campaign(l), "1"))
        assertNull("Le prove dell'autore non contano", Log.row(Game.verify(Game.trial(l)), "1"))
        val won = Log.row(Game.verify(Game.campaign(l).solved().copy(elapsed = 12.7)), "1")!!
        assertEquals(columns, won.split(',').size)
        assertTrue(won, won.startsWith("1,campaign,1-4,build,") && ",risolto,12," in won)
        assertTrue("lasciato" in Log.row(Game.verify(Game.campaign(l)), "1")!!)
        assertTrue(Log.row(Game.verify(Game.series(l, 3, 25).solved()), "1")!!.let { it.startsWith("1,series,,") && ",3,risolto," in it })
    }
}
