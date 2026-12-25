package com.seraphim.android.pokemon.ui

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.navigation3.ui.LocalNavAnimatedContentScope

internal enum class DetailOrigin(val openMs: Int, val closeMs: Int) {
    Grid(420, 340),
    Favorite(420, 340),
    Hero(420, 340),
    Search(320, 280),
    Evolution(320, 290),
    Sheet(350, 280),
    Notification(250, 200),
}

internal enum class SharedPart { Surface, Title, Art }

internal val LocalDexTransition = staticCompositionLocalOf<SharedTransitionScope?> { null }

private data class Match(val origin: DetailOrigin, val id: Int, val part: SharedPart)

@Composable
internal fun Modifier.dexElement(id: Int, origin: DetailOrigin, part: SharedPart): Modifier {
    val layout = LocalDexTransition.current ?: return this
    if (origin == DetailOrigin.Sheet || origin == DetailOrigin.Notification) return this
    val visibility = LocalNavAnimatedContentScope.current
    val bounds = remember(origin) {
        BoundsTransform { from, to ->
            val duration = if (to.width > from.width) origin.openMs else origin.closeMs
            tween(duration, easing = FastOutSlowInEasing)
        }
    }
    return with(layout) {
        val match = rememberSharedContentState(Match(origin, id, part))
        // Only the artwork and label float over the destination. A trailing card layer
        // must never cover the content, even when a slow device skips a layout pass.
        if (part != SharedPart.Title) {
            this@dexElement.sharedElement(
                match,
                visibility,
                boundsTransform = bounds,
                renderInOverlayDuringTransition = part == SharedPart.Art,
                zIndexInOverlay = 2f,
            )
        } else {
            this@dexElement.sharedBounds(
                match,
                visibility,
                enter = fadeIn(tween(origin.openMs / 3)),
                exit = fadeOut(tween(origin.closeMs / 4, delayMillis = origin.closeMs / 5)),
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                    ContentScale.Fit,
                    Alignment.CenterStart,
                ),
                boundsTransform = bounds,
                zIndexInOverlay = 1f,
            )
        }
    }
}

// Match only the two background layers. Controls keep their own size throughout.
@Composable
internal fun Modifier.detailHeader(id: Int, origin: DetailOrigin): Modifier {
    if (LocalDexTransition.current == null || !origin.fromCard) return this
    val visibility = LocalNavAnimatedContentScope.current
    val radius = visibility.transition.animateDp(
        transitionSpec = {
            val entering = targetState == EnterExitState.Visible
            tween(if (entering) origin.openMs else origin.closeMs)
        },
        label = "Card corners",
    ) { if (it == EnterExitState.Visible) 0.dp else 22.dp }
    return dexElement(id, origin, SharedPart.Surface).graphicsLayer {
        shape = RoundedCornerShape(radius.value)
        clip = radius.value > 0.dp
    }
}

private val DetailOrigin.fromCard get() =
    this == DetailOrigin.Grid || this == DetailOrigin.Favorite || this == DetailOrigin.Hero

@Composable
internal fun Modifier.detailBody(origin: DetailOrigin): Modifier {
    if (LocalDexTransition.current == null || origin == DetailOrigin.Notification) return this
    return with(LocalNavAnimatedContentScope.current) {
        this@detailBody.animateEnterExit(
            enter = fadeIn(tween(origin.openMs / 2, delayMillis = origin.openMs / 2)),
            exit = fadeOut(tween(origin.closeMs / 3)),
            label = "Detail content",
        )
    }
}

// Material's modal sheet lives in a different Android window. Measure both ends in screen pixels.
internal fun LayoutCoordinates.screenRect() = Rect(positionOnScreen(), size.toSize())

@Composable
internal fun Modifier.detailArtwork(id: Int, origin: DetailOrigin, preview: Rect?): Modifier {
    if (origin != DetailOrigin.Notification && origin != DetailOrigin.Sheet) {
        return dexElement(id, origin, SharedPart.Art)
    }
    val layout = LocalDexTransition.current ?: return this
    // A restored detail (including Back from an evolution) has no sheet to animate from.
    var revealed by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (revealed) 1f else 0f) }
    var target by remember { mutableStateOf<Rect?>(null) }
    LaunchedEffect(target != null) {
        if (target != null && !revealed) {
            revealed = true
            progress.animateTo(1f, tween(origin.openMs, easing = FastOutSlowInEasing))
        }
    }
    val artwork = if (origin == DetailOrigin.Sheet && preview != null) {
        with(layout) {
            this@detailArtwork.renderInSharedTransitionScopeOverlay(2f) { progress.value < 1f }
        }
    } else {
        this
    }
    return artwork.onGloballyPositioned { target = it.screenRect() }.graphicsLayer {
        val end = target ?: return@graphicsLayer
        val remaining = 1f - progress.value
        val start = preview?.takeIf { origin == DetailOrigin.Sheet && it.width > 0f }
        val ratio = if (start != null && end.width > 0f) start.width / end.width else .86f
        scaleX = 1f + (ratio - 1f) * remaining
        scaleY = scaleX
        translationX = ((start?.center?.x ?: end.center.x) - end.center.x) * remaining
        translationY = ((start?.center?.y ?: end.center.y) - end.center.y) * remaining
    }
}
