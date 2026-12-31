package com.dontpanicapps.mostlyconnected.ui

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.game.DailyResult
import com.dontpanicapps.mostlyconnected.game.DailyState
import com.dontpanicapps.mostlyconnected.game.Language
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.game.Settings
import com.dontpanicapps.mostlyconnected.game.ThemeMode
import com.dontpanicapps.mostlyconnected.game.WidgetInfo
import com.dontpanicapps.mostlyconnected.game.WidgetLook
import com.dontpanicapps.mostlyconnected.ui.theme.GraphTheme
import com.dontpanicapps.mostlyconnected.widget.WidgetPage
import com.dontpanicapps.mostlyconnected.widget.WidgetSize
import com.dontpanicapps.mostlyconnected.widget.Widgets
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "it-w360dp-h800dp-xhdpi")
class WidgetScreenshotTest {
    @get:Rule
    val rule = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Context>()
    private val today = LocalDate.now(DayZone).let { it.year * 10000 + it.monthValue * 100 + it.dayOfMonth }
    private fun view(p: Progress, look: WidgetLook, layout: Widgets.Layout): View = Widgets.build(app, p, look, layout).apply(app, FrameLayout(app))
    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()

    @Test
    fun `il widget racconta la giornata`() {
        val p = progressAt(43)
        assertEquals("La sfida di oggi è pronta", view(p, WidgetLook(), Widgets.Layout.LARGE).text(R.id.widget_title))
        assertEquals("Continua: Centralità 4", view(p, WidgetLook(), Widgets.Layout.LARGE).text(R.id.widget_journey))
        val won = p.copy(daily = mapOf(today to DailyResult(130, 1, true)), settings = Settings(language = Language.ENGLISH))
        assertEquals("Challenge won in 2:10", view(won, WidgetLook(), Widgets.Layout.MEDIUM).text(R.id.widget_title))
        assertEquals("Won in 2:10", view(won, WidgetLook(), Widgets.Layout.SMALL).text(R.id.widget_title))
        assertEquals(View.GONE, view(p, WidgetLook(), Widgets.Layout.TINY).findViewById<View>(R.id.widget_title).visibility)
        assertEquals(DailyState.LOCKED, WidgetInfo.of(Progress(), today, 0).daily)
        assertEquals(DailyState.LOST, WidgetInfo.of(p.copy(daily = mapOf(today to DailyResult(300, 3, false))), today, 0).daily)
    }

    @Test
    fun `la trasparenza tocca solo il fondo`() {
        assertEquals(255, view(progressAt(43), WidgetLook(0), Widgets.Layout.MEDIUM).findViewById<ImageView>(R.id.widget_ground).imageAlpha)
        assertEquals(102, view(progressAt(43), WidgetLook(60), Widgets.Layout.MEDIUM).findViewById<ImageView>(R.id.widget_ground).imageAlpha)
        assertEquals(255, view(progressAt(43), WidgetLook(100), Widgets.Layout.MEDIUM).findViewById<ImageView>(R.id.widget_ed).imageAlpha)
    }

    @Test
    fun `lo spazio decide la disposizione`() {
        assertEquals(listOf(Widgets.Layout.TINY, Widgets.Layout.SMALL, Widgets.Layout.MEDIUM, Widgets.Layout.LARGE), listOf(57 to 60, 130 to 150, 276 to 66, 276 to 160).map { (w, h) -> Widgets.fit(w, h) })
    }

    @Test
    fun `un widget puo avere un aspetto suo, o seguire gli altri`() {
        Widgets.save(app, WidgetLook(30, ThemeMode.DARK)); Widgets.save(app, WidgetLook(80), 7)
        assertEquals(WidgetLook(80), Widgets.look(app, 7)); assertEquals(WidgetLook(30, ThemeMode.DARK), Widgets.look(app, 8))
        Widgets.save(app, WidgetLook(10)); assertEquals("Dalle impostazioni vale per tutti", WidgetLook(10), Widgets.look(app, 7))
    }

    @Test
    fun `dimensione, trasparenza e colori si scelgono`() {
        var added: Pair<WidgetLook, WidgetSize>? = null
        rule.setContent { GraphTheme(ThemeMode.LIGHT) { WidgetPage(progressAt(43), WidgetLook(), WidgetSize.MEDIUM, false, PaddingValues(), {}, {}, { l, s -> added = l to s }) } }
        fun shoot(name: String) { rule.waitForIdle(); rule.onRoot().captureRoboImage("build/schermate/widget-$name.png") }
        shoot("medio")
        rule.onNodeWithTag("widget-LARGE").performScrollTo().performClick()
        rule.onNodeWithTag("widget-transparency").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(60f) }
        shoot("grande")
        rule.onNodeWithTag("widget-DARK").performScrollTo().performClick(); shoot("scuro")
        rule.onNodeWithTag("widget-add").performScrollTo().performClick()
        assertEquals(WidgetLook(60, ThemeMode.DARK) to WidgetSize.LARGE, added)
        rule.onNodeWithTag("widget-SMALL").performScrollTo().performClick(); shoot("piccolo")
    }
}
