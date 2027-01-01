package com.dontpanicapps.mostlyconnected.ui

import androidx.compose.material3.TextButton
import com.dontpanicapps.mostlyconnected.ui.arrival.ArrivalScreen
import com.dontpanicapps.mostlyconnected.ui.screens.ExamScreen
import com.dontpanicapps.mostlyconnected.ui.screens.EditorScreen
import com.dontpanicapps.mostlyconnected.ui.screens.BuilderScreen
import com.dontpanicapps.mostlyconnected.ui.screens.PackScreen
import com.dontpanicapps.mostlyconnected.ui.screens.PacksScreen
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dontpanicapps.mostlyconnected.R
import androidx.compose.foundation.layout.offset
import com.dontpanicapps.mostlyconnected.game.Unlock
import com.dontpanicapps.mostlyconnected.ui.screens.BoardsScreen
import com.dontpanicapps.mostlyconnected.ui.screens.CardScreen
import com.dontpanicapps.mostlyconnected.ui.screens.FlashcardsScreen
import com.dontpanicapps.mostlyconnected.ui.screens.StudyScreen
import com.dontpanicapps.mostlyconnected.ui.screens.HomeScreen
import com.dontpanicapps.mostlyconnected.ui.screens.JourneyScreen
import com.dontpanicapps.mostlyconnected.ui.screens.LabScreen
import com.dontpanicapps.mostlyconnected.ui.screens.MetricScreen
import com.dontpanicapps.mostlyconnected.ui.screens.NotebookScreen
import com.dontpanicapps.mostlyconnected.ui.screens.OpeningScreen
import com.dontpanicapps.mostlyconnected.ui.screens.PlayScreen
import com.dontpanicapps.mostlyconnected.ui.screens.ProfileScreen
import com.dontpanicapps.mostlyconnected.ui.screens.SettingsScreen
import com.dontpanicapps.mostlyconnected.ui.theme.GraphTheme
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette

@Composable
fun Root(vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    Localized(state.progress.settings.language) { Screens(state, vm) }
}

@Composable
private fun Screens(state: UiState, vm: AppViewModel) {
    val context = LocalContext.current
    SideEffect {
        vm.cardTitle = { context.getString(it.texts.title) }
        vm.language = { context.getString(R.string.locale) }
    }
    GraphTheme(state.progress.settings.theme) {
        val dark = LocalPalette.current.dark
        val activity = LocalActivity.current
        LaunchedEffect(dark, activity) {
            // Le icone di sistema seguono il tema scelto nell'app, non quello del telefono.
            activity?.window?.let {
                WindowCompat.getInsetsController(it, it.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
        if (!state.loaded) return@GraphTheme Box(Modifier.fillMaxSize().background(LocalPalette.current.ground))
        if (state.opening) return@GraphTheme OpeningScreen(state.progress.settings.mascot, vm::endOpening)
        BackHandler(enabled = state.arrival != null || state.screen != Screen.Tabs || state.tab != Tab.HOME) { vm.back() }
        state.arrival?.let { return@GraphTheme ArrivalScreen(it, state.progress.settings.mascot, vm) }
        val safe = WindowInsets.safeDrawing.asPaddingValues()
        when (val screen = state.screen) {
            Screen.Play -> PlayScreen(state, vm)
            Screen.Card -> CardScreen(state, vm)
            Screen.ProfilePage -> ProfileScreen(state, vm, safe)
            is Screen.BoardsPage -> BoardsScreen(state, vm, safe)
            Screen.SettingsPage -> SettingsScreen(state, vm, safe)
            is Screen.Cards -> FlashcardsScreen(screen, state, vm, safe)
            Screen.Study -> StudyScreen(state, vm, safe)
            Screen.Packs -> PacksScreen(state, vm, safe)
            is Screen.PackPage -> PackScreen(screen.id, state, vm, safe)
            Screen.Builder -> BuilderScreen(state, vm, safe)
            Screen.Editor -> EditorScreen(state, vm, safe)
            Screen.ExamPage -> ExamScreen(state, vm, safe)
            is Screen.MetricPage -> MetricScreen(screen.metric, state.progress.pool, vm, safe)
            Screen.Tabs -> Tabs(state, vm)
        }
        NewsBanner(state, vm, safe)
        state.notice?.let { n ->
            val p = LocalPalette.current
            AppDialog(
                onDismiss = vm::noticeSeen, title = stringResource(
                    when (n) {
                        Notice.REPORT_IN -> R.string.notice_ok
                        Notice.NO_NETWORK, Notice.NO_MEASURES -> R.string.lab_make
                        else -> R.string.notice_title
                    },
                ), modifier = Modifier.testTag("notice"),
                confirm = { TextButton(vm::noticeSeen) { Text(stringResource(R.string.tut_close), color = p.accent, style = MaterialTheme.typography.labelLarge) } }, dismiss = {},
            ) {
                Text(
                    stringResource(
                        when (n) {
                            Notice.BROKEN -> R.string.notice_broken
                            Notice.NEWER -> R.string.notice_newer
                            Notice.NOT_FOUND -> R.string.notice_not_found
                            Notice.NO_CAMERA -> R.string.notice_no_camera
                            Notice.REPORT_IN -> R.string.notice_report_in
                            Notice.REPORT_LOST -> R.string.notice_report_lost
                            Notice.NO_NETWORK -> R.string.notice_no_network
                            Notice.NO_MEASURES -> R.string.notice_no_measures
                        },
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun Tabs(state: UiState, vm: AppViewModel) {
    Scaffold(
        bottomBar = { NavBar(state, vm::openTab) },
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = LocalPalette.current.ground,
    ) { padding ->
        when (state.tab) {
            Tab.HOME -> HomeScreen(state, vm, padding)
            Tab.JOURNEY -> JourneyScreen(state, vm, padding)
            Tab.LAB -> LabScreen(state, vm, padding)
            Tab.NOTEBOOK -> NotebookScreen(state, vm, padding)
        }
    }
}

@Composable
private fun NavBar(state: UiState, onOpen: (Tab) -> Unit) {
    val p = LocalPalette.current
    val items = listOf(
        Triple(Tab.HOME, AppIcons.Home, R.string.nav_home),
        Triple(Tab.JOURNEY, AppIcons.Map, R.string.nav_journey),
        Triple(Tab.LAB, AppIcons.Flask, R.string.nav_lab),
        Triple(Tab.NOTEBOOK, AppIcons.Book, R.string.nav_notebook),
    )
    Row(Modifier.fillMaxWidth().background(p.paper).navigationBarsPadding().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((tab, icon, name) in items) {
            val on = tab == state.tab
            val news = state.progress.hasFresh(when (tab) { Tab.HOME -> Unlock.MODE; Tab.JOURNEY -> Unlock.WORLD; Tab.LAB -> Unlock.TOOL; Tab.NOTEBOOK -> Unlock.CARD })
            val ink = if (on) p.primary else p.faded(0.75f)
            Column(
                Modifier
                    .weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).background(if (on) p.primary.copy(alpha = 0.14f) else p.paper)
                    .testTag("tab-$tab")
                    .selectable(on, role = Role.Tab) { onOpen(tab) }
                    .padding(vertical = 5.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Box {
                    Icon(icon, null, Modifier.size(22.dp), tint = ink)
                    if (news && !on) Dot(Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-3).dp).testTag("dot-$tab"))
                }
                // Le quattro etichette devono restare intere: qui il testo cresce al massimo di un quarto.
                val size = with(LocalDensity.current) { (13.dp * fontScale.coerceIn(1f, 1.15f)).toSp() }
                Text(stringResource(name), color = ink, style = MaterialTheme.typography.labelMedium, fontSize = size, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
