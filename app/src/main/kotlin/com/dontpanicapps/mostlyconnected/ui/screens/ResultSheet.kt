package com.dontpanicapps.mostlyconnected.ui.screens

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.game.Achievement
import com.dontpanicapps.mostlyconnected.game.Game
import com.dontpanicapps.mostlyconnected.game.GameState
import com.dontpanicapps.mostlyconnected.game.Insight
import com.dontpanicapps.mostlyconnected.game.Mode
import com.dontpanicapps.mostlyconnected.game.Outcome
import com.dontpanicapps.mostlyconnected.game.Status
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.Ed
import com.dontpanicapps.mostlyconnected.ui.GraphText
import com.dontpanicapps.mostlyconnected.ui.Mood
import com.dontpanicapps.mostlyconnected.ui.StarIcon
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.NewsLines
import com.dontpanicapps.mostlyconnected.ui.clock
import com.dontpanicapps.mostlyconnected.ui.decimal
import com.dontpanicapps.mostlyconnected.ui.fill
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.ui.theme.LocalReducedMotion

@Composable
fun ResultSheet(state: UiState, g: GameState, outcome: Outcome, vm: AppViewModel) {
    val p = LocalPalette.current
    val won = g.status == Status.WON
    val noTimer = state.progress.settings.noTimer
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.widthIn(max = 560.dp)) {
            // Ed si affaccia dal bordo del foglio.
            if (state.progress.settings.mascot) Ed(if (won) Mood.HAPPY else Mood.SAD, 120.dp, Modifier.align(Alignment.End).offset(x = (-14).dp, y = 14.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(p.paper, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .padding(20.dp)
                    .testTag("result"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Il riepilogo scorre; i pulsanti restano sempre in vista.
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    title(g, outcome), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = p.ink, style = MaterialTheme.typography.headlineMedium,
                )
                when {
                    g.mode == Mode.CAMPAIGN && won -> Stars(g, outcome, noTimer)
                    g.mode == Mode.SERIES && won -> {
                        Line(stringResource(R.string.series_worth, g.worth, outcome.seriesPoints))
                        Line(stringResource(if (outcome.record) R.string.series_record else R.string.time_taken, clock(g.elapsed)))
                    }
                    g.mode == Mode.SERIES -> Line(stringResource(R.string.series_over, outcome.seriesPoints, state.progress.seriesScore))
                    won -> Line(stringResource(R.string.time_taken, clock(g.elapsed)))
                }
                if (!won) g.checks?.let { c ->
                    val ok = c.count { it.ok }
                    Line(stringResource(if (2 * ok > c.size) R.string.lost_close else R.string.lost_count, ok, c.size))
                }
                if (outcome.points > 0) Text(
                    pluralStringResource(R.plurals.points_gained, outcome.points, outcome.points) + outcome.levelUp?.let { ". " + stringResource(R.string.level_up, it) }.orEmpty(),
                    Modifier.testTag("points"), color = p.primary, style = MaterialTheme.typography.titleMedium,
                )
                outcome.insight?.let { InsightNote(it) }
                for (a in outcome.unlocked) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StarIcon(true, 24.dp)
                    Text(stringResource(R.string.unlocked, stringResource(a.title)), color = p.ink, style = MaterialTheme.typography.titleMedium)
                }
                NewsLines(outcome.news)
                }
                Buttons(g, outcome, won, state, vm)
            }
        }
    }
}

@Composable
private fun title(g: GameState, o: Outcome) = when {
    g.status == Status.OUT_OF_TIME -> stringResource(R.string.lost_time)
    g.status == Status.OUT_OF_ATTEMPTS -> stringResource(R.string.lost_attempts)
    g.mode == Mode.SERIES -> stringResource(R.string.series_result, o.seriesRun)
    g.mode == Mode.CAMPAIGN && o.stars == 3 -> stringResource(R.string.win_3)
    else -> stringResource(R.string.win)
}

@Composable
private fun Line(text: String) = Text(text, color = LocalPalette.current.ink, style = MaterialTheme.typography.bodyLarge)

@Composable
private fun Stars(g: GameState, o: Outcome, noTimer: Boolean) {
    val p = LocalPalette.current
    val criteria = Game.starCriteria(g, noTimer)
    val labels = listOf(
        stringResource(R.string.star_solved), stringResource(R.string.star_first),
        if (noTimer) stringResource(R.string.star_unaided)
        else stringResource(R.string.star_time, clock(g.timeGoal.toDouble()), clock(g.elapsed)),
    )
    val still = LocalReducedMotion.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        criteria.forEachIndexed { i, on ->
            val scale = remember { Animatable(if (still || !on) 1f else 0.2f) }
            LaunchedEffect(Unit) {
                if (scale.value < 1f) {
                    kotlinx.coroutines.delay(150L * i)
                    scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.scale(scale.value)) { StarIcon(on, 30.dp) }
                Text(labels[i], color = if (on) p.ink else p.faded(0.7f), style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (criteria.all { it } && o.stars < 3) Text(stringResource(R.string.star_capped), color = p.ink, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun InsightNote(i: Insight) {
    val p = LocalPalette.current
    val text: AnnotatedString = when (i) {
        is Insight.CloseWithFewEdges -> fill(stringResource(R.string.insight_close), i.node, v = "${i.degree}")
        is Insight.BridgeNodeWithFewEdges -> fill(stringResource(R.string.insight_between), i.node, v = "${i.degree}")
        is Insight.LongAndShort -> fill(stringResource(R.string.insight_long_short), i.a, i.b, "${i.long}", "${i.short}")
        is Insight.CutWithoutBridges -> fill(stringResource(R.string.insight_cut), i.node)
        is Insight.OneWay -> fill(stringResource(R.string.insight_one_way), i.a, i.b)
        is Insight.BusySquare -> fill(stringResource(R.string.insight_square), i.node, v = "${i.pairs}")
        is Insight.Tree -> fill(stringResource(R.string.insight_tree), v = "${i.nodes}")
        is Insight.SpareBudget -> fill(stringResource(R.string.insight_spare), v = "${i.edges}")
        is Insight.EulerEnds -> fill(stringResource(if (i.odd == 0) R.string.insight_euler_0 else R.string.insight_euler_2))
        Insight.NoHamiltonCycle -> fill(stringResource(R.string.insight_no_ham))
        is Insight.TargetedAttack -> fill(stringResource(R.string.insight_attack), v = "${i.left}", r = decimal(Math.round(i.random * 10) / 10.0))
        is Insight.ManyForecasts -> fill(stringResource(R.string.insight_forecasts), v = "${i.pairs}")
        is Insight.EdgesSafeNodesNot -> fill(stringResource(R.string.insight_nodes_weak), i.node)
        is Insight.Handshake -> fill(stringResource(R.string.insight_handshake), v = "${i.edges}", r = "${2 * i.edges}")
    }
    Row(
        Modifier.fillMaxWidth().background(p.ground, RoundedCornerShape(16.dp)).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(AppIcons.Hint, null, Modifier.size(24.dp), tint = p.ink)
        GraphText(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Buttons(g: GameState, o: Outcome, won: Boolean, state: UiState, vm: AppViewModel) {
    val context = LocalContext.current
    val date = "%02d/%02d".format(g.tag % 100, g.tag / 100 % 100)
    val share = stringResource(R.string.share_text, date, clock(g.elapsed), Game.ATTEMPTS - g.attemptsLeft + 1, stringResource(state.progress.band(g.tag).title))
    val primary: Pair<String, () -> Unit> = when {
        !won -> stringResource(R.string.retry) to vm::retry
        g.mode == Mode.PACK && state.progress.pack(g.pack)?.levels?.indices?.contains(g.tag + 1) == true -> stringResource(R.string.next_level) to { vm.playPack(g.pack, g.tag + 1) }
        g.mode == Mode.CAMPAIGN && Content.next(g.level.id)?.let { state.progress.isOpen(it.id) } == true -> stringResource(R.string.next_level) to { vm.onward(next = true) }
        g.mode == Mode.SERIES -> stringResource(R.string.next_level) to vm::playSeries
        g.mode == Mode.DAILY -> stringResource(R.string.share) to {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, share)
            context.startActivity(Intent.createChooser(send, null))
        }
        else -> stringResource(R.string.done) to { vm.onward(next = false) }
    }
    ActionButton(primary.first, primary.second, Modifier.fillMaxWidth().testTag("primary"), strong = true, enabled = !state.busy)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (won) ActionButton(stringResource(R.string.look_graph), { vm.showResult(false) }, Modifier.weight(1f))
        else ActionButton(stringResource(R.string.show_solution), vm::reveal, Modifier.weight(1f))
        if (won && g.mode == Mode.CAMPAIGN && o.stars < 3) ActionButton(stringResource(R.string.replay), vm::retry, Modifier.weight(1f))
        else ActionButton(stringResource(if (g.mode == Mode.CAMPAIGN) R.string.to_map else if (g.mode == Mode.PACK) R.string.to_pack else if (g.mode == Mode.TRIAL) R.string.back else R.string.to_home), { vm.onward(next = false) }, Modifier.weight(1f))
    }
}

val Achievement.title: Int
    get() = when (this) {
        Achievement.FIRST_WIN -> R.string.ach_first_win
        Achievement.UNDER_BUDGET -> R.string.ach_under_budget
        Achievement.TREE -> R.string.ach_tree
        Achievement.LAST_CHANCE -> R.string.ach_last_chance
        Achievement.ONE_STROKE -> R.string.ach_one_stroke
        Achievement.WEAK_SPOT -> R.string.ach_weak_spot
        Achievement.ORACLE -> R.string.ach_oracle
        Achievement.SOCIOLOGIST -> R.string.ach_sociologist
        Achievement.GOOD_TIMING -> R.string.ach_good_timing
        Achievement.ANALYST -> R.string.ach_analyst
        Achievement.EPIDEMIOLOGIST -> R.string.ach_epidemiologist
        Achievement.PEACEMAKER -> R.string.ach_peacemaker
        Achievement.ARCHITECT -> R.string.ach_architect
        Achievement.TEN_WORLDS -> R.string.ach_ten_worlds
        Achievement.STARS_300 -> R.string.ach_stars_300
        Achievement.SCHOLAR -> R.string.ach_scholar
        Achievement.VERSATILE -> R.string.ach_versatile
        Achievement.EXPLORER -> R.string.ach_explorer
        Achievement.BOSS -> R.string.ach_boss
        Achievement.PERFECT_WORLD -> R.string.ach_perfect_world
        Achievement.HALFWAY -> R.string.ach_halfway
        Achievement.JOURNEY -> R.string.ach_journey
        Achievement.DAILY -> R.string.ach_daily
        Achievement.DAILY_7 -> R.string.ach_daily_7
        Achievement.SERIES_5 -> R.string.ach_series_5
        Achievement.SERIES_10 -> R.string.ach_series_10
        Achievement.SOLID_10 -> R.string.ach_solid_10
        Achievement.COMEBACK -> R.string.ach_comeback
        Achievement.ALL_CARDS -> R.string.ach_all_cards
        Achievement.AUTHOR -> R.string.ach_author
        Achievement.STEP_BY_STEP -> R.string.ach_step_by_step
        Achievement.HONOURS -> R.string.ach_honours
        Achievement.DIPLOMAT -> R.string.ach_diplomat
        Achievement.ENGINEER -> R.string.ach_engineer
        Achievement.NATURALIST -> R.string.ach_naturalist
        Achievement.CARTOGRAPHER -> R.string.ach_cartographer
        Achievement.TOPOLOGIST -> R.string.ach_topologist
        Achievement.STUDIOUS -> R.string.ach_studious
        Achievement.LONG_MEMORY -> R.string.ach_long_memory
    }

val Achievement.about: Int
    get() = when (this) {
        Achievement.FIRST_WIN -> R.string.ach_first_win_d
        Achievement.UNDER_BUDGET -> R.string.ach_under_budget_d
        Achievement.TREE -> R.string.ach_tree_d
        Achievement.LAST_CHANCE -> R.string.ach_last_chance_d
        Achievement.ONE_STROKE -> R.string.ach_one_stroke_d
        Achievement.WEAK_SPOT -> R.string.ach_weak_spot_d
        Achievement.ORACLE -> R.string.ach_oracle_d
        Achievement.SOCIOLOGIST -> R.string.ach_sociologist_d
        Achievement.GOOD_TIMING -> R.string.ach_good_timing_d
        Achievement.ANALYST -> R.string.ach_analyst_d
        Achievement.EPIDEMIOLOGIST -> R.string.ach_epidemiologist_d
        Achievement.PEACEMAKER -> R.string.ach_peacemaker_d
        Achievement.ARCHITECT -> R.string.ach_architect_d
        Achievement.TEN_WORLDS -> R.string.ach_ten_worlds_d
        Achievement.STARS_300 -> R.string.ach_stars_300_d
        Achievement.SCHOLAR -> R.string.ach_scholar_d
        Achievement.VERSATILE -> R.string.ach_versatile_d
        Achievement.EXPLORER -> R.string.ach_explorer_d
        Achievement.BOSS -> R.string.ach_boss_d
        Achievement.PERFECT_WORLD -> R.string.ach_perfect_world_d
        Achievement.HALFWAY -> R.string.ach_halfway_d
        Achievement.JOURNEY -> R.string.ach_journey_d
        Achievement.DAILY -> R.string.ach_daily_d
        Achievement.DAILY_7 -> R.string.ach_daily_7_d
        Achievement.SERIES_5 -> R.string.ach_series_5_d
        Achievement.SERIES_10 -> R.string.ach_series_10_d
        Achievement.SOLID_10 -> R.string.ach_solid_10_d
        Achievement.COMEBACK -> R.string.ach_comeback_d
        Achievement.ALL_CARDS -> R.string.ach_all_cards_d
        Achievement.AUTHOR -> R.string.ach_author_d
        Achievement.STEP_BY_STEP -> R.string.ach_step_by_step_d
        Achievement.HONOURS -> R.string.ach_honours_d
        Achievement.DIPLOMAT -> R.string.ach_diplomat_d
        Achievement.ENGINEER -> R.string.ach_engineer_d
        Achievement.NATURALIST -> R.string.ach_naturalist_d
        Achievement.CARTOGRAPHER -> R.string.ach_cartographer_d
        Achievement.TOPOLOGIST -> R.string.ach_topologist_d
        Achievement.STUDIOUS -> R.string.ach_studious_d
        Achievement.LONG_MEMORY -> R.string.ach_long_memory_d
    }
