package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppContainer
import com.example.core.configureAppCheck
import com.example.ui.VoraApp
import com.example.ui.theme.VoraTheme
import com.example.ui.viewmodel.VoraViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Configure App Check with launch intent before any UI, ViewModel, or Firebase call
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    val container = AppContainer(applicationContext)
    setContent {
      val vm: VoraViewModel = viewModel(factory = VoraViewModel.Factory(container.repository))
      val uiState by vm.uiState.collectAsStateWithLifecycle()
      VoraTheme(themeMode = uiState.themeMode) {
        VoraApp(viewModel = vm)
      }
    }
  }
}
