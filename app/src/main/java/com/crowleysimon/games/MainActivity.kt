package com.crowleysimon.games

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.crowleysimon.family.ui.components.LocalFamilyHintBarStyle
import com.crowleysimon.games.settings.Settings
import com.crowleysimon.games.settings.SettingsStore
import com.crowleysimon.games.settings.ThemeMode
import com.crowleysimon.games.settings.toFamily
import com.crowleysimon.games.ui.GamesRoot
import com.crowleysimon.games.ui.nav.AppController
import com.crowleysimon.games.ui.nav.HardwareKey
import com.crowleysimon.games.ui.nav.Navigator
import com.crowleysimon.games.ui.theme.GamesTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.catch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settingsStore: SettingsStore

    // Created inside the composition so the navigator's back stack can live in
    // rememberSaveable; the key handlers read the current controller from here.
    private var controller: AppController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appNavigator = rememberSaveable(saver = Navigator.Saver) { Navigator() }
            val appController = remember(appNavigator) { AppController(appNavigator) }
            SideEffect {
                controller = appController
            }
            // A corrupt settings store must not take the whole app down; fall
            // back to defaults. The catch runs inside remember so a stable Flow
            // is collected rather than a new one each recomposition.
            val settingsFlow = remember { settingsStore.settings.catch { emit(Settings()) } }
            val settings by settingsFlow.collectAsState(initial = Settings())
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            CompositionLocalProvider(LocalFamilyHintBarStyle provides settings.hintBarStyle.toFamily()) {
                GamesTheme(darkTheme = darkTheme) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        GamesRoot(navigator = appNavigator, controller = appController)
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val controller = controller ?: return super.onKeyDown(keyCode, event)
        if (keyCode == KeyEvent.KEYCODE_CALL) {
            // Route deliberately through the controller; the board owns the
            // actual hint behaviour, so there is no global action to fall back
            // to here.
            if (event.repeatCount == 0 && controller.hardwareShortcutsEnabled) {
                controller.handleKey(HardwareKey.Call)
            }
            return true
        }
        if (event.repeatCount == 0 && controller.hardwareShortcutsEnabled) {
            when (keyCode) {
                KeyEvent.KEYCODE_STAR -> {
                    controller.handleKey(HardwareKey.Star)
                    return true
                }

                KeyEvent.KEYCODE_POUND -> {
                    controller.handleKey(HardwareKey.Pound)
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}
