package com.dontpanicapps.mostlyconnected.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.Constraint
import com.dontpanicapps.mostlyconnected.engine.ConstraintType
import com.dontpanicapps.mostlyconnected.engine.Edge
import com.dontpanicapps.mostlyconnected.engine.Matrices
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Reading
import com.dontpanicapps.mostlyconnected.game.letter
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val Slot = Regex("\\{(\\w+)\\}")

/**
 * Sostituisce i segnaposto di un testo: `{1}`, `{a}` e `{b}` diventano un nodo disegnato, `{v}`,
 * `{r}` e `{arcs}` un valore in evidenza.
 */
fun fill(text: String, a: Int = 0, b: Int = 0, v: String = "", r: String = "", arcs: String = "", d: String = "", p: String = "", q: String = "", s: String = ""): AnnotatedString =
    buildAnnotatedString {
        var from = 0
        for (m in Slot.findAll(text)) {
            append(text.substring(from, m.range.first))
            from = m.range.last + 1
            when (val key = m.groupValues[1]) {
                "a" -> node(a)
                "b" -> node(b)
                "v" -> strong(v)
                "r" -> strong(r)
                "arcs" -> strong(arcs)
                "d" -> strong(d)
                "p" -> strong(p)
                "q" -> strong(q)
                // a e b come frazione o come numeri: qui non sono nodi.
                "s" -> strong(s)
                "x" -> strong("$a")
                "y" -> strong("$b")
                // Gruppi, opinioni e iperarchi si indicano con una lettera.
                "A" -> strong(letter(a))
                "B" -> strong(letter(b))
                "V" -> strong(letter(v.toInt()))
                else -> node(key.toInt())
            }
        }
        append(text.substring(from))
    }

private fun AnnotatedString.Builder.node(i: Int) = appendInlineContent("n$i", "$i")
private fun AnnotatedString.Builder.strong(s: String) = withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(s) }

private fun nodeBadges(background: Color, ink: Color, size: TextUnit) = (1..12).associate { i ->
    "n$i" to InlineTextContent(Placeholder(1.4.em, 1.3.em, PlaceholderVerticalAlign.TextCenter)) {
        Box(Modifier.fillMaxSize().background(background, CircleShape), contentAlignment = Alignment.Center) {
            Text("$i", color = ink, fontSize = size * 0.84f, lineHeight = size, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Testo che può contenere nodi disegnati. */
@Composable
fun GraphText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = LocalPalette.current.ink,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    val p = LocalPalette.current
    Text(
        text, modifier, color = color, style = style, textAlign = align, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        inlineContent = nodeBadges(p.ink, p.onStrong, if (style.fontSize.isSpecified) style.fontSize else 16.sp),
    )
}

@Composable
fun constraintText(c: Constraint, short: Boolean = false): AnnotatedString {
    val (long, brief) = c.type.texts
    if (c.type == ConstraintType.COMPONENTS && c.v == 1 && !short) return AnnotatedString(stringResource(R.string.c_connected))
    if (c.type == ConstraintType.COMPONENTS && c.v == 1) return AnnotatedString(stringResource(R.string.s_connected))
    if (c.type == ConstraintType.BRIDGES && c.v == 0) return AnnotatedString(stringResource(R.string.c_no_bridges))
    return fill(
        stringResource(if (short) brief else long), c.a, c.b, "${c.v}", ratio(c.p, c.q),
        pluralStringResource(R.plurals.arcs, c.v, c.v), decimal(c.p.toDouble() / c.q), "${c.p}", "${c.q}", "${c.a}/${c.b}",
    )
}

fun pairName(e: Edge) = "${e.u}–${e.v}"

fun ratio(p: Int, q: Int) = if (q == 1 || p == 0) "$p" else "$p/$q"

/** I decimali seguono la lingua dei testi, non quella del telefono. */
@Composable
fun decimal(x: Double): String = decimal(x, Locale.forLanguageTag(stringResource(R.string.locale)))

fun decimal(x: Double, locale: Locale): String =
    NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 3 }.format(x)

/** La risposta a una domanda sulla matrice. */
@Composable
fun answerText(c: Constraint, value: Int): String =
    if (Matrices.kind(c.type) == Matrices.Answer.YES_NO) stringResource(if (value == 1) R.string.r_yes else R.string.r_no) else "$value"

/** Il valore attuale di un vincolo, in parole. */
@Composable
fun readingText(c: Constraint, r: Reading): String = when (r) {
    is Reading.Count -> if (c.type.play == Play.READ) answerText(c, r.value) else "${r.value}"
    is Reading.Ratio -> ratio(r.p, r.q)
    is Reading.Decimal -> decimal(r.value)
    is Reading.Ranked ->
        if (abs(r.value - r.best) < Checker.EPS) decimal(r.value)
        else stringResource(if (r.best > r.value) R.string.r_ranked_max else R.string.r_ranked_min, decimal(r.value), decimal(r.best))
    is Reading.YesNo -> stringResource(
        when (c.type) {
            ConstraintType.PATH, ConstraintType.DIRECTED_PATH -> if (r.holds) R.string.r_exists else R.string.r_not_exists
            ConstraintType.ACYCLIC -> if (r.holds) R.string.r_acyclic else R.string.r_cycle
            ConstraintType.MIN_CUT -> if (r.holds) R.string.r_yes else R.string.r_still_linked
            ConstraintType.IS_BIPARTITE -> if (r.holds) R.string.r_yes else R.string.r_odd_cycle
            else -> if (r.holds) R.string.r_yes else R.string.r_no
        },
    )
    Reading.Infinite -> stringResource(
        when (c.type) {
            ConstraintType.ECCENTRICITY, ConstraintType.DIAMETER, ConstraintType.AVERAGE_DISTANCE, ConstraintType.AVERAGE_DISTANCE_MAX -> R.string.r_disconnected
            ConstraintType.HYPER_DISTANCE -> R.string.r_no_walk
            ConstraintType.GREEDY_STEPS -> R.string.r_stuck
            else -> R.string.r_unreachable
        },
    )
    Reading.ComponentTooSmall -> stringResource(R.string.r_too_small)
    Reading.MissingEdge -> stringResource(R.string.r_missing_edge)
    Reading.Undefined -> stringResource(if (c.metric == Metric.HOMOPHILY) R.string.r_undefined_types else R.string.r_undefined)
    Reading.AlreadyLinked -> stringResource(R.string.r_already_linked)
    is Reading.Pair -> pairName(r.edge) + ": " + readingText(c, r.score)
    Reading.Missing -> stringResource(R.string.r_missing)
    is Reading.Failing -> if (r.count == 0) stringResource(R.string.r_yes) else pluralStringResource(
        when (c.type) {
            ConstraintType.STRONG_CLOSURE -> R.plurals.r_violations
            ConstraintType.PROPER, ConstraintType.SETTLED -> R.plurals.r_conflicts
            ConstraintType.PAIRING -> R.plurals.r_clashes
            ConstraintType.FLOW -> R.plurals.r_leaks
            ConstraintType.COMPLEX -> R.plurals.r_parts
            ConstraintType.RESIST -> R.plurals.r_weak
            ConstraintType.WRITE_BLOCKS -> R.plurals.r_blocks
            ConstraintType.CLIQUE_COMMUNITIES -> R.plurals.r_communities
            ConstraintType.FROM_MATRIX -> R.plurals.r_arcs_to_fix
            ConstraintType.WRITE_ADJACENCY, ConstraintType.WRITE_SQUARE, ConstraintType.WRITE_LAPLACIAN, ConstraintType.WRITE_INCIDENCE, ConstraintType.WRITE_LINE -> R.plurals.r_cells
            else -> R.plurals.r_to_fix
        },
        r.count, r.count,
    )
    is Reading.WrongCut -> stringResource(R.string.r_wrong_cut, r.index)
    Reading.TooFewNeighbours -> stringResource(R.string.r_few_neighbours)
}

fun clock(seconds: Double): String {
    val s = seconds.toInt().coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}
