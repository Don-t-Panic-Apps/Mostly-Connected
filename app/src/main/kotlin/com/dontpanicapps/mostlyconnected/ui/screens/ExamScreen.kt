package com.dontpanicapps.mostlyconnected.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.game.Exam
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.AppDialog
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.Ed
import com.dontpanicapps.mostlyconnected.ui.GraphText
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.Mood
import com.dontpanicapps.mostlyconnected.ui.Sheet
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.clock
import com.dontpanicapps.mostlyconnected.ui.constraintText
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette

/** Prima della prova si sceglie quanto è lunga, dopo si legge la correzione. */
@Composable
fun ExamScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val done = state.exam?.takeIf { it.done }
    if (done != null) return Correction(done, state, vm, padding)
    val p = LocalPalette.current
    val open = state.progress.openExam
    Page(padding, stringResource(R.string.exam_title), stringResource(R.string.exam_about), onBack = { vm.back() }) {
        Sheet {
            for (line in listOf(R.string.exam_rule_1, R.string.exam_rule_2, R.string.exam_rule_3)) Body(stringResource(line))
            if (state.progress.bestGrade > 0) Text(stringResource(R.string.exam_best, state.progress.bestGrade), color = p.primary, style = MaterialTheme.typography.titleMedium)
        }
        if (open != null) {
            ActionButton(stringResource(R.string.exam_resume, clock(open.timeLeft)), vm::resumeExam, Modifier.fillMaxWidth().testTag("exam-resume"), strong = true)
            ActionButton(stringResource(R.string.exam_drop), vm::dropExam, Modifier.fillMaxWidth().testTag("exam-drop"))
        } else for ((size, name) in listOf(Exam.SHORT to R.string.exam_short, Exam.LONG to R.string.exam_long))
            ActionButton(stringResource(if (state.busy) R.string.preparing else name, size), { vm.startExam(size) }, Modifier.fillMaxWidth().testTag("exam-$size"), strong = size == Exam.LONG, enabled = !state.busy)
    }
}

@Composable
private fun Correction(e: Exam, state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    Page(padding, stringResource(R.string.exam_result), onBack = { vm.back() }) {
        Sheet(modifier = Modifier.testTag("exam-result")) {
            if (state.progress.settings.mascot) Ed(if (e.grade >= Exam.PASS) Mood.HAPPY else Mood.SAD, 96.dp)
            Text(stringResource(if (e.perfect) R.string.exam_honours else R.string.exam_grade, e.grade), color = p.ink, style = MaterialTheme.typography.displaySmall)
            Body(pluralStringResource(R.plurals.exam_correct, e.correct, e.correct, e.games.size) + " " + stringResource(if (e.grade >= Exam.PASS) R.string.exam_pass else R.string.exam_fail))
            Text(stringResource(R.string.exam_how), color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium)
        }
        e.games.forEachIndexed { i, g ->
            Sheet {
                Text(stringResource(R.string.exam_exercise, i + 1, (e.share(i) * 100).toInt()), color = p.ink, style = MaterialTheme.typography.titleMedium)
                if (g.used > g.total) Text(stringResource(R.string.msg_over_budget, g.level.maxEdges), color = p.accent, style = MaterialTheme.typography.bodyMedium)
                for (c in g.evaluate()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(if (c.ok) AppIcons.Check else AppIcons.Cross, stringResource(if (c.ok) R.string.cd_ok else R.string.cd_wrong), Modifier.size(18.dp), tint = if (c.ok) p.ok else p.accent)
                    GraphText(constraintText(c.constraint), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                }
                ActionButton(stringResource(R.string.exam_review), { vm.examReview(i) }, Modifier.fillMaxWidth().testTag("exam-review-$i"))
            }
        }
        ActionButton(stringResource(R.string.exam_again), vm::openExamPage, Modifier.fillMaxWidth().testTag("exam-again"), strong = true)
    }
}

/** Durante la prova: si va avanti e indietro tra gli esercizi e si consegna. */
@Composable
internal fun ExamBar(e: Exam, vm: AppViewModel) {
    val p = LocalPalette.current
    var asking by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconTile(AppIcons.Back, stringResource(R.string.exam_previous), { vm.examGo(e.at - 1) }, Modifier.testTag("exam-previous"), enabled = e.at > 0)
        Text(stringResource(R.string.exam_position, e.at + 1, e.games.size), Modifier.weight(1f).testTag("exam-position"), color = p.ink, style = MaterialTheme.typography.labelLarge)
        IconTile(AppIcons.Forward, stringResource(R.string.exam_next), { vm.examGo(e.at + 1) }, Modifier.testTag("exam-next"), enabled = e.at < e.games.lastIndex)
        ActionButton(stringResource(R.string.exam_hand_in), { asking = true }, Modifier.testTag("exam-hand-in"), strong = e.at == e.games.lastIndex)
    }
    if (asking) AppDialog(
        onDismiss = { asking = false }, title = stringResource(R.string.exam_hand_in_title),
        confirm = { TextButton({ asking = false; vm.handIn() }, Modifier.testTag("exam-confirm")) { Text(stringResource(R.string.exam_hand_in), color = p.accent, style = MaterialTheme.typography.labelLarge) } },
        dismiss = { TextButton({ asking = false }) { Text(stringResource(R.string.not_now), color = p.ink, style = MaterialTheme.typography.labelLarge) } },
    ) { Text(stringResource(R.string.exam_hand_in_about), style = MaterialTheme.typography.bodyLarge) }
}
