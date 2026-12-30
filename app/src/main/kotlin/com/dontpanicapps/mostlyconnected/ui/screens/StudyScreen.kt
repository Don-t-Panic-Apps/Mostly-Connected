package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.content.Formula
import com.dontpanicapps.mostlyconnected.game.Ask
import com.dontpanicapps.mostlyconnected.game.Fsrs
import com.dontpanicapps.mostlyconnected.game.Grade
import com.dontpanicapps.mostlyconnected.game.Question
import com.dontpanicapps.mostlyconnected.game.Study
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.Ed
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.Mood
import com.dontpanicapps.mostlyconnected.ui.Scene
import com.dontpanicapps.mostlyconnected.ui.Sheet
import com.dontpanicapps.mostlyconnected.ui.StudyState
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.texts
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette

/** Il ripasso delle schede: quiz a scelta multipla, oppure schede da girare. Quando torna ogni scheda lo decide FSRS-6. */
@Composable
fun StudyScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val s = state.study
    Box(Modifier.fillMaxSize().background(p.ground).padding(padding), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconTile(AppIcons.Back, stringResource(R.string.back), { vm.back() })
                Text(stringResource(R.string.cards_review), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.headlineMedium)
                if (s.queue.isNotEmpty()) Text(stringResource(R.string.study_left, s.queue.size), Modifier.testTag("study-left"), color = p.faded(0.85f), style = MaterialTheme.typography.labelLarge)
            }
            if (s.queue.isEmpty()) Finished(state, s, vm)
            else Session(state, s, vm)
        }
    }
}

/** La scheda in corso: come si ripassa, la domanda e i voti. */
@Composable
private fun ColumnScope.Session(state: UiState, s: StudyState, vm: AppViewModel) {
    ProgressBar(s.done / (s.done + s.queue.size).toFloat())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((quiz, name) in listOf(true to R.string.study_quiz, false to R.string.study_flip))
            Choice(stringResource(name), state.progress.settings.quiz == quiz, Modifier.weight(1f).testTag("study-quiz-$quiz")) { vm.studyMode(quiz) }
    }
    // Ogni scheda riparte dall'alto.
    val scroll = remember(s.queue.first(), s.queue.size, s.done) { ScrollState(0) }
    Column(Modifier.weight(1f).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val q = s.question
        if (q != null) QuizBody(q, s.picked, vm::answerQuiz) else FlipBody(s)
    }
    Grades(state, s, vm)
}

@Composable
private fun QuizBody(q: Question, picked: Int, onPick: (Int) -> Unit) {
    val p = LocalPalette.current
    val cards = Content.flashcards(stringResource(R.string.locale))
    val card = cards.getValue(q.metric)
    val name = stringResource(q.metric.texts.title)
    Sheet {
        Text(
            when (q.ask) {
                Ask.NAME -> stringResource(R.string.ask_name)
                Ask.NAME_OF_FORMULA -> stringResource(R.string.ask_name_of_formula)
                Ask.FORMULA -> stringResource(R.string.ask_formula, name)
                Ask.SYMBOL -> stringResource(R.string.ask_symbol, name)
                Ask.EXAMPLE -> stringResource(R.string.ask_example, name)
            },
            Modifier.testTag("question"), color = p.ink, style = MaterialTheme.typography.titleLarge,
        )
        when (q.ask) {
            Ask.NAME -> {
                Scene(card.ground, card.layers, 160f, Modifier.fillMaxWidth(0.6f).aspectRatio(1.6f).clip(RoundedCornerShape(14.dp)))
                Text(card.simple, color = p.ink, style = MaterialTheme.typography.bodyLarge)
            }
            Ask.NAME_OF_FORMULA -> FormulaBox(card.formula, stringResource(q.metric.texts.formula))
            Ask.SYMBOL -> {
                FormulaBox(card.formula, stringResource(q.metric.texts.formula))
                Box(Modifier.background(p.primary.copy(alpha = 0.14f), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 8.dp)) { MathLine(remember(q.symbol) { Formula.parse(q.symbol) }, 20.sp) }
            }
            Ask.FORMULA, Ask.EXAMPLE -> Unit
        }
    }
    for (i in 0 until q.size) Option(q, i, picked) { onPick(i) }
    if (picked >= 0) Sheet(modifier = Modifier.testTag("explanation").semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(stringResource(if (picked == q.right) R.string.quiz_right else R.string.quiz_wrong), color = if (picked == q.right) p.ok else p.accent, style = MaterialTheme.typography.titleMedium)
        Text(name, color = p.ink, style = MaterialTheme.typography.titleLarge)
        Text(card.definition, color = p.ink, style = MaterialTheme.typography.bodyLarge)
        if (q.ask != Ask.SYMBOL && q.ask != Ask.NAME_OF_FORMULA) FormulaBox(card.formula, stringResource(q.metric.texts.formula))
        Legend(card.legend)
    }
}

/** Una risposta possibile. Dopo la scelta si vede qual era quella giusta: spunta e bordo, non solo colore. */
@Composable
private fun Option(q: Question, i: Int, picked: Int, onClick: () -> Unit) {
    val p = LocalPalette.current
    val cards = Content.flashcards(stringResource(R.string.locale))
    val answered = picked >= 0
    val right = i == q.right
    val edge = if (!answered) p.line else if (right) p.ok else if (i == picked) p.accent else p.line
    val said = if (!answered) "" else if (right) stringResource(R.string.quiz_right) else if (i == picked) stringResource(R.string.quiz_wrong) else ""
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape).background(p.paper).border(if (answered && (right || i == picked)) 2.5.dp else 1.dp, edge, shape)
            .testTag("option-$i").clickable(enabled = !answered, role = Role.Button) { onClick() }.semantics(mergeDescendants = true) { stateDescription = said }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.weight(1f)) {
            when (q.ask) {
                Ask.SYMBOL -> Text(q.meanings[i], color = p.ink, style = MaterialTheme.typography.bodyLarge)
                Ask.EXAMPLE -> Text(cards.getValue(q.options[i]).example, color = p.ink, style = MaterialTheme.typography.bodyLarge)
                // La formula scorre di lato se non basta la larghezza.
                Ask.FORMULA -> Box(Modifier.horizontalScroll(rememberScrollState())) { MathLine(remember(q.options[i]) { Formula.parse(cards.getValue(q.options[i]).formula) }, 15.sp) }
                else -> Text(stringResource(q.options[i].texts.title), color = p.ink, style = MaterialTheme.typography.titleMedium)
            }
        }
        if (answered && right) Icon(AppIcons.Check, null, Modifier.size(22.dp), tint = p.ok)
        else if (i == picked) Icon(AppIcons.Cross, null, Modifier.size(20.dp), tint = p.accent)
    }
}

@Composable
private fun FlipBody(s: StudyState) {
    val card = Content.flashcards(stringResource(R.string.locale)).getValue(s.queue.first())
    val p = LocalPalette.current
    if (s.shown) Sheet { CardAnswer(card) }
    else Sheet {
        Scene(card.ground, card.layers, 160f, Modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(16.dp)))
        Text(stringResource(card.metric.texts.title), color = p.ink, style = MaterialTheme.typography.displaySmall)
        Text(stringResource(R.string.study_think), color = p.ink, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Il pulsante che serve in questo momento. */
@Composable
private fun Grades(state: UiState, s: StudyState, vm: AppViewModel) {
    val p = LocalPalette.current
    val q = s.question
    when {
        q == null && !s.shown -> ActionButton(stringResource(R.string.study_show), vm::showAnswer, Modifier.fillMaxWidth().testTag("study-show"), strong = true)
        q != null && s.picked < 0 -> Text(stringResource(R.string.study_pick), Modifier.fillMaxWidth(), color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        q != null && s.picked != q.right -> ActionButton(stringResource(R.string.study_again_soon), { vm.grade(Grade.AGAIN) }, Modifier.fillMaxWidth().testTag("grade-AGAIN"), strong = true)
        else -> Rating(state, s, vm, all = q == null)
    }
}

/** I voti, ognuno con il giorno in cui la scheda tornerebbe. Con il quiz «Non la so» non serve: la risposta era giusta. */
@Composable
private fun Rating(state: UiState, s: StudyState, vm: AppViewModel, all: Boolean) {
    val p = LocalPalette.current
    val metric = s.queue.first()
    Text(stringResource(R.string.study_how), Modifier.fillMaxWidth(), color = p.ink, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((g, name) in listOf(Grade.AGAIN to R.string.grade_again, Grade.HARD to R.string.grade_hard, Grade.GOOD to R.string.grade_good, Grade.EASY to R.string.grade_easy)) if (all || g != Grade.AGAIN) {
            val shape = RoundedCornerShape(14.dp)
            val days = remember(metric, g, state.progress.memory) { Fsrs.review(state.progress.memory[metric], g, s.day).let { it.due - s.day } }
            Column(
                Modifier.weight(1f).heightIn(min = 56.dp).clip(shape).background(if (g == Grade.GOOD) p.primary else p.paper).border(1.dp, if (g == Grade.GOOD) p.primary else p.line, shape)
                    .testTag("grade-$g").clickable(role = Role.Button) { vm.grade(g) }.semantics(mergeDescendants = true) { }.padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                val ink = if (g == Grade.GOOD) p.onStrong else p.ink
                Text(stringResource(name), color = ink, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                Text(if (days == 0) stringResource(R.string.study_soon) else pluralStringResource(R.plurals.study_days, days, days), color = ink, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun Finished(state: UiState, s: StudyState, vm: AppViewModel) {
    val p = LocalPalette.current
    Column(Modifier.verticalScroll(rememberScrollState())) { Sheet(modifier = Modifier.testTag("study-done")) {
        if (state.progress.settings.mascot) Ed(Mood.HAPPY, 110.dp)
        Text(stringResource(if (s.done > 0) R.string.study_done else R.string.study_nothing), color = p.ink, style = MaterialTheme.typography.headlineMedium)
        if (s.done > 0) Text(pluralStringResource(R.plurals.study_count, s.done, s.done), color = p.ink, style = MaterialTheme.typography.bodyLarge)
        val waiting = Study.queue(state.progress, s.day).size
        val next = Study.next(state.progress, s.day)
        if (waiting == 0 && next != null) Text(if (next <= 1) stringResource(R.string.study_tomorrow) else pluralStringResource(R.plurals.study_next, next, next), color = p.ink, style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(R.string.study_about), color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium)
        ActionButton(stringResource(R.string.study_close), { vm.back() }, Modifier.fillMaxWidth().testTag("study-close"), strong = true)
        if (waiting == 0 && state.progress.memory.isNotEmpty()) ActionButton(stringResource(R.string.study_extra), { vm.study(extra = true) }, Modifier.fillMaxWidth().testTag("study-extra"))
    } }
}
