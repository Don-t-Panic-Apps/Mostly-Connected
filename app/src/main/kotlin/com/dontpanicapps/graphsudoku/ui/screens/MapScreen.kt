package com.dontpanicapps.graphsudoku.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dontpanicapps.graphsudoku.R
import com.dontpanicapps.graphsudoku.content.Content
import com.dontpanicapps.graphsudoku.engine.Edge
import com.dontpanicapps.graphsudoku.engine.Shape
import com.dontpanicapps.graphsudoku.game.Point
import com.dontpanicapps.graphsudoku.game.Progress
import com.dontpanicapps.graphsudoku.ui.AppIcons
import com.dontpanicapps.graphsudoku.ui.AppViewModel
import com.dontpanicapps.graphsudoku.ui.ActionButton
import com.dontpanicapps.graphsudoku.ui.IconTile
import com.dontpanicapps.graphsudoku.ui.StarRow
import com.dontpanicapps.graphsudoku.ui.UiState
import com.dontpanicapps.graphsudoku.ui.board.Board
import com.dontpanicapps.graphsudoku.ui.board.BoardModel
import com.dontpanicapps.graphsudoku.ui.theme.LocalPalette

@StringRes
fun worldName(world: Int) = listOf(R.string.world_1, R.string.world_2, R.string.world_3, R.string.world_4, R.string.world_5, R.string.world_6)[world - 1]

@StringRes
private fun worldAbout(world: Int) = listOf(
    R.string.world_1_about, R.string.world_2_about, R.string.world_3_about, R.string.world_4_about, R.string.world_5_about, R.string.world_6_about,
)[world - 1]

private val HeroShape = Shape(6)
private val HeroEdges = listOf(Edge(1, 2), Edge(2, 3), Edge(3, 4), Edge(4, 5), Edge(1, 5), Edge(2, 5), Edge(5, 6))
private val HeroPoints = listOf(Point(0.12f, 0.2f), Point(0.45f, 0f), Point(0.85f, 0.15f), Point(1f, 0.8f), Point(0.5f, 0.85f), Point(0f, 1f))

/** La campagna è un unico grafo che si collega mentre avanzi. */
@Composable
fun MapScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = state.progress
    val current = p.current
    // Si apre sul mondo in corso.
    val list = rememberLazyListState(initialFirstVisibleItemIndex = current?.let { Content.worldOf(it) }?.takeIf { it > 1 } ?: 0)
    LazyColumn(Modifier.fillMaxSize().background(LocalPalette.current.ground).testTag("map"), state = list) {
        item { Hero(state, vm, padding.calculateTopPadding()) }
        items(Content.worlds, key = { it.id }) { w ->
            WorldPanel(w.id, p, current, vm, if (w.id == 6) padding.calculateBottomPadding() else 0.dp)
        }
    }
}

@Composable
private fun Hero(state: UiState, vm: AppViewModel, top: Dp) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().background(p.ground).padding(top = top), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 640.dp).padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.app_name), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.displaySmall)
                IconTile(AppIcons.Gear, stringResource(R.string.settings), vm::openSettings)
            }
            Board(
                BoardModel(HeroShape, HeroEdges, HeroPoints, enabled = false, look = state.progress.settings.look, happy = state.progress.current == null),
                {}, { _, _ -> }, { _, _ -> }, Modifier.fillMaxWidth().height(150.dp).clearAndSetSemantics { },
            )
            Text(stringResource(R.string.map_tagline), color = p.ink, style = MaterialTheme.typography.bodyLarge)
            val current = state.progress.current
            val label = when {
                current == null -> stringResource(R.string.map_done)
                state.progress.stars.isEmpty() -> stringResource(R.string.map_start)
                else -> stringResource(R.string.map_continue, stringResource(worldName(Content.worldOf(current))), current.substringAfter('-').toInt())
            }
            ActionButton(label, vm::playCurrent, Modifier.fillMaxWidth().testTag("continue"), strong = true)
        }
    }
}

@Composable
private fun WorldPanel(world: Int, progress: Progress, current: String?, vm: AppViewModel, bottom: Dp) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().padding(bottom = bottom), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 640.dp).padding(horizontal = 12.dp, vertical = 6.dp).background(p.paper, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(worldName(world)), color = p.ink, style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(worldAbout(world)), color = p.ink, style = MaterialTheme.typography.bodyLarge)
            if (progress.isWorldOpen(world)) Text(stringResource(R.string.world_stars, progress.worldStars(world)), color = p.ink, style = MaterialTheme.typography.labelLarge)
            else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(AppIcons.Lock, null, Modifier.size(18.dp), tint = p.ink)
                Text(stringResource(R.string.world_locked, Content.TO_UNLOCK_NEXT, stringResource(worldName(world - 1))), color = p.ink, style = MaterialTheme.typography.labelLarge)
            }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 14.dp).height(184.dp)) {
                val node = 54.dp
                val step = (maxWidth - node) / 4
                // Due righe a serpentina, leggermente ondulate.
                fun x(i: Int) = step * (if (i < 5) i else 9 - i)
                fun y(i: Int) = (if (i < 5) 0.dp else 104.dp) + (if ((if (i < 5) i else 9 - i) % 2 == 1) 22.dp else 0.dp)
                val levels = Content.worlds[world - 1].levels
                Canvas(Modifier.fillMaxWidth().height(184.dp).clearAndSetSemantics { }) {
                    fun at(i: Int) = Offset((x(i) + node / 2).toPx(), (y(i) + node / 2).toPx())
                    for (i in 0 until 9) {
                        val solved = progress.solved(levels[i].id)
                        drawLine(
                            if (solved) p.primary else p.faded(0.35f), at(i), at(i + 1), (if (solved) 4.dp else 2.5.dp).toPx(), StrokeCap.Round,
                            pathEffect = if (solved) null else PathEffect.dashPathEffect(floatArrayOf(2f, 10.dp.toPx())),
                        )
                    }
                }
                levels.forEachIndexed { i, l -> LevelNode(l.id, i + 1, progress, l.id == current, vm, Modifier.offset(x(i), y(i)).size(node)) }
            }
        }
    }
}

@Composable
private fun LevelNode(id: String, number: Int, progress: Progress, current: Boolean, vm: AppViewModel, modifier: Modifier) {
    val p = LocalPalette.current
    val open = progress.isOpen(id)
    val stars = progress.stars[id] ?: 0
    val status = when {
        stars > 0 -> pluralStringResource(R.plurals.stars, stars, stars)
        open -> stringResource(R.string.cd_level_open)
        else -> stringResource(R.string.cd_level_locked)
    }
    val label = stringResource(R.string.cd_level, stringResource(worldName(Content.worldOf(id))), number, status)
    Column(
        modifier
            .clip(CircleShape)
            .background(if (stars > 0) p.primary else p.paper)
            .border(if (current) 4.dp else 1.5.dp, if (open) p.primary else p.faded(0.4f), CircleShape)
            .testTag("level-$id")
            .clickable(enabled = open, role = Role.Button) { vm.play(id) }
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text("$number", Modifier.clearAndSetSemantics { }, color = if (stars > 0) p.onStrong else if (open) p.primary else p.faded(0.7f), style = MaterialTheme.typography.titleLarge)
        if (stars > 0) StarRow(stars, 10.dp, tint = p.onStrong)
    }
}
