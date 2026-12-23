package com.seraphim.android.pokemon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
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
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
