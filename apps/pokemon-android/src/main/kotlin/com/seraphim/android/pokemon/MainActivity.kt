package com.seraphim.android.pokemon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.seraphim.android.core.storage.compose.collectAsStateWithLifecycle
import com.seraphim.android.pokemon.ui.PokemonHomeScreen
import com.seraphim.shared.storage.KvKey
import com.seraphim.shared.storage.KvStore
import org.koin.android.ext.android.inject

internal const val DARK_THEME_KEY = "appearance.dark"

class MainActivity : ComponentActivity() {
    private val store by inject<KvStore>()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Begin the handoff as soon as the first frame is ready, even mid-animation.
        splash.setOnExitAnimationListener { screen ->
            screen.view.animate()
                .alpha(0f)
                .setDuration(160L)
                .withEndAction { screen.remove() }
                .start()
        }
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        setContent {
            val darkTheme = KvKey(DARK_THEME_KEY, isSystemInDarkTheme())
            val isDark by store.collectAsStateWithLifecycle(darkTheme)
            SideEffect {
                bars.isAppearanceLightStatusBars = !isDark
                bars.isAppearanceLightNavigationBars = !isDark
            }
            PokemonHomeScreen(darkTheme = isDark, onToggleTheme = { store[darkTheme] = !isDark })
        }
    }
}
