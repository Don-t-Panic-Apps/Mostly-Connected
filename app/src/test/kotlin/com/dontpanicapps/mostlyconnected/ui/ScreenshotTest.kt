package com.dontpanicapps.mostlyconnected.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.ui.arrival.ArrivalScreen
import com.dontpanicapps.mostlyconnected.ui.arrival.Feat
import com.dontpanicapps.mostlyconnected.ui.screens.JourneyScreen
import com.dontpanicapps.mostlyconnected.ui.screens.OpeningScreen
import com.dontpanicapps.mostlyconnected.ui.theme.GraphTheme
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.GraphKind
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.game.Achievement
import com.dontpanicapps.mostlyconnected.game.Avatar
import com.dontpanicapps.mostlyconnected.game.BoardStyle
import com.dontpanicapps.mostlyconnected.game.DailyResult
import com.dontpanicapps.mostlyconnected.game.Mastery
import com.dontpanicapps.mostlyconnected.game.NodeLook
import com.dontpanicapps.mostlyconnected.game.Profile
import com.dontpanicapps.mostlyconnected.game.Settings
import com.dontpanicapps.mostlyconnected.game.ThemeMode
import com.dontpanicapps.mostlyconnected.online.Entry
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Schermate per il controllo visivo: finiscono in app/build/schermate e negli allegati della CI. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "it-w360dp-h640dp-xhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createComposeRule()

    private val rich = progressAt(43).copy(
        calculatorSeen = false,
        mastery = mapOf(
            Metric.DEGREE to Mastery(8, 0.95), Metric.DENSITY to Mastery(4, 0.7), Metric.PATH to Mastery(3, 0.3), Metric.SHORTEST_PATH to Mastery(6, 0.9),
        ),
        achievements = setOf(Achievement.FIRST_WIN, Achievement.TREE, Achievement.PERFECT_WORLD, Achievement.LAST_CHANCE),
        seriesBest = 12, seriesRun = 11, seriesTier = 9, seriesPoints = 330, seriesScore = 355,
    )

    private fun launch(settings: Settings = Settings()): AppViewModel {
        val vm = AppViewModel(MemoryStore(rich.copy(settings = settings)), background = Dispatchers.Unconfined, date = { LocalDate.of(2027, 1, 1) })
        rule.setContent { Root(vm) }
        rule.waitForIdle()
        return vm
    }

    private fun shoot(name: String, dialog: Boolean = false) {
        rule.waitForIdle()
        // Un dialogo è una finestra a parte: si fotografa da sola.
        (if (dialog) rule.onNode(androidx.compose.ui.test.isDialog()) else rule.onRoot()).captureRoboImage("build/schermate/$name.png")
    }

    private fun AppViewModel.build(id: String, count: Int = Int.MAX_VALUE) {
        unlockAll(true)
        play(id)
        for (e in Content.level(id)!!.solution.take(count)) link(e.u, e.v)
    }

    private fun tour(prefix: String, settings: Settings = Settings()) {
        val vm = launch(settings)
        shoot("$prefix-home")
        vm.openTab(Tab.JOURNEY)
        rule.mainClock.advanceTimeBy(1500)
        shoot("$prefix-viaggio")
        vm.build("5-10", 7); vm.verify(); vm.select(vm.state.value.game!!.selected); vm.select(5)
        shoot("$prefix-verifica")
        vm.build("5-8"); vm.arrange(); vm.verify()
        rule.mainClock.advanceTimeBy(2500)
        shoot("$prefix-vittoria")
        vm.showResult(false)
        shoot("$prefix-grafo-risolto")
        vm.openCard(Metric.BETWEENNESS, CardOrigin.NOTEBOOK); vm.cardLink(4, 6)
        shoot("$prefix-scheda")
    }

    /** Fotogrammi dell'apertura: servono anche per l'anteprima animata. */
    @Test
    fun apertura() {
        val vm = AppViewModel(MemoryStore(), background = Dispatchers.Unconfined, opening = true)
        rule.mainClock.autoAdvance = false
        rule.setContent { Root(vm) }
        for (i in 0..50) {
            rule.onRoot().captureRoboImage("build/schermate/animazioni/apertura-%02d.png".format(i))
            rule.mainClock.advanceTimeBy(80)
        }
    }

    /** Ogni mondo ha la sua forma. */
    @Test
    fun mondi() {
        val done = mutableStateOf(0)
        rule.setContent {
            GraphTheme(ThemeMode.LIGHT) {
                key(done.value) {
                    val vm = remember { AppViewModel(MemoryStore(progressAt(done.value)), background = Dispatchers.Unconfined) }
                    val state by vm.state.collectAsState()
                    if (state.loaded) JourneyScreen(state, vm, PaddingValues())
                }
            }
        }
        for (w in Content.worlds.indices) {
            done.value = w * 10 + 6
            rule.mainClock.advanceTimeBy(1500)
            shoot("mondo-${w + 1}")
        }
    }

    /** Evidenze sui cammini: archi colorati e numerati. */
    @Test
    fun cammini() {
        val vm = launch()
        for (m in listOf(Metric.SHORTEST_PATH, Metric.PATH, Metric.SHORTEST_COUNT, Metric.ECCENTRICITY, Metric.DIAMETER, Metric.DIRECTED_PATH)) {
            vm.openCard(m, CardOrigin.NOTEBOOK)
            if (m == Metric.PATH) vm.cardLink(4, 5)
            if (m == Metric.SHORTEST_COUNT) vm.cardLink(4, 2)
            if (m == Metric.DIRECTED_PATH) { vm.cardLink(2, 5); vm.cardLink(4, 1) }
            shoot("cammino-${m.key}")
        }
        vm.closeCard()
        vm.build("2-10"); vm.arrange(); vm.probe(); vm.select(2); shoot("cammino-livello")
        vm.build("2-5", 3); repeat(3) { vm.hint(); rule.waitForIdle() }; shoot("cammino-aiuto")
    }

    /** I tre giochi con il grafo dato e le misure dei mondi nuovi. */
    @Test
    fun giochi() {
        val vm = launch()
        vm.unlockAll(true)
        vm.play("3-8"); vm.closeAll(); listOf(3, 2, 1, 4, 7).forEach(vm::tapNode); shoot("giochi-traccia")
        vm.play("8-7"); vm.closeAll(); vm.tapNode(3); vm.tapNode(6); vm.verify(); shoot("giochi-attacco-errore")
        vm.play("8-10"); vm.closeAll(); listOf(1, 8, 9).forEach(vm::tapNode); vm.verify(); rule.mainClock.advanceTimeBy(2500); shoot("giochi-attacco-vinto")
        vm.play("8-8"); vm.closeAll(); vm.link(3, 7); shoot("giochi-taglio")
        vm.play("10-7"); vm.closeAll(); vm.link(5, 8); vm.link(1, 8); shoot("giochi-previsioni")
        vm.link(2, 7); vm.verify(); shoot("giochi-previsioni-verifica")
        vm.play("6-1"); vm.closeAll(); vm.link(1, 2); vm.tapNode(3); shoot("giochi-omofilia")
    }

    private fun AppViewModel.closeAll() { while (state.value.screen == Screen.Card) closeCard() }

    @Test
    fun schedeNuove() {
        val vm = launch()
        for (m in Metric.PLAYED.filter { it.world in listOf(3, 6, 8) }) { vm.openCard(m, CardOrigin.NOTEBOOK); shoot("nuova-${m.key}") }
    }

    @Test
    fun profilo() {
        val boards = FakeLeaderboards(rows = listOf(
            Entry("1", "Ada", 4120, false), Entry("2", "Noether", 3890, false), Entry("3", "Emmy K.", 2310, false), Entry("4", "Giulio", 1760, true),
            Entry("5", "Un nome di gioco davvero molto lungo", 1540, false), Entry("6", "Paul", 990, false),
        ))
        val p = rich.copy(profile = Profile("Giulio", Avatar.OCTOPUS), daily = mapOf(20270101 to DailyResult(96, 1, true)), dailyWins = 5, dailyPoints = 390)
        val vm = AppViewModel(MemoryStore(p), background = Dispatchers.Unconfined, leaderboards = boards, date = { LocalDate.of(2027, 1, 1) })
        rule.setContent { Root(vm) }
        shoot("profilo-home")
        vm.openProfile(); rule.mainClock.advanceTimeBy(1500); shoot("profilo-pagina")
        rule.onNodeWithTag("avatar").performClick(); shoot("profilo-avatar"); rule.onNodeWithTag("avatar").performScrollTo().performClick()
        rule.onNodeWithTag("boards").performScrollTo(); shoot("profilo-pagina-2")
        vm.openBoards(true); shoot("classifiche-invito")
        vm.joinBoards(); shoot("classifiche-punti")
        vm.showBoard(Ranking.DAILY); shoot("classifiche-sfida")
        vm.leaveBoards(); vm.rename(""); boards.name = "Giulio R."; vm.joinBoards(); shoot("classifiche-nome")
    }

    @Test
    fun mondiAvanzati() {
        val vm = launch()
        vm.unlockAll(true)
        for (id in listOf("6-7", "15-1", "15-2", "15-3", "15-4", "15-5", "15-6", "15-7", "15-8", "15-10", "16-6", "18-6", "19-1", "19-3", "19-5", "19-6", "19-7", "19-8", "20-8", "21-1", "21-4", "21-7", "22-2", "22-7", "24-6", "24-9", "25-4", "27-3", "27-5", "27-6")) {
            vm.play(id); while (vm.state.value.screen == Screen.Card) vm.closeCard()
            shoot("mondo-$id-inizio")
            vm.answer(Content.level(id)!!); vm.probe(); shoot("mondo-$id-gioco")
            vm.leaveGame()
        }
        for (m in listOf(Metric.ADJACENCY, Metric.MATRIX_READING, Metric.BLOCK_FORM, Metric.SPECTRAL, Metric.LABEL_PROPAGATION, Metric.THRESHOLD_NODE, Metric.BLOCKED, Metric.INCIDENCE)) { vm.openCard(m, CardOrigin.NOTEBOOK); shoot("lezione-${m.key}"); vm.closeCard() }
        for (m in listOf(Metric.ADJACENCY, Metric.MATRIX_READING, Metric.WALKS, Metric.KATZ, Metric.K_CLIQUE, Metric.LOUVAIN, Metric.MUTUAL_INFORMATION, Metric.THRESHOLD_NODE, Metric.TEMPORAL_DEGREE, Metric.COORDINATION, Metric.LINE_GRAPH)) {
            vm.browseCards(m); rule.waitForIdle()
            rule.onNodeWithTag("card-${m.key}").performClick(); rule.mainClock.advanceTimeBy(1000); shoot("scheda-${m.key}-retro"); vm.back(); rule.waitForIdle()
        }
    }

    /** In inglese: le parole sono più corte o più lunghe, quindi si ricontrollano le pagine più dense. */
    @Test
    fun inglese() {
        val vm = launch(Settings(language = com.dontpanicapps.mostlyconnected.game.Language.ENGLISH))
        shoot("en-home"); vm.openTab(Tab.JOURNEY); shoot("en-viaggio"); vm.openTab(Tab.NOTEBOOK); shoot("en-quaderno")
        vm.openSettings(); shoot("en-impostazioni"); vm.back(); vm.openProfile(); shoot("en-profilo"); vm.back()
        vm.unlockAll(true)
        for (id in listOf("5-10", "10-10", "13-10", "15-4", "18-10", "19-5", "21-4", "22-7", "24-6", "27-6")) {
            vm.play(id); while (vm.state.value.screen == Screen.Card) vm.closeCard()
            shoot("en-$id"); vm.leaveGame()
        }
        vm.build("5-2"); vm.verify(); shoot("en-vittoria"); vm.leaveGame()
        for (m in listOf(Metric.EDGES, Metric.CLOSURE, Metric.SPECTRAL, Metric.LABEL_PROPAGATION)) { vm.openCard(m, CardOrigin.NOTEBOOK); shoot("en-lezione-${m.key}"); vm.closeCard() }
        vm.browseCards(Metric.THRESHOLD_TIME); rule.waitForIdle()
        rule.onNodeWithTag("card-ttime").performClick(); rule.mainClock.advanceTimeBy(1000); shoot("en-scheda"); vm.back()
        vm.openTab(Tab.LAB)
        for (t in listOf(com.dontpanicapps.mostlyconnected.game.LabTool.COMMUNITIES, com.dontpanicapps.mostlyconnected.game.LabTool.CONTAGION, com.dontpanicapps.mostlyconnected.game.LabTool.SIGNS, com.dontpanicapps.mostlyconnected.game.LabTool.COLLAPSE, com.dontpanicapps.mostlyconnected.game.LabTool.LAYERS)) { vm.labTool(t); shoot("en-lab-$t") }
        vm.play("9-5"); vm.closeAll(); vm.tick(0.25); shoot("en-calcolatrice", dialog = true); vm.calculatorExplained(false); vm.leaveGame()
        for (id in listOf("7-1", "9-5", "12-5", "14-5", "17-1", "23-7", "26-1", "28-4")) { vm.play(id); vm.closeAll(); shoot("en-tema-$id"); vm.leaveGame() }
    }

    /** Calcolatrice e quota di suggerimenti, anche in inglese e su uno schermo più alto. */
    @Test
    fun calcolatrice() {
        val vm = launch()
        vm.play("5-4"); vm.closeAll(); vm.leaveGame(); vm.unlockAll(true)
        vm.play("1-7"); vm.closeAll(); vm.tick(0.25); shoot("calcolatrice-spiegazione", dialog = true)
        vm.calculatorExplained(true)
        for (e in Content.level("1-7")!!.solution.take(5)) vm.link(e.u, e.v)
        vm.press('2'); vm.insert(5); vm.press('÷'); vm.insert(6); shoot("calcolatrice")
        vm.calculator(false); shoot("calcolatrice-chiusa")
        rule.onNodeWithTag("hint").performClick(); shoot("suggerimenti-restanti", dialog = true)
    }

    @Test
    @Config(qualifiers = "it-w411dp-h891dp-xhdpi")
    fun calcolatriceGrande() {
        val vm = launch(Settings(theme = ThemeMode.DARK))
        vm.unlockAll(true)
        vm.play("18-10"); vm.closeAll(); vm.calculatorExplained(true); shoot("grande-calcolatrice")
        vm.calculator(false); shoot("grande-calcolatrice-chiusa")
    }

    /** Contenuti chiusi, avvisi e formule spiegate. */
    @Test
    fun sblocchi() {
        fun at(n: Int, dark: Boolean = false) = AppViewModel(MemoryStore(progressAt(n).copy(seen = Content.levels.take(n).flatMap { it.metrics }.toSet(), settings = Settings(theme = if (dark) ThemeMode.DARK else ThemeMode.LIGHT))), background = Dispatchers.Unconfined, date = { LocalDate.of(2027, 1, 1) })
        val current = mutableStateOf(at(2))
        rule.setContent { key(current.value) { Root(current.value) } }
        fun use(v: AppViewModel): AppViewModel { current.value = v; rule.waitForIdle(); return v }
        var vm = use(current.value)
        vm.openTab(Tab.JOURNEY); rule.waitForIdle()
        rule.onNodeWithContentDescription("Mondo successivo").performClick(); shoot("sblocchi-prossimo-mondo")
        vm.openTab(Tab.LAB); shoot("sblocchi-laboratorio")
        vm.openTab(Tab.NOTEBOOK); shoot("sblocchi-quaderno"); vm.openSection(Section.CARDS); shoot("sblocchi-schede")
        vm.openTab(Tab.HOME)
        vm = use(at(0)); vm.play("1-1"); vm.closeAll(); rule.mainClock.advanceTimeBy(600); shoot("sblocchi-partita")
        vm = use(at(6)); vm.play("1-7"); vm.closeAll()
        for (e in Content.level("1-7")!!.solution) vm.link(e.u, e.v)
        vm.verify(); rule.mainClock.advanceTimeBy(2500); shoot("sblocchi-risultato")
        vm.leaveGame(); vm.openTab(Tab.HOME); shoot("sblocchi-punti")
        vm = use(at(279, dark = true))
        for (m in listOf(Metric.EDGES, Metric.DEGREE, Metric.ADAMIC_ADAR, Metric.EDGE_FAULTS, Metric.PATH, Metric.HYPER_DISTANCE, Metric.SPECTRAL)) {
            vm.browseCards(m); rule.waitForIdle(); rule.onNodeWithTag("card-${m.key}").performClick(); rule.mainClock.advanceTimeBy(1000); shoot("legenda-${m.key}"); vm.back(); rule.waitForIdle()
        }
        for (m in listOf(Metric.MODULARITY, Metric.CONDUCTANCE)) {
            vm.browseCards(m); rule.waitForIdle(); val card = rule.onNodeWithTag("card-${m.key}"); card.performClick(); rule.mainClock.advanceTimeBy(1000); shoot("legenda-${m.key}")
            card.performTouchInput { swipeUp() }; rule.mainClock.advanceTimeBy(2000); shoot("legenda-${m.key}-esercizi"); vm.back(); rule.waitForIdle()
        }
    }

    /** Le schermate del sito: le stesse nelle due lingue, senza avvisi davanti. */
    @Test
    fun sito() = website(com.dontpanicapps.mostlyconnected.game.Language.ITALIAN, "sito-it")

    @Test
    fun sitoInglese() = website(com.dontpanicapps.mostlyconnected.game.Language.ENGLISH, "sito-en")

    private fun website(language: com.dontpanicapps.mostlyconnected.game.Language, name: String) {
        val english = language == com.dontpanicapps.mostlyconnected.game.Language.ENGLISH
        val exercises = listOf("4-9", "18-3", "5-7").map { com.dontpanicapps.mostlyconnected.game.Game.exam(Content.level(it)!!) }
        val ready = rich.copy(settings = Settings(language = language), calculatorSeen = true, profile = com.dontpanicapps.mostlyconnected.game.Profile("Giulia"), openExam = com.dontpanicapps.mostlyconnected.game.Exam(exercises, limit = 900))
        val vm = AppViewModel(MemoryStore(ready), background = Dispatchers.Unconfined, date = { LocalDate.of(2027, 1, 1) })
        rule.setContent { Root(vm) }
        fun snap(what: String) { vm.newsSeen(); rule.mainClock.advanceTimeBy(1200); shoot("$name-$what") }
        snap("home")
        vm.openTab(Tab.JOURNEY); snap("viaggio")
        vm.openTab(Tab.HOME); rule.waitForIdle()
        rule.onNodeWithTag("daily").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithTag("daily-start").performClick(); rule.waitForIdle()
        vm.closeAll(); vm.state.value.game!!.level.let { l -> if (l.play == com.dontpanicapps.mostlyconnected.engine.Play.BUILD) l.solution.dropLast(2).forEach { e -> vm.link(e.u, e.v) } }
        vm.tick(47.0); snap("sfida"); vm.leaveGame()
        vm.playSeries(); vm.closeAll(); vm.tick(12.0); snap("serie"); vm.leaveGame()
        vm.study(); snap("ripasso"); vm.back()
        vm.resumeExam(); listOf(1 to 2, 2 to 3, 1 to 3, 3 to 4).forEach { (a, b) -> vm.link(a, b) }; vm.tick(75.0); snap("esame"); vm.back()
        vm.openProfile(); snap("profilo"); vm.back()
        vm.unlockAll(true)
        vm.build("5-10", 7); vm.closeAll(); vm.verify(); vm.select(vm.state.value.game!!.selected); vm.select(5); snap("verifica"); vm.leaveGame()
        vm.openTab(Tab.LAB); vm.openEditor(); vm.state.value.editor!!.rules.filterIndexed { i, _ -> i % 3 == 0 }.take(4).forEach(vm::toggleRule); snap("crea")
        vm.saveEdited()
        val levels = listOf(Content.level("1-4")!!, Content.level("2-3")!!, vm.state.value.progress.ownLevels.single())
        vm.createPack(if (english) "Week one" else "Prima settimana", levels, report = true); snap("qr")
        val pack = vm.state.value.progress.packs.single()
        for ((who, won) in listOf("Ada" to 3, "Emmy" to 2, "Paul" to 1)) vm.receive(com.dontpanicapps.mostlyconnected.game.Share.link(pack, com.dontpanicapps.mostlyconnected.game.Report(who, List(3) { com.dontpanicapps.mostlyconnected.game.Attempt(it < won, 40 + 13 * it, 1 + it, 0) })))
        vm.noticeSeen(); rule.waitForIdle(); rule.onNodeWithTag("reports-export").performScrollTo(); snap("risultati")
        vm.openAlgorithm(com.dontpanicapps.mostlyconnected.engine.Algorithm.VISIT); vm.algorithmStep(5, 99); snap("passi")
        vm.labTool(com.dontpanicapps.mostlyconnected.game.LabTool.CONTAGION)
        vm.labBench { it.copy(step = 2, spread = com.dontpanicapps.mostlyconnected.game.Spread.SIR) }; snap("laboratorio")
    }

    @Test
    fun modalitaLaboratorio() {
        val vm = launch()
        vm.openTab(Tab.LAB); vm.labTool(com.dontpanicapps.mostlyconnected.game.LabTool.TIME); shoot("lab-chiuso")
        vm.unlockAll(true)
        for (t in com.dontpanicapps.mostlyconnected.game.LabTool.entries) {
            vm.labTool(t)
            if (t == com.dontpanicapps.mostlyconnected.game.LabTool.COMMUNITIES) vm.labSplit(com.dontpanicapps.mostlyconnected.game.Splitter.BEST)
            if (t == com.dontpanicapps.mostlyconnected.game.LabTool.CONTAGION) vm.labBench { it.copy(step = 2, spread = com.dontpanicapps.mostlyconnected.game.Spread.SIR) }
            if (t == com.dontpanicapps.mostlyconnected.game.LabTool.HYPERGRAPHS) vm.labBench { it.copy(sets = listOf(listOf(1, 2, 3), listOf(3, 4), listOf(4, 5, 6), emptyList())) }
            if (t == com.dontpanicapps.mostlyconnected.game.LabTool.SIGNS) vm.labBench { it.copy(hostile = vm.state.value.lab.edges.take(2).toSet()) }
            if (t == com.dontpanicapps.mostlyconnected.game.LabTool.LAYERS) vm.labBench { it.copy(second = vm.state.value.lab.edges.takeLast(1).toSet(), both = vm.state.value.lab.edges.take(4).toSet()) }
            if (t == com.dontpanicapps.mostlyconnected.game.LabTool.COLLAPSE) vm.labBench { it.copy(step = 1, margin = 2) }
            shoot("lab-$t")
        }
    }

    /** I mondi aggiunti per ultimi: ogni gioco all'inizio e risolto, in italiano. */
    @Test
    fun temiNuovi() {
        val vm = launch()
        vm.unlockAll(true); vm.calculatorExplained(false)
        for (id in listOf("7-1", "7-3", "7-5", "7-8", "9-1", "9-3", "9-5", "9-7", "9-9", "12-1", "12-5", "12-8", "14-1", "14-3", "14-5", "14-7", "14-9", "17-1", "17-4", "17-6", "17-8", "23-1", "23-3", "23-5", "23-7", "23-9", "26-1", "26-4", "26-7", "28-1", "28-4", "28-8")) {
            vm.play(id); vm.closeAll(); shoot("tema-$id-inizio")
            val l = Content.level(id)!!
            vm.answer(l); if (l.play == com.dontpanicapps.mostlyconnected.engine.Play.BUILD) vm.state.value.game!!.edges.toSet().let { now -> for (e in (now - l.solution.toSet()) + (l.solution.toSet() - now)) vm.link(e.u, e.v) }
            vm.probe(); shoot("tema-$id-gioco"); vm.leaveGame()
        }
        for (m in Metric.PLAYED.filter { it.world in listOf(7, 9, 12, 14, 17, 23, 26, 28) }) { vm.openCard(m, CardOrigin.NOTEBOOK); shoot("tema-lezione-${m.key}"); vm.closeCard() }
    }

    /** Tutte le schede aggiunte, davanti e dietro, metà con il tema scuro e metà in inglese. */
    @Test
    fun schedeNuoveRetro() = backs(Settings(theme = ThemeMode.DARK), "retro", 0)

    @Test
    fun schedeNuoveRetroInglese() = backs(Settings(language = com.dontpanicapps.mostlyconnected.game.Language.ENGLISH), "back", 1)

    private fun backs(settings: Settings, name: String, half: Int) {
        val vm = launch(settings)
        vm.unlockAll(true)
        for (m in Metric.entries.filter { it.note || it.world in listOf(7, 9, 12, 14, 17, 23, 26, 28) }.filterIndexed { i, _ -> i % 2 == half }) {
            vm.browseCards(m); rule.waitForIdle()
            rule.onNodeWithTag("card-${m.key}").performClick(); rule.mainClock.advanceTimeBy(1000); shoot("$name-${m.key}"); vm.back(); rule.waitForIdle()
        }
    }

    @Test
    fun ripasso() = study(Settings(), "ripasso")

    @Test
    fun ripassoInglese() = study(Settings(theme = ThemeMode.DARK, language = com.dontpanicapps.mostlyconnected.game.Language.ENGLISH), "en-ripasso")

    private fun study(settings: Settings, name: String) {
        val vm = launch(settings)
        rule.onNodeWithTag("study").performScrollTo(); shoot("$name-home")
        vm.study()
        for (i in 0..7) {
            shoot("$name-domanda-$i")
            val q = vm.state.value.study.question!!
            vm.answerQuiz(if (i % 3 == 1) (q.right + 1) % q.size else q.right)
            if (i < 3) { rule.onNodeWithTag("explanation").performScrollTo(); shoot("$name-risposta-$i") }
            vm.grade(if (i % 3 == 1) com.dontpanicapps.mostlyconnected.game.Grade.AGAIN else com.dontpanicapps.mostlyconnected.game.Grade.GOOD)
        }
        vm.studyMode(false); shoot("$name-girare"); vm.showAnswer(); shoot("$name-girata")
        while (vm.state.value.study.queue.isNotEmpty()) { vm.showAnswer(); vm.grade(com.dontpanicapps.mostlyconnected.game.Grade.EASY) }
        shoot("$name-fine")
    }

    @Test
    fun raccolte() = packs(Settings(), "raccolte")

    @Test
    fun raccolteInglese() = packs(Settings(theme = ThemeMode.DARK, language = com.dontpanicapps.mostlyconnected.game.Language.ENGLISH), "en-raccolte")

    private fun packs(settings: Settings, name: String) {
        val vm = launch(settings)
        vm.openTab(Tab.LAB); shoot("$name-laboratorio")
        vm.openEditor(); vm.state.value.editor!!.rules.filterIndexed { i, _ -> i % 3 == 0 }.take(4).forEach(vm::toggleRule); shoot("$name-editor")
        rule.onNodeWithTag("editor-save").performScrollTo(); shoot("$name-editor-2")
        vm.saveEdited(); shoot("$name-elenco-vuoto")
        val own = vm.state.value.progress.ownLevels.single()
        vm.openBuilder(); rule.waitForIdle(); rule.onNodeWithTag("builder-world-2").performScrollTo().performClick(); shoot("$name-nuova")
        val levels = listOf(Content.level("1-4")!!, Content.level("2-3")!!, own)
        vm.createPack("Prima settimana", levels, report = true); shoot("$name-qr")
        val pack = vm.state.value.progress.packs.single()
        for ((who, won) in listOf("Ada" to 3, "Emmy Noether" to 2, "Paul" to 1)) vm.receive(com.dontpanicapps.mostlyconnected.game.Share.link(pack, com.dontpanicapps.mostlyconnected.game.Report(who, List(3) { com.dontpanicapps.mostlyconnected.game.Attempt(it < won, 40 + 13 * it, 1 + it, 0) })))
        shoot("$name-avviso", dialog = true); vm.noticeSeen(); rule.waitForIdle()
        rule.onNodeWithTag("reports-export").performScrollTo(); shoot("$name-risultati")
        vm.receive(com.dontpanicapps.mostlyconnected.game.Share.link(com.dontpanicapps.mostlyconnected.game.Pack("Sfida di Ada", levels, report = true))); shoot("$name-ricevuta")
        rule.onNodeWithTag("report-make").performScrollTo(); shoot("$name-invio")
        vm.openPacks(); shoot("$name-elenco"); vm.back(); vm.openTab(Tab.HOME); rule.waitForIdle(); rule.onNodeWithTag("packs").performScrollTo(); shoot("$name-home")
        val card = Qr.card(androidx.test.core.app.ApplicationProvider.getApplicationContext(), com.dontpanicapps.mostlyconnected.game.Share.link(pack), pack.title, "Inquadra il QR, o condividi questa immagine con l’app Mostly Connected")
        java.io.File("build/schermate/$name-biglietto.png").apply { parentFile?.mkdirs() }.outputStream().use { card.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun esame() = exam(Settings(), "esame")

    @Test
    fun esameInglese() = exam(Settings(theme = ThemeMode.DARK, language = com.dontpanicapps.mostlyconnected.game.Language.ENGLISH), "en-esame")

    private fun exam(settings: Settings, name: String) {
        val vm = launch(settings)
        vm.openExamPage(); shoot("$name-inizio"); vm.startExam(6); vm.tick(75.0); shoot("$name-esercizio")
        for (i in 0..5) { vm.examGo(i); val l = vm.state.value.game!!.level; if (i != 2) if (l.play == com.dontpanicapps.mostlyconnected.engine.Play.BUILD) l.solution.take(if (i == 4) 3 else 99).forEach { vm.link(it.u, it.v) } else vm.answer(l) }
        shoot("$name-ultimo"); rule.onNodeWithTag("exam-hand-in").performClick(); shoot("$name-consegna", dialog = true)
        vm.handIn(); vm.newsSeen(); shoot("$name-voto"); vm.examReview(2); shoot("$name-rivedi")
    }

    @Test
    fun algoritmi() {
        val vm = launch()
        vm.unlockAll(true); vm.openTab(Tab.LAB)
        for (a in com.dontpanicapps.mostlyconnected.engine.Algorithm.entries) {
            vm.openAlgorithm(a); vm.newsSeen(); shoot("algoritmo-$a-0")
            vm.algorithmStep(5, 99); shoot("algoritmo-$a-5"); vm.algorithmStep(99, 99); shoot("algoritmo-$a-fine")
        }
        vm.settings { it.copy(language = com.dontpanicapps.mostlyconnected.game.Language.ENGLISH) }
        vm.openAlgorithm(com.dontpanicapps.mostlyconnected.engine.Algorithm.LABELS); vm.algorithmStep(3, 99); shoot("en-algoritmo")
        vm.openMetric(Metric.PAGERANK); shoot("algoritmo-lezione")
        vm.settings { it.copy(language = com.dontpanicapps.mostlyconnected.game.Language.ITALIAN, reminder = true) }
        vm.openSettings(); rule.waitForIdle(); rule.onNodeWithTag("remind-18").performScrollTo(); shoot("impostazioni-promemoria"); rule.onNodeWithTag("log-export").performScrollTo(); shoot("impostazioni-dati")
    }

    @Test
    fun serie() {
        val vm = launch()
        vm.playSeries(); vm.closeAll(); vm.calculatorExplained(false); shoot("serie-partita")
        val l = vm.state.value.game!!.level
        if (l.play == com.dontpanicapps.mostlyconnected.engine.Play.BUILD) l.solution.forEach { vm.link(it.u, it.v) } else vm.answer(l)
        vm.verify(); rule.mainClock.advanceTimeBy(2500); shoot("serie-vinta"); vm.showResult(false)
        vm.playSeries(); vm.closeAll(); vm.tick(9999.0); vm.endArrival(explore = false); rule.mainClock.advanceTimeBy(1500); shoot("serie-persa")
        vm.leaveGame(); rule.onNodeWithTag("series").performScrollTo(); shoot("serie-home"); vm.openProfile(); shoot("serie-profilo")
    }

    @Test
    fun sfidaAvviso() {
        val vm = launch()
        rule.onNodeWithTag("daily").performScrollTo().performClick(); shoot("sfida-avviso", dialog = true)
        rule.onNodeWithTag("daily-start").performClick(); rule.waitForIdle(); vm.leaveGame()
        rule.onNodeWithTag("daily").performScrollTo(); shoot("sfida-iniziata")
    }

    @Test
    fun mappaAvanzata() {
        val vm = AppViewModel(MemoryStore(progressAt(265)), background = Dispatchers.Unconfined, date = { LocalDate.of(2027, 1, 1) })
        rule.setContent { Root(vm) }
        vm.openTab(Tab.JOURNEY); shoot("mappa-ipergrafi")
    }

    @Test
    fun schede() {
        val vm = launch()
        vm.openTab(Tab.NOTEBOOK); vm.openSection(Section.CARDS); shoot("schede-scaffale")
        vm.unlockAll(true)
        for (m in listOf(Metric.BRIDGE, Metric.HOMOPHILY, Metric.PAGERANK, Metric.TIE_STRENGTH, Metric.SHORTEST_COUNT)) {
            vm.browseCards(m); shoot("scheda-${m.key}")
            rule.onNodeWithTag("card-${m.key}").performClick(); rule.mainClock.advanceTimeBy(1000); shoot("scheda-${m.key}-retro"); vm.back(); shoot("scheda-pausa")
        }
    }

    @Test
    fun classificheSpente() {
        val vm = launch(Settings(theme = ThemeMode.DARK))
        vm.openBoards(); shoot("classifiche-spente")
    }

    /** Ed in tutti gli umori. */
    @Test
    fun ed() {
        rule.mainClock.autoAdvance = false
        val mood = mutableStateOf(Mood.IDLE)
        rule.setContent {
            GraphTheme(ThemeMode.LIGHT) { Box(Modifier.background(LocalPalette.current.ground)) { Ed(mood.value, 160.dp) } }
        }
        for (m in Mood.entries) {
            mood.value = m
            rule.mainClock.advanceTimeBy(700)
            for (i in 0..11) {
                rule.onRoot().captureRoboImage("build/schermate/animazioni/ed-${m.name.lowercase()}-%02d.png".format(i))
                rule.mainClock.advanceTimeBy(80)
            }
        }
    }

    @Test
    fun inizio() {
        val vm = AppViewModel(MemoryStore(), background = Dispatchers.Unconfined, date = { LocalDate.of(2027, 1, 1) })
        rule.setContent { Root(vm) }
        shoot("inizio-home")
        vm.openTab(Tab.JOURNEY); shoot("inizio-viaggio")
        vm.playCurrent(); shoot("inizio-scheda")
        vm.closeCard(); vm.link(1, 2); vm.tapNode(3); shoot("inizio-livello")
    }

    @Test fun chiaro() = tour("chiaro")
    @Test fun scuro() = tour("scuro", Settings(theme = ThemeMode.DARK))

    @Test
    fun sezioni() {
        val vm = launch()
        vm.openTab(Tab.LAB); vm.labTap(3); shoot("sezioni-laboratorio")
        vm.unlockAll(true); vm.labTap(3); vm.labTypes(true); shoot("sezioni-laboratorio-tipi")
        vm.openTab(Tab.NOTEBOOK); shoot("sezioni-quaderno")
        rule.onNodeWithText("Traguardi").performClick(); shoot("sezioni-traguardi")
        vm.openMetric(Metric.CLOSENESS); shoot("sezioni-metrica")
        vm.back(); vm.openSettings(); shoot("sezioni-impostazioni")
    }

    @Test
    fun tipi() {
        val vm = launch()
        vm.unlockAll(true)
        vm.build("11-10", 9); vm.probe(); vm.select(0); shoot("tipi-diretto")
        vm.build("13-7"); vm.probe(); vm.select(0); shoot("tipi-bipartito")
        vm.settings { it.copy(look = NodeLook.FACE, board = BoardStyle.DOTS) }
        vm.build("2-5", 2); vm.link(1, 2); repeat(3) { vm.verify() }; shoot("tipi-sconfitta")
        vm.labShape(GraphKind.DIRECTED, 6); vm.leaveGame(); vm.openTab(Tab.LAB); shoot("tipi-laboratorio-diretto")
    }

    @Test
    @Config(qualifiers = "it-w411dp-h891dp-xhdpi")
    fun grande() {
        val vm = launch()
        shoot("grande-home")
        vm.build("5-10"); vm.arrange(); shoot("grande-partita")
        vm.openCard(Metric.STRONG_COMPONENTS, CardOrigin.LEVEL_START); shoot("grande-scheda")
    }

    @Test
    @Config(qualifiers = "it-w1024dp-h768dp-land-mdpi")
    fun tablet() {
        val vm = launch()
        shoot("tablet-home")
        vm.openTab(Tab.JOURNEY); shoot("tablet-viaggio")
        vm.build("5-10"); vm.arrange(); shoot("tablet-partita")
    }

    @Test
    @Config(fontScale = 2f)
    fun testoDoppio() {
        val vm = launch()
        vm.build("5-10", 5); vm.verify(); shoot("testo200-partita")
        vm.openCard(Metric.CLOSENESS, CardOrigin.NOTEBOOK); shoot("testo200-scheda")
        vm.closeCard(); vm.back(); vm.openTab(Tab.HOME); shoot("testo200-home")
        vm.openTab(Tab.JOURNEY); shoot("testo200-viaggio")
    }

    private fun arrivals(worlds: Iterable<Int>, prefix: String, settings: Settings = Settings()) {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(MemoryStore(progressAt(280).copy(settings = settings)), background = Dispatchers.Unconfined)
        rule.setContent { Root(vm) }
        for (w in worlds) {
            vm.watchArrival(w); rule.mainClock.advanceTimeBy(5000)
            rule.onRoot().captureRoboImage("build/schermate/$prefix-$w.png")
            vm.endArrival(explore = false); rule.mainClock.advanceTimeBy(100)
        }
    }

    /** Dal risultato, con entrambi i pulsanti e qualche fotogramma dell'azione. */
    @Test
    fun arrivoDalRisultato() {
        rule.mainClock.autoAdvance = false
        val vm = AppViewModel(MemoryStore(progressAt(36).let { p -> p.copy(stars = p.stars - Content.worlds[4].levels.map { it.id }.toSet() + Content.worlds[3].levels.take(9).associate { it.id to 3 } - Content.worlds[3].levels.drop(9).map { it.id }.toSet()) }), background = Dispatchers.Unconfined)
        rule.setContent { Root(vm) }
        vm.play("4-10"); while (vm.state.value.screen == Screen.Card) vm.closeCard()
        Content.level("4-10")!!.let { l -> if (l.play == com.dontpanicapps.mostlyconnected.engine.Play.BUILD) l.solution.forEach { vm.link(it.u, it.v) } else vm.answer(l) }
        vm.verify(); rule.mainClock.advanceTimeBy(1500); vm.onward(next = true)
        for (i in 0..5) { rule.mainClock.advanceTimeBy(if (i == 0) 350 else 900); rule.onRoot().captureRoboImage("build/schermate/arrivo-azione-$i.png") }
    }

    /** Le imprese: serie infinita e sfida del giorno, all'arrivo. */
    private fun feats(prefix: String, feats: List<Feat>, settings: Settings = Settings()) {
        rule.mainClock.autoAdvance = false
        for (f in feats) check(f.scene in 101..115)
        val vm = AppViewModel(MemoryStore(progressAt(43).copy(settings = settings)), background = Dispatchers.Unconfined)
        val shown = mutableStateOf(Arrival(0, Arrival.Then.NOTHING, feats.first()))
        rule.setContent { GraphTheme(settings.theme) { key(shown.value) { ArrivalScreen(shown.value, settings.mascot, vm) } } }
        for (f in feats) { shown.value = Arrival(0, Arrival.Then.NOTHING, f); rule.mainClock.advanceTimeBy(5000); rule.onRoot().captureRoboImage("build/schermate/$prefix-${f.scene}.png") }
    }
    private val everyFeat = listOf(5, 10, 15, 20).map { Feat.Streak(it) } + Feat.StreakOver(7) + (0..2).map { Feat.DailyWon(20270101 + it, 87) } + (0..1).map { Feat.DailyLost(20270101 + it) }

    @Test fun imprese() = feats("impresa", everyFeat)
    @Test @Config(qualifiers = "en-w360dp-h640dp-xhdpi") fun impreseInglese() = feats("impresa-en", everyFeat.take(5), Settings(theme = ThemeMode.DARK))

    @Test
    fun aperturaFinale() {
        rule.mainClock.autoAdvance = false
        val dark = mutableStateOf(false)
        rule.setContent { GraphTheme(if (dark.value) ThemeMode.DARK else ThemeMode.LIGHT) { key(dark.value) { OpeningScreen(!dark.value) {} } } }
        for (d in listOf(false, true)) { dark.value = d; rule.mainClock.advanceTimeBy(3500); rule.onRoot().captureRoboImage("build/schermate/apertura-finale-${if (d) "scuro" else "chiaro"}.png") }
    }

    @Test fun arrivi() = arrivals(2..28, "arrivo")
    @Test @Config(qualifiers = "en-w360dp-h640dp-xhdpi") fun arriviInglese() = arrivals(listOf(7, 19, 25), "arrivo-en")
    @Test @Config(qualifiers = "it-w800dp-h360dp-land-xhdpi") fun arriviOrizzontale() = arrivals(listOf(4, 18, 24), "arrivo-largo")
    @Test @Config(fontScale = 2f) fun arriviTestoGrande() = arrivals(listOf(19, 23), "arrivo-testo200")
    @Test fun arriviSenzaEd() = arrivals(listOf(2, 23), "arrivo-nodo", Settings(mascot = false, theme = ThemeMode.DARK))
}
