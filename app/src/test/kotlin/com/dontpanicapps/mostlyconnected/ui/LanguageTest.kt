package com.dontpanicapps.mostlyconnected.ui

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.game.Language
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** La lingua: quella del telefono se è italiano, altrimenti inglese, salvo scelta del giocatore. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "it-w360dp-h640dp-xhdpi")
class LanguageTest {
    @get:Rule
    val rule = createComposeRule()

    private fun launch(store: MemoryStore = MemoryStore()): AppViewModel {
        val vm = AppViewModel(store, background = Dispatchers.Unconfined)
        rule.setContent { Root(vm) }
        rule.waitForIdle()
        return vm
    }

    @Test
    fun `telefono in italiano, testi in italiano`() {
        launch()
        rule.onNodeWithText("Inizia il viaggio").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "en-w360dp-h640dp-xhdpi")
    fun `telefono in inglese, testi in inglese`() {
        launch()
        rule.onNodeWithText("Start the journey").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "fr-w360dp-h640dp-xhdpi")
    fun `lingua non tradotta, testi in inglese`() {
        launch()
        rule.onNodeWithText("Start the journey").assertIsDisplayed()
    }

    @Test
    fun `la scelta vale subito e resta`() {
        val store = MemoryStore()
        val vm = launch(store)
        vm.openSettings(); rule.waitForIdle()
        rule.onNodeWithTag("language-ENGLISH").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Settings").performScrollTo().assertIsDisplayed()
        assertEquals(Language.ENGLISH, AppViewModel(store, background = Dispatchers.Unconfined).state.value.progress.settings.language)
        rule.onNodeWithTag("language-SYSTEM").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Impostazioni").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "en-w360dp-h640dp-xhdpi")
    fun `italiano su un telefono in inglese`() {
        val vm = launch()
        vm.settings { it.copy(language = Language.ITALIAN) }; rule.waitForIdle()
        rule.onNodeWithText("Inizia il viaggio").assertIsDisplayed()
    }

    @Test
    fun `anche i dialoghi seguono la lingua scelta`() {
        val vm = launch()
        vm.settings { it.copy(language = Language.ENGLISH) }
        vm.unlockAll(true); vm.play("1-5"); while (vm.state.value.screen == Screen.Card) vm.closeCard(); vm.tick(0.25); rule.waitForIdle()
        rule.onNodeWithText("This one takes some maths").assertIsDisplayed()
    }

    @Test
    fun `ogni testo esiste nelle due lingue con gli stessi segnaposto`() {
        val app: Context = ApplicationProvider.getApplicationContext()
        fun inLanguage(tag: String) = app.createConfigurationContext(Configuration(app.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }).resources
        val (it, en) = inLanguage("it") to inLanguage("en")
        val holes = Regex("""%(\d\$)?[ds]|\{\w+\}""")
        fun holes(s: String) = holes.findAll(s).map { h -> h.value }.sorted().toList()
        // Uguali perché nomi propri, sigle o parole identiche nelle due lingue.
        var same = 0
        val ids = R.string::class.java.fields.map { f -> f.name to f.getInt(null) }.filter { (n, _) -> n.startsWith("tut_") || n.startsWith("c_") || n.startsWith("s_") || n.startsWith("msg_") || n.startsWith("hint_") || n.startsWith("ach_") || n.startsWith("lab_") }
        assertTrue(ids.size > 1200)
        for ((name, id) in ids) {
            val (a, b) = it.getString(id) to en.getString(id)
            assertEquals("$name: $a / $b", holes(a), holes(b))
            if (a == b) same++
        }
        assertTrue("Testi non tradotti: $same", same < 60)
    }
}
