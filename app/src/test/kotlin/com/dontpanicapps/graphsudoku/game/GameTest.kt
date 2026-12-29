package com.dontpanicapps.graphsudoku.game

import com.dontpanicapps.graphsudoku.content.Content
import com.dontpanicapps.graphsudoku.data.Codec
import com.dontpanicapps.graphsudoku.engine.Checker
import com.dontpanicapps.graphsudoku.engine.Edge
import com.dontpanicapps.graphsudoku.engine.Generator
import com.dontpanicapps.graphsudoku.engine.Metric
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameTest {
    private fun level(id: String) = checkNotNull(Content.level(id))
    private fun GameState.link(vararg e: Edge) = e.fold(this) { s, x -> Game.toggle(s, x.u, x.v).first }
    private fun GameState.solve() = link(*level.solution.toTypedArray())

    @Test
    fun `tutti i livelli si vincono seguendo la soluzione`() {
        for (l in Content.levels) {
            val s = Game.verify(Game.campaign(l).solve())
            assertEquals(l.id, Status.WON, s.status)
            assertEquals(l.id, 3, Game.stars(s, noTimer = false))
        }
    }

    @Test
    fun `il budget blocca gli archi in piu`() {
        var s = Game.campaign(level("1-2"))
        for (e in s.level.shape.allowedEdges) s = Game.toggle(s, e.u, e.v).first
        assertEquals(s.level.maxEdges, s.edges.size)
        val free = s.level.shape.allowedEdges.first { it !in s.edges }
        assertEquals(Move.OVER_BUDGET, Game.toggle(s, free.u, free.v).second)
    }

    @Test
    fun `un arco nello stesso insieme viene rifiutato senza costi`() {
        val s = Game.campaign(level("6-3"))
        val (after, move) = Game.toggle(s, 1, 2)
        assertEquals(Move.SAME_SIDE, move)
        assertEquals(s, after)
    }

    @Test
    fun `tre verifiche sbagliate chiudono il livello`() {
        var s = Game.campaign(level("1-2")).link(Edge(1, 2))
        s = Game.verify(s); assertEquals(2, s.attemptsLeft); assertTrue(s.playing)
        s = Game.verify(Game.verify(s))
        assertEquals(Status.OUT_OF_ATTEMPTS, s.status)
        assertEquals(s, Game.toggle(s, 1, 3).first)
    }

    @Test
    fun `una modifica cancella l'esito della verifica`() {
        val s = Game.verify(Game.campaign(level("1-2")).link(Edge(1, 2)))
        assertTrue(s.checks != null)
        assertNull(Game.toggle(s, 1, 3).first.checks)
    }

    @Test
    fun `il tempo fa perdere solo nelle sfide`() {
        assertTrue(Game.tick(Game.campaign(level("1-1")), 99999.0).playing)
        val daily = Game.daily(level("1-1"), 20270101)
        assertTrue(Game.tick(daily, 299.0).playing)
        assertEquals(Status.OUT_OF_TIME, Game.tick(daily, 300.0).status)
        assertEquals(30.0, Game.probe(daily).elapsed, 0.0)
        assertEquals(0.0, Game.probe(Game.campaign(level("1-1"))).elapsed, 0.0)
    }

    @Test
    fun `annulla e ripeti percorrono tutte le mosse`() {
        val solved = Game.campaign(level("2-5")).solve()
        var s = Game.clear(solved)
        assertTrue(s.edges.isEmpty())
        s = Game.undo(s)
        assertEquals(solved.edges.toSet(), s.edges.toSet())
        while (s.undo.isNotEmpty()) s = Game.undo(s)
        assertTrue(s.edges.isEmpty())
        while (s.redo.size > 1) s = Game.redo(s)
        assertEquals(solved.edges.toSet(), s.edges.toSet())
    }

    @Test
    fun `stelle - tentativi, tempo e aiuti`() {
        val fresh = Game.campaign(level("2-5"))
        val retry = Game.verify(Game.verify(fresh.link(fresh.level.solution[0])).link(*fresh.level.solution.drop(1).toTypedArray()))
        assertEquals(2, Game.stars(retry, false))
        val slow = Game.verify(Game.tick(fresh.solve(), 9999.0))
        assertEquals(2, Game.stars(slow, false))
        assertEquals(3, Game.stars(slow, noTimer = true))
        assertEquals(2, Game.stars(Game.verify(Game.probe(fresh).solve()), false))
        assertEquals(3, Game.stars(Game.verify(fresh.copy(hintsUsed = 2).solve()), false))
        assertEquals(2, Game.stars(Game.verify(fresh.copy(hintsUsed = 3).solve()), false))
    }

    @Test
    fun `gli aiuti portano alla soluzione`() {
        for (id in listOf("1-6", "2-9", "3-8", "4-4", "5-6", "6-6")) {
            var s = Game.campaign(level(id))
            assertTrue(Coach.nextHint(s) is Hint.Focus)
            assertTrue(Coach.nextHint(s.copy(hintsUsed = 1)) is Hint.Tip)
            s = s.copy(hintsUsed = 2)
            var moves = 0
            while (!Checker.isSolved(s.graph, s.level) && moves++ < 25) {
                val h = Coach.nextHint(s) as Hint.Move
                assertEquals(h.add, h.edge !in s.edges)
                s = Game.hint(s, h)
                s = Game.toggle(s, h.edge.u, h.edge.v).first
            }
            assertTrue("$id dopo $moves mosse", Checker.isSolved(s.graph, s.level))
        }
    }

    @Test
    fun `la partita salvata si riprende identica`() {
        for (id in listOf("1-4", "5-9", "6-10")) {
            var s = Game.verify(Game.probe(Game.campaign(level(id)).link(level(id).solution[0], level(id).solution[1])))
            s = Game.tick(Game.move(Game.undo(s), 2, Point(0.25f, 0.75f)), 12.5)
            assertEquals(s, Codec.game(Codec.encode(s)))
            val checked = Game.verify(s)
            assertEquals(checked, Codec.game(Codec.encode(checked)))
        }
        val generated = Game.series(Generator.generate(5, 4, Metric.entries.toSet()), 4)
        assertEquals(generated, Codec.game(Codec.encode(generated)))
        assertNull(Codec.game("{rotto"))
        assertNull(Codec.game("{\"mode\":\"CAMPAIGN\"}"))
    }

    @Test
    fun `i progressi si salvano e tollerano dati sconosciuti`() {
        var p = Progress(seen = setOf(Metric.EDGES, Metric.CLOSENESS), settings = Settings(sound = false, look = NodeLook.CAT))
        p = Scoring.record(p, Game.verify(Game.campaign(level("1-1")).solve())).first
        assertEquals(p, Codec.progress(Codec.encode(p)))
        assertEquals(Progress(), Codec.progress(null))
        assertEquals(mapOf("1-1" to 2), Codec.progress("""{"version":99,"stars":{"1-1":2},"seen":["futura"],"nuovo":{}}""").stars)
    }

    @Test
    fun `progressione - livelli in ordine e mondi dopo sette`() {
        var p = Progress()
        assertEquals("1-1", p.current)
        assertFalse(p.isOpen("1-2"))
        for (i in 1..7) p = Scoring.record(p, Game.verify(Game.campaign(level("1-$i")).solve())).first
        assertTrue(p.isOpen("1-8") && p.isOpen("2-1"))
        assertFalse(p.isOpen("2-2") || p.isOpen("3-1"))
    }

    @Test
    fun `una stella guadagnata non si perde`() {
        val won = Game.verify(Game.campaign(level("1-2")).solve())
        val p = Scoring.record(Progress(), won).first
        val (again, out) = Scoring.record(p, won.copy(attemptsLeft = 1, elapsed = 9999.0))
        assertEquals(3, again.stars["1-2"])
        assertEquals(1, out.stars)
        assertFalse(out.improved)
    }

    @Test
    fun `serie, sfida del giorno e padronanza`() {
        val l = level("1-2")
        var p = Progress(seriesRun = 4, seriesBest = 4)
        val (q, out) = Scoring.record(p, Game.verify(Game.series(l, 4).solve()))
        assertEquals(5, q.seriesBest); assertTrue(out.record); assertTrue(Achievement.SERIES_5 in out.unlocked)
        p = Scoring.record(q, Game.tick(Game.series(l, 5), 9999.0)).first
        assertEquals(0, p.seriesRun); assertEquals(5, p.seriesBest)
        assertTrue(p.mastery.getValue(Metric.DEGREE).score < 1.0)
        val day = Scoring.record(p, Game.verify(Game.daily(l, 20270102).solve())).first
        assertTrue(day.daily.getValue(20270102).won)
    }

    @Test
    fun `l'osservazione finale parla di cio che e successo`() {
        val s = Game.verify(Game.campaign(level("4-3")).solve())
        val insight = Coach.insight(s)
        assertTrue("$insight", insight is Insight.CloseWithFewEdges && insight.node == 1 && insight.degree == 2)
    }

    @Test
    fun `il riordino tiene i nodi dentro la tavola e separati`() {
        for (l in Content.levels) {
            val p = Layout.arrange(l.shape, l.solution)
            assertEquals(l.shape.n, p.size)
            assertTrue(l.id, p.all { it.x in 0f..1f && it.y in 0f..1f })
            for (i in p.indices) for (j in 0 until i)
                assertTrue("${l.id}: ${i + 1} e ${j + 1}", kotlin.math.hypot(p[i].x - p[j].x, p[i].y - p[j].y) > 0.08f)
        }
    }
}
