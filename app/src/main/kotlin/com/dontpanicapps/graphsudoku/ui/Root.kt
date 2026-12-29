package com.dontpanicapps.graphsudoku.ui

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
import com.dontpanicapps.graphsudoku.R
import com.dontpanicapps.graphsudoku.ui.screens.CardScreen
import com.dontpanicapps.graphsudoku.ui.screens.ChallengesScreen
import com.dontpanicapps.graphsudoku.ui.screens.LabScreen
import com.dontpanicapps.graphsudoku.ui.screens.MapScreen
import com.dontpanicapps.graphsudoku.ui.screens.MetricScreen
import com.dontpanicapps.graphsudoku.ui.screens.NotebookScreen
import com.dontpanicapps.graphsudoku.ui.screens.PlayScreen
import com.dontpanicapps.graphsudoku.ui.screens.SettingsScreen
import com.dontpanicapps.graphsudoku.ui.theme.GraphTheme
import com.dontpanicapps.graphsudoku.ui.theme.LocalPalette
import com.dontpanicapps.graphsudoku.ui.theme.World

@Composable
fun Root(vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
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
        BackHandler(enabled = state.screen != Screen.Tabs || state.tab != Tab.MAP) { vm.back() }
        val safe = WindowInsets.safeDrawing.asPaddingValues()
        when (val screen = state.screen) {
            Screen.Play -> PlayScreen(state, vm)
            Screen.Card -> CardScreen(state, vm)
            Screen.SettingsPage -> SettingsScreen(state, vm, safe)
            is Screen.MetricPage -> World(screen.metric.world) { MetricScreen(screen.metric, vm, safe) }
            Screen.Tabs -> Tabs(state, vm)
        }
    }
}

@Composable
private fun Tabs(state: UiState, vm: AppViewModel) {
    Scaffold(
        bottomBar = { NavBar(state.tab, vm::openTab) },
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = LocalPalette.current.ground,
    ) { padding ->
        when (state.tab) {
            Tab.MAP -> MapScreen(state, vm, padding)
            Tab.CHALLENGES -> ChallengesScreen(state, vm, padding)
            Tab.LAB -> LabScreen(state, vm, padding)
            Tab.NOTEBOOK -> NotebookScreen(state, vm, padding)
        }
    }
}

@Composable
private fun NavBar(current: Tab, onOpen: (Tab) -> Unit) {
    val p = LocalPalette.current
    val items = listOf(
        Triple(Tab.MAP, AppIcons.Map, R.string.nav_map),
        Triple(Tab.CHALLENGES, AppIcons.Bolt, R.string.nav_challenges),
        Triple(Tab.LAB, AppIcons.Flask, R.string.nav_lab),
        Triple(Tab.NOTEBOOK, AppIcons.Book, R.string.nav_notebook),
    )
    Row(Modifier.fillMaxWidth().background(p.paper).navigationBarsPadding().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((tab, icon, name) in items) {
            val on = tab == current
            val ink = if (on) p.onStrong else p.ink
            Column(
                Modifier
                    .weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(16.dp)).background(if (on) p.ink else p.paper)
                    .testTag("tab-$tab")
                    .selectable(on, role = Role.Tab) { onOpen(tab) }
                    .padding(vertical = 5.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Icon(icon, null, Modifier.size(22.dp), tint = ink)
                // Le quattro etichette devono restare intere: qui il testo cresce al massimo di un quarto.
                val size = with(LocalDensity.current) { (13.dp * fontScale.coerceIn(1f, 1.15f)).toSp() }
                Text(stringResource(name), color = ink, style = MaterialTheme.typography.labelMedium, fontSize = size, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
