package com.dontpanicapps.mostlyconnected.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.dontpanicapps.mostlyconnected.content.Content
import com.dontpanicapps.mostlyconnected.data.Codec
import com.dontpanicapps.mostlyconnected.engine.Algorithm
import com.dontpanicapps.mostlyconnected.engine.Play
import com.dontpanicapps.mostlyconnected.game.Achievement
import com.dontpanicapps.mostlyconnected.game.Exam
import com.dontpanicapps.mostlyconnected.game.LabTool
import com.dontpanicapps.mostlyconnected.game.Nudge
import com.dontpanicapps.mostlyconnected.game.Pack
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.game.Received
import com.dontpanicapps.mostlyconnected.game.Report
import com.dontpanicapps.mostlyconnected.game.Attempt
import com.dontpanicapps.mostlyconnected.game.Share
import com.dontpanicapps.mostlyconnected.remind.Reminder
import com.dontpanicapps.mostlyconnected.ui.screens.reportsCsv
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "it-w360dp-h640dp-xhdpi")
class ShareScreensTest {
    @get:Rule
    val rule = createComposeRule()
    private val app: Context = ApplicationProvider.getApplicationContext()

    private fun launch(progress: Progress = progressAt(30), store: MemoryStore = MemoryStore(progress)): AppViewModel {
        val vm = AppViewModel(store, background = Dispatchers.Unconfined, date = { LocalDate.of(2027, 1, 1) })
        rule.setContent { Root(vm) }
        rule.waitForIdle()
        return vm
    }

    private fun tap(tag: String) { rule.onNodeWithTag(tag).performScrollTo().performClick(); rule.waitForIdle() }

    @Test
    fun `il QR disegnato si rilegge, anche rimpicciolito e compresso`() {
        val packs = listOf(Pack("Compito uno", Content.levels.take(3), true), Pack("Un titolo molto lungo che va a capo su due righe", Content.levels.take(20)))
        for (k in packs) {
            val card = Qr.card(app, Share.link(k), k.title, "Inquadra il QR")
            assertEquals(Share.link(k), Qr.read(card))
            val small = Bitmap.createScaledBitmap(card, card.width / 2, card.height / 2, true)
            val chat = java.io.ByteArrayOutputStream().also { small.compress(Bitmap.CompressFormat.JPEG, 70, it) }.toByteArray().let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }
            assertEquals(Share.link(k), Qr.read(chat))
        }
        assertNull(Qr.read(Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }))
    }

    @Test
    fun `senza una rete il pulsante spiega cosa manca`() {
        val vm = launch()
        vm.openTab(Tab.LAB); rule.waitForIdle()
        repeat(60) { if (vm.state.value.lab.edges.isNotEmpty()) vm.state.value.lab.edges.first().let { vm.labLink(it.u, it.v) } }
        rule.waitForIdle()
        assertTrue(vm.state.value.lab.edges.isEmpty())
        rule.onNodeWithTag("lab-make").performClick(); rule.waitForIdle()
        assertEquals(Notice.NO_NETWORK, vm.state.value.notice)
        assertEquals(Screen.Tabs, vm.state.value.screen)
        rule.onNodeWithTag("notice").assertExists()
        vm.noticeSeen(); vm.labRandom(); rule.waitForIdle()
        rule.onNodeWithTag("lab-make").performClick(); rule.waitForIdle()
        assertEquals(Screen.Editor, vm.state.value.screen)
    }

    @Test
    fun `si crea un livello, lo si prova e lo si condivide come immagine`() {
        val vm = launch()
        vm.openTab(Tab.LAB); rule.waitForIdle()
        rule.onNodeWithTag("lab-make").performClick(); rule.waitForIdle()
        assertEquals(Screen.Editor, vm.state.value.screen)
        rule.onNodeWithTag("editor-save").performScrollTo().assertIsNotEnabled()
        for (c in vm.state.value.editor!!.rules.take(3)) tap("rule-${c.type.key}")
        assertEquals(3, vm.state.value.editor!!.chosen.size)
        val kept = vm.state.value.editor!!.chosen
        tap("editor-more")
        assertTrue("Le regole scelte restano", vm.state.value.editor!!.rules.containsAll(kept))
        tap("editor-try")
        vm.state.value.game!!.level.solution.forEach { vm.link(it.u, it.v) }
        vm.verify(); rule.waitForIdle()
        assertTrue("Provarlo non dà stelle", vm.state.value.progress.stars == progressAt(30).stars)
        vm.leaveGame(); rule.waitForIdle()
        assertEquals("Si torna a modificarlo", Screen.Editor, vm.state.value.screen)
        tap("editor-save")
        assertTrue(Achievement.AUTHOR in vm.state.value.progress.achievements)
        tap("own-share")
        rule.onNodeWithTag("qr").assertExists()
        tap("share-image")
        val sent = shadowOf(app as android.app.Application).nextStartedActivity.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("image/png", sent.type)
        val uri = sent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)!!
        val pack = vm.state.value.progress.packs.single()
        assertEquals("L'immagine contiene la raccolta", pack.id, (Share.read(Qr.read(app, uri)!!) as Received.Levels).pack.id)
        assertTrue(Share.link(pack) in sent.getStringExtra(Intent.EXTRA_TEXT)!!)
    }

    @Test
    fun `una raccolta si riceve, si gioca e il risultato torna indietro`() {
        val teacher = Pack("Compito", Content.levels.take(2), report = true, mine = true)
        val vm = launch(Progress())
        app.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("", "Ecco: ${Share.link(teacher)}"))
        vm.openPacks(); rule.waitForIdle()
        tap("pack-paste")
        assertEquals(Screen.PackPage(teacher.id), vm.state.value.screen)
        tap("pack-level-0")
        assertEquals("Prima la lezione che manca", Screen.Card, vm.state.value.screen)
        while (vm.state.value.screen == Screen.Card) vm.closeCard()
        vm.state.value.game!!.level.solution.forEach { vm.link(it.u, it.v) }
        vm.verify(); rule.waitForIdle()
        assertTrue(vm.state.value.progress.stars.isEmpty())
        rule.onNodeWithTag("primary").performClick(); rule.waitForIdle()
        assertEquals("Si passa al livello dopo", 1, vm.state.value.game!!.tag)
        while (vm.state.value.screen == Screen.Card) vm.closeCard()
        vm.leaveGame(); rule.waitForIdle()
        assertEquals(Screen.PackPage(teacher.id), vm.state.value.screen)
        rule.onNodeWithTag("report-make").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithTag("report-name").performScrollTo().performTextInput("Ada"); rule.waitForIdle()
        rule.onNodeWithTag("report-make").performScrollTo().assertIsEnabled()
        tap("report-make")
        val link = vm.reportLink(teacher.id, "Ada")!!
        val back = Progress().withPack(teacher).withReport(teacher.id, (Share.read(link) as Received.Result).report)!!
        assertEquals(listOf("Ada" to 1), back.packs[0].received.map { it.name to it.won })
    }

    @Test
    fun `i risultati arrivano a chi li ha chiesti, gli altri avvisi si leggono`() {
        val pack = Pack("Compito", Content.levels.take(2), report = true, mine = true)
        val vm = launch(progressAt(5).withPack(pack))
        vm.receive(Share.link(pack, Report("Ada", listOf(Attempt(true, 30, 1), Attempt())))); rule.waitForIdle()
        assertEquals(Notice.REPORT_IN, vm.state.value.notice)
        rule.onNodeWithTag("notice").assertIsDisplayed()
        vm.noticeSeen(); rule.waitForIdle()
        rule.onNodeWithTag("reports-export").performScrollTo().assertIsDisplayed()
        assertEquals("a\n\"Ada\",1,1,30,1,0\n\"Ada\",2,0,0,0,0\n", reportsCsv(vm.state.value.progress.packs[0], "a"))
        assertTrue("Un nome non diventa una formula", "\"'=1+1\"" in reportsCsv(pack.copy(received = listOf(Report("=1+1", listOf(Attempt(), Attempt())))), "a"))
        val stranger = Pack("Altra", Content.levels.take(1), report = true)
        vm.receive(Share.link(stranger, Report("Bob", listOf(Attempt()))))
        assertEquals(Notice.REPORT_LOST, vm.state.value.notice)
        vm.receive("ciao"); assertEquals(Notice.NOT_FOUND, vm.state.value.notice)
        vm.receive(Share.link(stranger).dropLast(6)); assertEquals(Notice.BROKEN, vm.state.value.notice)
    }

    @Test
    fun `una partita in corso non si perde quando arriva un link`() {
        val vm = launch()
        vm.playDaily(); vm.tick(20.0)
        vm.receive(Share.link(Pack("Compito", Content.levels.take(1))))
        assertNull(vm.state.value.game)
        assertNotNull(vm.state.value.progress.openDaily)
    }

    @Test
    fun `una raccolta si compone con i livelli del viaggio`() {
        val vm = launch()
        vm.openPacks(); rule.waitForIdle()
        tap("pack-new")
        rule.onNodeWithTag("builder-create").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithTag("builder-title").performScrollTo().performTextInput("Prima settimana")
        tap("builder-world-1"); tap("builder-1-3"); tap("builder-1-1"); tap("builder-create")
        val k = vm.state.value.progress.packs.single()
        assertEquals("Prima settimana" to listOf("1-3", "1-1"), k.title to k.levels.map { it.id })
        tap("pack-delete"); tap("pack-delete")
        assertTrue(vm.state.value.progress.packs.isEmpty())
    }

    @Test
    fun `la prova d'esame si fa, si interrompe, si consegna e si rivede`() {
        val store = MemoryStore(progressAt(30))
        val vm = launch(store = store)
        tap("exam"); tap("exam-${Exam.SHORT}")
        assertEquals(3, vm.state.value.exam!!.games.size)
        rule.onNodeWithTag("hint").assertDoesNotExist(); rule.onNodeWithTag("verify").assertDoesNotExist()
        // Alcune reti partono già disegnate: si toccano solo gli archi che cambiano.
        fun solve() {
            val g = vm.state.value.game!!; val l = g.level
            if (l.play == Play.BUILD) (g.edges.filter { it !in l.solution } + l.solution.filter { it !in g.edges }).forEach { vm.link(it.u, it.v) } else vm.answer(l)
        }
        solve(); vm.tick(10.0)
        vm.openCard(vm.state.value.game!!.level.constraints[0].metric, CardOrigin.LEVEL_HELP)
        assertEquals("Le schede sarebbero un aiuto", Screen.Play, vm.state.value.screen)
        rule.onNodeWithTag("exam-next").performClick(); rule.waitForIdle()
        vm.back(); rule.waitForIdle()
        val kept = Codec.progress(store.progressJson).openExam!!
        assertEquals(1, kept.at); assertEquals(10.0, kept.elapsed, 1.0)
        tap("exam"); tap("exam-resume")
        solve(); vm.examGo(2); rule.waitForIdle()
        rule.onNodeWithTag("exam-hand-in").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("exam-confirm").performClick(); rule.waitForIdle()
        assertTrue(vm.state.value.exam!!.correct >= 2)
        rule.onNodeWithTag("exam-result").assertIsDisplayed()
        assertEquals(vm.state.value.exam!!.grade, vm.state.value.progress.bestGrade)
        assertNull(vm.state.value.progress.openExam)
        tap("exam-review-2")
        assertFalse(vm.state.value.game!!.playing)
        vm.reveal(); rule.waitForIdle()
        rule.onNodeWithTag("exam-back").performClick(); rule.waitForIdle()
        assertEquals("Si torna alla correzione", Screen.ExamPage, vm.state.value.screen)
        rule.onNodeWithTag("exam-result").assertExists()
        assertEquals("Tre esercizi nel registro", 3, store.rows.count { ",exam," in it })
    }

    /** Un esercizio per ogni modo di giocare: con la sua soluzione, ognuno vale per intero. */
    @Test
    fun `ogni tipo di esercizio risolto vale tutto`() {
        val games = Play.entries.map { p -> com.dontpanicapps.mostlyconnected.game.Game.exam(Content.levels.first { it.play == p }) }
        val vm = launch(progressAt(30).copy(openExam = Exam(games, limit = 9000)))
        vm.resumeExam()
        for (i in games.indices) { vm.examGo(i); val l = vm.state.value.game!!.level; if (l.play == Play.BUILD) l.solution.forEach { vm.link(it.u, it.v) } else vm.answer(l) }
        vm.handIn(); rule.waitForIdle()
        assertEquals(emptyList<Play>(), games.indices.filter { vm.state.value.exam!!.share(it) < 1.0 }.map { games[it].play })
        assertEquals(Exam.TOP, vm.state.value.exam!!.grade)
    }

    @Test
    fun `finito il tempo la prova si consegna da sola`() {
        val vm = launch()
        vm.openExamPage(); vm.startExam(Exam.SHORT)
        vm.tick(vm.state.value.exam!!.limit + 1.0); rule.waitForIdle()
        assertTrue(vm.state.value.exam!!.done)
        rule.onNodeWithTag("exam-result").assertIsDisplayed()
    }

    @Test
    fun `gli algoritmi si seguono passo per passo`() {
        val vm = launch(progressAt(280))
        for (a in Algorithm.entries) {
            vm.openAlgorithm(a); rule.waitForIdle()
            rule.onNodeWithTag("step-back").performScrollTo().assertIsNotEnabled()
            var n = 0
            while (runCatching { rule.onNodeWithTag("step-next").assertIsEnabled() }.isSuccess && n++ < 120) { rule.onNodeWithTag("step-next").performClick(); rule.waitForIdle() }
            assertTrue("$a", n in 2..119)
            rule.onNodeWithTag("step-back").assertIsEnabled()
        }
        assertTrue(Achievement.STEP_BY_STEP in vm.state.value.progress.achievements)
        vm.pickAlgorithm(Algorithm.VISIT); vm.labTap(4)
        assertEquals(4 to 0, vm.state.value.lab.bench.let { it.source to it.step })
    }

    @Test
    fun `gli algoritmi compaiono con la loro misura`() {
        val vm = launch(Progress())
        vm.labTool(LabTool.ALGORITHMS)
        assertEquals("Chiuso all'inizio", LabTool.MEASURES, vm.state.value.lab.bench.tool)
    }

    @Test
    fun `il registro scrive una riga per partita`() {
        val store = MemoryStore(progressAt(5))
        val vm = launch(store = store)
        vm.play("1-2"); while (vm.state.value.screen == Screen.Card) vm.closeCard()
        vm.state.value.game!!.level.solution.forEach { vm.link(it.u, it.v) }
        vm.verify(); vm.leaveGame()
        vm.play("1-3"); while (vm.state.value.screen == Screen.Card) vm.closeCard()
        vm.leaveGame()
        assertEquals("Vinta una volta; aperta e chiusa non conta", 1, store.rows.size)
        vm.play("1-3"); while (vm.state.value.screen == Screen.Card) vm.closeCard()
        vm.link(1, 2); vm.leaveGame()
        assertTrue("lasciato" in store.rows.last())
        var out = ""
        vm.exportLog({ out = it }) { }
        assertEquals(3, out.trim().lines().size)
        vm.reset(); assertTrue(store.rows.isEmpty())
    }

    @Test
    fun `il promemoria parte all'ora scelta`() {
        assertEquals(60, Reminder.wait(18, LocalDateTime.of(2027, 1, 1, 17, 0)).toMinutes())
        assertEquals(24 * 60, Reminder.wait(18, LocalDateTime.of(2027, 1, 1, 18, 0)).toMinutes())
        val vm = AppViewModel(MemoryStore(), background = Dispatchers.Unconfined, remind = { calls += it.reminder to it.reminderHour })
        vm.settings { it.copy(sound = false) }; assertTrue("Altre impostazioni non lo toccano", calls.isEmpty())
        vm.settings { it.copy(reminder = true) }; vm.settings { it.copy(reminderHour = 21) }; vm.settings { it.copy(reminder = false) }
        assertEquals(listOf(true to 18, true to 21, false to 21), calls)
        // La notifica si vede solo con il permesso, e nella lingua scelta.
        val notes = shadowOf(app.getSystemService(android.app.NotificationManager::class.java))
        Reminder.show(app, Nudge(false, 7), "en"); assertEquals(0, notes.size())
        shadowOf(app as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        Reminder.show(app, Nudge(false, 7), "en")
        assertEquals("7 cards to review", notes.allNotifications.single().extras.getString(android.app.Notification.EXTRA_TITLE))
        // La sfida prende il posto delle schede: la notifica resta una sola, e non suona.
        Reminder.show(app, Nudge(true, 7), "it")
        val note = notes.allNotifications.single()
        assertEquals("La sfida di oggi è pronta", note.extras.getString(android.app.Notification.EXTRA_TITLE))
        assertEquals("Hai anche 7 schede da ripassare.", note.extras.getString(android.app.Notification.EXTRA_TEXT))
        assertEquals(android.app.NotificationManager.IMPORTANCE_LOW, app.getSystemService(android.app.NotificationManager::class.java).getNotificationChannel(note.channelId).importance)
    }

    @Test
    fun `il promemoria della sfida si propone una volta sola`() {
        val vm = launch()
        rule.onNodeWithTag("reminder-offer").assertDoesNotExist()
        vm.playDaily(); vm.tick(9999.0); vm.leaveGame(); rule.waitForIdle()
        rule.onNodeWithTag("reminder-no").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithTag("reminder-offer").assertDoesNotExist()
        assertFalse(vm.state.value.progress.settings.dailyReminder)
        shadowOf(app as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        vm.settings { it.copy(reminderOffered = false) }; rule.waitForIdle()
        rule.onNodeWithTag("reminder-yes").performScrollTo().performClick(); rule.waitForIdle()
        assertTrue(vm.state.value.progress.settings.dailyReminder)
        rule.onNodeWithTag("reminder-offer").assertDoesNotExist()
    }

    /** Se cambia l'indirizzo in Share, deve cambiare anche il manifesto. */
    @Test
    fun `i link condivisi si aprono nell'app, il resto del sito no`() {
        fun opens(url: String) = app.packageManager.queryIntentActivities(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE), 0).any { it.activityInfo.packageName == app.packageName }
        val link = Share.link(Pack("Prova", listOf(Content.level("1-4")!!)))
        assertTrue(opens(link)); assertTrue(opens(link.replace("/apri/", "/en/apri/")))
        assertFalse(opens(Share.BASE.removeSuffix("apri/")))
        assertTrue(Share.read(link.replace("/apri/", "/en/apri/")) is Received.Levels)
    }

    private val calls = mutableListOf<Pair<Boolean, Int>>()

    /** Le librerie possono aggiungere permessi: se succede bisogna saperlo, e aggiornare la pagina sulla privacy. */
    @Test
    fun `i permessi sono quelli dichiarati`() {
        val asked = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().map { it.removePrefix("android.permission.") }.filter { !it.startsWith(app.packageName) }.toSet()
        assertEquals(setOf("VIBRATE", "CAMERA", "POST_NOTIFICATIONS", "WAKE_LOCK", "ACCESS_NETWORK_STATE", "RECEIVE_BOOT_COMPLETED", "FOREGROUND_SERVICE"), asked)
    }
}
