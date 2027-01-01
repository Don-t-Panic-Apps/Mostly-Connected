package com.dontpanicapps.mostlyconnected.game

import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.data.Codec
import com.dontpanicapps.mostlyconnected.engine.Arena
import com.dontpanicapps.mostlyconnected.engine.Puzzle
import com.dontpanicapps.mostlyconnected.engine.Scenarios
import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Generator
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameTest {
    private fun level(id: String) = checkNotNull(Content.level(id))
    private fun GameState.link(vararg e: Edge) = e.fold(this) { s, x -> Game.toggle(s, x.u, x.v).first }
    private fun GameState.solve(): GameState = when (play) {
        Play.BUILD -> link(*(level.given - level.solution.toSet() + (level.solution - level.given.toSet())).toTypedArray())
        Play.TRACE -> level.answer.trail.fold(this) { s, n -> Game.touch(s, n).also { assertEquals("${level.id} $n", Move.DONE, it.second) }.first }
        Play.ATTACK -> level.answer.edges.fold(level.answer.nodes.fold(this) { s, n -> Game.touch(s, n).first }) { s, e -> Game.pair(s, e.u, e.v).first }
        Play.PREDICT -> level.answer.pairs.entries.fold(this) { s, (i, e) -> Game.pair(s.copy(selected = i), e.u, e.v).first }
        Play.COLOUR -> {
            val goal = level.answer.colours
            var s = this
            for (i in goal.indices) repeat(level.setting.groups) { if (Arena.colours(level, s.marks)[i] != goal[i]) s = Game.touch(s, i + 1).first }
            s
        }
        Play.SELECT -> level.answer.edges.fold(level.answer.nodes.fold(this) { s, n -> Game.touch(s, n).first }) { s, e -> Game.pair(s, e.u, e.v).first }
        Play.ORDER -> level.answer.moves.fold(this) { s, m -> (if (m.u == m.v) Game.touch(s, m.u) else Game.pair(s, m.u, m.v)).also { assertEquals("${level.id} $m", Move.DONE, it.second) }.first }
        Play.MATRIX -> if (Arena.reorders(level)) level.answer.order.indices.fold(this) { s, i -> Game.swap(s, Arena.order(level, s.marks)[i], level.answer.order[i]) } else {
            var s = this
            for ((i, j) in Arena.wrongCells(level, s.marks)) repeat(level.shape.n) { if (i to j in Arena.wrongCells(level, s.marks)) s = Game.cell(s, i, j) }
            s
        }
        Play.READ -> level.constraints.indices.fold(this) { s, i -> Game.answer(Game.select(s, i).copy(selected = i), level.answer.answers.getValue(i)) }
        Play.HYPER -> level.answer.sets.foldIndexed(this) { i, s, set -> set.fold(Game.activate(s, i + 1)) { t, n -> Game.touch(t, n).first } }
    }

    /** Fa ciò che un aiuto suggerisce. */
    private fun follow(s: GameState, h: Hint): GameState = when (h) {
        is Hint.Paint -> generateSequence(s) { Game.touch(it, h.node).first }.first { Arena.colours(it.level, it.marks)[h.node - 1] == h.group }
        is Hint.Pick -> Game.touch(s, h.node).first
        is Hint.PickEdge -> Game.pair(s, h.edge.u, h.edge.v).first
        is Hint.Step -> h.move?.let { if (it.u == it.v) Game.touch(s, it.u) else Game.pair(s, it.u, it.v) }?.first ?: Game.undo(s)
        is Hint.Member -> Game.touch(Game.activate(s, h.set), h.node).first
        is Hint.Cell -> generateSequence(s) { Game.cell(it, h.row, h.col) }.first { Arena.cells(it.level, it.marks)[h.row][h.col] == h.value }
        is Hint.Swap -> Game.swap(s, h.a, h.b)
        is Hint.Answer -> Game.answer(s.copy(selected = h.index), h.value)
        is Hint.Next -> Game.touch(s, h.node!!).first
        is Hint.Move -> Game.toggle(s, h.edge.u, h.edge.v).first
        else -> error("$h")
    }

    @Test
    fun `le ricette danno livelli che si vincono, e gli aiuti portano alla fine`() {
        for (m in Scenarios.METRICS) for (seed in 1..3) {
            val l = Scenarios.make(m, seed, tier = 2 * seed - 1)
            assertTrue("${l.id}", m in l.metrics)
            assertFalse("${l.id} si vince senza giocare", Game.review(l).evaluate().all { it.ok })
            assertEquals(l.id, Status.WON, Game.verify(Game.campaign(l.copy(id = "1-1")).solve()).status)
            var s = Game.campaign(l.copy(id = "1-1")).copy(hintsUsed = 2)
            for (step in 0..60) {
                val h = Coach.nextHint(s) ?: break
                s = follow(s, h)
            }
            assertTrue("${l.id}: gli aiuti non arrivano in fondo", s.evaluate().all { it.ok })
        }
    }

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
        val s = Game.campaign(level("13-3"))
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
        for (id in listOf("1-6", "2-9", "3-9", "4-8", "5-4", "6-9", "8-5", "10-9", "11-6", "13-6")) {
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
        for (id in listOf("1-4", "11-9", "13-10", "6-9")) {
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
        // Dalla versione 4: i mondi dopo il decimo hanno cambiato posto.
        assertEquals(mapOf("13-1" to 1, "18-1" to 3, "20-2" to 2, "27-10" to 1), Codec.progress("""{"version":4,"stars":{"10-1":1,"11-1":3,"13-2":2,"17-10":1}}""").stars)
        assertEquals(mapOf("1-1" to 2), Codec.progress("""{"version":99,"stars":{"1-1":2},"seen":["futura"],"nuovo":{}}""").stars)
    }

    @Test
    fun `progressione - livelli in ordine e mondi uno dopo l'altro`() {
        var p = Progress()
        assertEquals("1-1", p.current)
        assertFalse(p.isOpen("1-2"))
        fun win(i: Int) { p = Scoring.record(p, Game.verify(Game.campaign(level("1-$i")).solve())).first }
        for (i in 1..9) win(i)
        assertTrue(p.isOpen("1-10"))
        assertFalse("Manca ancora un livello", p.isOpen("2-1"))
        win(10)
        assertTrue(p.isOpen("2-1"))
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
        var p = Progress(seriesRun = 4, seriesBest = 4, seriesTier = 6)
        val (q, out) = Scoring.record(p, Game.verify(Game.series(l, 4).solve()))
        assertEquals(5, q.seriesBest); assertTrue(out.record); assertTrue(Achievement.SERIES_5 in out.unlocked)
        p = Scoring.record(q, Game.tick(Game.series(l, 5), 9999.0)).first
        assertEquals(0, p.seriesRun); assertEquals(5, p.seriesBest)
        assertEquals("La difficoltà scende solo di due", 7 to 5, q.seriesTier to p.seriesTier)
        assertEquals("E si salva", 5, Codec.progress(Codec.encode(p)).seriesTier)
        assertEquals("Chi giocava già riparte vicino al record", 6, Codec.progress("""{"version":6,"seriesRun":0,"seriesBest":8}""").seriesTier)
        assertEquals("Non sale oltre il massimo", Progress.SERIES_TOP, Scoring.record(q.copy(seriesTier = Progress.SERIES_TOP), Game.verify(Game.series(l, 5).solve())).first.seriesTier)
        assertTrue(p.mastery.getValue(Metric.DEGREE).score < 1.0)
        val day = Scoring.record(p, Game.verify(Game.daily(l, 20270102).solve())).first
        assertTrue(day.daily.getValue(20270102).won)
    }

    @Test
    fun `i punti della serie seguono la difficolta`() {
        assertEquals(listOf(10, 25, 60), listOf(0, 3, 10).map(Points::series))
        val l = level("1-2")
        val one = Scoring.record(Progress(), Game.verify(Game.series(l, 0, 25).solve()))
        val two = Scoring.record(one.first, Game.verify(Game.series(l, 1, 60).solve()))
        assertEquals(85, two.first.seriesPoints); assertEquals(85, two.first.seriesScore); assertEquals(85, Points.of(two.first).series)
        val lost = Scoring.record(two.first, Game.tick(Game.series(l, 2, 40), 9999.0))
        assertEquals("Si perde la serie, non il record", 0 to 85, lost.first.seriesPoints to lost.first.seriesScore)
        assertEquals(85, lost.second.seriesPoints)
        // Una serie più corta ma più difficile può valere di più.
        val hard = Scoring.record(lost.first.copy(seriesPoints = 50, seriesRun = 1), Game.verify(Game.series(l, 1, 60).solve()))
        assertTrue(hard.second.record)
        assertEquals("I vecchi record valgono 10 punti a livello", 70, Codec.progress("""{"version":6,"seriesBest":7}""").seriesScore)
        assertEquals(two.first, Codec.progress(Codec.encode(two.first)))
    }

    @Test
    fun `la serie alterna livelli facili e difficili`() {
        assertEquals(listOf(4, 6, 3, 7, 4, 6), (0..5).map { Challenges.seriesStep(6, it) })
        assertEquals("Mai sotto zero", listOf(0, 0, 0, 1), (0..3).map { Challenges.seriesStep(0, it) })
        // A vittorie consecutive la difficoltà sale comunque, un giro dopo l'altro.
        val climb = (0..11).map { Challenges.seriesStep(minOf(Progress.SERIES_TOP, it), it) }
        assertTrue(climb.chunked(4).map { it.sum() }.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun `l'osservazione finale parla di cio che e successo`() {
        val s = Game.verify(Game.campaign(level("5-3")).solve())
        val insight = Coach.insight(s)
        assertTrue("$insight", insight is Insight.CloseWithFewEdges && insight.node == 1 && insight.degree == 2)
    }

    @Test
    fun `il riordino tiene i nodi dentro la tavola e separati`() {
        for (l in Content.levels) {
            val p = Layout.arrange(l.shape, l.solution.ifEmpty { l.given })
            assertEquals(l.shape.n, p.size)
            assertTrue(l.id, p.all { it.x in 0f..1f && it.y in 0f..1f })
            for (i in p.indices) for (j in 0 until i)
                assertTrue("${l.id}: ${i + 1} e ${j + 1}", kotlin.math.hypot(p[i].x - p[j].x, p[i].y - p[j].y) > 0.08f)
        }
    }

    @Test
    fun `percorso - mosse vietate, ritorno e annulla`() {
        val s = Game.campaign(level("3-5"))
        val one = Game.touch(s, 1).first
        assertEquals(Puzzle.Refusal.NO_EDGE, Game.touch(one, 4).third)
        val two = Game.touch(one, 2).first
        assertEquals(listOf(1, 2), two.marks.trail)
        assertEquals(Puzzle.Refusal.EDGE_USED, Game.touch(two, 1).third)
        assertEquals("Ritoccare l'ultimo nodo torna indietro", one.marks, Game.touch(two, 2).first.marks)
        assertEquals(one.marks, Game.undo(two).marks)
        assertEquals(two.marks, Game.redo(Game.undo(two)).marks)
        val ham = Game.campaign(level("3-8")).let { Game.touch(Game.touch(it, 3).first, 2).first }
        assertEquals(Puzzle.Refusal.NODE_USED, listOf(5, 4, 1).fold(ham) { s, n -> Game.touch(s, n).first }.let { Game.touch(it, 2).third })
    }

    @Test
    fun `attacco - budget, nodi protetti e archi`() {
        val s = Game.campaign(level("8-6"))
        val one = Game.touch(s, 1).first
        assertEquals(Puzzle.Refusal.NO_MOVES_LEFT, Game.touch(one, 2).third)
        assertEquals(emptyList<Int>(), Game.touch(one, 1).first.marks.nodes)
        val cut = Game.campaign(level("8-8"))
        assertEquals(Puzzle.Refusal.NO_EDGE, Game.pair(cut, 1, 2).third)
        assertEquals(1, Game.pair(cut, 1, 3).first.used)
        assertEquals(cut, Game.touch(cut, 4).first)
    }

    @Test
    fun `previsioni - la risposta va alla domanda scelta e poi si passa alla successiva`() {
        val s = Game.campaign(level("10-7"))
        assertEquals(0, s.selected)
        val given = s.level.given.first()
        assertEquals(Puzzle.Refusal.ALREADY_LINKED, Game.pair(s, given.u, given.v).third)
        val one = Game.pair(s, 5, 8).first
        assertEquals(Edge(5, 8), one.marks.pairs[0])
        assertEquals(1, one.selected)
        assertEquals("La sonda darebbe la risposta", s, Game.probe(s))
        val wrong = Game.verify(one)
        assertEquals(listOf(true, false, false), wrong.checks!!.map { it.ok })
    }

    @Test
    fun `gli aiuti risolvono anche i giochi con il grafo dato`() {
        for (l in Content.levels.filter { it.play != Play.BUILD }) {
            var s = Game.campaign(l).copy(hintsUsed = 2)
            var moves = 0
            while (!Puzzle.isSolved(l, s.marks) && moves++ < 30) {
                val h = checkNotNull(Coach.nextHint(s)) { l.id }
                s = Game.hint(s, h)
                s = when (h) {
                    is Hint.Next -> h.node?.let { Game.touch(s, it).first } ?: Game.undo(s)
                    is Hint.Remove -> Game.touch(s, h.node).first
                    is Hint.Cut -> Game.pair(s, h.edge.u, h.edge.v).first
                    is Hint.Guess -> Game.pair(s, h.edge.u, h.edge.v).first
                    else -> follow(s, h)
                }
            }
            assertTrue(l.id, Puzzle.isSolved(l, s.marks))
            assertEquals(l.id, 2, Game.stars(Game.verify(s), false))
        }
    }

    @Test
    fun `le partite dei giochi nuovi si salvano e si riprendono`() {
        for (l in Content.levels.filter { it.play != Play.BUILD }) {
            val s = Game.undo(Game.campaign(l).solve())
            assertEquals(l.id, s, Codec.game(Codec.encode(s)))
            assertEquals(l.id, Status.OUT_OF_TIME, Game.tick(Game.daily(l, 20270101), 301.0).status)
            assertTrue(l.id, Game.reveal(Game.verify(Game.campaign(l))).checks!!.all { it.ok })
        }
    }

    @Test
    fun `i progressi della versione precedente passano ai mondi rinumerati`() {
        val old = """{"version":1,"stars":{"1-1":3,"2-10":2,"3-1":1,"4-10":3,"5-3":2,"6-10":1},"achievements":["EXAM","TREE"],"seen":["tri"]}"""
        val p = Codec.progress(old)
        assertEquals(mapOf("1-1" to 3, "2-10" to 2, "4-1" to 1, "5-10" to 3, "11-3" to 2, "13-10" to 1), p.stars)
        assertEquals("Un traguardo rimosso si ignora", setOf(Achievement.TREE), p.achievements)
        assertEquals("La conversione avviene una volta sola", p, Codec.progress(Codec.encode(p)))
        assertTrue("I mondi già iniziati restano aperti", p.isWorldOpen(4) && p.isWorldOpen(5) && p.isWorldOpen(11))
    }

    @Test
    fun `sfida del giorno e serie usano anche i giochi nuovi`() {
        val all = Metric.entries.toSet()
        val days = (1..12).flatMap { m -> (1..28).map { 20270000 + 100 * m + it } }.map { Challenges.dailyLevel(it, 22) }
        assertEquals(Play.entries.toSet(), days.map { it.play }.toSet())
        assertTrue((20270101..20270131).all { d -> Challenges.dailyLevel(d, 2).let { l -> l.play == Play.BUILD && l.metrics.all { it.world <= 2 } } })
        assertTrue((20270101..20270131).all { d -> Challenges.dailyLevel(d, 9).let { l -> l.play != Play.PREDICT && l.metrics.all { it.world <= 9 } } })
        val series = (1..300).map { Challenges.seriesLevel(6, all, it * 991) }
        assertEquals(Play.entries.toSet(), series.map { it.play }.toSet())
        assertTrue((1..40).all { Challenges.seriesLevel(0, all, it).play == Play.BUILD })
    }

    @Test
    fun `il ripasso propone sempre la misura richiesta`() {
        for (m in Metric.PLAYED) for (seed in 1..12) {
            val pool = Metric.entries.filter { it.world <= m.world }.toSet()
            assertTrue("$m $seed", m in Challenges.reviewLevel(m, pool, seed * 7919).metrics)
        }
    }

    @Test
    fun `traguardi nuovi`() {
        fun win(id: String, p: Progress = Progress()) = Scoring.record(p, Game.verify(Game.campaign(level(id)).solve())).second.unlocked
        assertTrue(Achievement.ONE_STROKE in win("3-5"))
        assertTrue(Achievement.WEAK_SPOT in win("8-6"))
        assertFalse(Achievement.ORACLE in win("10-4"))
        assertTrue(Achievement.ORACLE in win("10-7"))
        assertTrue(Achievement.BOSS in win("3-10"))
        assertTrue(Achievement.HALFWAY in win("1-1", Progress(stars = Content.levels.drop(1).take(Content.levels.size / 2 - 1).associate { it.id to 1 })))
        assertTrue(Achievement.JOURNEY in win("1-1", Progress(stars = Content.levels.drop(1).associate { it.id to 1 })))
        assertTrue(Achievement.COMEBACK in win("1-1", Progress(mastery = mapOf(Metric.EDGES to Mastery(3, 0.4)))))
        val week = (1..6).associate { 20270100 + it to DailyResult(60, 1, true) }
        val out = Scoring.record(Progress(daily = week), Game.verify(Game.daily(level("1-1"), 20270120).solve())).second
        assertTrue(Achievement.DAILY_7 in out.unlocked)
    }

    @Test
    fun `i punti della sfida premiano tempo e precisione`() {
        assertEquals(100, Points.daily(0, 1, true))
        assertEquals(40 + 20 + 20, Points.daily(150, 1, true))
        assertEquals(40, Points.daily(300, 3, true))
        assertEquals("Chi si riscatta conosce già il livello", 40, Points.daily(5, 1, true, retried = true))
        assertEquals(0, Points.daily(5, 3, false))
    }

    @Test
    fun `i livelli del giocatore crescono e coprono ogni punteggio`() {
        assertEquals(listOf(1, 1, 2, 2, 3, 4), listOf(0, 99, 100, 299, 300, 600).map(Points::level))
        for (t in 0..9000 step 7) Points.level(t).let { assertTrue(t >= Points.start(it) && t < Points.start(it + 1)) }
    }

    @Test
    fun `rigiocare non aggiunge punti e il dettaglio somma al totale`() {
        val win = Game.verify(Game.campaign(level("1-1")).solve())
        val (one, first) = Scoring.record(Progress(), win)
        assertEquals("Tre stelle e il primo traguardo", 30 + 50, first.points)
        assertEquals(first.points, Points.of(one).total)
        assertEquals(null, first.levelUp)
        assertEquals(0, Scoring.record(one, win).second.points)
        val rich = Progress(stars = mapOf("1-1" to 3, "1-2" to 2), seriesBest = 6, daily = mapOf(20270101 to DailyResult(150, 1, true)), achievements = setOf(Achievement.DAILY))
        assertEquals(Breakdown(5, 1, 80, 60, 1), Points.of(rich))
        assertEquals(50 + 80 + 60 + 50, Points.of(rich).total)
    }

    @Test
    fun `i punti delle sfide non si perdono con il passare dei giorni`() {
        var p = Progress()
        val win = Game.verify(Game.daily(level("1-1"), 0).solve())
        for (d in 1..90) p = Scoring.record(p, win.copy(tag = 20270000 + d)).first
        assertEquals(60, p.daily.size)
        assertEquals(90, p.dailyWins)
        assertEquals(9000, p.dailyPoints)
        assertEquals("Un giorno conta una volta sola", p.dailyPoints, Scoring.record(p, win.copy(tag = 20270090)).first.dailyPoints)
        assertEquals(p, Codec.progress(Codec.encode(p)))
    }

    @Test
    fun `una sconfitta riscattata vale meno`() {
        val lost = (1..3).fold(Game.daily(level("1-1"), 20270101)) { s, _ -> Game.verify(s) }
        val (p, _) = Scoring.record(Progress(), lost)
        assertEquals(0, p.dailyPoints)
        assertEquals(40, Scoring.record(p, Game.verify(Game.daily(level("1-1"), 20270101).solve())).first.dailyPoints)
    }

    @Test
    fun `chi aggiorna l'app riceve i punti delle sfide passate`() {
        val p = Codec.progress("""{"version":2,"daily":{"20261228":{"seconds":150,"attempts":1,"won":true},"20261229":{"seconds":90,"attempts":3,"won":false}}}""")
        assertEquals(80, p.dailyPoints)
        assertEquals(1, p.dailyWins)
        assertEquals(Profile(), p.profile)
    }

    @Test
    fun `chi conosceva un mondo non lo ritrova chiuso per le misure aggiunte`() {
        val p = Codec.progress("""{"version":2,"stars":{"5-1":3},"seen":["edges","deg","dens","comps"]}""")
        assertTrue(Metric.AVERAGE_DEGREE in p.seen)
        assertFalse(Metric.HARMONIC in p.seen)
        assertEquals(1, p.knownWorlds)
        assertEquals(mapOf("5-1" to 3), p.stars)
        assertEquals(p, Codec.progress(Codec.encode(p.copy(known = emptySet()))))
    }

    @Test
    fun `fasce della sfida e nome del profilo`() {
        assertEquals(listOf(1, 1, 2, 2, 2, 5, 5, 5, 5, 5, 10, 10, 10, 13), (0..13).map { DailyBand.of(it).world })
        assertEquals("Ada Lovelace", Profile.clean("  Ada \n Lovelace"))
        assertEquals(20, Profile.clean("x".repeat(50)).length)
    }
}
