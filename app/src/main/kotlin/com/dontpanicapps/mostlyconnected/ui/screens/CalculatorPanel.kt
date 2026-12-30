package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.engine.Constraint
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.game.Calculator
import com.dontpanicapps.mostlyconnected.game.GameState
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.decimal
import com.dontpanicapps.mostlyconnected.ui.texts
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** La regola del conto: quella scelta, se ne chiede uno, altrimenti la prima che lo chiede. */
private fun rule(g: GameState): Constraint? =
    (g.level.constraints.getOrNull(g.selected)?.takeIf { Calculator.helps(it.type) } ?: g.level.constraints.firstOrNull { Calculator.helps(it.type) })

/** La formula da seguire con i tasti. Alcune regole chiedono un conto diverso da quello della loro scheda, o più esplicito. */
@Composable
private fun formula(g: GameState, c: Constraint): String = stringResource(
    when (c.type) {
        // Le coppie possibili dipendono dal tipo di rete.
        ConstraintType.DENSITY -> if (g.level.shape.directed) R.string.sum_density_directed else if (g.level.shape.sideA.isNotEmpty()) R.string.sum_density_bipartite else c.metric.texts.formula
        ConstraintType.SAME_TYPE -> R.string.sum_same_type
        ConstraintType.HOMOPHILIC, ConstraintType.HETEROPHILIC -> R.string.sum_mixing
        ConstraintType.MODULARITY -> R.string.sum_modularity
        ConstraintType.AVERAGE_CLUSTERING_MIN -> R.string.sum_average_clustering
        else -> c.metric.texts.formula
    },
).replace('/', Calculator.DIVIDE)

private val Keys = listOf("789÷⌫", "456×(", "123−)", "0.C+=")

/** La calcolatrice: in alto la formula che serve, poi il conto con il risultato dal vivo, poi i tasti. */
@Composable
fun CalculatorPanel(state: UiState, g: GameState, vm: AppViewModel) {
    val p = LocalPalette.current
    val point = DecimalFormatSymbols.getInstance(Locale.forLanguageTag(stringResource(R.string.locale))).decimalSeparator
    val sums = state.sums
    Column(
        Modifier.fillMaxWidth().background(p.paper, RoundedCornerShape(20.dp)).padding(8.dp).testTag("calculator-panel"),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            rule(g)?.let { c ->
                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                    Text(stringResource(c.metric.texts.title), color = p.primary, style = MaterialTheme.typography.labelMedium)
                    Text(formula(g, c), color = p.ink, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            }
            val help = stringResource(R.string.calc_help)
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button) { vm.explainCalculator() }.semantics { contentDescription = help },
                contentAlignment = Alignment.Center,
            ) { Text("?", color = p.primary, style = MaterialTheme.typography.titleLarge) }
            IconTile(AppIcons.Cross, stringResource(R.string.calc_close), { vm.calculator(false) }, Modifier.testTag("calculator-close"))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(Modifier.weight(1f).heightIn(min = 48.dp).background(p.ground, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                val scroll = rememberScrollState()
                LaunchedEffect(sums.text, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
                Text(
                    sums.text.map { c -> if (c == Calculator.POINT) point else c }.joinToString("").ifEmpty { "0" },
                    Modifier.horizontalScroll(scroll).testTag("calculator-text"), color = if (sums.text.isEmpty()) p.faded(0.5f) else p.ink, style = MaterialTheme.typography.titleMedium, softWrap = false,
                )
                Text(result(sums), Modifier.testTag("calculator-result").semantics { liveRegion = LiveRegionMode.Polite }, color = p.primary, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
            // I numeri della rete che si sta costruendo.
            if (g.level.setting.matrix.isEmpty()) for ((name, n) in listOf(R.string.calc_nodes to g.level.shape.n, R.string.calc_edges to g.edges.size)) if (n > 0) {
                val label = stringResource(name, n)
                Box(
                    Modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, p.primary, RoundedCornerShape(12.dp)).testTag(if (name == R.string.calc_nodes) "insert-nodes" else "insert-edges")
                        .clickable(role = Role.Button) { vm.insert(n) }.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(label, color = p.primary, style = MaterialTheme.typography.labelMedium) }
            }
        }
        for (row in Keys) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (key in row) Key(key, point, Modifier.weight(1f)) { vm.press(key) }
        }
    }
}

@Composable
private fun Key(key: Char, point: Char, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(11.dp)
    val strong = key == Calculator.EQUALS
    val number = key.isDigit() || key == Calculator.POINT
    val label = when (key) {
        Calculator.BACK -> stringResource(R.string.calc_back)
        Calculator.CLEAR -> stringResource(R.string.clear)
        Calculator.DIVIDE -> stringResource(R.string.calc_divide)
        Calculator.TIMES -> stringResource(R.string.calc_times)
        else -> if (key == Calculator.POINT) "$point" else "$key"
    }
    Box(
        modifier.height(44.dp).clip(shape).background(if (strong) p.primary else if (number) p.ground else p.primary.copy(alpha = 0.14f))
            .testTag("key-$key").clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        val ink: Color = if (strong) p.onStrong else if (number) p.ink else p.primary
        if (key == Calculator.BACK) Icon(AppIcons.Erase, null, Modifier.size(24.dp), tint = ink)
        else Text(if (key == Calculator.POINT) "$point" else "$key", color = ink, style = MaterialTheme.typography.titleLarge)
    }
}

/** Il risultato come frazione, come nelle regole, e come numero decimale. */
@Composable
private fun result(c: Calculator): String {
    if (c.byZero) return stringResource(R.string.calc_by_zero)
    val v = c.value ?: return " "
    val minus = if (v.p.signum() < 0) "−" else ""
    if (v.whole) return "= $minus${v.p.abs()}"
    val x = v.toDouble()
    val exact = abs(x * 1000 - (x * 1000).roundToLong()) < 1e-9
    return "= $minus${v.p.abs()}/${v.q} ${if (exact) "=" else "≈"} ${decimal(x).replace("-", "−")}"
}

/** La spiegazione, la prima volta che serve un conto e ogni volta che la si chiede. Intanto il tempo è fermo. */
@Composable
fun CalculatorIntro(g: GameState, vm: AppViewModel) {
    val p = LocalPalette.current
    AlertDialog(
        onDismissRequest = { vm.calculatorExplained(false) },
        modifier = Modifier.testTag("calculator-intro"),
        containerColor = p.paper, titleContentColor = p.ink, textContentColor = p.ink,
        icon = { Icon(AppIcons.Calculator, null, Modifier.size(34.dp), tint = p.primary) },
        title = { Text(stringResource(R.string.calc_title), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rule(g)?.let { c ->
                    Column(Modifier.fillMaxWidth().background(p.ground, RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(c.metric.texts.title), color = p.primary, style = MaterialTheme.typography.labelLarge)
                        Text(formula(g, c), style = MaterialTheme.typography.titleMedium)
                        // Il consiglio della scheda vale per le reti semplici.
                        if (!g.level.shape.directed && g.level.shape.sideA.isEmpty()) Text(stringResource(c.metric.texts.tip), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                for (line in listOf(R.string.calc_step_1, R.string.calc_step_2, R.string.calc_step_3, R.string.calc_step_4)) Text(stringResource(line), style = MaterialTheme.typography.bodyLarge)
            }
        },
        confirmButton = { TextButton({ vm.calculatorExplained(true) }, Modifier.testTag("calculator-try")) { Text(stringResource(R.string.calc_try), color = p.accent, style = MaterialTheme.typography.labelLarge) } },
        dismissButton = { TextButton({ vm.calculatorExplained(false) }) { Text(stringResource(R.string.tut_close), color = p.ink, style = MaterialTheme.typography.labelLarge) } },
    )
}
