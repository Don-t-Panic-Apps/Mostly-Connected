package com.dontpanicapps.mostlyconnected.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.game.Splitter
import com.dontpanicapps.mostlyconnected.game.Achievement
import com.dontpanicapps.mostlyconnected.game.LabTool
import com.dontpanicapps.mostlyconnected.game.Game
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.game.Status
import com.dontpanicapps.mostlyconnected.online.Board
import com.dontpanicapps.mostlyconnected.online.Entry
import com.dontpanicapps.mostlyconnected.online.Leaderboards
import com.dontpanicapps.mostlyconnected.online.NoLeaderboards
import com.dontpanicapps.mostlyconnected.online.Span
import com.dontpanicapps.mostlyconnected.online.scores
import com.dontpanicapps.mostlyconnected.ui.arrival.Feat
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "it-w360dp-h640dp-xhdpi")
class AppTest {
    @get:Rule
    val rule = createComposeRule()

    private val ads = CountingAds()

    private fun launch(store: MemoryStore = MemoryStore(), day: LocalDate = LocalDate.of(2027, 1, 1), boards: Leaderboards = NoLeaderboards): AppViewModel {
        val vm = AppViewModel(store, ads = ads, leaderboards = boards, background = Dispatchers.Unconfined, date = { day })
        rule.setContent { Root(vm) }
        rule.waitForIdle()
        return vm
    }

    private fun tap(node: Int) {
        rule.onNodeWithTag("node-$node").performTouchInput { click() }
        rule.waitForIdle()
    }

    private fun link(edges: List<Edge>) = edges.forEach { tap(it.u); tap(it.v) }

    private fun AppViewModel.solve(id: String) {
        play(id); while (state.value.screen == Screen.Card) closeCard()
        for (e in Content.level(id)!!.solution) link(e.u, e.v)
        verify()
    }

    @Test
    fun `un mondo nuovo si apre con l'arrivo di Ed, poi si va dove si voleva`() {
        val before = progressAt(Content.TO_UNLOCK_NEXT - 1)
        val last = "1-${Content.TO_UNLOCK_NEXT}"
        val vm = launch(MemoryStore(before))
        vm.solve(last); rule.waitForIdle()
        assertNull("Prima si legge il risultato", vm.state.value.arrival)
        rule.onNodeWithTag("primary").performClick(); rule.waitForIdle()
        assertEquals(Arrival(2, Arrival.Then.NEXT_LEVEL), vm.state.value.arrival)
        rule.onNodeWithTag("arrival").assertIsDisplayed()
        rule.onNodeWithTag("arrival-continue").performClick(); rule.waitForIdle()
        assertNull(vm.state.value.arrival)
        assertEquals("1-${Content.TO_UNLOCK_NEXT + 1}", vm.state.value.game?.level?.id)
        // Un livello che non apre nulla passa subito al successivo.
        vm.leaveGame(); vm.solve("1-${Content.TO_UNLOCK_NEXT + 1}"); vm.onward(next = false)
        assertNull(vm.state.value.arrival)
        assertEquals(Screen.Tabs, vm.state.value.screen)
    }

    @Test
    fun `dall'arrivo si esplora il mondo nuovo, e dal viaggio si rivede`() {
        val vm = launch(MemoryStore(progressAt(Content.TO_UNLOCK_NEXT - 1)))
        vm.solve("1-${Content.TO_UNLOCK_NEXT}"); vm.back(); rule.waitForIdle()
        assertEquals(Arrival(2, Arrival.Then.LEAVE), vm.state.value.arrival)
        rule.onNodeWithTag("arrival-explore").performClick(); rule.waitForIdle()
        assertEquals(Tab.JOURNEY, vm.state.value.tab)
        rule.onNodeWithTag("arrival-again").performClick(); rule.waitForIdle()
        assertEquals(Arrival(2, Arrival.Then.NOTHING), vm.state.value.arrival)
        vm.back(); rule.waitForIdle()
        assertNull(vm.state.value.arrival)
        assertEquals(Tab.JOURNEY, vm.state.value.tab)
        vm.watchArrival(3)
        assertNull("Un mondo chiuso resta una sorpresa", vm.state.value.arrival)
    }

    private fun AppViewModel.lose() = tick(99_999.0)
    private fun AppViewModel.win() {
        val l = state.value.game!!.level
        if (l.play == com.dontpanicapps.mostlyconnected.engine.Play.BUILD) l.solution.forEach { link(it.u, it.v) } else answer(l)
        verify()
    }

    @Test
    fun `la serie si festeggia ogni cinque livelli e si consola quando finisce`() {
        fun start(run: Int) = AppViewModel(MemoryStore(progressAt(43).copy(seriesRun = run, calculatorSeen = true)), background = Dispatchers.Unconfined).apply { playSeries(); rule.waitForIdle(); while (state.value.screen == Screen.Card) closeCard() }
        fun finish(vm: AppViewModel, win: Boolean): Feat? {
            assertEquals(com.dontpanicapps.mostlyconnected.game.Mode.SERIES, vm.state.value.game?.mode)
            if (win) vm.win() else vm.lose()
            assertFalse(vm.state.value.game!!.playing)
            return vm.state.value.arrival?.feat
        }
        assertEquals(Feat.Streak(5), finish(start(4), win = true))
        assertNull(finish(start(5), win = true))
        assertEquals(Feat.Streak(10), finish(start(9), win = true))
        assertEquals(Feat.StreakOver(3), finish(start(3), win = false))
        assertNull("Una serie corta finisce senza cerimonie", finish(start(2), win = false))
    }

    @Test
    fun `la sfida del giorno ha la sua animazione, poi il risultato`() {
        val vm = launch(MemoryStore(progressAt(43)))
        vm.playDaily(); rule.waitForIdle(); while (vm.state.value.screen == Screen.Card) vm.closeCard()
        vm.lose(); rule.waitForIdle()
        assertEquals(Feat.DailyLost(20270101), vm.state.value.arrival?.feat)
        rule.onNodeWithTag("arrival-continue").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("result").assertIsDisplayed()
        vm.retry(); rule.waitForIdle(); while (vm.state.value.screen == Screen.Card) vm.closeCard()
        vm.win(); rule.waitForIdle()
        assertTrue(vm.state.value.arrival?.feat is Feat.DailyWon)
        vm.back(); rule.waitForIdle()
        rule.onNodeWithTag("result").assertIsDisplayed()
    }

    @Test
    fun `un tocco salta l'animazione senza chiuderla`() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(MemoryStore(progressAt(Content.TO_UNLOCK_NEXT)), background = Dispatchers.Unconfined)
        rule.setContent { Root(vm) }
        vm.watchArrival(2); rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithTag("arrival-continue").assertDoesNotExist()
        rule.onNodeWithTag("arrival").performClick(); rule.mainClock.advanceTimeBy(100)
        rule.onNodeWithTag("arrival-continue").assertIsDisplayed()
    }

    @Test
    fun `primo avvio - scheda, livello, vittoria e livello successivo`() {
        val store = MemoryStore()
        val vm = launch(store)
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals(Metric.EDGES, vm.state.value.card?.metric)

        link(listOf(Edge(2, 3), Edge(3, 4)))
        rule.onNodeWithTag("live").assertTextEquals("3")
        rule.onNodeWithText("Esatto!").assertIsDisplayed()
        rule.onNodeWithTag("card-close").performClick()
        rule.waitForIdle()

        rule.onNodeWithTag("verify").assertIsNotEnabled()
        link(Content.level("1-1")!!.solution)
        rule.onNodeWithTag("budget", useUnmergedTree = true).assertTextEquals("4/5")
        rule.onNodeWithTag("verify").performClick()
        rule.waitForIdle()
        assertEquals(Status.WON, vm.state.value.game?.status)
        assertEquals(3, vm.state.value.progress.stars["1-1"])
        assertNull("La partita finita non va ripresa", store.gameJson)

        rule.onNodeWithTag("primary").performClick()
        rule.waitForIdle()
        assertEquals("1-2", vm.state.value.game?.level?.id)
        assertEquals("Il grado va spiegato prima", Metric.DEGREE, vm.state.value.card?.metric)
        assertEquals(0, ads.shown)
    }

    @Test
    fun `trascinare da un nodo all'altro li collega`() {
        val vm = launch(MemoryStore(progressAt(1)))
        vm.play("1-2")
        rule.waitForIdle()
        rule.onNodeWithTag("node-1").performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(30f, 30f))
        }
        // Rilascia sopra il nodo 3, calcolando la posizione dai due elementi.
        val a = rule.onNodeWithTag("node-1").fetchSemanticsNode().boundsInRoot.center
        val b = rule.onNodeWithTag("node-3").fetchSemanticsNode().boundsInRoot.center
        rule.onNodeWithTag("node-1").performTouchInput {
            moveTo(center + (b - a))
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf(Edge(1, 3)), vm.state.value.game?.edges)
    }

    @Test
    fun `toccare un elastico lo toglie`() {
        val vm = launch(MemoryStore(progressAt(1)))
        vm.play("1-2")
        rule.waitForIdle()
        link(listOf(Edge(1, 3)))
        val a = rule.onNodeWithTag("node-1").fetchSemanticsNode().boundsInRoot.center
        val b = rule.onNodeWithTag("node-3").fetchSemanticsNode().boundsInRoot.center
        rule.onNodeWithTag("node-1").performTouchInput { click(center + (b - a) / 2f) }
        rule.waitForIdle()
        assertEquals(emptyList<Edge>(), vm.state.value.game?.edges)
        vm.undo()
        assertEquals(listOf(Edge(1, 3)), vm.state.value.game?.edges)
    }

    @Test
    fun `tre errori fanno perdere e la soluzione si puo vedere`() {
        val vm = launch(MemoryStore(progressAt(11)))
        vm.play("2-2")
        rule.waitForIdle()
        link(listOf(Edge(1, 2)))
        repeat(3) { rule.onNodeWithTag("verify").performClick(); rule.waitForIdle() }
        assertEquals(Status.OUT_OF_ATTEMPTS, vm.state.value.game?.status)
        rule.onNodeWithTag("result").assertIsDisplayed()
        vm.reveal()
        rule.waitForIdle()
        assertTrue(vm.state.value.game!!.checks!!.all { it.ok })
        assertNull("Vedere la soluzione non vale come vittoria", vm.state.value.progress.stars["2-2"])
    }

    @Test
    fun `la sfida del giorno scade`() {
        val vm = launch(MemoryStore(progressAt(20)))
        vm.playDaily()
        rule.waitForIdle()
        val game = assertNotNull(vm.state.value.game).let { vm.state.value.game!! }
        assertEquals(20270101, game.tag)
        vm.tick(299.0)
        assertTrue(vm.state.value.game!!.playing)
        vm.tick(2.0)
        assertEquals(Status.OUT_OF_TIME, vm.state.value.game?.status)
        assertFalse(vm.state.value.progress.daily.getValue(20270101).won)
    }

    @Test
    fun `il tempo della sfida corre anche fuori`() {
        val store = MemoryStore(progressAt(20))
        var now = 1_000_000L
        fun open() = AppViewModel(store, background = kotlinx.coroutines.Dispatchers.Unconfined, date = { LocalDate.of(2027, 1, 1) }, clock = { now })
        val vm = open()
        rule.setContent { Root(vm) }; rule.waitForIdle()
        rule.onNodeWithTag("daily").performScrollTo().performClick(); rule.waitForIdle()
        assertNull("Prima si avvisa", vm.state.value.game)
        rule.onNodeWithTag("daily-start").performClick(); rule.waitForIdle()
        val level = vm.state.value.game!!.level
        now += 60_000; vm.tick(0.25)
        assertEquals(60.0, vm.state.value.game!!.elapsed, 1.0)
        vm.verify()
        val tries = vm.state.value.game!!.attemptsLeft
        vm.leaveGame(); now += 100_000; vm.playDaily()
        val g = vm.state.value.game!!
        assertEquals("Stesso livello", level, g.level)
        assertEquals("Le verifiche usate restano usate", tries, g.attemptsLeft)
        assertEquals(160.0, g.elapsed, 1.0)
        // Un orologio spostato indietro non regala tempo.
        now -= 500_000; vm.tick(0.25)
        assertTrue(vm.state.value.game!!.elapsed >= 160.0)
        // Nemmeno chiudere l'app ferma il conto.
        vm.leaveGame(); now += 200_000
        val again = open()
        again.playDaily()
        assertEquals(Status.OUT_OF_TIME, again.state.value.game!!.status)
        assertFalse(again.state.value.progress.daily.getValue(20270101).won)
        assertNull(again.state.value.progress.openDaily)
    }

    @Test
    fun `la partita riprende dopo la chiusura del processo`() {
        val level = Content.level("4-4")!!
        val saved = Game.tick(Game.toggle(Game.campaign(level), 1, 2).first, 42.0)
        val vm = launch(MemoryStore(progressAt(33), saved))
        assertEquals(Screen.Play, vm.state.value.screen)
        assertEquals(listOf(Edge(1, 2)), vm.state.value.game?.edges)
        assertTrue(vm.state.value.game!!.elapsed >= 42.0)
        rule.onNodeWithTag("budget", useUnmergedTree = true).assertTextEquals("1/${level.maxEdges}")
    }

    @Test
    fun `ogni modifica salva la partita`() {
        val store = MemoryStore(progressAt(1))
        val vm = launch(store)
        vm.play("1-2")
        vm.link(1, 2)
        rule.waitForIdle()
        assertTrue(store.gameJson!!.contains("\"edges\":[[1,2]]"))
        vm.leaveGame()
        rule.waitForIdle()
        assertNull(store.gameJson)
    }

    @Test
    fun `la pubblicita viene chiamata solo tra due livelli e mai prima del sesto`() {
        val vm = launch(MemoryStore(progressAt(4)))
        fun win(id: String) {
            vm.play(id)
            for (e in Content.level(id)!!.solution) vm.link(e.u, e.v)
            vm.verify()
            assertEquals(Status.WON, vm.state.value.game?.status)
        }
        win("1-5"); vm.playNext(); assertEquals(0, ads.shown)
        win("1-6"); assertEquals(0, ads.shown); vm.playNext(); assertEquals(1, ads.shown)
        vm.link(1, 2); repeat(3) { vm.verify() }
        vm.retry(); vm.leaveGame(); vm.openCard(Metric.DEGREE, CardOrigin.NOTEBOOK); vm.closeCard()
        vm.playDaily(); vm.leaveGame()
        assertEquals(1, ads.shown)
    }

    @Test
    fun `la serie si apre con quattro metriche e finisce uscendo`() {
        val vm = launch(MemoryStore(Progress(seen = setOf(Metric.EDGES, Metric.DEGREE, Metric.DENSITY))))
        vm.playSeries()
        assertNull(vm.state.value.game)
        vm.openCard(Metric.COMPONENTS, CardOrigin.NOTEBOOK); vm.closeCard()
        vm.playSeries()
        rule.waitForIdle()
        val g = vm.state.value.game!!
        assertTrue(vm.state.value.progress.seen.containsAll(g.level.metrics))
        for (e in g.level.solution) vm.link(e.u, e.v)
        vm.verify()
        assertEquals(1, vm.state.value.progress.seriesRun)
        vm.playSeries()
        rule.waitForIdle()
        assertEquals(1, vm.state.value.game?.tag)
        vm.leaveGame()
        assertEquals(0, vm.state.value.progress.seriesRun)
        assertEquals(1, vm.state.value.progress.seriesBest)
    }

    @Test
    fun `il ripasso parte per ogni metrica`() {
        val vm = launch(MemoryStore(progressAt(Content.levels.size)))
        for (m in Metric.PLAYED) {
            vm.playReview(m)
            rule.waitForIdle()
            assertTrue("$m", vm.state.value.game!!.level.metrics.contains(m))
            vm.leaveGame()
        }
    }

    @Test
    fun `la sfida del giorno usa solo misure gia incontrate`() {
        val vm = launch()
        vm.playDaily()
        assertNull("Chi inizia non la trova aperta", vm.state.value.game)
        for (m in Metric.PLAYED.filter { it.world == 1 }) { vm.openCard(m, CardOrigin.NOTEBOOK); vm.closeCard() }
        assertEquals(1, vm.state.value.progress.knownWorlds)
        vm.playDaily()
        rule.waitForIdle()
        assertTrue(vm.state.value.game!!.level.metrics.all { it.world == 1 })
    }

    @Test
    fun `dal viaggio si sceglie un livello e si gioca`() {
        val vm = launch(MemoryStore(progressAt(3)))
        rule.onNodeWithTag("tab-JOURNEY").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("level-1-2").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("play-level").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals("1-2", vm.state.value.game?.level?.id)
        vm.leaveGame()
        rule.waitForIdle()
        assertEquals("Si torna al viaggio", Tab.JOURNEY, vm.state.value.tab)
        rule.onNodeWithTag("level-1-9").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("play-level").assertIsNotEnabled()
    }

    @Test
    fun `l'apertura si puo saltare e non copre una partita da riprendere`() {
        val saved = Game.campaign(Content.level("1-1")!!)
        val resumed = AppViewModel(MemoryStore(game = saved), background = Dispatchers.Unconfined, opening = true)
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(MemoryStore(), background = Dispatchers.Unconfined, opening = true)
        rule.setContent { Root(vm) }
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithTag("opening").performClick()
        rule.mainClock.advanceTimeBy(200)
        assertFalse(vm.state.value.opening)
        assertFalse(resumed.state.value.opening)
        assertEquals(Screen.Play, resumed.state.value.screen)
    }

    @Test
    fun `gli archi iniziali di una scheda si tolgono e non si duplicano`() {
        val vm = launch(MemoryStore(progressAt(Content.levels.size)))
        for (t in Content.tutorials.values.filter { it.level == null }) for (e in t.edges) {
            vm.openCard(t.metric, CardOrigin.NOTEBOOK)
            if (t.shape.directed) vm.cardLink(e.u, e.v) else vm.cardLink(e.v, e.u)
            assertEquals("${t.metric} $e", t.edges - e, vm.state.value.card?.edges)
        }
    }

    @Test
    fun `navigazione tra le sezioni`() {
        val vm = launch(MemoryStore(progressAt(12)))
        for (t in listOf(Tab.JOURNEY, Tab.LAB, Tab.NOTEBOOK)) {
            rule.onNodeWithTag("tab-$t").performClick()
            rule.waitForIdle()
            assertEquals(t, vm.state.value.tab)
        }
        vm.openMetric(Metric.CLOSENESS)
        rule.waitForIdle()
        assertTrue(vm.back())
        assertTrue(vm.back())
        assertEquals(Tab.HOME, vm.state.value.tab)
        assertFalse(vm.back())
    }

    private fun centre(node: Int) = rule.onNodeWithTag("node-$node").fetchSemanticsNode().boundsInRoot.center

    @Test
    fun `traccia - un solo trascinamento percorre piu nodi`() {
        val vm = launch(MemoryStore(progressAt(Content.levels.size)))
        vm.play("3-8")
        rule.waitForIdle()
        rule.onNodeWithTag("node-3").performTouchInput {
            val start = centre(3)
            down(center)
            for (n in listOf(2, 1, 4)) { val to = center + (centre(n) - start); moveTo(center + (centre(n) - start) * 0.9f + (to - center) * 0.1f) }
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf(3, 2, 1, 4), vm.state.value.game?.marks?.trail)
        listOf(7, 8, 9, 6, 5).forEach { tap(it) }
        rule.onNodeWithTag("budget", useUnmergedTree = true).assertTextEquals("9/9")
        rule.onNodeWithTag("verify").performClick()
        assertEquals(Status.WON, vm.state.value.game?.status)
    }

    @Test
    fun `attacco e previsioni si giocano toccando i nodi`() {
        val vm = launch(MemoryStore(progressAt(Content.levels.size)))
        vm.play("8-6")
        rule.waitForIdle()
        rule.onNodeWithTag("verify").assertIsNotEnabled()
        tap(4)
        rule.onNodeWithTag("verify").performClick()
        assertEquals(Status.WON, vm.state.value.game?.status)
        vm.play("8-8")
        rule.waitForIdle()
        link(Content.level("8-8")!!.answer.edges)
        rule.onNodeWithTag("verify").performClick()
        assertEquals(Status.WON, vm.state.value.game?.status)
        vm.play("10-4")
        rule.waitForIdle()
        tap(3); tap(5)
        rule.onNodeWithTag("verify").assertIsNotEnabled()
        tap(2); tap(4)
        rule.onNodeWithTag("verify").performClick()
        assertEquals(Status.WON, vm.state.value.game?.status)
    }

    private fun AppViewModel.win(id: String) {
        play(id)
        while (state.value.screen == Screen.Card) closeCard()
        for (e in Content.level(id)!!.solution) link(e.u, e.v)
        verify()
        assertEquals(Status.WON, state.value.game?.status)
    }

    @Test
    fun `profilo - nome, avatar e dettaglio dei punti`() {
        val store = MemoryStore()
        val vm = launch(store)
        vm.win("1-1"); vm.leaveGame(); vm.openTab(Tab.HOME)
        rule.waitForIdle()
        rule.onNodeWithTag("profile").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("total").assertTextEquals("80")
        rule.onNodeWithTag("name").performTextInput("Ada")
        rule.onNodeWithTag("avatar").performScrollTo().performClick()
        rule.waitForIdle()
        for (a in com.dontpanicapps.mostlyconnected.game.Avatar.entries) rule.onNodeWithTag("avatar-$a").assertExists()
        rule.onNodeWithTag("avatar-FOX").performScrollTo().performClick()
        rule.waitForIdle()
        val saved = com.dontpanicapps.mostlyconnected.data.Codec.progress(store.progressJson)
        assertEquals("Ada", saved.profile.name)
        assertEquals(com.dontpanicapps.mostlyconnected.game.Avatar.FOX, saved.profile.avatar)
        rule.onNodeWithTag("boards").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals("Senza identificativi le classifiche sono spente", BoardStatus.UNAVAILABLE, vm.state.value.board.status)
        vm.back()
        assertEquals("Si torna al profilo", Screen.ProfilePage, vm.state.value.screen)
        vm.reset()
        assertEquals("Azzerare i progressi non cancella il nome", "Ada", vm.state.value.progress.profile.name)
    }

    @Test
    fun `nessun invio senza consenso, poi punti e serie`() {
        val boards = FakeLeaderboards()
        val vm = launch(boards = boards)
        vm.win("1-1")
        assertEquals(0, boards.starts)
        assertTrue(boards.sent.isEmpty())
        vm.leaveGame(); vm.openBoards()
        assertEquals(BoardStatus.SIGNED_OUT, vm.state.value.board.status)
        assertTrue(boards.asked.isEmpty())
        rule.waitForIdle()
        rule.onNodeWithTag("join").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(vm.state.value.progress.settings.online)
        assertEquals(mapOf(Board.POINTS to 80L), boards.sent.last())
        assertEquals(Board.POINTS to Span.ALL, boards.asked.last())
        vm.showBoard(Ranking.DAILY)
        assertEquals("Fascia di chi non ha finito il primo mondo", Board.DAILY_BEGINNERS to Span.TODAY, boards.asked.last())
        vm.leaveBoards()
        val before = boards.sent.size
        vm.win("1-2")
        assertEquals("Dopo l'uscita non si invia più nulla", before, boards.sent.size)
    }

    @Test
    fun `accesso rifiutato e lettura fallita non bloccano`() {
        val boards = FakeLeaderboards(signedIn = false, rows = null)
        val vm = launch(boards = boards)
        vm.openBoards(); vm.joinBoards()
        assertTrue(vm.state.value.board.refused)
        assertFalse(vm.state.value.progress.settings.online)
        boards.signedIn = true
        vm.joinBoards()
        assertEquals(BoardStatus.FAILED, vm.state.value.board.status)
        boards.rows = listOf(Entry("1", "Ada", 900, false))
        vm.loadBoard()
        assertEquals(BoardStatus.READY, vm.state.value.board.status)
    }

    @Test
    fun `i livelli sbloccati per prova non entrano in classifica`() {
        assertTrue(scores(Progress(stars = mapOf("1-1" to 3), unlockAll = true), 20270101).isEmpty())
        val p = progressAt(100).copy(daily = mapOf(20270101 to com.dontpanicapps.mostlyconnected.game.DailyResult(0, 1, true, band = com.dontpanicapps.mostlyconnected.game.DailyBand.EXPLORERS)), dailyPoints = 100, seriesBest = 4, seriesScore = 40)
        assertEquals(mapOf(Board.POINTS to 3140L, Board.SERIES to 40L, Board.DAILY_EXPLORERS to 100L), scores(p, 20270101))
        assertEquals("Il risultato di ieri non vale oggi", setOf(Board.POINTS, Board.SERIES), scores(p, 20270102).keys)
    }

    @Test
    fun `la sfida cambia insieme alle classifiche`() {
        val rome = java.time.ZoneId.of("Europe/Rome")
        assertEquals("8:00", nextDailyTime(java.time.ZonedDateTime.of(2026, 12, 29, 22, 0, 0, 0, rome), rome))
        assertEquals("9:00", nextDailyTime(java.time.ZonedDateTime.of(2027, 7, 1, 22, 0, 0, 0, rome), rome))
    }

    @Test
    fun `il nome di Play Giochi si propone solo a chi non ne ha uno`() {
        val boards = FakeLeaderboards().apply { name = "  AdaGiocaTantissimoOgniGiorno" }
        val vm = launch(boards = boards)
        vm.openBoards(); vm.joinBoards()
        rule.waitForIdle()
        assertEquals("Senza risposta il nome non cambia", "", vm.state.value.progress.profile.name)
        rule.onNodeWithTag("name-yes").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals("AdaGiocaTantissimoOg", vm.state.value.progress.profile.name)
        assertEquals(null, vm.state.value.board.proposedName)
        vm.leaveBoards(); vm.joinBoards()
        assertEquals("Chi ha già un nome non riceve proposte", null, vm.state.value.board.proposedName)
        vm.rename(""); vm.leaveBoards(); vm.joinBoards(); vm.answerName(false)
        assertEquals("", vm.state.value.progress.profile.name)
    }

    @Test
    fun `schede - si raccolgono, si girano e si ripassano`() {
        val vm = launch()
        vm.win("1-1"); vm.leaveGame(); vm.openTab(Tab.NOTEBOOK); vm.openSection(Section.CARDS)
        rule.waitForIdle()
        rule.onNodeWithTag("flash-edges").assertExists()
        rule.onNodeWithTag("flash-deg").assertDoesNotExist()
        rule.onNodeWithTag("flash-edges").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("formula", useUnmergedTree = true).assertDoesNotExist()
        rule.onNodeWithTag("card-edges").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("formula", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("card-next").assertIsNotEnabled()
        vm.back()
        assertEquals("Si torna allo scaffale", Section.CARDS, vm.state.value.section)
        vm.study(); rule.waitForIdle()
        rule.onNodeWithTag("study-quiz-false").performClick(); rule.waitForIdle()
        assertNull(vm.state.value.study.question)
        rule.onNodeWithTag("study-show").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("grade-AGAIN").performClick(); rule.waitForIdle()
        assertEquals("Chi non la sa la ritrova subito", listOf(Metric.EDGES), vm.state.value.study.queue)
        assertTrue(vm.state.value.progress.known.isEmpty())
        rule.onNodeWithTag("study-show").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("grade-GOOD").performClick(); rule.waitForIdle()
        assertEquals(setOf(Metric.EDGES), vm.state.value.progress.known)
        rule.onNodeWithTag("study-done").assertExists()
        rule.onNodeWithTag("study-close").performScrollTo().performClick(); rule.waitForIdle()
        assertEquals("Finito il ripasso si torna al quaderno", Screen.Tabs, vm.state.value.screen)
    }

    @Test
    fun `quiz - si risponde, si vota e la scheda torna quando serve`() {
        val store = MemoryStore(progressAt(20).copy(seen = Metric.PLAYED.take(30).toSet()))
        var today = LocalDate.of(2027, 1, 1)
        val vm = AppViewModel(store, background = kotlinx.coroutines.Dispatchers.Unconfined, date = { today })
        rule.setContent { Root(vm) }
        rule.waitForIdle()
        rule.onNodeWithTag("study").performScrollTo().performClick(); rule.waitForIdle()
        assertEquals("Dieci nuove al giorno", 10, vm.state.value.study.queue.size)
        val first = vm.state.value.study.queue.first()
        assertEquals("Si comincia dalla prima del percorso", Metric.entries.first(), first)
        // Sbagliata: si vede quella giusta e la scheda va in fondo.
        val q = vm.state.value.study.question!!
        rule.onNodeWithTag("grade-GOOD").assertDoesNotExist()
        rule.onNodeWithTag("option-${(q.right + 1) % q.size}").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithTag("explanation").assertExists()
        rule.onNodeWithTag("grade-GOOD").assertDoesNotExist()
        rule.onNodeWithTag("grade-AGAIN").performClick(); rule.waitForIdle()
        assertEquals(first, vm.state.value.study.queue.last())
        // Tutte giuste fino alla fine.
        var asked = 0
        while (vm.state.value.study.queue.isNotEmpty()) {
            val s = vm.state.value.study
            rule.onNodeWithTag("option-${s.question!!.right}").performScrollTo().performClick(); rule.waitForIdle()
            rule.onNodeWithTag("grade-GOOD").performClick(); rule.waitForIdle()
            assertTrue("Il ripasso finisce", ++asked < 30)
        }
        rule.onNodeWithTag("study-done").assertExists()
        assertEquals("Per oggi basta", 0, vm.studyWaiting())
        vm.study(); rule.waitForIdle()
        assertTrue(vm.state.value.study.queue.isEmpty())
        // Il giorno in cui scadono ritornano, prima delle nuove.
        today = today.plusDays(vm.state.value.progress.memory.values.minOf { it.due } - today.toEpochDay())
        vm.study(); rule.waitForIdle()
        assertTrue(vm.state.value.study.queue.first() in vm.state.value.progress.memory)
        assertEquals("La memoria delle schede si salva", vm.state.value.progress.memory, com.dontpanicapps.mostlyconnected.data.Codec.progress(store.progressJson).memory)
        // Si può passare alle schede da girare, e la scelta resta.
        rule.onNodeWithTag("study-quiz-false").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("study-show").assertExists()
        assertEquals(false, vm.state.value.progress.settings.quiz)
    }

    @Test
    fun `tutti i livelli dei mondi avanzati si vincono toccando la tavola`() {
        val vm = launch()
        vm.unlockAll(true)
        for (l in Content.levels.filter { it.play in com.dontpanicapps.mostlyconnected.engine.Arena.PLAYS || it.setting.times.isNotEmpty() }) {
            vm.play(l.id)
            vm.answer(l)
            vm.verify()
            assertEquals(l.id, Status.WON, vm.state.value.game?.status)
            vm.leaveGame()
        }
    }

    @Test
    fun `gruppi e iperarchi si cambiano con un tocco`() {
        val vm = launch()
        vm.unlockAll(true)
        fun open(id: String) { vm.play(id); while (vm.state.value.screen == Screen.Card) vm.closeCard(); rule.waitForIdle() }
        open("18-1")
        rule.onNodeWithTag("node-3").performClick()
        rule.waitForIdle()
        assertEquals(2, vm.state.value.game!!.marks.colours[2])
        vm.leaveGame(); open("27-1")
        rule.onNodeWithTag("set-2").performClick()
        rule.onNodeWithTag("node-1").performClick()
        rule.waitForIdle()
        assertEquals(listOf(emptyList(), listOf(1), emptyList()), vm.state.value.game!!.marks.sets)
    }

    @Test
    fun `le modalita del laboratorio si aprono con i loro concetti`() {
        val vm = launch()
        vm.openTab(Tab.LAB)
        vm.labTool(LabTool.COMMUNITIES)
        assertEquals("Chiusa all'inizio", LabTool.MEASURES, vm.state.value.lab.bench.tool)
        vm.unlockAll(true)
        for (t in LabTool.entries) {
            vm.labTool(t)
            rule.waitForIdle()
            assertEquals(t, vm.state.value.lab.bench.tool)
            vm.labTap(2)
            rule.waitForIdle()
        }
        // Amici e nemici, e gli strati: toccare un arco lo cambia, senza toglierlo.
        vm.labArrange()
        val e = vm.state.value.lab.edges.first()
        vm.labTool(LabTool.SIGNS); vm.labTap(e.u); vm.labTap(e.v)
        assertEquals(setOf(e), vm.state.value.lab.bench.hostile)
        vm.labTool(LabTool.LAYERS); vm.labLink(e.u, e.v)
        assertEquals(setOf(e), vm.state.value.lab.bench.second)
        assertTrue(e in vm.state.value.lab.edges)
        assertTrue(Achievement.EXPLORER in vm.state.value.progress.achievements)
        vm.labTool(LabTool.COMMUNITIES); vm.labSplit(Splitter.BEST); rule.waitForIdle()
        assertTrue(vm.state.value.lab.bench.groups.distinct().size > 1)
        // Togliere nodi non lascia riferimenti a quelli spariti.
        vm.labTool(LabTool.CONTAGION); repeat(3) { vm.labShape(com.dontpanicapps.mostlyconnected.engine.GraphKind.UNDIRECTED, vm.state.value.lab.shape.n - 1) }
        rule.waitForIdle()
    }

    @Test
    fun `cio che e chiuso non si vede, e quando si apre si annuncia`() {
        val vm = launch()
        vm.openTab(Tab.JOURNEY); rule.waitForIdle()
        assertEquals(listOf(1), vm.state.value.progress.openWorlds)
        rule.onNodeWithText("Cammini").assertDoesNotExist()
        vm.openTab(Tab.LAB); rule.waitForIdle()
        rule.onNodeWithTag("tool-MATRICES").assertDoesNotExist()
        vm.openTab(Tab.NOTEBOOK); vm.openSection(Section.CARDS); rule.waitForIdle()
        rule.onNodeWithTag("flash-edges").assertDoesNotExist()
        // La prima lezione dà una scheda: l'avviso compare a lezione chiusa e poi sparisce da solo.
        vm.play("1-1"); rule.waitForIdle()
        rule.onNodeWithTag("news").assertDoesNotExist()
        rule.mainClock.autoAdvance = false
        vm.closeCard(); rule.mainClock.advanceTimeBy(800)
        rule.onNodeWithText("Nuova scheda: Archi").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(6000)
        rule.mainClock.autoAdvance = true; rule.waitForIdle()
        rule.onNodeWithTag("news").assertDoesNotExist()
        vm.leaveGame(); vm.openTab(Tab.HOME); rule.waitForIdle()
        rule.onNodeWithTag("dot-NOTEBOOK", useUnmergedTree = true).assertExists()
        vm.browseCards(Metric.EDGES); rule.waitForIdle(); vm.back(); rule.waitForIdle()
        rule.onNodeWithTag("dot-NOTEBOOK", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `il settimo livello apre un mondo e il risultato lo dice`() {
        val vm = launch()
        for (i in 1..7) {
            vm.win("1-$i"); rule.waitForIdle()
            if (i == 7) rule.onNodeWithText("Nuovo mondo: Cammini").assertExists()
            vm.leaveGame()
        }
        vm.openTab(Tab.JOURNEY); rule.waitForIdle()
        rule.onNodeWithText("Cammini").assertIsDisplayed()
    }

    @Test
    fun `la calcolatrice si spiega la prima volta, poi si apre e si chiude`() {
        val vm = launch()
        vm.unlockAll(true)
        fun open(id: String) { vm.play(id); while (vm.state.value.screen == Screen.Card) vm.closeCard(); vm.tick(0.25); rule.waitForIdle() }
        open("1-1")
        rule.onNodeWithTag("calculator").assertDoesNotExist()
        rule.onNodeWithTag("calculator-intro").assertDoesNotExist()
        vm.leaveGame(); open("1-5")
        rule.onNodeWithTag("calculator-intro").assertIsDisplayed()
        val time = vm.state.value.game!!.elapsed
        vm.tick(5.0)
        assertEquals("Mentre si legge il tempo è fermo", time, vm.state.value.game!!.elapsed, 0.0)
        rule.onNodeWithTag("calculator-try").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("calculator-panel").assertIsDisplayed()
        // 5 nodi: 2/5 di 5 × 4 / 2 fanno 4 archi.
        for (k in "2÷5×") rule.onNodeWithTag("key-$k").performClick()
        rule.onNodeWithTag("insert-nodes").performClick()
        for (k in "×4÷2") rule.onNodeWithTag("key-$k").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("calculator-result").assertTextEquals("= 4")
        vm.link(1, 2)
        assertEquals("La rete si modifica anche con la calcolatrice aperta", 1, vm.state.value.game!!.edges.size)
        rule.onNodeWithTag("calculator-close").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("verify").assertExists()
        vm.leaveGame(); open("1-6")
        rule.onNodeWithTag("calculator-intro").assertDoesNotExist()
        rule.onNodeWithTag("calculator").assertExists()
    }

    @Test
    fun `finiti i suggerimenti del mondo il pulsante lo dice`() {
        val vm = launch()
        vm.unlockAll(true)
        vm.play("1-1"); while (vm.state.value.screen == Screen.Card) vm.closeCard()
        repeat(9) { vm.hint(); rule.waitForIdle() }
        assertEquals(0, vm.hintsLeft())
        assertEquals(3, vm.state.value.progress.hints[1])
        rule.onNodeWithTag("hint").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("hints-left").assertDoesNotExist()
        vm.leaveGame(); vm.play("2-1"); while (vm.state.value.screen == Screen.Card) vm.closeCard()
        assertEquals("Ogni mondo ha i suoi", 3, vm.hintsLeft())
    }

    @Test
    fun `ogni gioco parte con il suo invito`() {
        val vm = launch()
        vm.unlockAll(true)
        for ((id, text) in listOf("10-10" to "Per ogni previsione tocca due nodi non ancora collegati.", "8-1" to null, "16-6" to null)) {
            vm.play(id); while (vm.state.value.screen == Screen.Card) vm.closeCard(); rule.waitForIdle()
            val ring = "Parti da questo anello: togli un arco e rimettilo altrove."
            if (text != null) rule.onNodeWithText(text).assertIsDisplayed()
            if (vm.state.value.game!!.play != com.dontpanicapps.mostlyconnected.engine.Play.BUILD) rule.onNodeWithText(ring).assertDoesNotExist()
            vm.leaveGame()
        }
    }

    @Test
    fun `una matrice si riempie e si legge con i tocchi`() {
        val vm = launch()
        vm.unlockAll(true)
        fun open(id: String) { vm.play(id); while (vm.state.value.screen == Screen.Card) vm.closeCard(); rule.waitForIdle() }
        open("15-1")
        rule.onNodeWithTag("cell-0-1").performClick()
        rule.waitForIdle()
        assertEquals(1, vm.state.value.game!!.marks.cells[1])
        vm.leaveGame(); open("15-3")
        rule.onNodeWithTag("answer-0").performClick()
        rule.waitForIdle()
        assertEquals(mapOf(0 to 0), vm.state.value.game!!.marks.answers)
        assertEquals("Passa alla domanda dopo", 1, vm.state.value.game!!.selected)
    }

    @Test
    fun `le lezioni con il grafo dato si completano con le regole del gioco`() {
        val vm = launch()
        vm.unlockAll(true)
        for (t in Content.tutorials.values.filter { it.level != null }) {
            vm.openCard(t.metric, CardOrigin.NOTEBOOK)
            val a = t.level!!.answer
            for (n in a.trail + a.nodes) vm.cardTap(n)
            for (e in a.edges) vm.cardLink(e.u, e.v)
            for (m in a.moves) if (m.u == m.v) vm.cardTap(m.u) else vm.cardLink(m.u, m.v)
            a.colours.forEachIndexed { i, k -> while (com.dontpanicapps.mostlyconnected.engine.Arena.colours(t.level!!, vm.state.value.card!!.game!!.marks)[i] != k) vm.cardTap(i + 1) }
            a.sets.forEachIndexed { i, set -> vm.cardSet(i + 1); for (n in set) vm.cardTap(n) }
            if (t.level!!.play == com.dontpanicapps.mostlyconnected.engine.Play.MATRIX) {
                fun game() = vm.state.value.card!!.game!!
                a.order.forEachIndexed { i, n -> com.dontpanicapps.mostlyconnected.engine.Arena.order(t.level!!, game().marks)[i].let { if (it != n) { vm.cardHead(it); vm.cardHead(n) } } }
                if (a.cells.isNotEmpty()) for ((i, j) in com.dontpanicapps.mostlyconnected.engine.Arena.wrongCells(t.level!!, game().marks)) while (i to j in com.dontpanicapps.mostlyconnected.engine.Arena.wrongCells(t.level!!, game().marks)) vm.cardCell(i, j)
            }
            for (i in a.answers.keys.sorted()) vm.cardAnswer(a.answers.getValue(i))
            val g = vm.state.value.card!!.game!!
            assertTrue("${t.metric}", com.dontpanicapps.mostlyconnected.engine.Puzzle.isSolved(g.level, g.marks))
            vm.closeCard()
        }
    }
}

/** Gioca la soluzione di un livello con il grafo dato, come farebbe il giocatore. */
internal fun AppViewModel.answer(l: com.dontpanicapps.mostlyconnected.engine.Level) {
    val a = l.answer
    for (n in a.trail + a.nodes) tapNode(n)
    for (e in a.edges) link(e.u, e.v)
    for (i in a.pairs.keys.sorted()) { select(i); a.pairs.getValue(i).let { link(it.u, it.v) } }
    for (m in a.moves) if (m.u == m.v) tapNode(m.u) else link(m.u, m.v)
    a.colours.forEachIndexed { i, k -> while (com.dontpanicapps.mostlyconnected.engine.Arena.colours(l, state.value.game!!.marks)[i] != k) tapNode(i + 1) }
    a.sets.forEachIndexed { i, set -> activate(i + 1); for (n in set) tapNode(n) }
    val arena = com.dontpanicapps.mostlyconnected.engine.Arena
    a.order.forEachIndexed { i, n -> arena.order(l, state.value.game!!.marks)[i].let { if (it != n) { head(it); head(n) } } }
    if (a.cells.isNotEmpty()) for ((i, j) in arena.wrongCells(l, state.value.game!!.marks)) while (i to j in arena.wrongCells(l, state.value.game!!.marks)) cell(i, j)
    for (i in a.answers.keys.sorted()) answer(a.answers.getValue(i))
}
