package com.seraphim.android.pokemon

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.seraphim.android.core.navigation.PokemonNavDisplay
import com.seraphim.android.core.navigation.rememberPokemonNavigator
import com.seraphim.android.pokemon.ui.PokemonHomeScreen
import com.seraphim.android.pokemon.ui.previewHome
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

@Serializable
internal data object PokemonHome : NavKey

@Composable
internal fun PokemonNavigation(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    dailySetting: DailySetting,
    onToggleDaily: () -> Unit,
    notificationSpecies: Int?,
    onNotificationHandled: () -> Unit,
) {
    val navigator = rememberPokemonNavigator(PokemonHome)
    // The entry outlives a theme change. Read the current values inside its composition.
    val currentTheme by rememberUpdatedState(darkTheme)
    val toggleTheme by rememberUpdatedState(onToggleTheme)
    val currentDaily by rememberUpdatedState(dailySetting)
    val selected by rememberUpdatedState(notificationSpecies)
    PokemonNavDisplay(navigator) {
        entry<PokemonHome> {
            val model = koinViewModel<HomeViewModel>()
            val state by model.uiState.collectAsStateWithLifecycle()
            PokemonHomeScreen(
                state = state.content,
                onIntent = model::dispatch,
                darkTheme = currentTheme,
                onToggleTheme = toggleTheme,
                refreshing = state.dialogRequests.isNotEmpty(),
                dailySetting = currentDaily,
                onToggleDaily = onToggleDaily,
                notificationSpecies = selected,
                onNotificationHandled = onNotificationHandled,
            )
        }
    }
}

@Preview(name = "Navigation · Light", locale = "en")
@Preview(name = "Navigation · Dark", locale = "zh", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PokemonNavigationPreview() {
    PokemonHomeScreen(previewHome, {}, isSystemInDarkTheme(), {})
}
