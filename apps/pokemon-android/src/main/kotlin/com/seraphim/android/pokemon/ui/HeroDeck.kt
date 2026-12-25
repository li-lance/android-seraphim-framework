package com.seraphim.android.pokemon.ui

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.seraphim.android.core.theme.PokemonSpeciesPalette
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.pokemon.HomeState
import com.seraphim.android.pokemon.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal fun PokemonSpeciesPalette.forHero(id: Int) = when (id) {
    1 -> bulbasaur
    4 -> charmander
    7 -> squirtle
    else -> pikachu
}

private const val REVEAL = .60f
private const val EXIT = .36f
private val cardShape = RoundedCornerShape(22.dp)

// Tile one small, deterministic grain instead of allocating a card-sized bitmap on each draw.
private val grain by lazy {
    val noise = Random(25)
    val pixels =
        IntArray(128 * 128) {
            val tint = if (noise.nextBoolean()) 0xFFFFFF else 0
            (noise.nextInt(16) shl 24) or tint
        }
    val tile = Bitmap.createBitmap(pixels, 128, 128, Bitmap.Config.ARGB_8888).asImageBitmap()
    ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
}

private fun Modifier.cardStock(color: Color, light: Color, ink: Color, turn: () -> Float) =
    drawWithCache {
        val edge = 3.dp.toPx()
        val face = Size(size.width, size.height - edge)
        val radius = CornerRadius(22.dp.toPx())
        val rim =
            Brush.verticalGradient(listOf(light.copy(.82f), light.copy(.26f), ink.copy(.12f)))
        val sheen =
            Brush.linearGradient(
                0f to light.copy(.24f),
                .36f to light.copy(.01f),
                .7f to Color.Transparent,
                1f to ink.copy(.07f),
            )
        val edgeColor = lerp(color, ink, .26f)
        onDrawWithContent {
            drawRoundRect(edgeColor, Offset(0f, edge), face, radius)
            drawContent()
            drawRoundRect(grain, size = face, cornerRadius = radius)
            drawRoundRect(sheen, size = face, cornerRadius = radius)
            drawRoundRect(
                rim,
                size = face,
                cornerRadius = radius,
                style = Stroke(2.6.dp.toPx()),
            )
            // The highlight sweeps across the laminate as the angle to the light changes.
            val t = turn()
            if (t > 0f && t < 1f) {
                val x = (t * 2f - .85f) * face.width
                val reflection =
                    Brush.linearGradient(
                        listOf(Color.Transparent, light.copy(.32f), Color.Transparent),
                        Offset(x, 0f),
                        Offset(x + face.width * .52f, face.height * .42f),
                    )
                drawRoundRect(reflection, size = face, cornerRadius = radius)
            }
        }
    }
        .padding(bottom = 3.dp)

private fun Float.phase(start: Float, end: Float): Float {
    val t = ((this - start) / (end - start)).coerceIn(0f, 1f)
    return (1f - cos(PI * t).toFloat()) / 2f
}

// All three cards share a footprint. Only their position in the pile and height above it change.
private fun GraphicsLayerScope.placeCard(depth: Float, lift: Float = 0f) {
    cameraDistance = size.width * 2.6f
    val angleScale = minOf(1f, 344.dp.toPx() / size.width)
    translationX = 22.dp.toPx() * depth
    translationY = -20.dp.toPx() * depth - 17.dp.toPx() * lift
    rotationX = (5f + 5f * depth) * (1f - lift)
    rotationZ = (-.9f - 3.2f * depth - 3f * lift) * angleScale
    scaleX = 1f - .043f * depth + .05f * lift
    scaleY = scaleX
}

@Composable
internal fun HeroDeck(
    state: HomeState,
    previous: List<Int>,
    progress: State<Float>,
    onDraw: () -> Unit,
    onDetail: (Int) -> Unit,
    onPreview: (Int) -> Unit = {},
) {
    val deck = state.deck
    val hero = state.entries.firstOrNull { it.id == deck.first() } ?: return
    val drawing = deck != previous
    val faceUp by
        remember(drawing, progress) { derivedStateOf { !drawing || progress.value >= REVEAL } }
    val departing by
        remember(drawing, progress) { derivedStateOf { drawing && progress.value < EXIT } }
    val colors = MaterialTheme.pokemonColors
    val palette = colors.species
    val contact = Shadow(6.dp, colors.inkBlack.copy(.18f), offset = DpOffset(1.dp, 4.dp))
    val cast = Shadow(10.dp, colors.inkBlack.copy(.28f), offset = DpOffset(1.dp, 8.dp))
    val threshold = with(LocalDensity.current) { 56.dp.toPx() }
    val distance = remember { mutableFloatStateOf(0f) }
    Box(
        Modifier.fillMaxWidth()
            .testTag("hero-deck")
            .draggable(
                state = rememberDraggableState { distance.floatValue += it },
                orientation = Orientation.Horizontal,
                enabled = !drawing,
                onDragStarted = { distance.floatValue = 0f },
                onDragStopped = { if (abs(distance.floatValue) >= threshold) onDraw() },
            )
            .padding(top = 58.dp, end = 41.dp, bottom = 11.dp),
    ) {
        val middleDepth = { if (drawing) 2f - progress.value.phase(.18f, .64f) else 1f }
        val frontDepth = { if (drawing) 1f - progress.value.phase(.14f, .58f) else 0f }
        CardBack(
            palette.forHero(deck[2]).primary,
            Modifier.matchParentSize()
                .graphicsLayer { placeCard(2f) }
                .dropShadow(cardShape, contact),
            depth = { 2f },
        )
        val next = state.entries.firstOrNull { it.id == deck[1] }
        val old = if (departing) state.entries.firstOrNull { it.id == previous.first() } else null
        // Keep each Coil painter attached from the time the card joins the pile until it leaves.
        for (item in listOfNotNull(next, hero, old)) {
            key(item.id) {
                val waiting = item == next
                val outgoing = item == old
                val showBack = waiting || (!outgoing && !faceUp)
                val card = if (item == hero) Modifier else Modifier.matchParentSize()
                val layer =
                    if (waiting) {
                        card
                            .graphicsLayer { placeCard(middleDepth()) }
                            .dropShadow(cardShape, contact)
                    } else {
                        card
                            .graphicsLayer {
                                val t = progress.value
                                when {
                                    outgoing -> {
                                        val peel = t.phase(0f, EXIT)
                                        placeCard(0f, sin(PI * peel).toFloat())
                                        translationX = -size.width * .51f * peel
                                        rotationY = -90f * peel
                                    }

                                    drawing -> {
                                        val flip = t.phase(REVEAL - .35f, REVEAL + .35f)
                                        val lift = sin(PI * t.phase(.16f, .96f)).toFloat()
                                        placeCard(frontDepth(), lift)
                                        // Swap sides edge-on so the text never appears in reverse.
                                        rotationY = flip * 180f - if (showBack) 0f else 180f
                                    }

                                    else -> placeCard(0f)
                                }
                            }
                            .dropShadow(cardShape, cast)
                            .clip(cardShape)
                            .cardStock(
                                palette.forHero(item.id).primary,
                                colors.paperWhite,
                                colors.inkBlack,
                            ) {
                                when {
                                    outgoing -> progress.value.phase(0f, EXIT)
                                    drawing -> progress.value.phase(REVEAL, .97f)
                                    else -> 0f
                                }
                            }
                    }
                Box(layer) {
                    val hidden = Modifier.clearAndSetSemantics {}.graphicsLayer { alpha = 0f }
                    Box(if (showBack) hidden else Modifier) {
                        HeroCard(item, enabled = !drawing && !waiting, onPreview = {
                            onPreview(item.id)
                        }) { onDetail(item.id) }
                    }
                    if (showBack) {
                        CardBack(
                            palette.forHero(item.id).primary,
                            Modifier.matchParentSize(),
                            if (waiting) middleDepth else frontDepth,
                        )
                    }
                }
            }
        }
    }
}

private const val BLEED = 7

// Rasterize at one pixel per dp. Only the printed edges need to go out of focus.
// Mask filters on a bitmap canvas also work on Android 9–11, without a live GPU blur pass.
private fun softBack(width: Int, height: Int, color: Color, rim: Color, blur: Float) =
    createBitmap(width + BLEED * 2, height + BLEED * 2)
        .apply {
            val canvas = Canvas(this)
            canvas.translate(BLEED.toFloat(), BLEED.toFloat())
            val paint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color.toArgb()
                    maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
                }
            canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 22f, 22f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            paint.color = rim.toArgb()
            canvas.drawRoundRect(6f, 6f, width - 6f, height - 6f, 16f, 16f, paint)
        }
        .asImageBitmap()

@Composable
private fun CardBack(color: Color, modifier: Modifier = Modifier, depth: () -> Float = { 0f }) {
    val colors = MaterialTheme.pokemonColors
    val white = colors.paperWhite
    val rim = white.copy(.70f)
    Box(
        modifier.drawWithCache {
            val width = (size.width / density).roundToInt().coerceAtLeast(1)
            val height = (size.height / density).roundToInt().coerceAtLeast(1)
            val padding = BLEED.dp.roundToPx()
            val start = IntOffset(-padding, -padding)
            val bounds =
                IntSize(
                    size.width.roundToInt() + 2 * padding,
                    size.height.roundToInt() + 2 * padding,
                )
            val middle = softBack(width, height, lerp(color, colors.canvas, .08f), rim, 1.55f)
            val far = softBack(width, height, lerp(color, colors.canvas, .18f), rim, 3.6f)
            val inset = 6.dp.toPx()
            onDrawBehind {
                val z = depth()
                if (z < 1f) {
                    drawRoundRect(color, cornerRadius = CornerRadius(22.dp.toPx()))
                    drawRoundRect(
                        rim,
                        Offset(inset, inset),
                        Size(size.width - 2 * inset, size.height - 2 * inset),
                        CornerRadius(16.dp.toPx()),
                        style = Stroke(1.dp.toPx()),
                    )
                }
                if (z > 0f && z < 2f) {
                    drawImage(middle, dstOffset = start, dstSize = bounds, alpha = minOf(z, 1f))
                }
                if (z > 1f) drawImage(far, dstOffset = start, dstSize = bounds, alpha = z - 1f)
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.pdx_ball),
            contentDescription = null,
            modifier = Modifier.size(98.dp),
            tint = white.copy(alpha = .8f),
        )
    }
}

@Preview(locale = "zh", widthDp = 372)
@Preview(locale = "en", widthDp = 320, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HeroDeckPreview() {
    PokemonTheme {
        Surface {
            HeroDeck(previewHome, previewHome.deck, remember { mutableFloatStateOf(0f) }, {}, {})
        }
    }
}

@Preview(widthDp = 344, heightDp = 196)
@Composable
private fun CardBackPreview() {
    PokemonTheme { CardBack(MaterialTheme.pokemonColors.species.bulbasaur.primary) }
}
