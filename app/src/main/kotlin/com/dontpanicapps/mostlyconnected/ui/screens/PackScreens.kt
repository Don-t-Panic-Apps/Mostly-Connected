package com.dontpanicapps.mostlyconnected.ui.screens

import android.content.ClipboardManager
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.engine.Level
import com.dontpanicapps.mostlyconnected.game.Attempt
import com.dontpanicapps.mostlyconnected.game.Pack
import com.dontpanicapps.mostlyconnected.game.Share
import com.dontpanicapps.mostlyconnected.game.Workshelf
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.AppIcons
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.IconTile
import com.dontpanicapps.mostlyconnected.ui.MetricIcon
import com.dontpanicapps.mostlyconnected.ui.Notice
import com.dontpanicapps.mostlyconnected.ui.Qr
import com.dontpanicapps.mostlyconnected.ui.Sharing
import com.dontpanicapps.mostlyconnected.ui.Sheet
import com.dontpanicapps.mostlyconnected.ui.UiState
import com.dontpanicapps.mostlyconnected.ui.board.Board
import com.dontpanicapps.mostlyconnected.ui.board.BoardModel
import com.dontpanicapps.mostlyconnected.ui.constraintText
import com.dontpanicapps.mostlyconnected.ui.GraphText
import com.dontpanicapps.mostlyconnected.ui.clock
import com.dontpanicapps.mostlyconnected.ui.texts
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import com.google.zxing.client.android.Intents
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

@Composable
private fun packTitle(k: Pack) = k.title.ifBlank { stringResource(R.string.pack_untitled) }

/** Il nome di un livello fuori dal viaggio: mondo e numero, oppure "creato da te". */
@Composable
internal fun levelName(l: Level, mine: Boolean = true): String =
    if (Workshelf.isOwn(l)) stringResource(if (mine) R.string.level_own else R.string.level_custom)
    else stringResource(R.string.level_name, stringResource(worldName(Content.worldOf(l.id))), l.id.substringAfter('-').toInt())

@Composable
private fun Field(value: String, label: String, tag: String, max: Int, onChange: (String) -> Unit) {
    val p = LocalPalette.current
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value, { onChange(it.take(max)) }, Modifier.fillMaxWidth().testTag(tag), label = { Text(label) }, singleLine = true, textStyle = MaterialTheme.typography.titleMedium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = p.ink, unfocusedTextColor = p.ink, focusedBorderColor = p.primary, unfocusedBorderColor = p.line,
            focusedLabelColor = p.primary, unfocusedLabelColor = p.faded(0.8f), cursorColor = p.primary,
        ),
    )
}

/** Raccolte create e ricevute, livelli propri, e i modi per aprirne una nuova. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PacksScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) vm.receive { Qr.read(context, uri) } }
    val scan = rememberLauncherForActivityResult(ScanContract()) { r ->
        r.contents?.let(vm::receive) ?: if (r.originalIntent?.hasExtra(Intents.Scan.MISSING_CAMERA_PERMISSION) == true) vm.notice(Notice.NO_CAMERA) else Unit
    }
    val prompt = stringResource(R.string.packs_prompt)
    val camera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    Page(padding, stringResource(R.string.packs_title), stringResource(R.string.packs_about), onBack = { vm.back() }) {
        ActionButton(stringResource(R.string.packs_new), vm::openBuilder, Modifier.fillMaxWidth().testTag("pack-new"), strong = true)
        Sheet {
            Heading(stringResource(R.string.packs_open))
            Body(stringResource(R.string.packs_open_about))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (camera) ActionButton(stringResource(R.string.packs_scan), {
                    scan.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setBeepEnabled(false).setOrientationLocked(false).setPrompt(prompt))
                }, Modifier.testTag("pack-scan"))
                ActionButton(stringResource(R.string.packs_image), { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.testTag("pack-image"))
                ActionButton(stringResource(R.string.packs_paste), {
                    val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                    if (clip.isNullOrBlank()) vm.notice(Notice.NOT_FOUND) else vm.receive(clip)
                }, Modifier.testTag("pack-paste"))
            }
        }
        for ((mine, title) in listOf(false to R.string.packs_received, true to R.string.packs_mine)) {
            val list = state.progress.packs.filter { it.mine == mine }
            if (list.isEmpty()) continue
            Heading(stringResource(title))
            for (k in list) Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.paper).testTag("pack-${k.id}").clickable(role = Role.Button) { vm.openPack(k.id) }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(packTitle(k), color = p.ink, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (mine && k.report && k.received.isNotEmpty()) pluralStringResource(R.plurals.pack_reports, k.received.size, k.received.size)
                        else stringResource(R.string.pack_progress, k.won, k.levels.size),
                        color = p.primary, style = MaterialTheme.typography.labelMedium,
                    )
                }
                Icon(AppIcons.Forward, null, Modifier.size(20.dp), tint = p.ink)
            }
        }
        Heading(stringResource(R.string.own_title))
        if (state.progress.ownLevels.isEmpty()) Body(stringResource(R.string.own_empty))
        for (l in state.progress.ownLevels) Sheet {
            Rules(l)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(stringResource(R.string.own_try), { vm.tryLevel(l) }, Modifier.weight(1f))
                ActionButton(stringResource(R.string.own_share), { vm.createPack("", listOf(l), report = false) }, Modifier.weight(1f).testTag("own-share"), strong = true)
                IconTile(AppIcons.Clear, stringResource(R.string.own_delete), { vm.deleteLevel(l.id) })
            }
        }
    }
}

/** Le regole di un livello, con dimensione e limite di archi. */
@Composable
private fun Rules(l: Level) {
    val p = LocalPalette.current
    Text(stringResource(if (l.shape.directed) R.string.budget_directed else R.string.budget, l.shape.n, l.maxEdges), color = p.ink, style = MaterialTheme.typography.titleMedium)
    for (c in l.constraints) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricIcon(c.metric, 24.dp)
        GraphText(constraintText(c, short = true), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun PackScreen(id: String, state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    val k = state.progress.pack(id) ?: return PacksScreen(state, vm, padding)
    val context = LocalContext.current
    Page(padding, packTitle(k), onBack = { vm.back() }) {
        if (k.mine) ShareSheet(Share.link(k), packTitle(k), stringResource(R.string.pack_message, packTitle(k), Share.link(k)), stringResource(R.string.pack_footer))
        Sheet {
            Text(stringResource(R.string.pack_progress, k.won, k.levels.size), color = p.primary, style = MaterialTheme.typography.titleMedium)
            k.levels.forEachIndexed { i, l -> LevelRow(i, levelName(l, k.mine), l, k.results[i]) { vm.playPack(k.id, i) } }
        }
        if (k.report && !k.mine) SendReport(k, state, vm)
        if (k.report && k.mine) Sheet {
            Heading(stringResource(R.string.reports_title))
            if (k.received.isEmpty()) Body(stringResource(R.string.reports_empty))
            for (r in k.received) Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) { }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(r.name, Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(clock(r.results.sumOf { it.seconds }.toDouble()), color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium)
                Text("${r.won}/${r.results.size}", color = p.ink, style = MaterialTheme.typography.titleMedium)
            }
            if (k.received.isNotEmpty()) {
                val head = stringResource(R.string.reports_csv)
                val name = packTitle(k)
                ActionButton(stringResource(R.string.reports_export), { Sharing.csv(context, reportsCsv(k, head), name) }, Modifier.fillMaxWidth().testTag("reports-export"))
                Text(stringResource(R.string.reports_note), color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium)
            }
        }
        var armed by remember { mutableStateOf(false) }
        ActionButton(stringResource(if (armed) R.string.set_reset_confirm else R.string.pack_delete), { if (armed) vm.deletePack(k.id) else armed = true }, Modifier.fillMaxWidth().testTag("pack-delete"))
    }
}

/** Una riga per persona e per livello: si apre con qualunque foglio di calcolo. */
internal fun reportsCsv(k: Pack, head: String): String = buildString {
    append(head).append('\n')
    // Un nome che inizia con = + - @ diventerebbe una formula.
    fun cell(s: String) = "\"" + (if (s.firstOrNull() in listOf('=', '+', '-', '@')) "'" else "") + s.replace("\"", "\"\"") + "\""
    for (r in k.received) r.results.forEachIndexed { i, a -> append(listOf(cell(r.name), i + 1, if (a.won) 1 else 0, a.seconds, a.tries, a.hints).joinToString(",")).append('\n') }
}

@Composable
private fun LevelRow(i: Int, name: String, l: Level, a: Attempt?, onPlay: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(12.dp)).testTag("pack-level-$i").clickable(role = Role.Button, onClick = onPlay).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("${i + 1}", color = p.primary, style = MaterialTheme.typography.titleLarge)
        Column(Modifier.weight(1f)) {
            Text(name, color = p.ink, style = MaterialTheme.typography.labelLarge)
            Text(l.metrics.sorted().map { stringResource(it.texts.title) }.joinToString(", "), color = p.faded(0.85f), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (a?.won == true) Icon(AppIcons.Check, stringResource(R.string.cd_ok), Modifier.size(22.dp), tint = p.ok)
        else Icon(AppIcons.Forward, null, Modifier.size(20.dp), tint = p.ink)
    }
}

/** QR in vista e i due modi di mandarlo. */
@Composable
private fun ShareSheet(link: String, title: String, message: String, footer: String) {
    val context = LocalContext.current
    val p = LocalPalette.current
    val card = remember(link, title, footer) { Qr.card(context, link, title, footer) }
    Sheet {
        val label = stringResource(R.string.cd_qr, title)
        Image(card.asImageBitmap(), null, Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(14.dp)).testTag("qr").semantics { contentDescription = label })
        if (link.length > Qr.COMFORTABLE) Text(stringResource(R.string.qr_dense), color = p.accent, style = MaterialTheme.typography.bodyMedium)
        ActionButton(stringResource(R.string.share_image), { Sharing.image(context, card, message, title) }, Modifier.fillMaxWidth().testTag("share-image"), strong = true)
        ActionButton(stringResource(R.string.share_link), { Sharing.text(context, message) }, Modifier.fillMaxWidth().testTag("share-link"))
    }
}

/** Chi ha ricevuto la raccolta decide se, come e con quale nome mandare il risultato. */
@Composable
private fun SendReport(k: Pack, state: UiState, vm: AppViewModel) {
    var name by rememberSaveable { mutableStateOf(state.progress.profile.name) }
    var shown by rememberSaveable { mutableStateOf(false) }
    Sheet {
        Heading(stringResource(R.string.report_title))
        Body(stringResource(R.string.report_about))
        Field(name, stringResource(R.string.report_name), "report-name", Pack.MAX_NAME) { name = it; shown = false }
        ActionButton(stringResource(R.string.report_make), { shown = true }, Modifier.fillMaxWidth().testTag("report-make"), strong = !shown, enabled = name.isNotBlank() && k.results.isNotEmpty())
    }
    if (!shown || name.isBlank()) return
    val link = remember(k.results, name) { vm.reportLink(k.id, name) } ?: return
    val title = name.trim() + " · " + packTitle(k)
    ShareSheet(link, title, stringResource(R.string.report_message, packTitle(k), k.won, k.levels.size, link), stringResource(R.string.report_footer))
}

/** Si sceglie cosa mettere nella raccolta: livelli propri e livelli dei mondi già aperti. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuilderScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val p = LocalPalette.current
    var title by rememberSaveable { mutableStateOf("") }
    var report by rememberSaveable { mutableStateOf(false) }
    // L'ordine in cui si toccano è l'ordine in cui si giocheranno.
    var chosen by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var world by rememberSaveable { mutableIntStateOf(0) }
    val own = state.progress.ownLevels.associateBy { it.id }
    fun toggle(id: String) { chosen = if (id in chosen) chosen - id else if (chosen.size < Pack.MAX_LEVELS) chosen + id else chosen }
    Page(padding, stringResource(R.string.packs_new), onBack = { vm.back() }) {
        Field(title, stringResource(R.string.builder_name), "builder-title", Pack.MAX_TITLE) { title = it }
        Text(stringResource(R.string.builder_count, chosen.size, Pack.MAX_LEVELS), color = p.primary, style = MaterialTheme.typography.titleMedium)
        if (own.isNotEmpty()) Sheet {
            Heading(stringResource(R.string.own_title))
            for (l in state.progress.ownLevels) Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(if (l.id in chosen) 2.5.dp else 1.dp, if (l.id in chosen) p.primary else p.line, RoundedCornerShape(12.dp))
                    .testTag("builder-${l.id}").toggleable(l.id in chosen, role = Role.Checkbox) { toggle(l.id) }.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) { Rules(l) }
        }
        Sheet {
            Heading(stringResource(R.string.builder_journey))
            Body(stringResource(R.string.builder_journey_about))
            for (w in state.progress.openWorlds) {
                val n = Content.worlds[w - 1].levels.count { it.id in chosen }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).testTag("builder-world-$w").clickable(role = Role.Button) { world = if (world == w) 0 else w }.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(worldName(w)), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.labelLarge)
                    if (n > 0) Text("$n", color = p.primary, style = MaterialTheme.typography.titleMedium)
                }
                if (world == w) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Content.worlds[w - 1].levels.forEachIndexed { i, l ->
                        val name = levelName(l)
                        Choice("${i + 1}", l.id in chosen, Modifier.testTag("builder-${l.id}").semantics { contentDescription = name }) { toggle(l.id) }
                    }
                }
            }
        }
        Sheet { Toggle(stringResource(R.string.builder_report), stringResource(R.string.builder_report_about), report) { report = it } }
        ActionButton(
            stringResource(R.string.builder_create), { vm.createPack(title, chosen.mapNotNull { own[it] ?: Content.level(it) }, report) },
            Modifier.fillMaxWidth().testTag("builder-create"), strong = true, enabled = chosen.isNotEmpty(),
        )
    }
}

/** Dalla rete disegnata nel laboratorio a un livello: si scelgono le regole tra quelle vere. */
@Composable
fun EditorScreen(state: UiState, vm: AppViewModel, padding: PaddingValues) {
    val e = state.editor ?: return
    val p = LocalPalette.current
    val level = remember(e) { e.level }
    Page(padding, stringResource(R.string.editor_title), stringResource(R.string.editor_about), onBack = { vm.back() }) {
        Board(
            BoardModel(e.shape, e.edges, e.positions, enabled = false, look = state.progress.settings.look, style = state.progress.settings.board),
            onTap = {}, onLink = { _, _ -> }, onMove = { _, _ -> }, modifier = Modifier.fillMaxWidth().height(230.dp),
        )
        Sheet {
            Heading(stringResource(R.string.editor_rules, e.chosen.size, Workshelf.MAX_RULES))
            for (c in e.rules) {
                val on = c in e.chosen
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).border(if (on) 2.5.dp else 1.dp, if (on) p.primary else p.line, RoundedCornerShape(12.dp))
                        .testTag("rule-${c.type.key}").toggleable(on, role = Role.Checkbox) { vm.toggleRule(c) }.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricIcon(c.metric, 26.dp)
                    GraphText(constraintText(c), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    if (on) Icon(AppIcons.Check, null, Modifier.size(20.dp), tint = p.primary)
                }
            }
            ActionButton(stringResource(R.string.editor_more), vm::moreRules, Modifier.fillMaxWidth().testTag("editor-more"))
        }
        Sheet {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconTile(AppIcons.Minus, stringResource(R.string.editor_fewer), { vm.spareEdges(e.spare - 1) }, enabled = e.spare > 0)
                Text(stringResource(R.string.editor_budget, e.edges.size + e.spare, e.edges.size), Modifier.weight(1f), color = p.ink, style = MaterialTheme.typography.bodyLarge)
                IconTile(AppIcons.Plus, stringResource(R.string.editor_greater), { vm.spareEdges(e.spare + 1) })
            }
        }
        if (level != null && Workshelf.isTooEasy(level)) Text(stringResource(R.string.editor_easy), Modifier.testTag("editor-easy"), color = p.accent, style = MaterialTheme.typography.bodyLarge)
        ActionButton(stringResource(R.string.own_try), vm::tryEdited, Modifier.fillMaxWidth().testTag("editor-try"), enabled = level != null)
        ActionButton(stringResource(R.string.editor_save), vm::saveEdited, Modifier.fillMaxWidth().testTag("editor-save"), strong = true, enabled = level != null)
    }
}
