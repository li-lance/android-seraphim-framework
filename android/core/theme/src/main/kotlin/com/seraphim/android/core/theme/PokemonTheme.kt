package com.seraphim.android.core.theme

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

private val LocalPokemonColors = staticCompositionLocalOf<PokemonColors> {
    error("MaterialTheme.pokemonColors requires PokemonTheme")
}

val MaterialTheme.pokemonColors: PokemonColors
    @Composable
    @ReadOnlyComposable
    get() = LocalPokemonColors.current

/** Callers can override the system appearance without changing the Activity configuration. */
@Composable
fun PokemonTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = remember(context, LocalConfiguration.current, darkTheme) {
        // Resolve Moko's values / values-night resources for the app's selected appearance.
        val override = Configuration().apply {
            uiMode =
                if (darkTheme) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
        val themedContext = context.createConfigurationContext(override)
        PokemonColors { Color(it.getColor(themedContext)) }
    }
    val scheme = remember(colors) { colors.materialScheme(darkTheme) }
    CompositionLocalProvider(LocalPokemonColors provides colors) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

private fun PokemonColors.materialScheme(darkTheme: Boolean): ColorScheme {
    val base = if (darkTheme) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = actionPrimary,
        onPrimary = actionForeground,
        primaryContainer = selectedBackground,
        onPrimaryContainer = textPrimary,
        inversePrimary = if (darkTheme) brandLogo else electricYellow,
        secondary = selected,
        onSecondary = actionForeground,
        secondaryContainer = control,
        onSecondaryContainer = textPrimary,
        tertiary = favorite,
        onTertiary = actionForeground,
        tertiaryContainer = selectedBackground,
        onTertiaryContainer = textPrimary,
        background = canvas,
        onBackground = textPrimary,
        surface = canvas,
        onSurface = textPrimary,
        surfaceVariant = control,
        onSurfaceVariant = textSecondary,
        surfaceTint = actionPrimary,
        inverseSurface = textPrimary,
        inverseOnSurface = canvas,
        outline = textHint,
        outlineVariant = divider,
        scrim = scrim,
        surfaceBright = if (darkTheme) control else canvas,
        surfaceDim = if (darkTheme) canvas else control,
        surfaceContainerLowest = canvas,
        surfaceContainerLow = dialog,
        surfaceContainer = control,
        surfaceContainerHigh = control,
        surfaceContainerHighest = control,
    )
}
