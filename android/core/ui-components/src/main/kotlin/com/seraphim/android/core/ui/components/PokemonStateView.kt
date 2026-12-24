package com.seraphim.android.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seraphim.android.core.theme.pokemonColors

/** The host owns the request and decides when to replace the state with its content. */
sealed interface PokemonPageState {
    data class Loading(val message: String? = null) : PokemonPageState

    data class Empty(
        val title: String,
        val message: String? = null,
        val action: PokemonStateAction? = null,
    ) : PokemonPageState

    data class Error(
        val title: String,
        val message: String? = null,
        val retry: PokemonStateAction? = null,
    ) : PokemonPageState
}

class PokemonStateAction(val label: String, val onClick: () -> Unit)

/**
 * Wraps its content by default and centers it inside any space assigned by [modifier].
 * The parent supplies the background, insets and padding. No screen chrome is added.
 */
@Composable
fun PokemonStateView(state: PokemonPageState, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        key(state::class) {
            // A lazy list or scrollable sheet already gives its children unbounded height.
            val body = if (constraints.hasBoundedHeight) {
                Modifier.verticalScroll(rememberScrollState())
            } else {
                Modifier
            }
            when (state) {
                is PokemonPageState.Loading -> PageLoadingContent(state.message, body)

                is PokemonPageState.Empty -> IllustratedState(
                    title = state.title,
                    message = state.message,
                    action = state.action,
                    isError = false,
                    modifier = body,
                )

                is PokemonPageState.Error -> IllustratedState(
                    title = state.title,
                    message = state.message,
                    action = state.retry,
                    isError = true,
                    modifier = body,
                )
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.IllustratedState(
    title: String,
    message: String?,
    action: PokemonStateAction?,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.pokemonColors
    // PokemonTheme may override the system night mode.
    val dark = colors.canvas.luminance() < colors.textPrimary.luminance()
    val artwork = when {
        isError && dark -> R.drawable.android_core_ui_components_error_dark
        isError -> R.drawable.android_core_ui_components_error_light
        dark -> R.drawable.android_core_ui_components_empty_dark
        else -> R.drawable.android_core_ui_components_empty_light
    }
    val compact = maxWidth < 300.dp || maxHeight < 360.dp
    val horizontal = maxWidth >= 280.dp && maxHeight < 280.dp
    val artworkWidth = when {
        horizontal -> minOf(144.dp, maxWidth * 0.35f, maxHeight)
        compact -> minOf(156.dp, maxHeight * 0.5f)
        else -> 248.dp
    }
    val image: @Composable () -> Unit = {
        Image(
            painter = painterResource(artwork),
            contentDescription = null,
            modifier = Modifier.width(artworkWidth).aspectRatio(248f / 194f),
        )
    }
    val details: @Composable () -> Unit = {
        StateDetails(title, message, action, isError, compact)
    }
    if (horizontal) {
        Row(
            modifier = modifier.widthIn(max = 520.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            image()
            details()
        }
    } else {
        Column(
            modifier = modifier.widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp),
        ) {
            image()
            details()
        }
    }
}

@Composable
private fun StateDetails(
    title: String,
    message: String?,
    action: PokemonStateAction?,
    retry: Boolean,
    compact: Boolean,
) {
    val colors = MaterialTheme.pokemonColors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            color = colors.textPrimary,
            fontWeight = FontWeight.Black,
            fontSize = if (compact) 18.sp else 22.sp,
            lineHeight = if (compact) 26.sp else 32.sp,
            textAlign = TextAlign.Center,
        )
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
            Text(
                text = message,
                color = colors.textSecondary,
                fontSize = if (compact) 14.sp else 15.sp,
                lineHeight = if (compact) 20.sp else 24.sp,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(if (compact) 8.dp else 24.dp))
            PokemonButton(
                text = action.label,
                onClick = action.onClick,
                modifier = Modifier.widthIn(min = if (compact) 112.dp else 150.dp),
                size = if (compact) PokemonButtonSize.Compact else PokemonButtonSize.Large,
                leadingIcon = if (retry) {
                    {
                        Icon(
                            painterResource(R.drawable.android_core_ui_components_retry),
                            contentDescription = null,
                        )
                    }
                } else {
                    null
                },
            )
        }
    }
}
