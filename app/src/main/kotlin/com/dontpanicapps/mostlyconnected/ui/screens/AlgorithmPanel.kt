package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.engine.Algorithm
import com.dontpanicapps.mostlyconnected.engine.Evidence
import com.dontpanicapps.mostlyconnected.engine.Step
import com.dontpanicapps.mostlyconnected.engine.StepNote
import com.dontpanicapps.mostlyconnected.game.Decor
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.GraphText
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.fill
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import kotlinx.coroutines.delay

@get:StringRes
val Algorithm.title: Int
    get() = when (this) {
        Algorithm.VISIT -> R.string.alg_visit
        Algorithm.PEELING -> R.string.alg_peeling
        Algorithm.COLOURS -> R.string.alg_colours
        Algorithm.RANK -> R.string.alg_rank
        Algorithm.SPLITS -> R.string.alg_splits
        Algorithm.LABELS -> R.string.alg_labels
    }

@get:StringRes
internal val StepNote.text: Int
    get() = when (this) {
        StepNote.VISIT_START -> R.string.step_visit_start
        StepNote.VISIT_NODE -> R.string.step_visit_node
        StepNote.VISIT_NOTHING -> R.string.step_visit_nothing
        StepNote.VISIT_END -> R.string.step_visit_end
        StepNote.PEEL_START -> R.string.step_peel_start
        StepNote.PEEL_NODE -> R.string.step_peel_node
        StepNote.PEEL_CORE -> R.string.step_peel_core
        StepNote.PEEL_END -> R.string.step_peel_end
        StepNote.COLOUR_START -> R.string.step_colour_start
        StepNote.COLOUR_NODE -> R.string.step_colour_node
        StepNote.COLOUR_END -> R.string.step_colour_end
        StepNote.RANK_START -> R.string.step_rank_start
        StepNote.RANK_ROUND -> R.string.step_rank_round
        StepNote.RANK_END -> R.string.step_rank_end
        StepNote.SPLIT_START -> R.string.step_split_start
        StepNote.SPLIT_CUT -> R.string.step_split_cut
        StepNote.SPLIT_PARTS -> R.string.step_split_parts
        StepNote.SPLIT_END -> R.string.step_split_end
        StepNote.LABEL_START -> R.string.step_label_start
        StepNote.LABEL_CHANGE -> R.string.step_label_change
        StepNote.LABEL_KEEP -> R.string.step_label_keep
        StepNote.LABEL_END -> R.string.step_label_end
    }

/** Pieno il nodo di turno, cerchiati quelli in attesa. Se nessuno è di turno, pieni quelli che restano. */
internal fun decorOf(s: Step) = Decor(groups = s.groups, chosen = s.active.ifEmpty { s.reached }, removed = s.removed - s.active, cut = s.cut)
internal fun evidenceOf(s: Step) = Evidence(nodes = if (s.active.isEmpty()) emptyList() else (s.reached - s.active).toList(), edges = s.lit.toList(), nodeValues = s.values, edgeValues = s.traffic)

/** Scelta dell'algoritmo e comandi: indietro, avanti, oppure da solo. */
@Composable
internal fun AlgorithmPanel(steps: List<Step>, state: UiState, vm: AppViewModel) {
    val p = LocalPalette.current
    val b = state.lab.bench
    val at = b.step.coerceIn(steps.indices)
    val step = steps[at]
    var playing by remember(b.algorithm, steps) { mutableStateOf(false) }
    LaunchedEffect(playing, at) {
        if (!playing) return@LaunchedEffect
        if (at == steps.lastIndex) { playing = false; return@LaunchedEffect }
        delay(1100)
        vm.algorithmStep(at + 1, steps.lastIndex)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (a in Algorithm.entries) if (a.metric in state.progress.pool) {
                val into = remember { BringIntoViewRequester() }
                if (b.algorithm == a) LaunchedEffect(a) { into.bringIntoView() }
                Choice(stringResource(a.title), b.algorithm == a, Modifier.bringIntoViewRequester(into).testTag("alg-$a")) { vm.pickAlgorithm(a) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconTile(AppIcons.Undo, stringResource(R.string.alg_restart), { playing = false; vm.algorithmStep(0, steps.lastIndex) }, enabled = at > 0)
            IconTile(AppIcons.Back, stringResource(R.string.lab_step_less), { playing = false; vm.algorithmStep(at - 1, steps.lastIndex) }, Modifier.testTag("step-back"), enabled = at > 0)
            Text(stringResource(R.string.alg_step, at, steps.lastIndex), Modifier.weight(1f).testTag("step-count"), color = p.ink, style = MaterialTheme.typography.titleMedium)
            IconTile(AppIcons.Play, stringResource(if (playing) R.string.alg_pause else R.string.alg_play), { playing = !playing }, Modifier.testTag("step-play"), enabled = at < steps.lastIndex, active = playing)
            IconTile(AppIcons.Forward, stringResource(R.string.lab_step_more), { playing = false; vm.algorithmStep(at + 1, steps.lastIndex) }, Modifier.testTag("step-next"), enabled = at < steps.lastIndex)
        }
        GraphText(
            fill(stringResource(step.note.text), step.a, step.b, "${step.v}"),
            Modifier.heightIn(min = 66.dp).padding(horizontal = 8.dp).testTag("step-text").semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyLarge,
        )
        if (b.algorithm.hasSource) Note(R.string.alg_source_hint)
    }
}
