package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.game.Achievement
import com.dontpanicapps.mostlyconnected.game.Avatar
import com.dontpanicapps.mostlyconnected.game.DailyBand
import com.dontpanicapps.mostlyconnected.game.Mastery
import com.dontpanicapps.mostlyconnected.game.Points
import com.dontpanicapps.mostlyconnected.game.Profile
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.online.Entry
import com.dontpanicapps.mostlyconnected.online.Span
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.AvatarBadge
import com.dontpanicapps.mostlyconnected.ui.BoardStatus
import com.dontpanicapps.mostlyconnected.ui.Ed
import com.dontpanicapps.mostlyconnected.ui.Mood
import com.dontpanicapps.mostlyconnected.ui.Ranking
import com.dontpanicapps.mostlyconnected.ui.Sheet
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.label
import com.dontpanicapps.mostlyconnected.ui.nextDailyTime
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.ui.theme.capped
import java.text.NumberFormat
import java.util.Locale

val DailyBand.title: Int
    get() = when (this) {
        DailyBand.BEGINNERS -> R.string.band_beginners
        DailyBand.EXPLORERS -> R.string.band_explorers
        DailyBand.NAVIGATORS -> R.string.band_navigators
        DailyBand.STRATEGISTS -> R.string.band_strategists
        DailyBand.MASTERS -> R.string.band_masters
        DailyBand.RESEARCHERS -> R.string.band_researchers
        DailyBand.PIONEERS -> R.string.band_pioneers
    }

/** Numeri con il separatore delle migliaia della lingua dei testi. */
@Composable
private fun number(x: Number): String = NumberFormat.getIntegerInstance(Locale.forLanguageTag(stringResource(R.string.locale))).format(x)

/** In cima alla pagina iniziale: chi sei, a che punto sei e, con la freccia, dove andare per saperne di più. */
@Composable
fun ProfileCard(progress: Progress, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    val total = Points.of(progress).total
    Row(
        modifier.heightIn(min = 60.dp).clip(shape).background(p.paper).border(1.dp, p.line, shape).testTag("profile")
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.profile_open), onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AvatarBadge(progress.profile, progress.settings.mascot, 46.dp)
        Column(Modifier.weight(1f)) {
            Text(progress.profile.name.ifBlank { stringResource(R.string.profile_choose_name) }, color = p.ink, style = MaterialTheme.typography.titleMedium, fontSize = capped(17), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.profile_line, Points.level(total), number(total)), color = p.faded(0.85f), style = MaterialTheme.typography.labelMedium, fontSize = capped(14), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(AppIcons.Forward, null, Modifier.size(20.dp), tint = p.faded(0.6f))
    }
}

/** Tutti gli avatar, una riga per famiglia. Quelli di Ed mancano a chi l'ha nascosto. */
@Composable
private fun AvatarPicker(profile: Profile, mascot: Boolean, onPick: (Avatar) -> Unit) {
    val p = LocalPalette.current
    for (family in Avatar.Family.entries) if (mascot || family != Avatar.Family.ED)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (a in Avatar.entries.filter { it.family == family }) {
                val label = stringResource(a.label)
                val chosen = a == profile.avatar
                Box(
                    Modifier.size(48.dp).clip(CircleShape).border(if (chosen) 3.dp else 1.dp, if (chosen) p.primary else p.line, CircleShape)
                        .testTag("avatar-$a").selectable(chosen, role = Role.RadioButton) { onPick(a) }.semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) { AvatarBadge(Profile(avatar = a), mascot, 40.dp) }
            }
        }
}

@Composable
fun ProfileScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val progress = state.progress
    val profile = progress.profile
    val b = Points.of(progress)
    val level = Points.level(b.total)
    Page(padding, stringResource(R.string.profile_title), onBack = { vm.back() }) {
        Sheet {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AvatarBadge(profile, progress.settings.mascot, 88.dp)
                NameField(profile.name, vm::rename)
            }
            var picking by rememberSaveable { mutableStateOf(false) }
            if (picking) AvatarPicker(profile, progress.settings.mascot, vm::avatar)
            ActionButton(stringResource(if (picking) R.string.avatar_done else R.string.avatar_change), { picking = !picking }, Modifier.fillMaxWidth().testTag("avatar"))
            Text(stringResource(R.string.profile_level, level), Modifier.padding(top = 6.dp), color = p.ink, style = MaterialTheme.typography.headlineMedium)
            ProgressBar((b.total - Points.start(level)) / (Points.start(level + 1) - Points.start(level)).toFloat())
            Text(stringResource(R.string.profile_next, number(Points.start(level + 1) - b.total), level + 1), color = p.ink, style = MaterialTheme.typography.bodyMedium)
        }
        Sheet {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(stringResource(R.string.points_title), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.titleLarge)
                Text(number(b.total), Modifier.testTag("total"), color = p.primary, style = MaterialTheme.typography.headlineMedium)
            }
            Source(AppIcons.Map, R.string.nav_journey, pluralStringResource(R.plurals.points_journey, b.stars, b.stars, 3 * Content.levels.size, Points.STAR), b.journey, 3 * Content.levels.size * Points.STAR)
            Source(AppIcons.Sun, R.string.daily_title, pluralStringResource(R.plurals.points_daily, b.dailyWins, b.dailyWins, Points.DAILY_MAX), b.daily)
            Source(AppIcons.Bolt, R.string.series_title, stringResource(R.string.points_series), b.series)
            Source(AppIcons.Star, R.string.notebook_awards, pluralStringResource(R.plurals.points_awards, b.awards, b.awards, Achievement.entries.size, Points.ACHIEVEMENT), b.achievements, Achievement.entries.size * Points.ACHIEVEMENT)
            Text(stringResource(R.string.points_note), color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium)
        }
        ActionButton(stringResource(R.string.boards_title), { vm.openBoards(fromProfile = true) }, Modifier.fillMaxWidth().testTag("boards"), strong = true)
        Sheet {
            Stat(stringResource(R.string.stat_levels), "${progress.stars.size}/${Content.levels.size}")
            Stat(stringResource(R.string.stat_perfect), "${progress.stars.values.count { it == 3 }}")
            Stat(stringResource(R.string.stat_solid), "${progress.mastery.values.count { it.stage == Mastery.Stage.SOLID }}/${com.dontpanicapps.mostlyconnected.engine.Metric.entries.size}")
        }
    }
}

@Composable
private fun NameField(name: String, onChange: (String) -> Unit) {
    val p = LocalPalette.current
    val focus = LocalFocusManager.current
    var text by rememberSaveable { mutableStateOf(name) }
    OutlinedTextField(
        text, { text = Profile.clean(it); onChange(text.trim()) }, Modifier.fillMaxWidth().testTag("name"),
        label = { Text(stringResource(R.string.profile_name)) }, singleLine = true, textStyle = MaterialTheme.typography.titleMedium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }), shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = p.ink, unfocusedTextColor = p.ink, focusedBorderColor = p.primary, unfocusedBorderColor = p.line,
            focusedLabelColor = p.primary, unfocusedLabelColor = p.faded(0.8f), cursorColor = p.primary,
        ),
    )
}

/** Una fonte di punti: quanti e perché. La barra va verso [max], e manca dove un massimo non esiste. */
@Composable
private fun Source(icon: ImageVector, title: Int, how: String, points: Int, max: Int? = null) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, Modifier.size(24.dp), tint = p.primary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row {
                Text(stringResource(title), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.titleMedium)
                Text(number(points), color = p.ink, style = MaterialTheme.typography.titleMedium)
            }
            max?.let { ProgressBar(points / it.toFloat()) }
            Text(how, color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Stat(name: String, value: String) = Row(Modifier.fillMaxWidth()) {
    val p = LocalPalette.current
    Text(name, Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.bodyLarge)
    Text(value, color = p.ink, style = MaterialTheme.typography.titleMedium)
}

// --- Classifiche ----------------------------------------------------------------------------

@Composable
fun BoardsScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val b = state.board
    val progress = state.progress
    val band = progress.band(state.today)
    Page(padding, stringResource(R.string.boards_title), onBack = { vm.back() }) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((r, name) in listOf(Ranking.POINTS to R.string.board_points, Ranking.DAILY to R.string.board_daily, Ranking.SERIES to R.string.board_series))
                Choice(stringResource(name), b.ranking == r, Modifier.weight(1f).testTag("ranking-$r")) { vm.showBoard(r) }
        }
        Sheet {
            val today = progress.daily[state.today]
            Text(
                when (b.ranking) {
                    Ranking.POINTS -> stringResource(R.string.mine_points, number(Points.of(progress).total))
                    Ranking.SERIES -> stringResource(R.string.mine_series, progress.seriesScore)
                    Ranking.DAILY -> if (today?.won == true) stringResource(R.string.mine_daily, today.points) else stringResource(R.string.mine_daily_none)
                },
                Modifier.testTag("mine"), color = LocalPalette.current.ink, style = MaterialTheme.typography.titleLarge,
            )
            Text(
                when (b.ranking) {
                    Ranking.POINTS -> stringResource(R.string.about_points)
                    Ranking.SERIES -> stringResource(R.string.about_series)
                    Ranking.DAILY -> stringResource(R.string.about_daily, stringResource(band.title), nextDailyTime())
                },
                color = LocalPalette.current.ink, style = MaterialTheme.typography.bodyMedium,
            )
        }
        when (b.status) {
            BoardStatus.UNAVAILABLE -> Notice(state, Mood.THINK, stringResource(R.string.boards_soon))
            BoardStatus.SIGNED_OUT -> {
                Notice(state, Mood.HELLO, stringResource(if (b.refused) R.string.boards_refused else R.string.boards_join_about))
                ActionButton(stringResource(R.string.boards_join), vm::joinBoards, Modifier.fillMaxWidth().testTag("join"), strong = true)
            }
            else -> {
                b.proposedName?.let { name ->
                    Sheet {
                        Text(stringResource(R.string.name_propose, name), Modifier.testTag("propose"), color = LocalPalette.current.ink, style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ActionButton(stringResource(R.string.name_no), { vm.answerName(false) }, Modifier.weight(1f))
                            ActionButton(stringResource(R.string.name_yes), { vm.answerName(true) }, Modifier.weight(1f).testTag("name-yes"), strong = true)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (s in vm.spans(b.ranking)) Choice(
                        stringResource(when (s) { Span.TODAY -> R.string.span_today; Span.WEEK -> R.string.span_week; Span.ALL -> R.string.span_all }),
                        b.span == s, Modifier.weight(1f),
                    ) { vm.showBoard(b.ranking, s) }
                }
                when {
                    b.status == BoardStatus.LOADING -> Notice(state, Mood.THINK, stringResource(R.string.boards_loading))
                    b.status == BoardStatus.FAILED -> {
                        Notice(state, Mood.SAD, stringResource(R.string.boards_failed))
                        ActionButton(stringResource(R.string.retry), vm::loadBoard, Modifier.fillMaxWidth())
                    }
                    b.entries.isEmpty() -> Notice(state, Mood.POINT, stringResource(R.string.boards_empty))
                    else -> Sheet(padding = 8.dp) { b.entries.forEachIndexed { i, e -> EntryRow(e, apart = i > 0 && e.me && i == b.entries.lastIndex && i >= 25) } }
                }
                ActionButton(stringResource(R.string.boards_outside), vm::openBoardOutside, Modifier.fillMaxWidth())
                ActionButton(stringResource(R.string.boards_leave), vm::leaveBoards, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Notice(state: UiState, mood: Mood, text: String) = Sheet {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.progress.settings.mascot) Ed(mood, 72.dp)
        Text(text, Modifier.weight(1f).testTag("notice"), color = LocalPalette.current.ink, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun EntryRow(e: Entry, apart: Boolean) {
    val p = LocalPalette.current
    if (apart) Text("…", Modifier.padding(start = 14.dp), color = p.faded(0.7f), style = MaterialTheme.typography.titleMedium)
    Row(
        Modifier
            .fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(if (e.me) p.primary.copy(alpha = 0.14f) else p.paper)
            .semantics(mergeDescendants = true) { }.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(e.rank, Modifier.widthIn(min = 34.dp), color = if (e.me) p.primary else p.faded(0.8f), style = MaterialTheme.typography.titleMedium)
        Text(if (e.me) stringResource(R.string.boards_me, e.name) else e.name, Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(number(e.score), color = p.ink, style = MaterialTheme.typography.titleMedium)
    }
}
