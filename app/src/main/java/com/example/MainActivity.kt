package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.MainScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.FileTesterViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    FileTesterApp()
                }
            }
        }
    }
}

@Composable
fun FileTesterApp(
    viewModel: FileTesterViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Crossfade(targetState = uiState.currentScreen, label = "screen_transition") { screen ->
        when (screen) {
            AppScreen.WELCOME -> {
                WelcomeScreen(
                    onEnterMainScreen = {
                        viewModel.navigateTo(AppScreen.MAIN)
                    }
                )
            }
            AppScreen.MAIN -> {
                MainScreen(
                    viewModel = viewModel,
                    onBackToWelcome = {
                        viewModel.navigateTo(AppScreen.WELCOME)
                    }
                )
            }
        }
    }
}

