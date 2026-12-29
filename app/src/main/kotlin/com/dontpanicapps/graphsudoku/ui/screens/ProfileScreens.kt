package com.dontpanicapps.graphsudoku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dontpanicapps.graphsudoku.R
import com.dontpanicapps.graphsudoku.content.Content
import com.dontpanicapps.graphsudoku.game.Achievement
import com.dontpanicapps.graphsudoku.game.Avatar
import com.dontpanicapps.graphsudoku.game.DailyBand
import com.dontpanicapps.graphsudoku.game.Mastery
import com.dontpanicapps.graphsudoku.game.Points
import com.dontpanicapps.graphsudoku.game.Profile
import com.dontpanicapps.graphsudoku.game.Progress
import com.dontpanicapps.graphsudoku.online.Entry
import com.dontpanicapps.graphsudoku.online.Span
import com.dontpanicapps.graphsudoku.ui.ActionButton
import com.dontpanicapps.graphsudoku.ui.AppIcons
import com.dontpanicapps.graphsudoku.ui.AppViewModel
import com.dontpanicapps.graphsudoku.ui.BoardStatus
import com.dontpanicapps.graphsudoku.ui.Edgar
import com.dontpanicapps.graphsudoku.ui.Mood
import com.dontpanicapps.graphsudoku.ui.Ranking
import com.dontpanicapps.graphsudoku.ui.Sheet
import com.dontpanicapps.graphsudoku.ui.UiState
import com.dontpanicapps.graphsudoku.ui.nextDailyTime
import com.dontpanicapps.graphsudoku.ui.theme.LocalPalette
import java.text.NumberFormat
import java.util.Locale

val DailyBand.title: Int
    get() = when (this) {
        DailyBand.BEGINNERS -> R.string.band_beginners
        DailyBand.EXPLORERS -> R.string.band_explorers
        DailyBand.NAVIGATORS -> R.string.band_navigators
        DailyBand.STRATEGISTS -> R.string.band_strategists
        DailyBand.MASTERS -> R.string.band_masters
    }

private val Avatar.mood: Mood
    get() = when (this) {
        Avatar.CALM -> Mood.IDLE
        Avatar.HELLO -> Mood.HELLO
        Avatar.HAPPY -> Mood.HAPPY
        Avatar.CURIOUS -> Mood.THINK
        Avatar.SHY -> Mood.SAD
        Avatar.GUIDE -> Mood.POINT
    }

private val Avatar.label: Int
    get() = when (this) {
        Avatar.CALM -> R.string.avatar_calm
        Avatar.HELLO -> R.string.avatar_hello
        Avatar.HAPPY -> R.string.avatar_happy
        Avatar.CURIOUS -> R.string.avatar_curious
        Avatar.SHY -> R.string.avatar_shy
        Avatar.GUIDE -> R.string.avatar_guide
    }

/** Numeri con il separatore delle migliaia della lingua dei testi. */
@Composable
private fun number(x: Number): String = NumberFormat.getIntegerInstance(Locale.forLanguageTag(stringResource(R.string.locale))).format(x)

/** Edgar in un cerchio, oppure l'iniziale del nome per chi ha nascosto la mascotte. */
@Composable
private fun AvatarBadge(profile: Profile, mascot: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(modifier.size(size).clip(CircleShape).background(p.primary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        if (mascot) Edgar(profile.avatar.mood, size * 0.9f)
        else Text(profile.name.take(1).ifEmpty { "G" }.uppercase(), color = p.primary, style = MaterialTheme.typography.titleLarge)
    }
}

/** In cima alla pagina iniziale: chi sei e a che punto sei. */
@Composable
fun ProfileChip(progress: Progress, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    val total = Points.of(progress).total
    Row(
        modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).testTag("profile")
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.profile_open), onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AvatarBadge(progress.profile, progress.settings.mascot, 46.dp)
        Column {
            Text(progress.profile.name.ifBlank { stringResource(R.string.app_name) }, color = p.ink, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.profile_line, Points.level(total), number(total)), color = p.faded(0.85f), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
            if (progress.settings.mascot) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (a in Avatar.entries) {
                    val label = stringResource(a.label)
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).border(if (a == profile.avatar) 2.5.dp else 1.dp, if (a == profile.avatar) p.primary else p.line, CircleShape)
                            .testTag("avatar-$a").selectable(a == profile.avatar, role = Role.RadioButton) { vm.avatar(a) }
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center,
                    ) { Edgar(a.mood, 42.dp) }
                }
            }
            Text(stringResource(R.string.profile_level, level), Modifier.padding(top = 6.dp), color = p.ink, style = MaterialTheme.typography.headlineMedium)
            ProgressBar((b.total - Points.start(level)) / (Points.start(level + 1) - Points.start(level)).toFloat())
            Text(stringResource(R.string.profile_next, number(Points.start(level + 1) - b.total), level + 1), color = p.ink, style = MaterialTheme.typography.bodyMedium)
        }
        Sheet {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(stringResource(R.string.points_title), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.titleLarge)
                Text(number(b.total), Modifier.testTag("total"), color = p.primary, style = MaterialTheme.typography.headlineMedium)
            }
            Source(AppIcons.Map, R.string.nav_journey, stringResource(R.string.points_journey, pluralStringResource(R.plurals.stars, b.stars, b.stars), Points.STAR), b.journey, b.total)
            Source(AppIcons.Sun, R.string.daily_title, pluralStringResource(R.plurals.points_daily, b.dailyWins, b.dailyWins, Points.DAILY_MAX), b.daily, b.total)
            Source(AppIcons.Bolt, R.string.series_title, stringResource(R.string.points_series, b.seriesBest, Points.SERIES), b.series, b.total)
            Source(AppIcons.Star, R.string.notebook_awards, stringResource(R.string.points_awards, b.awards, Achievement.entries.size, Points.ACHIEVEMENT), b.achievements, b.total)
            Text(stringResource(R.string.points_note), color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium)
        }
        ActionButton(stringResource(R.string.boards_title), { vm.openBoards(fromProfile = true) }, Modifier.fillMaxWidth().testTag("boards"), strong = true)
        Sheet {
            Stat(stringResource(R.string.stat_levels), "${progress.stars.size}/${Content.levels.size}")
            Stat(stringResource(R.string.stat_perfect), "${progress.stars.values.count { it == 3 }}")
            Stat(stringResource(R.string.stat_solid), "${progress.mastery.values.count { it.stage == Mastery.Stage.SOLID }}/${com.dontpanicapps.graphsudoku.engine.Metric.entries.size}")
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

/** Una fonte di punti: quanti, perché e quanto pesano sul totale. */
@Composable
private fun Source(icon: ImageVector, title: Int, how: String, points: Int, total: Int) {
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
            ProgressBar(if (total == 0) 0f else points / total.toFloat())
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
                    Ranking.SERIES -> stringResource(R.string.mine_series, progress.seriesBest)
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
        if (state.progress.settings.mascot) Edgar(mood, 72.dp)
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
