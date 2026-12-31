package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.content.Flashcard
import com.dontpanicapps.mostlyconnected.content.Formula
import com.dontpanicapps.mostlyconnected.engine.Checker
import com.dontpanicapps.mostlyconnected.engine.Evidence
import com.dontpanicapps.mostlyconnected.engine.Arena
import com.dontpanicapps.mostlyconnected.engine.Graph
import com.dontpanicapps.mostlyconnected.engine.Metric
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.engine.Puzzle
import com.dontpanicapps.mostlyconnected.engine.Rule
import com.dontpanicapps.mostlyconnected.game.Decor
import com.dontpanicapps.mostlyconnected.game.Layout
import com.dontpanicapps.mostlyconnected.game.Point
import com.dontpanicapps.mostlyconnected.game.Unlock
import androidx.compose.ui.semantics.semantics
import com.dontpanicapps.mostlyconnected.ui.Dot
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.Scene
import com.dontpanicapps.mostlyconnected.ui.Screen
import com.dontpanicapps.mostlyconnected.ui.Sheet
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.board.Board
import com.dontpanicapps.mostlyconnected.ui.board.BoardModel
import com.dontpanicapps.mostlyconnected.ui.texts
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.dontpanicapps.mostlyconnected.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch

/** Lo scaffale del quaderno: solo le schede già incontrate. Le altre compaiono quando si scoprono. */
@Composable
fun CardShelf(state: UiState, vm: AppViewModel) {
    val p = LocalPalette.current
    val pool = state.progress.pool
    Sheet {
        Body(stringResource(if (pool.isEmpty()) R.string.cards_empty else R.string.cards_about))
        if (pool.isNotEmpty()) {
            val left = remember(state.progress, state.today) { vm.studyWaiting() }
            Text(if (left == 0) stringResource(R.string.cards_all_known) else stringResource(R.string.cards_left, left), Modifier.testTag("cards-left"), color = p.primary, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(stringResource(R.string.cards_browse), { vm.browseCards() }, Modifier.weight(1f).testTag("cards-browse"))
                ActionButton(stringResource(R.string.cards_review), { vm.study() }, Modifier.weight(1f).testTag("cards-review"), strong = true)
            }
        }
    }
    for (w in 1..Content.worlds.size) {
        val metrics = Metric.entries.filter { it.world == w && it in pool }
        if (metrics.isEmpty()) continue
        Heading(stringResource(worldName(w)))
        for (pair in metrics.chunked(2)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (m in pair) Thumbnail(m, m in state.progress.known, Unlock.Card(m).key in state.progress.fresh, Modifier.weight(1f)) { vm.browseCards(m) }
            if (pair.size == 1) Box(Modifier.weight(1f))
        }
    }
}

@Composable
private fun Thumbnail(m: Metric, known: Boolean, fresh: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    val card = Content.flashcards(stringResource(R.string.locale)).getValue(m)
    Column(
        modifier.clip(shape).background(p.paper).border(1.dp, p.line, shape)
            .testTag("flash-${m.key}").clickable(role = Role.Button, onClick = onClick),
    ) {
        Scene(card.ground, card.layers, 160f, Modifier.fillMaxWidth().aspectRatio(1.6f))
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(m.texts.title), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.labelMedium)
            if (fresh) Dot()
            else if (known) Icon(AppIcons.Check, stringResource(R.string.cards_know), Modifier.size(18.dp), tint = p.ok)
        }
    }
}

@Composable
fun FlashcardsScreen(screen: Screen.Cards, state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val pager = rememberPagerState(screen.start) { screen.deck.size }
    val scope = rememberCoroutineScope()
    var flipped by rememberSaveable { mutableStateOf(false) }
    // Ogni scheda si presenta dal lato del disegno.
    LaunchedEffect(pager.currentPage) { flipped = false; vm.cardShown(screen.deck[pager.currentPage]) }
    Box(Modifier.fillMaxSize().background(p.ground).padding(padding), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconTile(AppIcons.Back, stringResource(R.string.back), { vm.back() })
                Text(stringResource(R.string.cards_section), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.cards_position, pager.currentPage + 1, screen.deck.size), color = p.faded(0.85f), style = MaterialTheme.typography.labelLarge)
            }
            HorizontalPager(pager, Modifier.weight(1f).testTag("cards"), contentPadding = PaddingValues(horizontal = 16.dp), pageSpacing = 12.dp) { i ->
                FlipCard(Content.flashcards(stringResource(R.string.locale)).getValue(screen.deck[i]), flipped && i == pager.currentPage) { flipped = !flipped }
            }
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(stringResource(R.string.cards_previous), { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }, Modifier.weight(1f).testTag("card-previous"), enabled = pager.currentPage > 0)
                ActionButton(stringResource(R.string.cards_next), { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }, Modifier.weight(1f).testTag("card-next"), strong = true, enabled = pager.currentPage < screen.deck.lastIndex)
            }
        }
    }
}

@Composable
private fun FlipCard(card: Flashcard, flipped: Boolean, onFlip: () -> Unit) {
    val p = LocalPalette.current
    val angle by animateFloatAsState(if (flipped) 180f else 0f, if (LocalReducedMotion.current) snap() else tween(420), label = "giro")
    val back = angle > 90f
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier.fillMaxSize().graphicsLayer { rotationY = angle; cameraDistance = 14f * density }
            .clip(shape).background(p.paper).border(1.dp, p.line, shape).testTag("card-${card.metric.key}")
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.cards_flip), onClick = onFlip),
    ) {
        // Il retro è già ruotato: va rigirato, altrimenti si leggerebbe allo specchio.
        Box(Modifier.fillMaxSize().graphicsLayer { rotationY = if (back) 180f else 0f }) { if (back) Back(card, onFlip) else Front(card) }
    }
}

@Composable
private fun Front(card: Flashcard) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize()) {
        Scene(card.ground, card.layers, 160f, Modifier.fillMaxWidth().aspectRatio(1.6f))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(worldName(card.metric.world)), color = p.primary, style = MaterialTheme.typography.labelLarge)
            Text(stringResource(card.metric.texts.title), color = p.ink, style = MaterialTheme.typography.displaySmall)
            Text(card.simple, color = p.ink, style = MaterialTheme.typography.bodyLarge)
        }
        Text(stringResource(R.string.cards_flip), Modifier.fillMaxWidth().padding(bottom = 14.dp), color = p.faded(0.8f), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Back(card: Flashcard, onFlip: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { CardAnswer(card, onFlip) }
}

/** Il retro di una scheda: definizione, formula, legenda ed esempio. */
@Composable
internal fun CardAnswer(card: Flashcard, onFlip: () -> Unit = {}) {
    val p = LocalPalette.current
    val evidence = remember(card) { card.level?.let { l -> Puzzle.evidence(l, l.answer, l.constraints.lastIndex, explain = true) } ?: card.checks.firstOrNull()?.let { Checker.evidence(Graph(card.shape, card.edges), it) } ?: Evidence() }
    val positions = remember(card) { card.level?.layout?.takeIf { it.isNotEmpty() }?.map { Point(it.first, it.second) } ?: Layout.arrange(card.shape, card.edges) }
    val drawn = remember(card) { card.level?.takeIf { it.rule == Rule.REWIRE }?.let { Arena.drawn(it, it.answer) } ?: card.edges }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(card.metric.texts.title), color = p.ink, style = MaterialTheme.typography.headlineMedium)
        Label(R.string.cards_definition)
        Text(card.definition, color = p.ink, style = MaterialTheme.typography.bodyLarge)
        FormulaBox(card.formula, stringResource(card.metric.texts.formula))
        Legend(card.legend)
        card.exercise?.let { e ->
            Label(R.string.cards_exercise)
            Text(e.text, color = p.ink, style = MaterialTheme.typography.bodyLarge)
            FormulaBox(e.formula, stringResource(if (card.metric == Metric.CONDUCTANCE) R.string.sum_conductance else R.string.sum_modularity))
            Legend(e.legend)
        }
        Label(R.string.cards_example)
        // La tavola dell'esempio si guarda soltanto: i tocchi girano la scheda.
        Box(Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp)).background(p.ground).clearAndSetSemantics { contentDescription = card.example }) {
            if (card.level?.play != Play.READ) Board(BoardModel(card.shape, drawn, positions, 0, evidence, decor = card.level?.let { Decor.of(it, it.answer) } ?: Decor()), { }, { _, _ -> }, { _, _ -> }, Modifier.fillMaxSize())
            else LevelMatrix(card.level!!, card.level!!.answer, 0, false, Modifier.fillMaxSize().padding(8.dp))
            Box(Modifier.matchParentSize().clickable(interactionSource = null, indication = null, onClick = onFlip))
        }
        card.level?.takeIf { it.play == Play.MATRIX }?.let { LevelMatrix(it, it.answer, 0, false, Modifier.fillMaxWidth().height(44.dp * (it.shape.n + 1)).clearAndSetSemantics { }) }
        Text(card.example, color = p.ink, style = MaterialTheme.typography.bodyLarge)
        Label(R.string.cards_simple)
        Text(card.simple, color = p.ink, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Label(text: Int) = Text(stringResource(text), color = LocalPalette.current.primary, style = MaterialTheme.typography.labelLarge)

/** Il significato di ogni simbolo della formula, uno per riga. */
@Composable
internal fun Legend(items: List<Pair<String, String>>) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().testTag("legend"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((symbol, meaning) in items) Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.widthIn(min = 56.dp, max = 150.dp).horizontalScroll(rememberScrollState())) { MathLine(remember(symbol) { Formula.parse(symbol) }, 16.sp) }
            Text(meaning, Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// --- Formule --------------------------------------------------------------------------------

/** Una formula impaginata. Il lettore di schermo legge [spoken]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormulaBox(source: String, spoken: String) {
    val p = LocalPalette.current
    val pieces = remember(source) { split(Formula.parse(source)) }
    // Le formule lunghe sono più piccole, così si leggono senza scorrere.
    val size = remember(source) { if (pieces.maxOf { length(it) } > 26) 16.sp else 19.sp }
    FlowRow(
        Modifier.fillMaxWidth().background(p.ground, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp).testTag("formula")
            .clearAndSetSemantics { contentDescription = spoken },
        verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        // Ogni pezzo va a capo da solo; scorre soltanto se non basta la larghezza, con i caratteri molto grandi.
        for (piece in pieces) Box(Modifier.horizontalScroll(rememberScrollState())) { MathLine(piece, size) }
    }
}

/** Quanti caratteri affiancati, circa. */
private fun length(f: Formula): Int = when (f) {
    is Formula.Text -> f.text.length
    is Formula.Line -> f.parts.sumOf { length(it) }
    is Formula.Fraction -> maxOf(length(f.top), length(f.bottom))
    is Formula.Script -> length(f.base) + maxOf(f.below?.let { length(it) } ?: 0, f.above?.let { length(it) } ?: 0) / 2
    is Formula.Sum -> maxOf(2, (f.below?.let { length(it) } ?: 0) / 2)
}

/** Dove la formula può andare a capo: agli spazi tripli, che separano due affermazioni. */
private fun split(line: Formula.Line): List<Formula.Line> {
    val out = mutableListOf<MutableList<Formula>>(mutableListOf())
    var spaces = 0
    for (f in line.parts) {
        if (f == Formula.Text(" ", false)) spaces++ else {
            if (spaces >= 3) out += mutableListOf<Formula>()
            spaces = 0
        }
        out.last() += f
    }
    return out.map { Formula.Line(it) }
}

@Composable
internal fun MathLine(line: Formula.Line, size: TextUnit) = Row(verticalAlignment = Alignment.CenterVertically) { for (f in line.parts) MathPart(f, size) }

@Composable
private fun MathText(text: String, size: TextUnit, italic: Boolean) = Text(
    text, color = LocalPalette.current.ink, fontSize = size, lineHeight = size * 1.2f, fontFamily = FontFamily.Serif,
    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, softWrap = false, maxLines = 1,
)

@Composable
private fun MathPart(f: Formula, size: TextUnit) {
    val small = if (size.value > 12f) size * 0.68f else size
    when (f) {
        is Formula.Text -> MathText(f.text, size, f.italic)
        is Formula.Line -> MathLine(f, size)
        is Formula.Fraction -> Column(Modifier.width(IntrinsicSize.Max).padding(horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val inner = if (size.value > 15f) size * 0.88f else size
            MathLine(f.top, inner)
            Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.5.dp).background(LocalPalette.current.ink))
            MathLine(f.bottom, inner)
        }
        is Formula.Sum -> Column(Modifier.padding(horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            f.above?.let { MathLine(it, small) }
            MathText("∑", size * 1.45f, italic = false)
            f.below?.let { MathLine(it, small) }
        }
        is Formula.Script -> Row(verticalAlignment = Alignment.CenterVertically) {
            MathPart(f.base, size)
            // Apice e pedice si staccano dal centro della riga in proporzione al carattere.
            Column {
                f.above?.let { Box(Modifier.shift(-size.value * if (f.below == null) 0.32f else 0.06f)) { MathLine(it, small) } }
                f.below?.let { Box(Modifier.shift(size.value * if (f.above == null) 0.32f else 0.06f)) { MathLine(it, small) } }
            }
        }
    }
}

private fun Modifier.shift(sp: Float) = graphicsLayer { translationY = sp.sp.toPx() }
