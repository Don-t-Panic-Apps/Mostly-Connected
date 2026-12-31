package com.dontpanicapps.mostlyconnected

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dontpanicapps.mostlyconnected.online.PlayLeaderboards
import com.dontpanicapps.mostlyconnected.remind.Reminder
import com.dontpanicapps.mostlyconnected.widget.Widgets
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.Qr
import com.dontpanicapps.mostlyconnected.ui.Root

class MainActivity : ComponentActivity() {
    private var coldStart = true
    private val model: AppViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as MostlyConnectedApp
                AppViewModel(app.store, app.feedback, app.ads, app.leaderboards, opening = coldStart, remind = { Reminder.apply(app, it) })
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        coldStart = savedInstanceState == null
        ((application as MostlyConnectedApp).leaderboards as? PlayLeaderboards)?.attach(this)
        installSplashScreen().setKeepOnScreenCondition { !model.state.value.loaded }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { Root(model) }
        // Dopo una rotazione il link è già stato letto.
        if (savedInstanceState == null) receive(intent)
        // Dopo un ripristino su un telefono nuovo l'impostazione c'è, ma il promemoria va riprogrammato.
        if (savedInstanceState == null) model.whenLoaded { Reminder.apply(application, state.value.progress.settings, keep = true) }
    }

    override fun onStart() {
        super.onStart()
        model.whenLoaded { opened() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    /** Un link, un messaggio o un'immagine arrivati da un'altra app, o il tocco sul promemoria. */
    private fun receive(intent: Intent) {
        when {
            intent.getBooleanExtra(Reminder.EXTRA_STUDY, false) -> model.whenLoaded { study() }
            intent.getBooleanExtra(Reminder.EXTRA_DAILY, false) -> model.whenLoaded { toDaily() }
            intent.getBooleanExtra(Reminder.EXTRA_JOURNEY, false) -> model.whenLoaded { toJourney() }
            intent.action == Intent.ACTION_VIEW -> intent.dataString?.let { model.receive(it) }
            intent.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true ->
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let { uri -> model.receive { Qr.read(this, uri) } }
            intent.action == Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.let { model.receive(it) }
        }
    }

    override fun onStop() {
        super.onStop()
        model.persistGame()
        Widgets.show(applicationContext, model.state.value.progress.takeIf { model.state.value.loaded } ?: return)
    }
}
