package com.dontpanicapps.mostlyconnected.ui.screens

import com.dontpanicapps.mostlyconnected.game.Exam
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.game.Unlock
import com.dontpanicapps.mostlyconnected.ui.Dot
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.Sheet
import com.dontpanicapps.mostlyconnected.ui.AppDialog
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.Bubble
import com.dontpanicapps.mostlyconnected.ui.Ed
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.Mood
import com.dontpanicapps.mostlyconnected.ui.Tab
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.clock
import com.dontpanicapps.mostlyconnected.ui.nextDailyTime
import com.dontpanicapps.mostlyconnected.ui.texts
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.ui.theme.FaceInk

@StringRes
fun worldName(world: Int) = listOf(R.string.world_1, R.string.world_2, R.string.world_3, R.string.world_4, R.string.world_5, R.string.world_6, R.string.world_7, R.string.world_8, R.string.world_9, R.string.world_10, R.string.world_11, R.string.world_12, R.string.world_13, R.string.world_14, R.string.world_15, R.string.world_16, R.string.world_17, R.string.world_18, R.string.world_19, R.string.world_20, R.string.world_21, R.string.world_22, R.string.world_23, R.string.world_24, R.string.world_25, R.string.world_26, R.string.world_27, R.string.world_28)[world - 1]

@StringRes
fun worldAbout(world: Int) = listOf(
    R.string.world_1_about, R.string.world_2_about, R.string.world_3_about, R.string.world_4_about, R.string.world_5_about, R.string.world_6_about, R.string.world_7_about, R.string.world_8_about, R.string.world_9_about, R.string.world_10_about, R.string.world_11_about, R.string.world_12_about, R.string.world_13_about, R.string.world_14_about, R.string.world_15_about, R.string.world_16_about, R.string.world_17_about, R.string.world_18_about, R.string.world_19_about, R.string.world_20_about, R.string.world_21_about, R.string.world_22_about, R.string.world_23_about, R.string.world_24_about, R.string.world_25_about, R.string.world_26_about, R.string.world_27_about, R.string.world_28_about,
)[world - 1]

/** Pagina iniziale: una cosa principale da fare, poi gli altri modi di giocare, ognuno spiegato in una riga. */
@Composable
fun HomeScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val progress = state.progress
    Box(Modifier.fillMaxSize().background(p.ground).padding(padding), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(16.dp).testTag("home"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileCard(progress, Modifier.weight(1f), vm::openProfile)
                Box {
                    IconTile(AppIcons.Gear, stringResource(R.string.settings), vm::openSettings)
                    if (progress.hasFresh(Unlock.STYLE)) Dot(Modifier.align(Alignment.TopEnd).testTag("dot-settings"))
                }
            }
            JourneyCard(state, vm)
            Text(stringResource(R.string.home_modes), Modifier.padding(top = 8.dp), color = p.ink, style = MaterialTheme.typography.titleLarge)

            val today = progress.daily[state.today]
            var asking by rememberSaveable { mutableStateOf(false) }
            ModeCard(
                AppIcons.Sun, stringResource(R.string.daily_title),
                if (progress.dailyOpen) stringResource(R.string.daily_about) else stringResource(R.string.daily_locked, stringResource(worldName(1))),
                status = when {
                    state.busy -> stringResource(R.string.preparing)
                    today?.won == true -> stringResource(R.string.daily_won, clock(today.seconds.toDouble()), nextDailyTime())
                    progress.openDaily?.tag == state.today -> stringResource(R.string.daily_running)
                    today != null -> stringResource(R.string.daily_lost)
                    else -> null
                },
                open = progress.dailyOpen && !state.busy, fresh = progress.dailyOpen && today == null, tag = "daily",
                // Il tempo non si ferma più: la prima volta lo si dice prima di partire.
                onClick = { if (today == null && progress.openDaily?.tag != state.today) asking = true else vm.playDaily() },
            )
            if (asking) AppDialog(
                onDismiss = { asking = false }, title = stringResource(R.string.daily_title), modifier = Modifier.testTag("daily-ask"),
                confirm = { TextButton({ asking = false; vm.playDaily() }, Modifier.testTag("daily-start")) { Text(stringResource(R.string.daily_start), color = p.accent, style = MaterialTheme.typography.labelLarge) } },
                dismiss = { TextButton({ asking = false }) { Text(stringResource(R.string.not_now), color = p.ink, style = MaterialTheme.typography.labelLarge) } },
            ) { Text(stringResource(R.string.daily_warning), style = MaterialTheme.typography.bodyLarge) }
            if (progress.offerReminder) Sheet(Modifier.testTag("reminder-offer")) {
                Text(stringResource(R.string.remind_offer), color = p.ink, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.remind_offer_d), color = p.faded(0.8f), style = MaterialTheme.typography.bodyMedium)
                val ask = askNotifications { ok -> vm.settings { it.copy(dailyReminder = ok, reminderOffered = true) } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton(stringResource(R.string.remind_no), { vm.settings { it.copy(reminderOffered = true) } }, Modifier.weight(1f).testTag("reminder-no"))
                    ActionButton(stringResource(R.string.remind_yes), ask, Modifier.weight(1f).testTag("reminder-yes"), strong = true)
                }
            }
            ModeCard(
                AppIcons.Bolt, stringResource(R.string.series_title),
                if (progress.seriesOpen) stringResource(R.string.series_about) else stringResource(R.string.series_locked, Progress.SERIES_METRICS),
                status = when {
                    progress.seriesRun > 0 -> stringResource(R.string.series_continue, progress.seriesRun + 1)
                    progress.seriesBest > 0 -> stringResource(R.string.series_best, progress.seriesScore)
                    else -> null
                },
                open = progress.seriesOpen && !state.busy, tag = "series", onClick = vm::playSeries,
            )
            if (Exam.isOpen(progress)) ModeCard(
                AppIcons.Pen, stringResource(R.string.exam_title), stringResource(R.string.exam_home),
                status = when {
                    progress.openExam != null -> stringResource(R.string.exam_open)
                    progress.bestGrade > 0 -> stringResource(R.string.exam_best, progress.bestGrade)
                    else -> null
                },
                open = true, tag = "exam", onClick = vm::openExamPage,
            )
            // Le raccolte si creano dal laboratorio; qui compaiono quando ce n'è una da giocare.
            if (progress.packs.any { !it.mine }) {
                val todo = progress.packs.filter { !it.mine }.sumOf { it.levels.size - it.won }
                ModeCard(
                    AppIcons.Share, stringResource(R.string.packs_title), stringResource(R.string.packs_home),
                    status = if (todo == 0) stringResource(R.string.packs_done) else pluralStringResource(R.plurals.packs_todo, todo, todo),
                    open = true, tag = "packs", onClick = vm::openPacks,
                )
            }
            // Il ripasso delle schede compare con la prima scheda.
            if (progress.pool.isNotEmpty()) {
                val waiting = remember(progress, state.today) { vm.studyWaiting() }
                ModeCard(
                    AppIcons.Book, stringResource(R.string.study_title), stringResource(R.string.study_home),
                    status = if (waiting == 0) stringResource(R.string.study_none_today) else pluralStringResource(R.plurals.study_waiting, waiting, waiting),
                    open = true, fresh = waiting > 0, tag = "study", onClick = { vm.study() },
                )
            }
            val weak = progress.toReview
            ModeCard(
                AppIcons.Target, stringResource(R.string.review_title),
                if (weak == null) stringResource(R.string.review_none) else stringResource(R.string.review_about, stringResource(weak.texts.title)),
                open = weak != null && !state.busy, fresh = weak != null, tag = "review", onClick = { weak?.let(vm::playReview) },
            )
            ModeCard(
                AppIcons.Flask, stringResource(R.string.nav_lab), stringResource(R.string.home_lab_about),
                open = true, tag = "lab", onClick = { vm.openTab(Tab.LAB) },
            )
            ModeCard(
                AppIcons.Trophy, stringResource(R.string.boards_title), stringResource(R.string.home_boards_about),
                open = true, tag = "home-boards", onClick = { vm.openBoards() },
            )
        }
    }
}

/** Cosa dice Ed: sempre qualcosa che riguarda la prossima mossa del giocatore. */
@Composable
private fun greeting(state: UiState): String {
    val p = state.progress
    val next = p.current?.let { Content.level(it) }
    val new = next?.metrics?.firstOrNull { it !in p.seen }
    return when {
        p.stars.isEmpty() -> stringResource(R.string.say_first)
        next == null -> stringResource(R.string.say_done)
        p.toReview != null -> stringResource(R.string.say_review, stringResource(p.toReview!!.texts.title))
        new != null -> stringResource(R.string.say_new, stringResource(new.texts.title))
        next.id == Content.worlds[Content.worldOf(next.id) - 1].levels.last().id -> stringResource(R.string.say_boss)
        p.dailyOpen && state.today !in p.daily -> stringResource(R.string.say_daily)
        else -> stringResource(R.string.say_go)
    }
}

@Composable
private fun JourneyCard(state: UiState, vm: AppViewModel) {
    val p = LocalPalette.current
    val progress = state.progress
    val current = progress.current
    val world = current?.let { Content.worldOf(it) } ?: Content.worlds.size
    val levels = Content.worlds[world - 1].levels
    val done = levels.count { progress.solved(it.id) }
    Column(
        Modifier.fillMaxWidth().background(p.paper, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val mood = if (progress.stars.isEmpty()) Mood.HELLO else if (current == null) Mood.HAPPY else Mood.POINT
        val big = LocalDensity.current.fontScale > 1.5f
        if (progress.settings.mascot) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (big) 0.dp else 6.dp)) {
            Ed(mood, if (big) 72.dp else 118.dp)
            Bubble(greeting(state), Modifier.weight(1f))
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.home_progress, stringResource(worldName(world)), done, levels.size), color = p.ink, style = MaterialTheme.typography.labelLarge)
            ProgressBar(done / levels.size.toFloat())
        }
        ActionButton(
            when {
                current == null -> stringResource(R.string.home_done)
                progress.stars.isEmpty() -> stringResource(R.string.home_start)
                else -> stringResource(R.string.home_continue, stringResource(worldName(world)), current.substringAfter('-').toInt())
            },
            { if (current == null) vm.openTab(Tab.JOURNEY) else vm.playCurrent() },
            Modifier.fillMaxWidth().testTag("continue"), strong = true,
        )
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(p.faded(0.1f))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(p.primary, CircleShape))
    }
}

@Composable
private fun ModeCard(
    icon: ImageVector, title: String, about: String, open: Boolean, tag: String, onClick: () -> Unit,
    status: String? = null, fresh: Boolean = false,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier
            .fillMaxWidth().clip(shape).background(if (open) p.paper else p.ground)
            .border(1.dp, p.line, shape)
            .testTag(tag)
            .clickable(enabled = open, role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(50.dp).background(if (fresh) p.sun else p.primary.copy(alpha = if (open) 0.14f else 0.07f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(if (open) icon else AppIcons.Lock, null, Modifier.size(25.dp), tint = if (fresh) FaceInk else if (open) p.primary else p.faded(0.6f)) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = p.ink, style = MaterialTheme.typography.titleMedium)
            Text(about, color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium)
            if (status != null) Text(status, color = p.primary, style = MaterialTheme.typography.labelMedium)
        }
        if (open) Icon(AppIcons.Forward, null, Modifier.size(20.dp), tint = p.faded(0.6f))
    }
}
