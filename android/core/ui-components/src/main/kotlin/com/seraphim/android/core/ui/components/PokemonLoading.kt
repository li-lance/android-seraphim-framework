package com.seraphim.android.core.ui.components

import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.seraphim.android.core.theme.pokemonColors

/** Fills the assigned content area. Use [PokemonStateView] for wrap-content loading. */
@Composable
fun PokemonPageLoading(message: String, modifier: Modifier = Modifier) {
    PokemonStateView(PokemonPageState.Loading(message), modifier.fillMaxSize())
}

@Composable
internal fun BoxWithConstraintsScope.PageLoadingContent(
    message: String?,
    modifier: Modifier = Modifier,
) {
    val compact = isCompactState
    val gap = if (compact) 6.dp else 10.dp
    val labelLineHeight = if (compact) 20.sp else 22.sp
    val tint = stateArtworkTint()
    val labelHeight = if (message.isNullOrBlank()) {
        0.dp
    } else {
        with(LocalDensity.current) { labelLineHeight.toDp() } + gap
    }
    val available = (maxHeight - labelHeight).coerceAtLeast(24.dp)
    val animationWidth = minOf(if (compact) 216.dp else 264.dp, maxWidth, available * (360f / 96f))
    Column(
        modifier = modifier.loadingSemantics(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        LoadingAnimation(
            resource = R.raw.android_core_ui_components_pokedex_loading,
            modifier = Modifier.width(animationWidth).aspectRatio(360f / 96f)
                .graphicsLayer { colorFilter = tint },
        )
        if (!message.isNullOrBlank()) {
            Text(
                text = message,
                color = MaterialTheme.pokemonColors.textSecondary,
                fontSize = if (compact) 13.sp else 14.sp,
                lineHeight = labelLineHeight,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Blocks back, outside taps and the underlying page until the caller removes the dialog. */
@Composable
fun PokemonLoadingDialog(message: String, modifier: Modifier = Modifier) {
    PokemonDialogSurface(
        onDismissRequest = {},
        modifier = modifier.width(144.dp),
        dismissible = false,
    ) {
        Column(
            modifier = Modifier
                .heightIn(min = 144.dp)
                .loadingSemantics()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LoadingAnimation(
                R.raw.android_core_ui_components_pokeball_loading,
                Modifier.size(96.dp),
            )
            Text(
                text = message,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun Modifier.loadingSemantics() = semantics(mergeDescendants = true) {}.progressSemantics()

@Composable
private fun LoadingAnimation(@RawRes resource: Int, modifier: Modifier) {
    val preview = LocalInspectionMode.current
    val composition = if (preview) {
        // Static previews do not wait for asynchronous asset loading.
        val context = LocalContext.current
        remember(context, resource) {
            LottieCompositionFactory.fromRawResSync(context, resource).value
        }
    } else {
        val result = rememberLottieComposition(LottieCompositionSpec.RawRes(resource))
        if (result.isLoading) {
            Box(modifier)
            return
        }
        result.value
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (composition == null) {
            CircularProgressIndicator(color = MaterialTheme.pokemonColors.actionPrimary)
        } else {
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
