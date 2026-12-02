package com.example.task126

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.task126.data.model.AppThemeMode
import com.example.task126.ui.DeviceResourceMonitorScreen
import com.example.task126.viewmodel.ResourceMonitorViewModel

// Entry point applying persisted Light / Dark / System MaterialTheme dynamically
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val monitorViewModel: ResourceMonitorViewModel = viewModel()
            val state by monitorViewModel.uiState.collectAsState()

            val useDarkTheme = when (state.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            MaterialTheme(
                colorScheme = if (useDarkTheme) darkColorScheme() else lightColorScheme()
            ) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DeviceResourceMonitorScreen(
                        state = state,
                        onThemeSelect = monitorViewModel::onThemeModeSelected,
                        onIntervalSelect = monitorViewModel::onSamplingIntervalSelected,
                        onToggleActive = monitorViewModel::onToggleMonitoringActive,
                        onManualRefresh = monitorViewModel::onManualRefreshNow,
                        onToggleStressLoad = monitorViewModel::onToggleStressLoad,
                        onHistoryPointSelect = monitorViewModel::onHistoryPointSelected,
                        onClearHistory = monitorViewModel::onClearHistory,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}