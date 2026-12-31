package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import com.dontpanicapps.mostlyconnected.ui.Sharing
import com.dontpanicapps.mostlyconnected.remind.Reminder
import com.dontpanicapps.mostlyconnected.engine.Algorithm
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.BuildConfig
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.Constraint
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Evidence
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.GraphKind
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.game.Achievement
import com.dontpanicapps.mostlyconnected.game.BoardStyle
import com.dontpanicapps.mostlyconnected.game.Lab
import com.dontpanicapps.mostlyconnected.game.Unlock
import com.dontpanicapps.mostlyconnected.ui.Dot
import com.dontpanicapps.mostlyconnected.game.Language
import com.dontpanicapps.mostlyconnected.game.LabTool
import com.dontpanicapps.mostlyconnected.game.Mastery
import com.dontpanicapps.mostlyconnected.game.NodeLook
import com.dontpanicapps.mostlyconnected.game.ThemeMode
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.CardOrigin
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.widget.WidgetActivity
import com.dontpanicapps.mostlyconnected.ui.GraphText
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.MetricIcon
import com.dontpanicapps.mostlyconnected.ui.Section
import com.dontpanicapps.mostlyconnected.ui.Sheet
import com.dontpanicapps.mostlyconnected.ui.StarIcon
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.board.Board
import com.dontpanicapps.mostlyconnected.ui.board.BoardModel
import com.dontpanicapps.mostlyconnected.ui.fill
import com.dontpanicapps.mostlyconnected.ui.readingText
import com.dontpanicapps.mostlyconnected.ui.texts
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette

/** Pagina che scorre, larga quanto basta per leggere bene anche su tablet. */
@Composable
internal fun Page(padding: PaddingValues, title: String, about: String? = null, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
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
internal fun Body(text: String) = Text(text, color = LocalPalette.current.ink, style = MaterialTheme.typography.bodyLarge)

@Composable
internal fun Heading(text: String) = Text(text, color = LocalPalette.current.ink, style = MaterialTheme.typography.titleLarge)

// --- Laboratorio ----------------------------------------------------------------------------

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
        ConstraintType.HAS_CYCLE -> R.string.lab_cycle
        ConstraintType.LOCAL_BRIDGES -> R.string.lab_local_bridges
        ConstraintType.GIANT_WITHOUT -> R.string.lab_without
        ConstraintType.ROBUST -> R.string.lab_worst
        ConstraintType.EDGE_CONNECTIVITY -> R.string.lab_edge_faults
        ConstraintType.NODE_CONNECTIVITY -> R.string.lab_node_faults
        ConstraintType.COMMON_MAX -> R.string.lab_next_cn
        ConstraintType.JACCARD_MAX -> R.string.lab_next_jac
        ConstraintType.PREFERENTIAL_MAX -> R.string.lab_next_pa
        ConstraintType.ADAMIC_MAX -> R.string.lab_next_aa
        ConstraintType.MODULARITY -> R.string.lab_modularity
        ConstraintType.DEGREE_SHARE -> R.string.lab_leaves_share
        ConstraintType.AVERAGE_CLUSTERING_MIN -> R.string.lab_clustering
        ConstraintType.ATTACHMENT -> R.string.lab_attachment
        ConstraintType.SPREAD_TIME -> R.string.lab_spread
        ConstraintType.DEGENERACY -> R.string.lab_degeneracy
        ConstraintType.PAIRING_SIZE -> R.string.lab_pairs
        ConstraintType.EGO_EDGES -> R.string.lab_ego_edges
        ConstraintType.EGO_CIRCLES -> R.string.lab_circles
        ConstraintType.MOTIF_CHAIN -> R.string.lab_chains
        ConstraintType.MOTIF_OUT -> R.string.lab_fan_out
        ConstraintType.MOTIF_IN -> R.string.lab_fan_in
        else -> c.metric.texts.title
    },
)

@Composable
fun LabScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val lab = state.lab
    var shown by rememberSaveable { mutableIntStateOf(-1) }
    // Solo le misure già incontrate: le altre si annunciano senza nominarle.
    val graph = remember(lab.shape, lab.edges) { Graph(lab.shape, lab.edges) }
    val every = remember(graph, lab.picked) { Lab.items(graph, lab.picked) }
    val list = every.filter { it.metric in state.progress.pool || it.metric == Metric.EDGES }
    val hidden = every.map { it.metric }.distinct().size - list.map { it.metric }.distinct().size
    val pick = list.getOrNull(shown)?.takeIf { it.reading != null }?.constraint
    val canType = lab.shape.kind == GraphKind.UNDIRECTED && Metric.HOMOPHILY in state.progress.pool
    Column(
        Modifier.fillMaxSize().background(p.ground).padding(padding).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolRow(state, vm)
        if (lab.bench.tool != LabTool.MEASURES) { WorkshopPanel(state, vm); return@Column }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((k, name) in listOf(GraphKind.UNDIRECTED to R.string.lab_undirected, GraphKind.DIRECTED to R.string.lab_directed, GraphKind.BIPARTITE to R.string.lab_bipartite))
                Choice(stringResource(name), lab.shape.kind == k, Modifier.weight(1f)) { shown = -1; vm.labShape(k, lab.shape.n) }
        }
        Board(
            BoardModel(
                lab.shape, lab.edges, lab.positions, lab.picked, pick?.let { Lab.evidence(graph, it) } ?: Evidence(),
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
            Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ActionButton(stringResource(R.string.lab_make), vm::openEditor, Modifier.weight(1f).testTag("lab-make"))
                ActionButton(stringResource(R.string.packs_title), vm::openPacks, Modifier.weight(1f).testTag("lab-packs"))
            }
            GraphText(head, Modifier.padding(horizontal = 8.dp, vertical = 6.dp), style = MaterialTheme.typography.titleMedium)
            if (canType) Choice(stringResource(R.string.lab_types), lab.shape.typeB.isNotEmpty(), Modifier.fillMaxWidth().padding(horizontal = 6.dp).testTag("lab-types")) {
                shown = -1
                vm.labTypes(lab.shape.typeB.isEmpty())
            }
            list.forEachIndexed { i, item ->
                val c = item.constraint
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
                    Text(item.reading?.let { readingText(c, it) } ?: stringResource(R.string.lab_none), Modifier.widthIn(max = 180.dp), color = p.ink, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.End)
                }
            }
            if (hidden > 0) Text(pluralStringResource(R.plurals.lab_hidden, hidden, hidden), Modifier.padding(8.dp), color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun Choice(text: String, on: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, fresh: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .heightIn(min = 48.dp).alpha(if (enabled) 1f else 0.55f).clip(shape)
            .background(if (on) p.primary else p.paper).border(1.dp, if (on) p.primary else p.line, shape)
            .selectable(on, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text, color = if (on) p.onStrong else p.ink, style = MaterialTheme.typography.labelMedium)
            if (fresh) Dot()
        }
    }
}

// --- Quaderno -------------------------------------------------------------------------------

@Composable
fun NotebookScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    Page(padding, stringResource(R.string.nav_notebook), stringResource(R.string.notebook_about)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((section, name) in listOf(Section.METRICS to R.string.notebook_metrics, Section.CARDS to R.string.cards_section, Section.AWARDS to R.string.notebook_awards))
                Choice(stringResource(name), state.section == section, Modifier.weight(1f).testTag("section-$section"), fresh = section == Section.CARDS && state.section != section && state.progress.hasFresh(Unlock.CARD)) { vm.openSection(section) }
        }
        if (state.section == Section.CARDS) CardShelf(state, vm)
        else if (state.section == Section.AWARDS) Sheet {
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
        } else if (state.progress.pool.isEmpty()) Body(stringResource(R.string.cards_empty))
        else for (w in 1..Content.worlds.size) if (Metric.PLAYED.any { it.world == w && it in state.progress.pool }) Sheet(padding = 8.dp) {
            Text(stringResource(worldName(w)), Modifier.padding(start = 8.dp, top = 4.dp), color = p.ink, style = MaterialTheme.typography.titleLarge)
            for (m in Metric.PLAYED.filter { it.world == w && it in state.progress.pool }) Row(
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
fun MetricScreen(metric: Metric, known: Set<Metric>, vm: AppViewModel, padding: PaddingValues) {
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
        ActionButton(stringResource(R.string.cards_open), { vm.browseCards(metric) }, Modifier.fillMaxWidth())
        Algorithm.entries.firstOrNull { it.metric == metric }?.let { a -> ActionButton(stringResource(R.string.metric_steps), { vm.openAlgorithm(a) }, Modifier.fillMaxWidth().testTag("metric-steps")) }
        ActionButton(stringResource(R.string.metric_try), { vm.openCard(metric, CardOrigin.NOTEBOOK) }, Modifier.fillMaxWidth(), strong = true)
        Sheet {
            Heading(stringResource(R.string.metric_mistake))
            Body(stringResource(t.mistake))
            Heading(stringResource(R.string.metric_tip))
            Body(stringResource(t.tip))
        }
        val related = t.related.filter { it in known }
        if (related.isNotEmpty()) Heading(stringResource(R.string.metric_related))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (m in related) ActionButton(stringResource(m.texts.title), { vm.openMetric(m) })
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
            Toggle(stringResource(R.string.set_mascot), stringResource(R.string.set_mascot_d), s.mascot) { on -> vm.settings { it.copy(mascot = on) } }
            Toggle(stringResource(R.string.set_no_timer), stringResource(R.string.set_no_timer_d), s.noTimer) { on -> vm.settings { it.copy(noTimer = on) } }
        }
        Sheet {
            val context = LocalContext.current
            Heading(stringResource(R.string.widget_page))
            Text(stringResource(R.string.widget_about), color = p.faded(0.8f), style = MaterialTheme.typography.bodyMedium)
            ActionButton(stringResource(R.string.widget_open), { WidgetActivity.open(context) }, Modifier.fillMaxWidth().testTag("widget-open"))
        }
        Sheet {
            Heading(stringResource(R.string.set_reminders))
            Text(stringResource(R.string.set_reminders_d), color = p.faded(0.8f), style = MaterialTheme.typography.bodyMedium)
            ReminderToggle(stringResource(R.string.daily_title), stringResource(R.string.set_daily_reminder_d), s.dailyReminder) { on -> vm.settings { it.copy(dailyReminder = on, reminderOffered = true) } }
            ReminderToggle(stringResource(R.string.set_reminder), stringResource(R.string.set_reminder_d), s.reminder) { on -> vm.settings { it.copy(reminder = on) } }
            if (s.reminder || s.dailyReminder) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (h in Reminder.HOURS) Choice("$h:00", s.reminderHour == h, Modifier.weight(1f).testTag("remind-$h")) { vm.settings { it.copy(reminderHour = h) } }
            }
        }
        Sheet {
            Heading(stringResource(R.string.set_language))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((language, name) in listOf(Language.SYSTEM to R.string.language_system, Language.ITALIAN to R.string.language_italian, Language.ENGLISH to R.string.language_english))
                    Choice(stringResource(name), s.language == language, Modifier.weight(1f).testTag("language-$language")) { vm.settings { it.copy(language = language) } }
            }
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
            val context = LocalContext.current
            var empty by remember { mutableStateOf(false) }
            Heading(stringResource(R.string.log_title))
            Body(stringResource(R.string.log_about))
            ActionButton(stringResource(R.string.log_export), { vm.exportLog({ Sharing.csv(context, it, "mostly-connected-partite") }) { empty = true } }, Modifier.fillMaxWidth().testTag("log-export"))
            if (empty) Text(stringResource(R.string.log_empty), color = p.ink, style = MaterialTheme.typography.bodyMedium)
        }
        Sheet {
            Body(stringResource(if (state.ranked) R.string.set_privacy_ranked else R.string.set_privacy))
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
internal fun Toggle(title: String, about: String?, on: Boolean, onChange: (Boolean) -> Unit) {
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

/** Un promemoria da accendere: se manca il permesso per le notifiche, lo chiede in quel momento. */
@Composable
private fun ReminderToggle(title: String, about: String, on: Boolean, set: (Boolean) -> Unit) {
    var refused by remember { mutableStateOf(false) }
    val ask = askNotifications { ok -> refused = !ok; if (ok) set(true) }
    Toggle(title, about, on) { want -> if (want) ask() else set(false) }
    if (refused && !on) Text(stringResource(R.string.set_reminder_refused), color = LocalPalette.current.accent, style = MaterialTheme.typography.bodyMedium)
}

/** Restituisce l'azione che chiede il permesso, se serve, e poi dice com'è andata. */
@Composable
internal fun askNotifications(done: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { done(it) }
    return { if (Reminder.allowed(context)) done(true) else launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS) }
}
