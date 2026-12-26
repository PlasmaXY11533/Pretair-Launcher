package com.pretair.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.pretair.launcher.ui.LauncherViewModel
import com.pretair.launcher.ui.screens.HomeScreen
import com.pretair.launcher.ui.theme.PretairTheme
import dev.chrisbanes.haze.HazeState

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val hazeState = remember { HazeState() }
            PretairTheme(
                settings = uiState.launcherState.settings,
                hazeState = hazeState
            ) {
                HomeScreen(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onActivityResumed()
    }
}
