package com.dontpanicapps.mostlyconnected.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.game.BoardStyle
import com.dontpanicapps.mostlyconnected.game.NodeLook
import com.dontpanicapps.mostlyconnected.game.Unlock
import com.dontpanicapps.mostlyconnected.ui.screens.title
import com.dontpanicapps.mostlyconnected.ui.screens.worldName
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import kotlinx.coroutines.delay

/** Il punto che segnala qualcosa di nuovo. */
@Composable
fun Dot(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val label = stringResource(R.string.cd_new)
    Box(modifier.size(11.dp).background(p.sun, CircleShape).border(1.5.dp, p.paper, CircleShape).semantics { contentDescription = label })
}

private val Unlock.icon: ImageVector
    get() = when (this) {
        is Unlock.World -> AppIcons.Map
        is Unlock.Card -> AppIcons.Book
        is Unlock.Tool -> AppIcons.Flask
        Unlock.Daily -> AppIcons.Sun
        Unlock.Series -> AppIcons.Bolt
        is Unlock.Look, is Unlock.Board -> AppIcons.Gear
        is Unlock.Award -> AppIcons.Trophy
    }

/** Una riga per novità; le schede arrivate insieme stanno in una riga sola. */
@Composable
private fun lines(news: List<Unlock>): List<Triple<Unlock, ImageVector, String>> {
    val cards = news.filterIsInstance<Unlock.Card>()
    val out = news.filter { it !is Unlock.Card }.map { Triple(it, it.icon, text(it)) }
    if (cards.isEmpty()) return out
    val names = cards.map { stringResource(it.metric.texts.title) }.joinToString(", ")
    return out + Triple(cards.first(), cards.first().icon, pluralStringResource(R.plurals.news_cards, cards.size, names))
}

@Composable
private fun text(u: Unlock): String = when (u) {
    is Unlock.World -> stringResource(R.string.news_world, stringResource(worldName(u.world)))
    is Unlock.Card -> pluralStringResource(R.plurals.news_cards, 1, stringResource(u.metric.texts.title))
    is Unlock.Tool -> stringResource(R.string.news_tool, stringResource(u.tool.title))
    Unlock.Daily -> stringResource(R.string.news_mode, stringResource(R.string.daily_title))
    Unlock.Series -> stringResource(R.string.news_mode, stringResource(R.string.series_title))
    is Unlock.Look -> stringResource(
        R.string.news_look,
        stringResource(when (u.look) { NodeLook.PLAIN -> R.string.look_plain; NodeLook.FACE -> R.string.look_face; NodeLook.CAT -> R.string.look_cat; NodeLook.ROBOT -> R.string.look_robot; NodeLook.CROWN -> R.string.look_crown }),
    )
    is Unlock.Board -> stringResource(
        R.string.news_board,
        stringResource(when (u.board) { BoardStyle.PLAIN -> R.string.board_plain; BoardStyle.DOTS -> R.string.board_dots; BoardStyle.GRID -> R.string.board_grid; BoardStyle.WAVES -> R.string.board_waves }),
    )
    is Unlock.Award -> stringResource(R.string.unlocked, stringResource(u.achievement.title))
}

/** Le novità nella schermata del risultato. */
@Composable
fun NewsLines(news: List<Unlock>) {
    val p = LocalPalette.current
    for ((_, icon, text) in lines(news)) Row(
        Modifier.fillMaxWidth().background(p.primary.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp).testTag("news-line"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = p.primary)
        Text(text, Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.titleMedium)
    }
}

/** L'avviso che scende dall'alto quando si apre qualcosa. Non copre mai una lezione: aspetta che finisca. */
@Composable
fun NewsBanner(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val show = state.news.isNotEmpty() && state.screen != Screen.Card && !state.resultVisible
    // Durante l'uscita si continua a mostrare l'ultimo avviso.
    var last by remember { mutableStateOf(state.news) }
    if (state.news.isNotEmpty()) last = state.news
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(show, state.news) {
        if (!show) return@LaunchedEffect
        val time = 3500L + 900L * (state.news.size - 1).coerceAtMost(3)
        delay(accessibility?.calculateRecommendedTimeoutMillis(time, containsIcons = true, containsText = true, containsControls = true) ?: time)
        vm.newsSeen()
    }
    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(show, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            val shape = RoundedCornerShape(18.dp)
            Column(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp).widthIn(max = 520.dp).fillMaxWidth().shadow(8.dp, shape).background(p.primary, shape)
                    .testTag("news").semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                for ((unlock, icon, text) in lines(last)) Row(
                    Modifier.fillMaxWidth().clip(shape).clickable(role = Role.Button) { vm.openNews(unlock) }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(icon, null, Modifier.size(24.dp), tint = p.onStrong)
                    Text(text, Modifier.weight(1f), color = p.onStrong, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
