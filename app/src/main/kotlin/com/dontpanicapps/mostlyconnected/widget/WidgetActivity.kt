package com.dontpanicapps.mostlyconnected.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.dontpanicapps.mostlyconnected.MostlyConnectedApp
import com.dontpanicapps.mostlyconnected.R
import com.dontpanicapps.mostlyconnected.game.Progress
import com.dontpanicapps.mostlyconnected.game.ThemeMode
import com.dontpanicapps.mostlyconnected.game.WidgetLook
import com.dontpanicapps.mostlyconnected.ui.ActionButton
import com.dontpanicapps.mostlyconnected.ui.Localized
import com.dontpanicapps.mostlyconnected.ui.Sheet
import com.dontpanicapps.mostlyconnected.ui.screens.Choice
import com.dontpanicapps.mostlyconnected.ui.screens.Heading
import com.dontpanicapps.mostlyconnected.ui.screens.Page
import com.dontpanicapps.mostlyconnected.ui.theme.GraphTheme
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * L'aspetto del widget. La apre il telefono quando se ne aggiunge o modifica uno, e allora vale per quello; dalle
 * impostazioni dell'app vale per tutti, e da lì se ne può aggiungere uno nuovo.
 */
class WidgetActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        // Se si torna indietro senza confermare, il telefono non aggiunge il widget.
        if (id != 0) setResult(RESULT_CANCELED, result)
        val manager = AppWidgetManager.getInstance(this)
        val size = WidgetSize.entries.firstOrNull { it.provider.name == manager.getAppWidgetInfo(id)?.provider?.className }
        lifecycleScope.launch {
            val progress = (application as MostlyConnectedApp).store.load().first
            setContent {
                Localized(progress.settings.language) {
                    GraphTheme(progress.settings.theme) {
                        WidgetPage(
                            progress, Widgets.look(this@WidgetActivity, id), size.takeIf { id != 0 } ?: WidgetSize.MEDIUM, single = id != 0,
                            padding = WindowInsets.safeDrawing.asPaddingValues(), onBack = ::finish,
                            onDone = { look ->
                                Widgets.save(applicationContext, look, id); Widgets.show(applicationContext, progress)
                                if (id != 0) setResult(RESULT_OK, result)
                                finish()
                            },
                            onAdd = if (id == 0 && manager.isRequestPinAppWidgetSupported) { look, chosen ->
                                Widgets.save(applicationContext, look); Widgets.show(applicationContext, progress)
                                manager.requestPinAppWidget(ComponentName(applicationContext, chosen.provider), null, null)
                            } else null,
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun open(context: Context) = context.startActivity(Intent(context, WidgetActivity::class.java))
    }
}

@Composable
fun WidgetPage(
    progress: Progress, start: WidgetLook, first: WidgetSize, single: Boolean, padding: androidx.compose.foundation.layout.PaddingValues,
    onBack: () -> Unit, onDone: (WidgetLook) -> Unit, onAdd: ((WidgetLook, WidgetSize) -> Unit)?,
) {
    val p = LocalPalette.current
    var transparency by rememberSaveable { mutableStateOf(start.transparency) }
    var theme by rememberSaveable { mutableStateOf(start.theme) }
    var size by rememberSaveable { mutableStateOf(first) }
    val look = WidgetLook(transparency, theme)
    Page(padding, stringResource(R.string.widget_page), onBack = onBack) {
        Preview(progress, look, size)
        Sheet {
            if (!single) {
                Heading(stringResource(R.string.widget_size))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((s, name) in listOf(WidgetSize.SMALL to R.string.widget_small, WidgetSize.MEDIUM to R.string.widget_medium, WidgetSize.LARGE to R.string.widget_large))
                        Choice(stringResource(name), size == s, Modifier.weight(1f).testTag("widget-$s")) { size = s }
                }
            }
            Text(stringResource(R.string.widget_resize), color = p.faded(0.8f), style = MaterialTheme.typography.bodyMedium)
            val label = stringResource(R.string.widget_transparency, transparency)
            Heading(label)
            Slider(
                transparency.toFloat(), { transparency = (it / 10).roundToInt() * 10 }, Modifier.fillMaxWidth().testTag("widget-transparency").semantics { contentDescription = label },
                valueRange = 0f..100f, steps = 9,
                colors = SliderDefaults.colors(thumbColor = p.primary, activeTrackColor = p.primary, inactiveTrackColor = p.faded(0.15f), activeTickColor = p.onStrong, inactiveTickColor = p.faded(0.4f)),
            )
            Heading(stringResource(R.string.widget_colours))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((mode, name) in listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.DARK to R.string.theme_dark))
                    Choice(stringResource(name), theme == mode, Modifier.weight(1f).testTag("widget-$mode")) { theme = mode }
            }
        }
        if (onAdd != null) {
            ActionButton(stringResource(R.string.widget_add), { onAdd(look, size) }, Modifier.fillMaxWidth().testTag("widget-add"), strong = true)
            ActionButton(stringResource(R.string.widget_apply), { onDone(look) }, Modifier.fillMaxWidth().testTag("widget-done"))
        } else ActionButton(stringResource(if (single) R.string.widget_done else R.string.widget_apply), { onDone(look) }, Modifier.fillMaxWidth().testTag("widget-done"), strong = true)
    }
}

/** Il widget vero sopra uno sfondo colorato, per giudicare la trasparenza. */
@Composable
private fun Preview(progress: Progress, look: WidgetLook, size: WidgetSize) {
    val (space, layout) = when (size) {
        WidgetSize.SMALL -> DpSize(140.dp, 140.dp) to Widgets.Layout.SMALL
        WidgetSize.MEDIUM -> DpSize(300.dp, 84.dp) to Widgets.Layout.MEDIUM
        WidgetSize.LARGE -> DpSize(300.dp, 176.dp) to Widgets.Layout.LARGE
    }
    Box(
        Modifier.fillMaxWidth().height(212.dp).clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF5B93A6), Color(0xFF9581AE), Color(0xFFF0A35B)))).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            { FrameLayout(it) }, Modifier.size(space),
            update = { box -> box.removeAllViews(); box.addView(Widgets.build(box.context.applicationContext, progress, look, layout).apply(box.context.applicationContext, box)) },
        )
    }
}
