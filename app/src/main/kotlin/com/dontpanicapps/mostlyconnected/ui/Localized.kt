package com.dontpanicapps.mostlyconnected.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.dontpanicapps.mostlyconnected.game.Language
import com.dontpanicapps.mostlyconnected.ui.theme.LocalPalette
import java.util.Locale

/** Lo stesso contesto, che sa ancora aprire schermate, ma con i testi in un'altra lingua. */
private class LanguageContext(base: Context, private val localized: Resources) : ContextWrapper(base) {
    override fun getResources() = localized
    override fun getAssets() = localized.assets
}

/**
 * Applica la lingua scelta nelle impostazioni. Con [Language.SYSTEM] non cambia nulla: Android
 * sceglie tra `values-it` e `values`, che è in inglese e vale per tutte le lingue non tradotte.
 */
@Composable
fun Localized(language: Language, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val current = LocalConfiguration.current
    val configuration = remember(current, language) { language.tag?.let { tag -> Configuration(current).apply { setLocale(Locale.forLanguageTag(tag)) } } ?: current }
    val context = remember(base, configuration, language) { if (language.tag == null) base else LanguageContext(base, base.createConfigurationContext(configuration).resources) }
    CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration, content = content)
}

/**
 * Un dialogo nella lingua scelta. È una finestra a parte e ripartirebbe dal contesto del telefono, quindi dalla sua lingua:
 * ogni pezzo riceve quello di chi lo apre.
 */
@Composable
fun AppDialog(
    onDismiss: () -> Unit, title: String, confirm: @Composable () -> Unit, dismiss: @Composable () -> Unit,
    modifier: Modifier = Modifier, icon: (@Composable () -> Unit)? = null, text: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val p = LocalPalette.current
    fun here(content: @Composable () -> Unit): @Composable () -> Unit = { CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration, content = content) }
    AlertDialog(
        onDismissRequest = onDismiss, modifier = modifier,
        containerColor = p.paper, titleContentColor = p.ink, textContentColor = p.ink,
        icon = icon, title = { Text(title, style = MaterialTheme.typography.titleLarge) }, text = here(text),
        confirmButton = here(confirm), dismissButton = here(dismiss),
    )
}
