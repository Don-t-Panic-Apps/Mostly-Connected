package com.dontpanicapps.graphsudoku.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.dontpanicapps.graphsudoku.content.Content
import com.dontpanicapps.graphsudoku.engine.GraphKind
import com.dontpanicapps.graphsudoku.engine.Metric
import com.dontpanicapps.graphsudoku.game.Achievement
import com.dontpanicapps.graphsudoku.game.BoardStyle
import com.dontpanicapps.graphsudoku.game.Mastery
import com.dontpanicapps.graphsudoku.game.NodeLook
import com.dontpanicapps.graphsudoku.game.Settings
import com.dontpanicapps.graphsudoku.game.ThemeMode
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
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createComposeRule()

    private val rich = progressAt(33).copy(
        mastery = mapOf(
            Metric.DEGREE to Mastery(8, 0.95), Metric.DENSITY to Mastery(4, 0.7), Metric.PATH to Mastery(3, 0.3), Metric.SHORTEST_PATH to Mastery(6, 0.9),
        ),
        achievements = setOf(Achievement.FIRST_WIN, Achievement.TREE, Achievement.PERFECT_WORLD, Achievement.LAST_CHANCE),
        seriesBest = 4,
    )

    private fun launch(settings: Settings = Settings()): AppViewModel {
        val vm = AppViewModel(MemoryStore(rich.copy(settings = settings)), background = Dispatchers.Unconfined, date = { LocalDate.of(2027, 1, 1) })
        rule.setContent { Root(vm) }
        rule.waitForIdle()
        return vm
    }

    private fun shoot(name: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/schermate/$name.png")
    }

    private fun AppViewModel.build(id: String, count: Int = Int.MAX_VALUE) {
        unlockAll(true)
        play(id)
        for (e in Content.level(id)!!.solution.take(count)) link(e.u, e.v)
    }

    private fun tour(prefix: String, settings: Settings = Settings()) {
        val vm = launch(settings)
        shoot("$prefix-mappa")
        vm.build("4-10", 7); vm.verify(); vm.select(vm.state.value.game!!.selected); vm.select(5)
        shoot("$prefix-verifica")
        vm.build("4-8"); vm.arrange(); vm.verify()
        rule.mainClock.advanceTimeBy(2500)
        shoot("$prefix-vittoria")
        vm.showResult(false)
        shoot("$prefix-grafo-risolto")
        vm.openCard(Metric.BETWEENNESS, CardOrigin.NOTEBOOK); vm.cardLink(4, 6)
        shoot("$prefix-scheda")
    }

    @Test
    fun inizio() {
        val vm = AppViewModel(MemoryStore(), background = Dispatchers.Unconfined, date = { LocalDate.of(2027, 1, 1) })
        rule.setContent { Root(vm) }
        shoot("inizio-mappa")
        vm.playCurrent(); shoot("inizio-scheda")
        vm.closeCard(); vm.link(1, 2); vm.tapNode(3); shoot("inizio-livello")
    }

    @Test fun chiaro() = tour("chiaro")
    @Test fun scuro() = tour("scuro", Settings(theme = ThemeMode.DARK, look = NodeLook.CAT, board = BoardStyle.DOTS))

    @Test
    fun sezioni() {
        val vm = launch()
        vm.openTab(Tab.CHALLENGES); shoot("sezioni-sfide")
        vm.openTab(Tab.LAB); vm.labTap(3); shoot("sezioni-laboratorio")
        vm.openTab(Tab.NOTEBOOK); shoot("sezioni-quaderno")
        vm.openMetric(Metric.CLOSENESS); shoot("sezioni-metrica")
        vm.back(); vm.openSettings(); shoot("sezioni-impostazioni")
    }

    @Test
    fun tipi() {
        val vm = launch(Settings(look = NodeLook.ROBOT))
        vm.unlockAll(true)
        vm.build("5-10", 9); vm.probe(); vm.select(0); shoot("tipi-diretto")
        vm.build("6-7"); vm.probe(); vm.select(0); shoot("tipi-bipartito")
        vm.settings { it.copy(look = NodeLook.CROWN, board = BoardStyle.WAVES) }
        vm.build("2-5", 2); vm.link(1, 2); repeat(3) { vm.verify() }; shoot("tipi-sconfitta")
        vm.labShape(GraphKind.DIRECTED, 6); vm.leaveGame(); vm.openTab(Tab.LAB); shoot("tipi-laboratorio-diretto")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi")
    fun grande() {
        val vm = launch()
        shoot("grande-mappa")
        vm.build("4-10"); vm.arrange(); shoot("grande-partita")
        vm.openCard(Metric.STRONG_COMPONENTS, CardOrigin.LEVEL_START); shoot("grande-scheda")
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp-land-mdpi")
    fun tablet() {
        val vm = launch()
        shoot("tablet-mappa")
        vm.build("4-10"); vm.arrange(); shoot("tablet-partita")
    }

    @Test
    @Config(fontScale = 2f)
    fun testoDoppio() {
        val vm = launch()
        vm.build("4-10", 5); vm.verify(); shoot("testo200-partita")
        vm.openCard(Metric.CLOSENESS, CardOrigin.NOTEBOOK); shoot("testo200-scheda")
        vm.closeCard(); vm.back(); vm.openTab(Tab.CHALLENGES); shoot("testo200-sfide")
    }
}
