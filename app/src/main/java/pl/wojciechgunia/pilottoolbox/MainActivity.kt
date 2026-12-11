package pl.wojciechgunia.pilottoolbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pl.wojciechgunia.pilottoolbox.ui.AppThemeMode
import pl.wojciechgunia.pilottoolbox.ui.HomeViewModel
import pl.wojciechgunia.pilottoolbox.ui.MainDashboardScreen
import pl.wojciechgunia.pilottoolbox.ui.theme.PilotToolboxTheme
import kotlin.time.Duration.Companion.milliseconds

val LocalIsDarkTheme = compositionLocalOf { false }

class MainViewModel : ViewModel() {
    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    init {
        viewModelScope.launch {
            // Blokada ekranu powitalnego na co najmniej 3 sekundy
            delay(3000.milliseconds)
            _isLoading.value = false
        }
    }
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val homeViewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Podtrzymanie splash screenu dopóki isLoading == true
        splashScreen.setKeepOnScreenCondition {
            viewModel.isLoading.value
        }

        setContent {
            val themeMode by homeViewModel.themeMode.collectAsState()
            val isDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            PilotToolboxTheme(darkTheme = isDarkTheme) {
                CompositionLocalProvider(LocalIsDarkTheme provides isDarkTheme) {
                    MainDashboardScreen(viewModel = homeViewModel)
                }
            }
        }
    }
}