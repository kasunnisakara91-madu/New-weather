package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.NewWeatherAppRoot
import com.example.ui.theme.NewWeatherTheme
import com.example.ui.viewmodel.WeatherViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: WeatherViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            NewWeatherTheme(
                themeMode = settings.themeMode,
                language = settings.language,
            ) {
                BoxWithConstraints {
                    val useRail = maxWidth >= 600.dp
                    NewWeatherAppRoot(
                        viewModel = viewModel,
                        useRailNavigation = useRail,
                    )
                }
            }
        }
    }
}
