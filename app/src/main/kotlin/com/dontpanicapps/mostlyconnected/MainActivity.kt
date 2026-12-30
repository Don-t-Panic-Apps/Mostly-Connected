package com.dontpanicapps.mostlyconnected

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dontpanicapps.mostlyconnected.online.PlayLeaderboards
import com.dontpanicapps.mostlyconnected.ui.AppViewModel
import com.dontpanicapps.mostlyconnected.ui.Root

class MainActivity : ComponentActivity() {
    private var coldStart = true
    private val model: AppViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as MostlyConnectedApp
                AppViewModel(app.store, app.feedback, app.ads, app.leaderboards, opening = coldStart)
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
    }

    override fun onStop() {
        super.onStop()
        model.persistGame()
    }
}
