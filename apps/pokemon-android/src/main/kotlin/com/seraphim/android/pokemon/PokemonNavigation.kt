package com.seraphim.android.pokemon

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.seraphim.android.core.navigation.PokemonNavDisplay
import com.seraphim.android.core.navigation.rememberPokemonNavigator
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.pokemon.ui.DetailOrigin
import com.seraphim.android.pokemon.ui.LocalDexTransition
import com.seraphim.android.pokemon.ui.LocalThumbnails
import com.seraphim.android.pokemon.ui.PokemonDetailScreen
import com.seraphim.android.pokemon.ui.PokemonHomeScreen
import com.seraphim.android.pokemon.ui.previewHome
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Serializable
internal data object PokemonHome : NavKey

@Serializable
internal data class SpeciesPage(val id: Int, val origin: DetailOrigin) : NavKey

private fun transitions(page: SpeciesPage): Map<String, Any> {
    val from = page.origin
    return NavDisplay.transitionSpec {
        fadeIn(tween(from.openMs * 3 / 4, delayMillis = from.openMs / 4)) togetherWith
            fadeOut(tween(from.openMs * 3 / 4))
    } + NavDisplay.popTransitionSpec {
        fadeIn(tween(from.closeMs)) togetherWith fadeOut(tween(from.closeMs * 3 / 4))
    }
}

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
    val currentTheme by rememberUpdatedState(darkTheme)
    val toggleTheme by rememberUpdatedState(onToggleTheme)
    val currentDaily by rememberUpdatedState(dailySetting)
    var sheetArt by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(notificationSpecies) {
        if (notificationSpecies != null) {
            navigator.navigate(SpeciesPage(notificationSpecies, DetailOrigin.Notification))
            onNotificationHandled()
        }
    }

    // Keep the same thumbnail alive while the destination requests a larger image.
    val context = LocalContext.current
    val thumbnails by produceState<Bitmap?>(null, context) { value = context.thumbnailSheet() }
    PokemonTheme(darkTheme) {
        SharedTransitionLayout(Modifier.background(MaterialTheme.pokemonColors.canvas)) {
            CompositionLocalProvider(
                LocalDexTransition provides this,
                LocalThumbnails provides thumbnails,
            ) {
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
                            onDetail = { id, origin, rect ->
                                sheetArt = rect
                                navigator.navigate(SpeciesPage(id, origin))
                            },
                        )
                    }
                    entry<SpeciesPage>(metadata = ::transitions) { page ->
                        val model = koinViewModel<DetailViewModel> { parametersOf(page.id) }
                        val state by model.uiState.collectAsStateWithLifecycle()
                        PokemonDetailScreen(
                            state.content,
                            currentTheme,
                            page.origin,
                            sheetArt,
                            model::dispatch,
                            onBack = { navigator.goBack() },
                            onEvolution = { id ->
                                navigator.navigate(SpeciesPage(id, DetailOrigin.Evolution))
                            },
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Navigation · Light", locale = "en")
@Preview(name = "Navigation · Dark", locale = "zh", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PokemonNavigationPreview() {
    PokemonHomeScreen(previewHome, {}, isSystemInDarkTheme(), {})
}
