package com.dontpanicapps.graphsudoku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dontpanicapps.graphsudoku.BuildConfig
import com.dontpanicapps.graphsudoku.R
import com.dontpanicapps.graphsudoku.engine.Checker
import com.dontpanicapps.graphsudoku.engine.Constraint
import com.dontpanicapps.graphsudoku.engine.ConstraintType
import com.dontpanicapps.graphsudoku.engine.Evidence
import com.dontpanicapps.graphsudoku.engine.Graph
import com.dontpanicapps.graphsudoku.engine.GraphKind
import com.dontpanicapps.graphsudoku.engine.Metric
import com.dontpanicapps.graphsudoku.game.Achievement
import com.dontpanicapps.graphsudoku.game.BoardStyle
import com.dontpanicapps.graphsudoku.game.Mastery
import com.dontpanicapps.graphsudoku.game.NodeLook
import com.dontpanicapps.graphsudoku.game.Progress
import com.dontpanicapps.graphsudoku.game.ThemeMode
import com.dontpanicapps.graphsudoku.ui.AppIcons
import com.dontpanicapps.graphsudoku.ui.AppViewModel
import com.dontpanicapps.graphsudoku.ui.CardOrigin
import com.dontpanicapps.graphsudoku.ui.ActionButton
import com.dontpanicapps.graphsudoku.ui.GraphText
import com.dontpanicapps.graphsudoku.ui.IconTile
import com.dontpanicapps.graphsudoku.ui.MetricIcon
import com.dontpanicapps.graphsudoku.ui.Sheet
import com.dontpanicapps.graphsudoku.ui.StarIcon
import com.dontpanicapps.graphsudoku.ui.UiState
import com.dontpanicapps.graphsudoku.ui.board.Board
import com.dontpanicapps.graphsudoku.ui.board.BoardModel
import com.dontpanicapps.graphsudoku.ui.clock
import com.dontpanicapps.graphsudoku.ui.fill
import com.dontpanicapps.graphsudoku.ui.readingText
import com.dontpanicapps.graphsudoku.ui.texts
import com.dontpanicapps.graphsudoku.ui.theme.LocalPalette

/** Pagina che scorre, larga quanto basta per leggere bene anche su tablet. */
@Composable
private fun Page(padding: PaddingValues, title: String, about: String? = null, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxSize().background(p.ground).padding(padding), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onBack != null) IconTile(AppIcons.Back, stringResource(R.string.back), onBack)
                Text(title, color = p.ink, style = MaterialTheme.typography.displaySmall)
            }
            if (about != null) Text(about, color = p.ink, style = MaterialTheme.typography.bodyLarge)
            content()
        }
    }
}

@Composable
private fun Body(text: String) = Text(text, color = LocalPalette.current.ink, style = MaterialTheme.typography.bodyLarge)

@Composable
private fun Heading(text: String) = Text(text, color = LocalPalette.current.ink, style = MaterialTheme.typography.titleLarge)

// --- Sfide ----------------------------------------------------------------------------------

@Composable
fun ChallengesScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = state.progress
    Page(padding, stringResource(R.string.nav_challenges)) {
        Sheet {
            Heading(stringResource(R.string.daily_title))
            Body(stringResource(R.string.daily_about))
            val today = p.daily[state.today]
            if (today != null) Text(
                if (today.won) stringResource(R.string.daily_won, clock(today.seconds.toDouble())) else stringResource(R.string.daily_lost),
                color = LocalPalette.current.ink, style = MaterialTheme.typography.titleMedium,
            )
            ActionButton(
                stringResource(if (state.busy) R.string.preparing else if (today == null) R.string.daily_play else R.string.daily_retry),
                vm::playDaily, Modifier.fillMaxWidth().testTag("daily"), strong = today == null, enabled = !state.busy,
            )
        }
        Sheet {
            Heading(stringResource(R.string.series_title))
            Body(stringResource(R.string.series_about))
            if (p.seriesBest > 0) Text(stringResource(R.string.series_best, p.seriesBest), color = LocalPalette.current.ink, style = MaterialTheme.typography.titleMedium)
            if (!p.seriesOpen) Body(stringResource(R.string.series_locked, Progress.SERIES_METRICS))
            ActionButton(
                when {
                    state.busy -> stringResource(R.string.preparing)
                    p.seriesRun > 0 -> stringResource(R.string.series_continue, p.seriesRun + 1)
                    else -> stringResource(R.string.series_play)
                },
                vm::playSeries, Modifier.fillMaxWidth().testTag("series"), strong = p.seriesOpen, enabled = p.seriesOpen && !state.busy,
            )
        }
        Sheet {
            Heading(stringResource(R.string.review_title))
            val m = p.toReview
            if (m == null) Body(stringResource(R.string.review_none))
            else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    MetricIcon(m, 40.dp)
                    Body(stringResource(R.string.review_about, stringResource(m.texts.title)))
                }
                ActionButton(stringResource(R.string.review_play), { vm.playReview(m) }, Modifier.fillMaxWidth(), enabled = !state.busy)
            }
        }
    }
}

// --- Laboratorio ----------------------------------------------------------------------------

private fun labConstraints(kind: GraphKind, node: Int): List<Constraint> {
    val global = when (kind) {
        GraphKind.UNDIRECTED -> listOf(
            ConstraintType.EDGES, ConstraintType.DENSITY, ConstraintType.COMPONENTS, ConstraintType.DIAMETER, ConstraintType.TRIANGLES,
            ConstraintType.BRIDGES, ConstraintType.ARTICULATIONS, ConstraintType.IS_BIPARTITE,
        )
        GraphKind.DIRECTED -> listOf(
            ConstraintType.EDGES, ConstraintType.DENSITY, ConstraintType.STRONG_COMPONENTS, ConstraintType.WEAK_COMPONENTS,
            ConstraintType.RECIPROCITY, ConstraintType.ACYCLIC,
        )
        GraphKind.BIPARTITE -> listOf(
            ConstraintType.EDGES, ConstraintType.DENSITY, ConstraintType.COMPONENTS, ConstraintType.DIAMETER, ConstraintType.FOUR_CYCLES,
            ConstraintType.PROJECTED_EDGES,
        )
    }.map { Constraint(it, v = 1) }
    val local = when (kind) {
        GraphKind.UNDIRECTED -> listOf(ConstraintType.DEGREE, ConstraintType.ECCENTRICITY, ConstraintType.CLUSTERING, ConstraintType.DEGREE_MAX, ConstraintType.CLOSENESS_MAX, ConstraintType.BETWEENNESS_MAX)
        GraphKind.DIRECTED -> listOf(ConstraintType.IN_DEGREE, ConstraintType.OUT_DEGREE)
        GraphKind.BIPARTITE -> listOf(ConstraintType.DEGREE, ConstraintType.ECCENTRICITY, ConstraintType.DEGREE_MAX, ConstraintType.BETWEENNESS_MAX, ConstraintType.PROJECTED_DEGREE)
    }.map { Constraint(it, a = node) }
    return if (node == 0) global else local + global
}

@Composable
private fun labName(c: Constraint): String = stringResource(
    when (c.type) {
        ConstraintType.STRONG_COMPONENTS -> R.string.lab_strong
        ConstraintType.WEAK_COMPONENTS -> R.string.lab_weak
        ConstraintType.IN_DEGREE -> R.string.lab_in
        ConstraintType.OUT_DEGREE -> R.string.lab_out
        ConstraintType.PROJECTED_DEGREE -> R.string.lab_projected_degree
        ConstraintType.BRIDGES -> R.string.lab_bridges
        ConstraintType.ARTICULATIONS -> R.string.lab_cuts
        else -> c.metric.texts.title
    },
)

@Composable
fun LabScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val lab = state.lab
    var shown by rememberSaveable { mutableIntStateOf(-1) }
    val list = labConstraints(lab.shape.kind, lab.picked)
    val graph = remember(lab.shape, lab.edges) { Graph(lab.shape, lab.edges) }
    val pick = list.getOrNull(shown)
    Column(
        Modifier.fillMaxSize().background(p.ground).padding(padding).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((k, name) in listOf(GraphKind.UNDIRECTED to R.string.lab_undirected, GraphKind.DIRECTED to R.string.lab_directed, GraphKind.BIPARTITE to R.string.lab_bipartite))
                Choice(stringResource(name), lab.shape.kind == k, Modifier.weight(1f)) { shown = -1; vm.labShape(k, lab.shape.n) }
        }
        Board(
            BoardModel(
                lab.shape, lab.edges, lab.positions, lab.picked, pick?.let { Checker.evidence(graph, it) } ?: Evidence(),
                look = state.progress.settings.look, style = state.progress.settings.board,
            ),
            onTap = vm::labTap, onLink = vm::labLink, onMove = vm::labMove, modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconTile(AppIcons.Minus, stringResource(R.string.lab_fewer), { shown = -1; vm.labShape(lab.shape.kind, lab.shape.n - 1) }, enabled = lab.shape.n > 3)
            IconTile(AppIcons.Plus, stringResource(R.string.lab_more), { shown = -1; vm.labShape(lab.shape.kind, lab.shape.n + 1) }, enabled = lab.shape.n < 10)
            Text(stringResource(R.string.lab_nodes, lab.shape.n), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.labelLarge)
            IconTile(AppIcons.Undo, stringResource(R.string.undo), vm::labUndo, enabled = lab.undo.isNotEmpty())
            IconTile(AppIcons.Arrange, stringResource(R.string.arrange), vm::labArrange)
            IconTile(AppIcons.Dice, stringResource(R.string.lab_random), vm::labRandom)
        }
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(0.42f).background(p.paper, RoundedCornerShape(18.dp)).verticalScroll(rememberScrollState()).padding(6.dp),
        ) {
            val head = if (lab.picked == 0) fill(stringResource(R.string.lab_pick_node)) else fill(stringResource(R.string.lab_node), lab.picked)
            GraphText(head, Modifier.padding(horizontal = 8.dp, vertical = 6.dp), style = MaterialTheme.typography.titleMedium)
            list.forEachIndexed { i, c ->
                Row(
                    Modifier
                        .fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (i == shown) p.ground else p.paper)
                        .clickable(role = Role.Button) { shown = if (shown == i) -1 else i }
                        .semantics(mergeDescendants = true) { selected = i == shown }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricIcon(c.metric, 28.dp)
                    Text(labName(c), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.bodyLarge)
                    Text(readingText(c, Checker.reading(graph, c)), Modifier.widthIn(max = 180.dp), color = p.ink, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.End)
                }
            }
        }
    }
}

@Composable
private fun Choice(text: String, on: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .heightIn(min = 48.dp).alpha(if (enabled) 1f else 0.55f).clip(shape)
            .background(if (on) p.primary else p.paper).border(1.dp, if (on) p.primary else p.line, shape)
            .selectable(on, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (on) p.onStrong else p.ink, style = MaterialTheme.typography.labelMedium) }
}

// --- Quaderno -------------------------------------------------------------------------------

@Composable
fun NotebookScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    var awards by rememberSaveable { mutableStateOf(false) }
    Page(padding, stringResource(R.string.nav_notebook), stringResource(R.string.notebook_about)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Choice(stringResource(R.string.notebook_metrics), !awards, Modifier.weight(1f)) { awards = false }
            Choice(stringResource(R.string.notebook_awards), awards, Modifier.weight(1f)) { awards = true }
        }
        if (awards) Sheet {
            for (a in Achievement.entries) {
                val on = a in state.progress.achievements
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    StarIcon(on, 34.dp)
                    Column {
                        Text(stringResource(a.title), color = p.ink, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(a.about), color = p.ink, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else for (w in 1..6) Sheet(padding = 8.dp) {
            Text(stringResource(worldName(w)), Modifier.padding(start = 8.dp, top = 4.dp), color = p.ink, style = MaterialTheme.typography.titleLarge)
            for (m in Metric.entries.filter { it.world == w }) Row(
                Modifier
                    .fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
                    .testTag("metric-${m.key}")
                    .clickable(role = Role.Button) { vm.openMetric(m) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricIcon(m, 34.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(m.texts.title), color = p.ink, style = MaterialTheme.typography.labelLarge)
                    MasteryBar(state.progress.mastery[m] ?: Mastery())
                }
            }
        }
    }
}

@Composable
private fun MasteryBar(m: Mastery) {
    val p = LocalPalette.current
    val steps = when (m.stage) {
        Mastery.Stage.NEW -> 0
        Mastery.Stage.WEAK -> 1
        Mastery.Stage.GROWING -> 2
        Mastery.Stage.SOLID -> 3
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 1..3) Box(Modifier.weight(1f).height(6.dp).background(if (i <= steps) p.primary else p.faded(0.12f), CircleShape))
        Text(
            stringResource(listOf(R.string.mastery_new, R.string.mastery_weak, R.string.mastery_growing, R.string.mastery_solid)[steps]),
            Modifier.padding(start = 6.dp).widthIn(min = 104.dp), color = p.ink, style = MaterialTheme.typography.labelMedium,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetricScreen(metric: Metric, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val t = metric.texts
    Page(padding, stringResource(t.title), onBack = { vm.back() }) {
        Sheet {
            MetricIcon(metric, 72.dp)
            Heading(stringResource(R.string.metric_definition))
            GraphText(fill(stringResource(t.text)), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(t.formula), Modifier.fillMaxWidth().background(p.ground, RoundedCornerShape(12.dp)).padding(12.dp),
                color = p.ink, style = MaterialTheme.typography.titleMedium,
            )
        }
        ActionButton(stringResource(R.string.metric_try), { vm.openCard(metric, CardOrigin.NOTEBOOK) }, Modifier.fillMaxWidth(), strong = true)
        Sheet {
            Heading(stringResource(R.string.metric_mistake))
            Body(stringResource(t.mistake))
            Heading(stringResource(R.string.metric_tip))
            Body(stringResource(t.tip))
        }
        Heading(stringResource(R.string.metric_related))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (m in t.related) ActionButton(stringResource(m.texts.title), { vm.openMetric(m) })
        }
    }
}

// --- Impostazioni ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val s = state.progress.settings
    Page(padding, stringResource(R.string.settings), onBack = { vm.back() }) {
        Sheet {
            Toggle(stringResource(R.string.set_sound), null, s.sound) { on -> vm.settings { it.copy(sound = on) } }
            Toggle(stringResource(R.string.set_haptics), null, s.haptics) { on -> vm.settings { it.copy(haptics = on) } }
            Toggle(stringResource(R.string.set_no_timer), stringResource(R.string.set_no_timer_d), s.noTimer) { on -> vm.settings { it.copy(noTimer = on) } }
        }
        Sheet {
            Heading(stringResource(R.string.set_theme))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((mode, name) in listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.DARK to R.string.theme_dark))
                    Choice(stringResource(name), s.theme == mode, Modifier.weight(1f)) { vm.settings { it.copy(theme = mode) } }
            }
            Heading(stringResource(R.string.set_look))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((look, name) in listOf(NodeLook.PLAIN to R.string.look_plain, NodeLook.FACE to R.string.look_face, NodeLook.CAT to R.string.look_cat, NodeLook.ROBOT to R.string.look_robot, NodeLook.CROWN to R.string.look_crown)) {
                    val open = state.progress.has(look)
                    val label = stringResource(name) + if (open) "" else ": " + stringResource(R.string.look_locked, look.achievements)
                    Choice(label, s.look == look, enabled = open) { vm.settings { it.copy(look = look) } }
                }
            }
            Heading(stringResource(R.string.set_board))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((board, name) in listOf(BoardStyle.PLAIN to R.string.board_plain, BoardStyle.DOTS to R.string.board_dots, BoardStyle.GRID to R.string.board_grid, BoardStyle.WAVES to R.string.board_waves)) {
                    val open = state.progress.has(board)
                    val label = stringResource(name) + if (open) "" else ": " + stringResource(R.string.board_locked, board.stars)
                    Choice(label, s.board == board, enabled = open) { vm.settings { it.copy(board = board) } }
                }
            }
        }
        Sheet {
            Body(stringResource(R.string.set_privacy))
            Text(stringResource(R.string.set_version, BuildConfig.VERSION_NAME), color = p.ink, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.set_font_licence), color = p.ink, style = MaterialTheme.typography.bodyMedium)
            if (BuildConfig.DEBUG) Toggle(stringResource(R.string.set_unlock), null, state.progress.unlockAll, vm::unlockAll)
        }
        var armed by remember { mutableStateOf(false) }
        LaunchedEffect(armed) {
            if (armed) {
                kotlinx.coroutines.delay(4000)
                armed = false
            }
        }
        ActionButton(
            stringResource(if (armed) R.string.set_reset_confirm else R.string.set_reset),
            { if (armed) { vm.reset(); armed = false } else armed = true }, Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Toggle(title: String, about: String?, on: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).toggleable(on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.ink, style = MaterialTheme.typography.labelLarge)
            if (about != null) Text(about, color = p.ink, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            on, null, Modifier.clearAndSetSemantics { },
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.onStrong, checkedTrackColor = p.primary, uncheckedThumbColor = p.ink, uncheckedTrackColor = p.paper, uncheckedBorderColor = p.ink,
            ),
        )
    }
}
