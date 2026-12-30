package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.Rule
import com.dontpanicapps.mostlyconnected.engine.Arena
import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.ui.constraintText
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Puzzle
import com.dontpanicapps.mostlyconnected.game.Decor
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.CardOrigin
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.Ed
import com.dontpanicapps.mostlyconnected.ui.GraphText
import com.dontpanicapps.mostlyconnected.ui.Mood
import com.dontpanicapps.mostlyconnected.ui.MetricIcon
import com.dontpanicapps.mostlyconnected.ui.Sheet
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.board.Board
import com.dontpanicapps.mostlyconnected.ui.board.BoardModel
import com.dontpanicapps.mostlyconnected.ui.fill
import com.dontpanicapps.mostlyconnected.ui.readingText
import com.dontpanicapps.mostlyconnected.ui.texts
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette

/** Scheda interattiva di una metrica: poche frasi, un grafo da toccare, il valore che cambia. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardScreen(state: UiState, vm: AppViewModel) {
    val card = state.card ?: return
    val t = Content.tutorials.getValue(card.metric)
    val text = card.metric.texts
    Box(Modifier.fillMaxSize()) {
        val p = LocalPalette.current
        val game = card.game
        val decor = remember(card.metric, game, card.edges) { game?.let { Decor.of(it.level, it.marks, it.active) } ?: Decor(labels = Decor.stubs(t.goal, t.shape.n, card.edges)) }
        val drawn = if (game?.level?.rule == Rule.REWIRE) Arena.drawn(game.level, game.marks) else card.edges
        val (check, evidence) = remember(card.metric, card.edges, game?.marks) {
            if (game != null) {
                val i = game.level.constraints.indexOf(t.goal)
                // Il valore è quello del vincolo spiegato, ma la scheda è finita solo se tornano tutti.
                return@remember Puzzle.check(game.level, game.marks)[i].copy(ok = Puzzle.isSolved(game.level, game.marks)) to Puzzle.evidence(game.level, game.marks, i, explain = true)
            }
            val g = Graph(t.shape, card.edges)
            Checker.check(g, t.goal) to Checker.evidence(g, t.goal)
        }
        BoxWithConstraints(Modifier.fillMaxSize().background(p.ground).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            val big = LocalDensity.current.fontScale > 1.3f || maxHeight < 560.dp
            val boardHeight = maxHeight * 0.5f
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxSize().then(if (big) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Sheet {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricIcon(card.metric, 44.dp)
                        Column(Modifier.weight(1f)) {
                            if (card.origin == CardOrigin.LEVEL_START) Text(stringResource(R.string.tut_new), color = p.primary, style = MaterialTheme.typography.labelMedium)
                            Text(stringResource(text.title), color = p.ink, style = MaterialTheme.typography.headlineMedium)
                        }
                        if (state.progress.settings.mascot) Ed(if (check.ok) Mood.HAPPY else Mood.POINT, 64.dp)
                    }
                    GraphText(fill(stringResource(text.text)), style = MaterialTheme.typography.bodyLarge)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(Modifier.weight(1f).padding(horizontal = 6.dp), itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    GraphText(fill(stringResource(text.live)), style = MaterialTheme.typography.labelLarge)
                    Text(
                        readingText(t.goal, check.reading),
                        Modifier.testTag("live").semantics { liveRegion = LiveRegionMode.Polite },
                        color = if (check.ok) p.ok else p.ink,
                        style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.End,
                    )
                }
                if (game != null) IconTile(AppIcons.Undo, stringResource(R.string.undo), vm::cardUndo, enabled = game.canUndo)
                }
                if (game?.play == Play.HYPER) SetChips(game.level, game.marks, game.active, vm::cardSet)
                val matrix = game?.level?.hasMatrix == true
                if (game?.play == Play.READ) game.level.constraints.getOrNull(game.selected)?.let { GraphText(constraintText(it), Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium, align = TextAlign.Center) }
                if (game?.play != Play.READ) Board(
                    BoardModel(
                        t.shape, drawn, card.positions, if (game?.play == Play.TRACE) game.marks.trail.lastOrNull() ?: 0 else card.picked, evidence, happy = check.ok,
                        decor = decor, sweep = game?.play == Play.TRACE,
                        look = state.progress.settings.look, style = state.progress.settings.board,
                    ),
                    onTap = vm::cardTap, onLink = vm::cardLink, onMove = vm::cardMove,
                    modifier = (if (big) Modifier.height(boardHeight) else Modifier.weight(1f)).fillMaxWidth(),
                )
                if (matrix && game != null) LevelMatrix(
                    game.level, game.marks, card.picked, showWrong = false, (if (big) Modifier.height(boardHeight) else Modifier.weight(1.1f)).fillMaxWidth(),
                    onCell = if (Arena.reorders(game.level)) null else vm::cardCell, onHead = if (Arena.reorders(game.level)) vm::cardHead else null,
                )
                if (game?.play == Play.READ) game.level.constraints.getOrNull(game.selected)?.let { AnswerButtons(it, t.shape.n, game.marks.answers[game.selected], true, vm::cardAnswer) }
                if (check.ok) Text(stringResource(R.string.tut_done), Modifier.fillMaxWidth(), color = p.ok, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                else GraphText(fill(stringResource(R.string.tut_try, stringResource(text.goal))), Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelLarge, align = TextAlign.Center)
                ActionButton(
                    stringResource(
                        when {
                            card.origin == CardOrigin.LEVEL_HELP -> R.string.tut_back
                            card.origin == CardOrigin.NOTEBOOK -> R.string.tut_close
                            !check.ok -> R.string.tut_skip
                            card.queue.isNotEmpty() -> R.string.tut_next
                            else -> R.string.tut_play
                        },
                    ),
                    vm::closeCard, Modifier.fillMaxWidth().testTag("card-close"), strong = check.ok || card.origin != CardOrigin.LEVEL_START,
                )
            }
        }
    }
}
