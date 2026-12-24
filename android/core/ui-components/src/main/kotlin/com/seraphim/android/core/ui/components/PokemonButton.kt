package com.seraphim.android.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seraphim.android.core.theme.PokemonDimensions
import com.seraphim.android.core.theme.pokemonColors

enum class PokemonButtonStyle { Primary, Secondary, Text }

enum class PokemonButtonSize { Regular, Compact, Large }

/** Pass a localized loading label as [text] while [loading] is true. */
@Composable
fun PokemonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PokemonButtonStyle = PokemonButtonStyle.Primary,
    size: PokemonButtonSize = PokemonButtonSize.Regular,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.pokemonColors
    val compact = size == PokemonButtonSize.Compact
    val large = size == PokemonButtonSize.Large
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = enabled && !loading && pressed
    val background by animateColorAsState(
        targetValue = when (style) {
            PokemonButtonStyle.Primary -> when {
                !enabled -> colors.control
                active -> colors.actionPressed
                else -> colors.actionPrimary
            }

            PokemonButtonStyle.Secondary -> if (active) colors.divider else colors.control

            PokemonButtonStyle.Text -> if (active) colors.selectedBackground else Color.Transparent
        },
        animationSpec = tween(90, easing = LinearOutSlowInEasing),
        label = "Button press",
    )
    val foreground = when {
        !enabled -> colors.textHint
        style == PokemonButtonStyle.Primary -> colors.actionForeground
        style == PokemonButtonStyle.Secondary -> colors.textPrimary
        else -> colors.selected
    }
    val shape = RoundedCornerShape(
        when (size) {
            PokemonButtonSize.Regular -> PokemonDimensions.searchRadius
            PokemonButtonSize.Compact -> 18.dp
            PokemonButtonSize.Large -> 24.dp
        },
    )
    CompositionLocalProvider(LocalContentColor provides foreground) {
        Row(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = if (compact) 36.dp else 48.dp)
                .clip(shape)
                .background(background)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    enabled = enabled && !loading,
                    onClick = onClick,
                )
                .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(
                if (compact) 6.dp else 8.dp,
                Alignment.CenterHorizontally,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconSize = if (compact) 16.dp else 18.dp
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(iconSize),
                    color = foreground,
                    strokeWidth = 2.dp,
                )
            } else if (leadingIcon != null) {
                Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) { leadingIcon() }
            }
            Text(
                text = text,
                modifier = Modifier.weight(1f, fill = false),
                color = foreground,
                fontSize = when {
                    large -> 16.sp
                    compact -> 13.sp
                    else -> 14.sp
                },
                lineHeight = when {
                    large -> 24.sp
                    compact -> 20.sp
                    else -> 22.sp
                },
                fontWeight = if (compact) FontWeight.Medium else FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (!loading && trailingIcon != null) {
                Box(
                    Modifier.size(if (compact) 14.dp else 16.dp),
                    contentAlignment = Alignment.Center,
                ) { trailingIcon() }
            }
        }
    }
}
