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
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.ColorFilter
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

// Apply opacity once to the merged artwork so overlapping strokes stay the same shade.
@Composable
internal fun stateArtworkTint(): ColorFilter =
    ColorFilter.tint(MaterialTheme.pokemonColors.textSecondary.copy(alpha = 0.60f))

internal val BoxWithConstraintsScope.isCompactState: Boolean
    get() = !constraints.hasBoundedHeight || maxHeight < 320.dp || maxWidth < 300.dp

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
    val compact = isCompactState
    val horizontal = maxWidth >= 264.dp && (!constraints.hasBoundedHeight || maxHeight < 240.dp)
    val artworkWidth = when {
        horizontal -> minOf(88.dp, maxWidth * 0.28f, maxHeight)
        compact -> minOf(96.dp, maxHeight * 0.36f)
        else -> 136.dp
    }
    // Keep the existing _light resource IDs. Both themes tint the same transparent outlines.
    val image: @Composable () -> Unit = {
        Image(
            painter = painterResource(
                if (isError) {
                    R.drawable.android_core_ui_components_error_light
                } else {
                    R.drawable.android_core_ui_components_empty_light
                },
            ),
            contentDescription = null,
            colorFilter = stateArtworkTint(),
            modifier = Modifier.width(artworkWidth).aspectRatio(184f / 174f),
        )
    }
    if (horizontal) {
        Row(
            modifier = modifier.widthIn(min = minOf(minWidth, 280.dp), max = 420.dp),
            horizontalArrangement = Arrangement.spacedBy(if (action == null) 16.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            image()
            StateDetails(title, message, action, isError, compact, horizontal = true)
        }
    } else {
        Column(
            modifier = modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp),
        ) {
            // Prefer the explanation and action when a narrow slot is too short for artwork.
            if (artworkWidth >= 48.dp) image()
            StateDetails(title, message, action, isError, compact, horizontal = false)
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
    horizontal: Boolean,
) {
    val colors = MaterialTheme.pokemonColors
    val alignment = if (horizontal) TextAlign.Start else TextAlign.Center
    // Align the copy with the first visible element inside the compact text button.
    val inset = if (horizontal && action != null) Modifier.padding(start = 12.dp) else Modifier
    Column(
        horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            modifier = inset.semantics { heading() },
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (compact) 16.sp else 18.sp,
            lineHeight = if (compact) 22.sp else 26.sp,
            textAlign = alignment,
        )
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                modifier = inset,
                color = colors.textSecondary,
                fontSize = if (compact) 13.sp else 14.sp,
                lineHeight = if (compact) 20.sp else 22.sp,
                textAlign = alignment,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
            PokemonButton(
                text = action.label,
                onClick = action.onClick,
                style = PokemonButtonStyle.Text,
                size = if (compact) PokemonButtonSize.Compact else PokemonButtonSize.Regular,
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
