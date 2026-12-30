package com.dontpanicapps.mostlyconnected.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.dontpanicapps.mostlyconnected.game.Language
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
