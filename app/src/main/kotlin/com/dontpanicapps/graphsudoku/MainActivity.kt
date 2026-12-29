package com.dontpanicapps.graphsudoku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dontpanicapps.graphsudoku.ui.AppViewModel
import com.dontpanicapps.graphsudoku.ui.Root

class MainActivity : ComponentActivity() {
    private val model: AppViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as GraphSudokuApp
                AppViewModel(app.store, app.feedback, app.ads)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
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
