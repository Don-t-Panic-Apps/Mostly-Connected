package com.dontpanicapps.mostlyconnected.ui.screens

import com.dontpanicapps.mostlyconnected.game.Exam
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Arena
import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Marks
import com.dontpanicapps.mostlyconnected.engine.Rule
import androidx.compose.ui.platform.LocalConfiguration
import com.dontpanicapps.mostlyconnected.game.Calculator
import com.dontpanicapps.mostlyconnected.game.Decor
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.game.letter
import com.dontpanicapps.mostlyconnected.engine.Evidence
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Puzzle
import com.dontpanicapps.mostlyconnected.game.Game
import com.dontpanicapps.mostlyconnected.game.GameState
import com.dontpanicapps.mostlyconnected.game.Hint
import com.dontpanicapps.mostlyconnected.game.Mode
import com.dontpanicapps.mostlyconnected.game.Status
import com.dontpanicapps.mostlyconnected.ui.AppDialog
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.CardOrigin
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.Ed
import com.dontpanicapps.mostlyconnected.ui.GraphText
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.Message
import com.dontpanicapps.mostlyconnected.ui.MetricIcon
import com.dontpanicapps.mostlyconnected.ui.Mood
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.board.Board
import com.dontpanicapps.mostlyconnected.ui.board.BoardModel
import com.dontpanicapps.mostlyconnected.ui.answerText
import com.dontpanicapps.mostlyconnected.ui.clock
import com.dontpanicapps.mostlyconnected.ui.constraintText
import com.dontpanicapps.mostlyconnected.ui.fill
import com.dontpanicapps.mostlyconnected.ui.pairName
import com.dontpanicapps.mostlyconnected.ui.readingText
import com.dontpanicapps.mostlyconnected.ui.texts
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import kotlinx.coroutines.delay

private enum class Offer { HINT, PROBE }

private fun Level.has(t: ConstraintType) = constraints.any { it.type == t }

@Composable
fun PlayScreen(state: UiState, vm: AppViewModel) {
    val g = state.game ?: return
    val owner = LocalLifecycleOwner.current
    // Il tempo scorre solo con la partita in primo piano.
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = SystemClock.elapsedRealtime()
            while (true) {
                delay(250)
                val now = SystemClock.elapsedRealtime()
                vm.tick((now - last) / 1000.0)
                last = now
            }
        }
    }
    var offer by rememberSaveable { mutableStateOf<Offer?>(null) }

    Box(Modifier.fillMaxSize()) {
        val p = LocalPalette.current
        BoxWithConstraints(Modifier.fillMaxSize().background(p.ground).safeDrawingPadding()) {
            val wide = maxWidth > 700.dp && maxWidth > maxHeight
            val roomy = LocalDensity.current.fontScale <= 1.3f
            val boardHeight = maxHeight * 0.55f
            val listHeight = maxHeight * 0.42f
            if (wide) Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GameBoard(state, g, vm, Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.width(360.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TopBar(g, state.progress.settings.noTimer, vm, state.exam.takeIf { g.mode == Mode.EXAM })
                    Constraints(g, vm, columns = 1, Modifier.weight(1f, fill = false))
                    Bottom(state, g, vm) { offer = it }
                }
            }
            else if (roomy) Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TopBar(g, state.progress.settings.noTimer, vm, state.exam.takeIf { g.mode == Mode.EXAM })
                Constraints(g, vm, columns = 2, Modifier.heightIn(max = listHeight))
                GameBoard(state, g, vm, Modifier.weight(1f).fillMaxWidth())
                Bottom(state, g, vm) { offer = it }
            }
            // Con testo molto grande la pagina scorre e la tavola mantiene un'altezza utile.
            else Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TopBar(g, state.progress.settings.noTimer, vm, state.exam.takeIf { g.mode == Mode.EXAM })
                Constraints(g, vm, columns = 1, scrolls = false)
                GameBoard(state, g, vm, Modifier.height(boardHeight).fillMaxWidth())
                Bottom(state, g, vm) { offer = it }
            }
            if (state.resultVisible && state.outcome != null) ResultSheet(state, g, state.outcome, vm)
        }
        if (state.explaining) CalculatorIntro(g, vm)
        offer?.let { o ->
            OfferDialog(o, g, vm.hintsLeft(), onDismiss = { offer = null }) {
                offer = null
                if (o == Offer.HINT) vm.hint() else vm.probe()
            }
        }
    }
}

@Composable
fun gameTitle(g: GameState): String = when (g.mode) {
    Mode.CAMPAIGN -> Content.worldOf(g.level.id).let { stringResource(R.string.level_name, stringResource(worldName(it)), g.level.id.substringAfter('-').toInt()) }
    Mode.SERIES -> stringResource(R.string.series_level, g.tag + 1, g.worth)
    Mode.DAILY -> stringResource(R.string.daily_title)
    Mode.REVIEW -> stringResource(R.string.review_title)
    Mode.PACK -> levelName(g.level, mine = false)
    Mode.TRIAL -> stringResource(R.string.trial_title)
    Mode.EXAM -> stringResource(R.string.exam_title)
}

@Composable
private fun TopBar(g: GameState, noTimer: Boolean, vm: AppViewModel, exam: Exam?) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        IconTile(AppIcons.Back, stringResource(R.string.back), { vm.back() })
        Column(Modifier.weight(1f)) {
            Text(gameTitle(g), color = p.ink, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Budget(g)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val left = exam?.timeLeft ?: g.timeLeft
            val shown = clock(left?.let { kotlin.math.ceil(it) } ?: g.elapsed)
            val label = stringResource(R.string.cd_time, shown)
            if (g.mode != Mode.REVIEW && !((g.mode == Mode.CAMPAIGN || g.mode == Mode.PACK || g.mode == Mode.TRIAL) && noTimer) && (g.mode != Mode.EXAM || exam?.done == false)) Text(
                shown,
                Modifier.semantics { contentDescription = label },
                color = if ((left != null && left < 30) || (left == null && g.mode == Mode.CAMPAIGN && g.elapsed > g.timeGoal)) p.accent else p.ink,
                style = MaterialTheme.typography.titleMedium,
            )
            val attempts = stringResource(R.string.cd_attempts, g.attemptsLeft)
            if (g.mode != Mode.EXAM) Row(Modifier.clearAndSetSemantics { contentDescription = attempts }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 1..Game.ATTEMPTS) Box(
                    Modifier.size(12.dp).then(if (i <= g.attemptsLeft) Modifier.background(p.primary, CircleShape) else Modifier).border(1.5.dp, p.primary, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun Budget(g: GameState) {
    val p = LocalPalette.current
    val used = g.used
    val max = g.total
    // Nei percorsi e nelle previsioni riempire la barra è l'obiettivo, non il limite.
    val full = used >= max && (g.play == Play.BUILD || g.play == Play.ATTACK || g.play == Play.HYPER)
    val fraction by animateFloatAsState(used / max.toFloat(), label = "budget")
    val color by animateColorAsState(if (full) p.accent else p.primary, label = "budgetColor")
    val label = stringResource(R.string.cd_budget_used, used, max)
    Column(Modifier.semantics(mergeDescendants = true) { stateDescription = label }, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row {
            Text(
                when (g.play) {
                    Play.BUILD -> stringResource(if (g.level.shape.directed) R.string.budget_directed else R.string.budget, g.level.shape.n, max)
                    Play.TRACE -> if (g.level.setting.layers.isNotEmpty()) stringResource(R.string.budget_trace_edges) else stringResource(if (g.countsNodes) R.string.budget_trace_nodes else R.string.budget_trace_edges)
                    Play.ATTACK -> pluralStringResource(if (g.level.cutsEdges) R.plurals.budget_attack_edges else R.plurals.budget_attack_nodes, max, max)
                    Play.PREDICT -> stringResource(R.string.budget_predict)
                    Play.COLOUR -> stringResource(if (g.level.has(ConstraintType.PROPER)) R.string.budget_colours else if (g.level.has(ConstraintType.FACTIONS)) R.string.budget_factions else R.string.budget_colour)
                    Play.SELECT -> stringResource(if (!g.level.cutsEdges) R.string.budget_select else if (g.level.has(ConstraintType.STRONG_CLOSURE)) R.string.budget_strong else if (g.level.setting.signs.isNotEmpty() || g.level.has(ConstraintType.NEGATIVES)) R.string.budget_signs else if (g.level.has(ConstraintType.LAYERS_CONNECTED)) R.string.budget_layer else R.string.budget_edges, max)
                    Play.HYPER -> stringResource(if (g.level.has(ConstraintType.COMPLEX)) R.string.budget_faces else if (g.level.given.isEmpty()) R.string.budget_hyper else R.string.budget_cliques, g.level.shape.n, max)
                    Play.MATRIX -> stringResource(if (Arena.reorders(g.level)) R.string.budget_blocks else R.string.budget_cells)
                    Play.READ -> stringResource(R.string.budget_read)
                    Play.ORDER -> when (g.level.rule) {
                        Rule.CUT -> stringResource(R.string.budget_gn, max)
                        Rule.SPEAK -> stringResource(R.string.budget_speak, max)
                        Rule.FOLLOW -> stringResource(R.string.budget_follow, max)
                        Rule.RELABEL -> stringResource(R.string.budget_relabel, max)
                        Rule.JOIN -> stringResource(R.string.budget_join, max)
                        Rule.PERSUADE -> stringResource(R.string.budget_persuade, max)
                        Rule.MEET -> stringResource(R.string.budget_meet, max, g.level.setting.confidence)
                        Rule.QUORUM -> stringResource(R.string.budget_follow, max)
                        Rule.FEED -> stringResource(R.string.budget_feed, max, g.level.setting.confidence)
                        Rule.REWIRE -> stringResource(R.string.budget_persuade, max)
                        Rule.PUSH -> stringResource(R.string.budget_push)
                        else -> stringResource(R.string.budget_contacts)
                    }
                },
                Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (g.play != Play.MATRIX || !Arena.reorders(g.level)) Text(stringResource(R.string.budget_used, used, max), Modifier.testTag("budget"), color = color, style = MaterialTheme.typography.labelMedium)
        }
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(p.faded(0.12f))) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(color, CircleShape))
        }
    }
}

@Composable
private fun Constraints(g: GameState, vm: AppViewModel, columns: Int, modifier: Modifier = Modifier, scrolls: Boolean = true) {
    Column(
        if (scrolls) modifier.verticalScroll(rememberScrollState()) else modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        g.level.constraints.indices.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in row) ConstraintCard(g, i, vm, short = columns > 1, Modifier.weight(1f))
                if (row.size < columns) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ConstraintCard(g: GameState, i: Int, vm: AppViewModel, short: Boolean, modifier: Modifier) {
    val p = LocalPalette.current
    val c = g.level.constraints[i]
    val check = g.checks?.getOrNull(i)
    val on = g.selected == i
    val shape = RoundedCornerShape(12.dp)
    val state = when (check?.ok) {
        true -> stringResource(R.string.cd_ok)
        false -> stringResource(R.string.cd_wrong)
        null -> ""
    }
    val name = stringResource(c.metric.texts.title)
    val explain = stringResource(R.string.cd_explain, name)
    val full = constraintText(c)
    val answer = g.marks.pairs[i]
    val reply = g.marks.answers[i]?.let { answerText(c, it) }
    Row(
        modifier
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(p.paper)
            .border(if (on) 2.dp else 1.dp, if (on) p.primary else p.line, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 40.dp, height = 44.dp)
                .testTag("explain-$i")
                .clickable(role = Role.Button) { vm.openCard(c.metric, CardOrigin.LEVEL_HELP) }
                .semantics { contentDescription = explain },
            contentAlignment = Alignment.Center,
        ) {
            MetricIcon(c.metric, 26.dp)
            if (!(g.mode == Mode.EXAM && g.playing)) Box(Modifier.align(Alignment.BottomEnd).padding(1.dp).size(14.dp).background(p.primary, CircleShape), contentAlignment = Alignment.Center) {
                // Dimensione legata al cerchio, non al testo del telefono.
                val mark = with(LocalDensity.current) { 10.dp.toSp() }
                Text("?", color = p.onStrong, fontSize = mark, lineHeight = mark, style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .testTag("constraint-$i")
                .clickable(role = Role.Button) { vm.select(i) }
                .semantics(mergeDescendants = true) {
                    contentDescription = full.text + (answer?.let { ": " + pairName(it) } ?: reply?.let { ": $it" }).orEmpty()
                    stateDescription = state
                    selected = on
                }
                .padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).clearAndSetSemantics { }) {
                GraphText(
                    if (short) constraintText(c, short = true) else full,
                    style = MaterialTheme.typography.labelMedium, maxLines = if (short) 2 else 4,
                )
                if (answer != null) GraphText(fill("{a}–{b}", answer.u, answer.v), style = MaterialTheme.typography.labelMedium)
                else if (reply != null) Text(reply, color = p.primary, style = MaterialTheme.typography.titleMedium)
                else if (g.probe || (!short && check != null && !check.ok)) {
                    val live = check ?: g.evaluate()[i]
                    Text(
                        stringResource(R.string.now, readingText(c, live.reading)),
                        color = if (check?.ok == false) p.accent else p.faded(0.8f),
                        style = MaterialTheme.typography.labelMedium, fontSize = 13.sp, maxLines = if (short) 1 else 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (check != null) Box(
                Modifier.padding(end = 3.dp).size(20.dp).background(if (check.ok) p.ok else p.accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(if (check.ok) AppIcons.Check else AppIcons.Cross, null, Modifier.size(13.dp), tint = p.onStrong) }
        }
    }
}

/** L'evidenza si vede solo dopo una verifica o con la sonda: prima si indicano solo i nodi del vincolo. */
private fun evidenceFor(g: GameState): Evidence {
    (g.hint as? Hint.Move)?.let { return Evidence(listOf(it.edge.u, it.edge.v), listOf(it.edge)) }
    val shown = if (g.play == Play.BUILD) Evidence() else Puzzle.evidence(g.level, g.marks, g.selected, explain = g.checks != null || g.probe)
    when (val h = g.hint) {
        is Hint.Next -> return shown.copy(nodes = listOf(h.node ?: g.marks.trail.last()))
        is Hint.Remove -> return shown.copy(nodes = listOf(h.node))
        is Hint.Cut -> return shown.copy(edges = listOf(h.edge))
        is Hint.Guess -> return Evidence(listOf(h.edge.u, h.edge.v), listOf(h.edge))
        is Hint.Paint -> return shown.copy(nodes = listOf(h.node))
        is Hint.Pick -> return shown.copy(nodes = listOf(h.node))
        is Hint.PickEdge -> return shown.copy(edges = listOf(h.edge))
        is Hint.Member -> return shown.copy(nodes = listOf(h.node))
        is Hint.Swap -> return shown.copy(nodes = listOf(h.a, h.b))
        is Hint.Step -> h.move?.let { return shown.copy(nodes = listOf(it.u, it.v).distinct(), edges = if (it.u == it.v) emptyList() else listOf(g.level.shape.edge(it.u, it.v))) }
        else -> Unit
    }
    if (g.play != Play.BUILD) return shown
    val c = g.level.constraints.getOrNull(g.selected) ?: return Evidence()
    return if (g.checks != null || g.probe) Checker.evidence(g.graph, c) else Evidence(c.nodes)
}

@Composable
private fun GameBoard(state: UiState, g: GameState, vm: AppViewModel, modifier: Modifier) {
    val solved = g.checks?.all { it.ok } == true && !g.playing
    val evidence = remember(g.edges, g.marks, g.selected, g.checks, g.probe, g.hint) { evidenceFor(g) }
    if (g.level.hasMatrix) Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // Per leggere una matrice la rete non serve: disegnarla darebbe le risposte.
        if (g.play != Play.READ) PlayBoard(state, g, vm, evidence, solved, Modifier.weight(1f).fillMaxWidth())
        LevelMatrix(
            g.level, g.marks, state.picked, showWrong = g.checks != null && !solved, Modifier.weight(if (g.play == Play.BUILD) 0.8f else 1.25f).fillMaxWidth(),
            onCell = if (g.play == Play.MATRIX && !Arena.reorders(g.level)) vm::cell else null, onHead = if (Arena.reorders(g.level)) vm::head else null,
        )
        if (g.play == Play.READ) g.level.constraints.getOrNull(g.selected)?.let { c -> AnswerButtons(c, g.level.shape.n, g.marks.answers[g.selected], g.playing, vm::answer) }
    } else if (g.play == Play.HYPER) Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SetChips(g.level, g.marks, g.active, vm::activate)
        PlayBoard(state, g, vm, evidence, solved, Modifier.weight(1f).fillMaxWidth())
    } else PlayBoard(state, g, vm, evidence, solved, modifier)
}

@Composable
private fun PlayBoard(state: UiState, g: GameState, vm: AppViewModel, evidence: Evidence, solved: Boolean, modifier: Modifier) {
    val drawn = remember(g.level, g.marks, g.edges) { if (g.level.rule == Rule.REWIRE) Arena.drawn(g.level, g.marks) else g.edges }
    val decor = remember(g.level, g.marks, g.active, g.edges) { Decor.of(g.level, g.marks, g.active, g.edges) }
    Board(
        BoardModel(
            g.level.shape, drawn, g.positions, if (g.play == Play.TRACE) g.marks.trail.lastOrNull() ?: 0 else state.picked, evidence, happy = solved, enabled = g.playing,
            look = state.progress.settings.look, style = state.progress.settings.board,
            decor = decor, sweep = g.play == Play.TRACE,
        ),
        onTap = vm::tapNode, onLink = vm::link, onMove = vm::moveNode, modifier = modifier,
    )
}

/** Gli iperarchi, ognuno con la sua lettera e quanti nodi contiene. Si lavora su quello scelto. */
@Composable
internal fun SetChips(level: Level, marks: Marks, active: Int, onPick: (Int) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Arena.sets(level, marks).forEachIndexed { i, set ->
            val on = active == i + 1
            val shape = RoundedCornerShape(12.dp)
            val label = pluralStringResource(R.plurals.cd_set, set.size, letter(i + 1), set.size)
            Row(
                Modifier
                    .weight(1f).heightIn(min = 44.dp).clip(shape).background(if (on) p.primary else p.paper)
                    .border(1.dp, if (on) p.primary else p.line, shape)
                    .testTag("set-${i + 1}")
                    .selectable(on, role = Role.RadioButton) { onPick(i + 1) }
                    .semantics(mergeDescendants = true) { contentDescription = label },
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(12.dp).background(p.set(i), CircleShape))
                Text(letter(i + 1), Modifier.clearAndSetSemantics { }, color = if (on) p.onStrong else p.ink, style = MaterialTheme.typography.titleMedium)
                Text("${set.size}", Modifier.clearAndSetSemantics { }, color = if (on) p.onStrong else p.faded(0.7f), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Sotto la tavola: messaggi e comandi, oppure la calcolatrice. La rete resta sempre in vista. */
@Composable
private fun Bottom(state: UiState, g: GameState, vm: AppViewModel, onOffer: (Offer) -> Unit) {
    if (state.calculating && g.playing) CalculatorPanel(state, g, vm)
    else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MessageRow(state, g, vm, onOffer)
        Actions(g, vm)
        state.exam?.takeIf { g.mode == Mode.EXAM && g.playing }?.let { ExamBar(it, vm) }
    }
}

@Composable
private fun MessageRow(state: UiState, g: GameState, vm: AppViewModel, onOffer: (Offer) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val sums = g.playing && Calculator.helps(g.level)
        // Con tre pulsanti, su uno schermo stretto lo spazio serve al messaggio.
        val narrow = sums && LocalConfiguration.current.screenWidthDp < 390
        if (state.progress.settings.mascot && !narrow) Ed(edMood(state, g), 54.dp)
        GraphText(
            messageText(state, g),
            Modifier.weight(1f).testTag("message").semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
        )
        if (g.playing && g.mode == Mode.EXAM) {
            if (sums) IconTile(AppIcons.Calculator, stringResource(R.string.calc_open), { vm.calculator(true) }, Modifier.testTag("calculator"))
        } else if (g.playing) {
            if (sums) IconTile(AppIcons.Calculator, stringResource(R.string.calc_open), { vm.calculator(true) }, Modifier.testTag("calculator"))
            if (Game.canProbe(g)) IconTile(AppIcons.Probe, stringResource(R.string.probe), { onOffer(Offer.PROBE) }, enabled = !g.probe, active = g.probe)
            val left = vm.hintsLeft()
            Box {
                IconTile(AppIcons.Hint, stringResource(R.string.cd_hint, left), { onOffer(Offer.HINT) }, Modifier.testTag("hint"))
                val size = with(LocalDensity.current) { 11.dp.toSp() }
                Box(
                    Modifier.align(Alignment.TopEnd).padding(3.dp).size(17.dp).background(if (left > 0) p.primary else p.faded(0.5f), CircleShape).clearAndSetSemantics { },
                    contentAlignment = Alignment.Center,
                ) { Text("$left", color = p.onStrong, fontSize = size, lineHeight = size, style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
}

private fun edMood(state: UiState, g: GameState): Mood = when {
    g.status == Status.WON -> Mood.HAPPY
    !g.playing -> Mood.SAD
    else -> when (state.message) {
        Message.Start -> Mood.HELLO
        is Message.Wrong -> Mood.SAD
        is Message.Hinting, Message.Solution -> Mood.POINT
        Message.AllGood -> Mood.HAPPY
        Message.OverBudget, Message.SameSide, Message.Probing, is Message.Refused -> Mood.THINK
        null -> Mood.IDLE
    }
}

@Composable
private fun messageText(state: UiState, g: GameState): AnnotatedString {
    val c = g.level.constraints.getOrNull(g.selected)
    val check = g.checks?.getOrNull(g.selected)
    val plain = when (val m = state.message) {
        Message.OverBudget -> stringResource(R.string.msg_over_budget, g.level.maxEdges)
        Message.SameSide -> stringResource(R.string.msg_same_side)
        is Message.Refused -> stringResource(
            when (m.why) {
                Puzzle.Refusal.NO_EDGE -> R.string.no_edge
                Puzzle.Refusal.EDGE_USED -> R.string.no_edge_used
                Puzzle.Refusal.NODE_USED -> R.string.no_node_used
                Puzzle.Refusal.NO_MOVES_LEFT -> R.string.no_moves_left
                Puzzle.Refusal.PROTECTED -> R.string.no_protected
                Puzzle.Refusal.ALREADY_LINKED -> R.string.no_already_linked
                Puzzle.Refusal.TOO_EARLY -> R.string.no_too_early
                Puzzle.Refusal.HAS_SPOKEN -> R.string.no_has_spoken
                Puzzle.Refusal.NO_EFFECT -> R.string.no_effect
                Puzzle.Refusal.TOO_FAR -> R.string.no_too_far
                Puzzle.Refusal.DISAGREE -> if (g.level.rule == Rule.REWIRE) R.string.no_other_view else R.string.no_disagree
                Puzzle.Refusal.FIXED -> R.string.no_fixed
                Puzzle.Refusal.NO_QUORUM -> R.string.no_quorum
            },
        )
        Message.AllGood -> stringResource(R.string.hint_none)
        Message.Solution -> if (c == null) stringResource(R.string.solution_note) else null
        Message.Probing -> if (c == null) stringResource(if (g.timeLimit != null) R.string.msg_probe_time else R.string.msg_probe_stars) else null
        is Message.Wrong -> if (check?.ok != false) pluralStringResource(R.plurals.msg_wrong, m.count, m.count) + " " + pluralStringResource(R.plurals.msg_attempts, m.left, m.left) else null
        is Message.Hinting -> when (val h = m.hint) {
            is Hint.Focus -> stringResource(R.string.hint_focus)
            is Hint.Tip -> stringResource(g.level.constraints[h.index].metric.texts.tip)
            is Hint.Move -> {
                val d = g.level.shape.directed
                val id = if (h.add) (if (d) R.string.hint_add_directed else R.string.hint_add) else (if (d) R.string.hint_remove_directed else R.string.hint_remove)
                return fill(stringResource(id), h.edge.u, h.edge.v)
            }
            is Hint.Next -> return fill(stringResource(if (h.node == null) R.string.hint_back else R.string.hint_next), h.node ?: g.marks.trail.last())
            is Hint.Remove -> return fill(stringResource(if (h.node in g.marks.nodes) R.string.hint_restore_node else R.string.hint_remove_node), h.node)
            is Hint.Cut -> return fill(stringResource(if (h.edge in g.marks.edges) R.string.hint_restore_edge else R.string.hint_cut), h.edge.u, h.edge.v)
            is Hint.Guess -> return fill(stringResource(R.string.hint_guess), h.edge.u, h.edge.v)
            is Hint.Paint -> return fill(stringResource(R.string.hint_paint), h.node, h.group)
            is Hint.Pick -> return fill(stringResource(if (h.add) R.string.hint_pick else R.string.hint_unpick), h.node)
            is Hint.PickEdge -> return fill(stringResource(if (g.level.has(ConstraintType.STRONG_CLOSURE)) (if (h.add) R.string.hint_strong else R.string.hint_weak) else if (h.add) R.string.hint_edge else R.string.hint_edge_off), h.edge.u, h.edge.v)
            is Hint.Member -> return fill(stringResource(if (h.add) R.string.hint_member else R.string.hint_leave), h.node, h.set)
            is Hint.Cell -> {
                val type = g.level.constraints.first().type
                val text = if (type == ConstraintType.WRITE_LINE) R.string.hint_cell_letters else if (type == ConstraintType.WRITE_INCIDENCE) R.string.hint_cell_mixed else R.string.hint_cell
                return fill(stringResource(text), h.row + 1, h.col + 1, v = "${h.value}")
            }
            is Hint.Swap -> return fill(stringResource(R.string.hint_swap), h.a, h.b)
            is Hint.Answer -> return fill(stringResource(R.string.hint_answer), v = answerText(g.level.constraints[h.index], h.value))
            is Hint.Step -> {
                val e = h.move ?: return AnnotatedString(stringResource(R.string.hint_dead_end))
                return fill(
                    stringResource(
                        when (g.level.rule) {
                            Rule.CUT -> R.string.hint_cut
                            Rule.SPEAK -> R.string.hint_speak
                            Rule.FOLLOW -> R.string.hint_follow
                            Rule.RELABEL -> R.string.hint_relabel
                            Rule.JOIN -> R.string.hint_join
                            Rule.PERSUADE -> R.string.hint_persuade
                            Rule.MEET -> R.string.hint_meet
                            Rule.QUORUM -> R.string.hint_quorum
                            Rule.FEED -> R.string.hint_feed
                            Rule.REWIRE -> if (Edge(minOf(e.u, e.v), maxOf(e.u, e.v)) in Arena.drawn(g.level, g.marks)) R.string.hint_speak else R.string.hint_rewire
                            Rule.PUSH -> R.string.hint_push
                            else -> R.string.hint_contact
                        },
                    ),
                    e.u, e.v,
                )
            }
        }
        Message.Start -> if (c == null || g.play != Play.BUILD) stringResource(
            when {
                g.level.has(ConstraintType.GREEDY_ROUTE) -> R.string.msg_start_greedy
                g.level.setting.layers.isNotEmpty() -> if (g.play == Play.TRACE) R.string.msg_start_layers else R.string.msg_start_mutual
                g.level.has(ConstraintType.DEGREE_SEQUENCE) -> R.string.msg_start_stubs
                g.play == Play.TRACE -> if (g.level.setting.times.isEmpty()) R.string.msg_start_trace else R.string.msg_start_timed
                g.play == Play.READ -> R.string.msg_start_read
                g.play == Play.MATRIX -> if (Arena.reorders(g.level)) R.string.msg_start_blocks else R.string.msg_start_cells
                g.level.hasMatrix -> R.string.msg_start_matrix
                g.level.constraints.any { it.type == ConstraintType.SPECTRAL_CUT } -> R.string.msg_start_spectral
                g.level.constraints.any { it.type == ConstraintType.LABELS_FINAL || it.type == ConstraintType.LABELS_TOGETHER } -> R.string.msg_start_labels
                g.level.has(ConstraintType.PROPER) -> R.string.msg_start_colours
                g.level.has(ConstraintType.FACTIONS) -> R.string.msg_start_factions
                g.level.has(ConstraintType.COMPLEX) -> R.string.msg_start_faces
                g.play == Play.COLOUR -> if (g.level.setting.before.isEmpty()) R.string.msg_start_colour else R.string.msg_start_before
                g.play == Play.HYPER -> if (g.level.given.isEmpty()) R.string.msg_start_hyper else R.string.msg_start_cliques
                g.play == Play.SELECT -> when {
                    g.level.has(ConstraintType.STRONG_CLOSURE) -> R.string.msg_start_strong
                    g.level.has(ConstraintType.PAIRING) -> R.string.msg_start_pairs
                    g.level.has(ConstraintType.MIN_CUT) -> R.string.msg_start_min_cut
                    g.level.has(ConstraintType.EGO_NET) -> R.string.msg_start_ego
                    g.level.has(ConstraintType.LAYERS_CONNECTED) -> R.string.msg_start_split
                    g.level.cutsEdges -> R.string.msg_start_signs
                    g.level.has(ConstraintType.CORE_NODES) -> R.string.msg_start_core
                    g.level.has(ConstraintType.FALLEN) -> R.string.msg_start_fallen
                    g.level.has(ConstraintType.FALL_MAX) -> R.string.msg_start_reinforce
                    g.level.has(ConstraintType.FALL_MIN) -> R.string.msg_start_hit
                    g.level.has(ConstraintType.FIND_FORWARD) || g.level.has(ConstraintType.FIND_BACK) -> R.string.msg_start_find
                    g.level.has(ConstraintType.HERD) -> R.string.msg_start_herd
                    g.level.has(ConstraintType.HERD_SEEDS) -> R.string.msg_start_sway
                    g.level.constraints.any { it.type == ConstraintType.WINDOW_DEGREE } -> R.string.msg_start_window
                    g.level.constraints.any { it.type == ConstraintType.INFECTED_SIR || it.type == ConstraintType.INFECTED_SIS } -> R.string.msg_start_sick
                    g.level.constraints.any { it.type.isThreshold && it.type.isPrediction } -> R.string.msg_start_adopters
                    g.level.setting.times.isNotEmpty() -> R.string.msg_start_reach
                    g.level.constraints.any { it.type == ConstraintType.CONTAIN } -> R.string.msg_start_vaccine
                    g.level.setting.sources.isNotEmpty() -> R.string.msg_start_resist
                    else -> R.string.msg_start_seeds
                }
                g.play == Play.ORDER -> when (g.level.rule) {
                    Rule.CUT -> R.string.msg_start_gn
                    Rule.SPEAK -> R.string.msg_start_speak
                    Rule.FOLLOW -> R.string.msg_start_follow
                    Rule.RELABEL -> R.string.msg_start_relabel
                    Rule.JOIN -> R.string.msg_start_join
                    Rule.PERSUADE -> R.string.msg_start_persuade
                    Rule.MEET -> R.string.msg_start_meet
                    Rule.QUORUM -> R.string.msg_start_quorum
                    Rule.FEED -> R.string.msg_start_feed
                    Rule.REWIRE -> R.string.msg_start_rewire
                    Rule.PUSH -> R.string.msg_start_push
                    else -> R.string.msg_start_contacts
                }
                g.play == Play.BUILD && g.level.given.isNotEmpty() -> R.string.msg_start_ring
                g.play == Play.ATTACK -> if (g.level.cutsEdges) R.string.msg_start_cut else R.string.msg_start_attack
                g.play == Play.PREDICT -> R.string.msg_start_predict
                g.level.shape.typeB.isNotEmpty() -> R.string.msg_start_types
                g.level.shape.directed -> R.string.msg_start_directed
                g.level.shape.sideA.isNotEmpty() -> R.string.msg_start_bipartite
                else -> R.string.msg_start
            },
        ) else null
        null -> null
    }
    if (plain != null) return AnnotatedString(plain)
    if (state.picked != 0 && g.playing) return fill(
        stringResource(
            when {
                g.play == Play.PREDICT -> R.string.msg_picked_pair
                g.play == Play.ATTACK || g.play == Play.SELECT -> R.string.msg_picked_cut
                g.level.rule == Rule.SPEAK -> R.string.msg_picked_speak
                g.level.rule == Rule.REWIRE -> R.string.msg_picked_rewire
                g.level.rule == Rule.JOIN -> R.string.msg_picked_join
                g.play == Play.MATRIX -> R.string.msg_picked_swap
                g.play == Play.ORDER -> R.string.msg_picked_cut
                g.level.shape.directed -> R.string.msg_picked_directed
                else -> R.string.msg_picked
            },
        ),
        state.picked,
    )
    if (c == null && g.play == Play.ORDER && g.playing && g.started) return AnnotatedString(stringResource(R.string.msg_order_back))
    if (c == null) return AnnotatedString(if (g.play == Play.TRACE && g.playing && g.started) stringResource(R.string.msg_trace_back) else "")
    // Il vincolo scelto per esteso, con il valore attuale se è noto.
    val live = check ?: if (g.probe) g.evaluate()[g.selected] else null
    val now = live?.let { stringResource(R.string.now, readingText(c, it.reading)) }
    val sentence = constraintText(c)
    return buildAnnotatedString {
        append(sentence)
        if (now != null) append(if (sentence.endsWith("?")) " $now" else ". $now")
    }
}

@Composable
private fun Actions(g: GameState, vm: AppViewModel) = Row(
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    if (!g.playing) {
        if (g.mode == Mode.EXAM) {
            ActionButton(stringResource(R.string.show_solution), vm::reveal, Modifier.weight(1f))
            ActionButton(stringResource(R.string.exam_back), vm::leaveGame, Modifier.weight(1f).testTag("exam-back"), strong = true)
        } else ActionButton(stringResource(R.string.go_on), { vm.showResult(true) }, Modifier.weight(1f), strong = true)
        return@Row
    }
    IconTile(AppIcons.Undo, stringResource(R.string.undo), vm::undo, enabled = g.canUndo)
    IconTile(AppIcons.Redo, stringResource(R.string.redo), vm::redo, enabled = g.canRedo)
    IconTile(AppIcons.Clear, stringResource(R.string.clear), vm::clear, enabled = g.started)
    IconTile(AppIcons.Arrange, stringResource(R.string.arrange), vm::arrange)
    if (g.mode != Mode.EXAM) ActionButton(stringResource(R.string.verify), vm::verify, Modifier.weight(1f).testTag("verify"), strong = true, enabled = g.ready)
}

@Composable
private fun OfferDialog(offer: Offer, g: GameState, left: Int, onDismiss: () -> Unit, onUse: () -> Unit) {
    val p = LocalPalette.current
    val text = if (offer == Offer.PROBE) when {
        g.mode == Mode.REVIEW -> R.string.probe_offer_free
        g.timeLimit != null -> R.string.probe_offer_time
        else -> R.string.probe_offer_stars
    } else when {
        left == 0 -> R.string.hints_over
        g.hintsUsed == 0 -> R.string.hint_offer_1
        g.hintsUsed == 1 -> R.string.hint_offer_2
        g.mode == Mode.REVIEW -> R.string.hint_offer_3_free
        g.timeLimit != null -> R.string.hint_offer_3_time
        g.assisted -> R.string.hint_offer_3_paid
        else -> R.string.hint_offer_3_stars
    }
    AppDialog(
        onDismiss, title = stringResource(if (offer == Offer.PROBE) R.string.probe_title else R.string.hint_title),
        text = {
            val hint = offer == Offer.HINT
            val where = if (g.mode == Mode.CAMPAIGN) stringResource(worldName(Content.worldOf(g.level.id))) else stringResource(R.string.hints_games)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (hint && left == 0) stringResource(text, Progress.HINTS_A_DAY, where) else stringResource(text), style = MaterialTheme.typography.bodyLarge)
                if (hint && left > 0) Text(stringResource(R.string.hints_left, left, Progress.HINTS_A_DAY, where), Modifier.testTag("hints-left"), color = p.primary, style = MaterialTheme.typography.labelLarge)
            }
        },
        confirm = {
            if (offer == Offer.HINT && left == 0) TextButton(onDismiss) { Text(stringResource(R.string.tut_close), color = p.accent, style = MaterialTheme.typography.labelLarge) }
            else TextButton(onUse) { Text(stringResource(R.string.use_it), color = p.accent, style = MaterialTheme.typography.labelLarge) }
        },
        dismiss = { if (offer == Offer.PROBE || left > 0) TextButton(onDismiss) { Text(stringResource(R.string.not_now), color = p.ink, style = MaterialTheme.typography.labelLarge) } },
    )
}
