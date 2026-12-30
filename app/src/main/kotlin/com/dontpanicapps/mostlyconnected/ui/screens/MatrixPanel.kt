package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.engine.Arena
import com.dontpanicapps.mostlyconnected.engine.Constraint
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.engine.Marks
import com.dontpanicapps.mostlyconnected.engine.Matrices
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.game.letter
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette

/** Una matrice con le sue intestazioni. Le caselle si adattano allo spazio; senza [onCell] si legge soltanto. */
@Composable
fun MatrixGrid(
    rows: List<String>, cols: List<String>, values: List<List<Int>>,
    modifier: Modifier = Modifier,
    picked: Int = -1,
    wrong: Set<Pair<Int, Int>> = emptySet(),
    onCell: ((Int, Int) -> Unit)? = null,
    onHead: ((Int) -> Unit)? = null,
) {
    val p = LocalPalette.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val byWidth = maxWidth / (cols.size + 1)
        val byHeight = if (maxHeight == Dp.Infinity) byWidth else maxHeight / (rows.size + 1)
        val side = minOf(byWidth, byHeight, 52.dp)
        val big = with(LocalDensity.current) { (side * 0.42f).toSp() }
        @Composable
        fun head(i: Int, text: String) = Box(
            Modifier.size(side).padding(2.dp).then(
                if (onHead == null) Modifier else Modifier.clip(CircleShape).background(if (picked == i) p.primary else p.paper).border(1.dp, p.primary, CircleShape)
                    .testTag("head-$i").clickable(role = Role.Button) { onHead(i) },
            ),
            contentAlignment = Alignment.Center,
        ) { Text(text, color = if (onHead != null && picked == i) p.onStrong else p.primary, fontSize = big, lineHeight = big, style = MaterialTheme.typography.titleMedium) }
        Column {
            Row {
                Box(Modifier.size(side))
                // Per riordinare basta l'intestazione di riga: righe e colonne si muovono insieme.
                cols.forEach { c -> Box(Modifier.size(side), contentAlignment = Alignment.Center) { Text(c, color = p.primary, fontSize = big, lineHeight = big, style = MaterialTheme.typography.titleMedium) } }
            }
            values.forEachIndexed { i, row ->
                Row {
                    head(i, rows[i])
                    row.forEachIndexed { j, x ->
                        val label = stringResource(R.string.cd_cell, rows[i], cols[j], x)
                        val bad = i to j in wrong
                        val shape = RoundedCornerShape(6.dp)
                        Box(
                            Modifier.size(side).padding(1.5.dp).clip(shape)
                                .background(if (x == 0) p.paper else if (x < 0) p.accent.copy(alpha = 0.85f) else p.primary)
                                .border(if (bad) 3.dp else 1.dp, if (bad) p.accent else p.line, shape)
                                .testTag("cell-$i-$j")
                                .then(if (onCell == null) Modifier else Modifier.clickable { onCell(i, j) })
                                .clearAndSetSemantics {
                                    contentDescription = label
                                    if (onCell != null) { role = Role.Button; onClick { onCell(i, j); true } }
                                },
                            contentAlignment = Alignment.Center,
                        ) { Text(if (x < 0) "−${-x}" else "$x", color = if (x == 0) p.faded(0.55f) else p.onStrong, fontSize = big, lineHeight = big, style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }
    }
}

private fun numbers(n: Int) = (1..n).map { "$it" }
private fun letters(n: Int) = (1..n).map(::letter)

/** La matrice di un livello: da riempire, da riordinare o da leggere. */
@Composable
fun LevelMatrix(
    level: Level, marks: Marks, picked: Int, showWrong: Boolean, modifier: Modifier,
    onCell: ((Int, Int) -> Unit)? = null, onHead: ((Int) -> Unit)? = null,
) {
    val n = level.shape.n
    when {
        level.play == Play.READ -> MatrixGrid(numbers(n), numbers(n), level.setting.matrix, modifier)
        level.play == Play.BUILD -> MatrixGrid(numbers(n), numbers(n), Matrices.adjacency(Matrices.unpack(level.shape, level.constraints.first { it.type == ConstraintType.FROM_MATRIX }.v)), modifier)
        Arena.reorders(level) -> {
            val order = Arena.order(level, marks)
            val a = Matrices.adjacency(Arena.graph(level))
            MatrixGrid(
                order.map { "$it" }, order.map { "$it" }, order.map { i -> order.map { j -> a[i - 1][j - 1] } }, modifier,
                picked = order.indexOf(picked), onHead = onHead?.let { f -> { i -> f(order[i]) } },
            )
        }
        else -> {
            val type = level.constraints.first().type
            val sets = level.setting.sets.size
            MatrixGrid(
                if (type == ConstraintType.WRITE_LINE) letters(sets) else numbers(n), if (type == ConstraintType.WRITE_LINE || type == ConstraintType.WRITE_INCIDENCE) letters(sets) else numbers(n),
                Arena.cells(level, marks), modifier, wrong = if (showWrong) Arena.wrongCells(level, marks).toSet() else emptySet(), onCell = onCell,
            )
        }
    }
}

/** Vero se il livello mostra una matrice accanto, o al posto, della rete. */
val Level.hasMatrix: Boolean get() = play == Play.MATRIX || play == Play.READ || constraints.any { it.type == ConstraintType.FROM_MATRIX }

/** I bottoni con cui si risponde a una domanda. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnswerButtons(c: Constraint, n: Int, chosen: Int?, enabled: Boolean, onAnswer: (Int) -> Unit) {
    val p = LocalPalette.current
    val options = when (Matrices.kind(c.type)) {
        Matrices.Answer.YES_NO -> listOf(1 to stringResource(R.string.r_yes), 0 to stringResource(R.string.r_no))
        Matrices.Answer.NODE -> (1..n).map { it to "$it" }
        Matrices.Answer.NUMBER -> (0..if (c.type == ConstraintType.ASK_ZERO_EIGENVALUES || c.type == ConstraintType.ASK_LAPLACIAN_DEGREE) n else 12).map { it to "$it" }
    }
    val node = Matrices.kind(c.type) == Matrices.Answer.NODE
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((value, text) in options) {
            val on = value == chosen
            // I nodi sono tondi, come sulla tavola.
            val shape = if (node) CircleShape else RoundedCornerShape(12.dp)
            Box(
                Modifier.widthIn(min = 46.dp).heightIn(min = 46.dp).clip(shape).background(if (on) p.primary else p.paper).border(1.dp, if (on) p.primary else p.line, shape)
                    .testTag("answer-$value").clickable(enabled = enabled, role = Role.Button) { onAnswer(value) }
                    .clearAndSetSemantics { contentDescription = text; selected = on; role = Role.Button; if (enabled) onClick { onAnswer(value); true } }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) { Text(text, color = if (on) p.onStrong else p.ink, style = MaterialTheme.typography.titleMedium) }
        }
    }
}
