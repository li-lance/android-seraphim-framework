package com.seraphim.android.pokemon.ui

import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.seraphim.android.core.theme.PokemonDimensions
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.pokemon.Pokemon
import com.seraphim.android.pokemon.R
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.home_discover
import com.seraphim.shared.i18n.home_filter
import com.seraphim.shared.i18n.home_play
import com.seraphim.shared.i18n.home_random
import com.seraphim.shared.i18n.home_search
import com.seraphim.shared.i18n.home_sound_failed
import com.seraphim.shared.i18n.home_tip_1
import com.seraphim.shared.i18n.home_tip_25
import com.seraphim.shared.i18n.home_tip_4
import com.seraphim.shared.i18n.home_tip_7
import com.seraphim.shared.i18n.home_today

private val wordmark =
    FontFamily(
        Font(
            R.font.nunito_italic,
            weight = FontWeight.Black,
            style = FontStyle.Italic,
            variationSettings = FontVariation.Settings(FontVariation.weight(900)),
        ),
    )

@Composable
internal fun PokemonHeader(
    filtered: Boolean,
    onRandom: () -> Unit,
    onSearch: () -> Unit,
    onFilter: () -> Unit,
    canDraw: Boolean = true,
) {
    val colors = MaterialTheme.pokemonColors
    Column(
        Modifier.fillMaxWidth().padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 46.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(R.drawable.pdx_ball),
                null,
                Modifier.size(38.dp),
                tint = colors.brandLogo,
            )
            Text(
                stringResource(R.string.app_name),
                Modifier.weight(1f).padding(start = 5.dp),
                fontFamily = wordmark,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                fontSize = 30.sp,
                letterSpacing = (-1.3).sp,
                lineHeight = 38.sp,
                maxLines = 1,
            )
            Row(
                Modifier.clip(CircleShape)
                    .background(colors.control)
                    .testTag("random")
                    .clickable(enabled = canDraw, onClick = onRandom)
                    .padding(horizontal = 13.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(painterResource(R.drawable.pdx_dice), null, Modifier.size(18.dp))
                Text(
                    stringResource(MR.strings.home_random.resourceId),
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        val shape = RoundedCornerShape(PokemonDimensions.searchRadius)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .background(colors.control)
                    .testTag("search")
                    .clickable(onClick = onSearch)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painterResource(R.drawable.pdx_search),
                    null,
                    Modifier.size(21.dp),
                    tint = colors.textSecondary,
                )
                Text(
                    stringResource(MR.strings.home_search.resourceId),
                    fontSize = 14.sp,
                    color = colors.textHint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier.size(48.dp)
                    .clip(shape)
                    .background(colors.actionPrimary)
                    .testTag("filter")
                    .clickable(onClick = onFilter),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.pdx_filter),
                    stringResource(MR.strings.home_filter.resourceId),
                    Modifier.size(24.dp),
                    tint = colors.actionForeground,
                )
                if (filtered) {
                    Box(
                        Modifier.align(Alignment.TopEnd)
                            .padding(7.dp)
                            .size(7.dp)
                            .background(colors.electricYellow, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
internal fun HeroCard(
    item: Pokemon,
    enabled: Boolean = true,
    onPreview: () -> Unit = {},
    onOpen: () -> Unit,
) {
    val colors = MaterialTheme.pokemonColors
    val (fact, cry) =
        when (item.id) {
            1 -> MR.strings.home_tip_1.resourceId to R.raw.cry_1
            4 -> MR.strings.home_tip_4.resourceId to R.raw.cry_4
            7 -> MR.strings.home_tip_7.resourceId to R.raw.cry_7
            else -> MR.strings.home_tip_25.resourceId to R.raw.cry_25
        }
    val context = LocalContext.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    LifecycleStartEffect(cry) {
        onStopOrDispose {
            player?.release()
            player = null
        }
    }
    CompositionLocalProvider(LocalContentColor provides colors.inkBlack) {
        BoxWithConstraints(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .testTag("hero-${item.id}")
                .combinedClickable(
                    enabled = enabled,
                    onClick = onOpen,
                    onLongClick = onPreview,
                    onLongClickLabel = stringResource(R.string.dex_preview),
                ),
        ) {
            Box(
                Modifier.matchParentSize()
                    .dexElement(item.id, DetailOrigin.Hero, SharedPart.Surface)
                    .background(colors.species.forHero(item.id).primary),
            )
            val side = minOf(maxWidth * (if (maxWidth < 280.dp) .44f else .47f), 192.dp)
            Box(Modifier.matchParentSize()) {
                Icon(
                    painterResource(R.drawable.pdx_watermark),
                    null,
                    Modifier.align(Alignment.CenterEnd)
                        .offset(x = side * .29f)
                        .requiredSize(side * 1.54f)
                        .rotate(-26f),
                    tint = colors.paperWhite,
                )
                PokemonArt(
                    item,
                    Modifier.align(Alignment.CenterEnd)
                        .offset(x = (-6).dp)
                        .dexElement(item.id, DetailOrigin.Hero, SharedPart.Art)
                        .requiredSize(side)
                        .drawWithCache {
                            val floor = Offset(size.width * .5f, size.height * .94f)
                            val shade =
                                Brush.radialGradient(
                                    listOf(colors.inkBlack.copy(.3f), Color.Transparent),
                                    floor,
                                    size.width * .42f,
                                )
                            onDrawBehind {
                                scale(1f, .15f, floor) {
                                    drawCircle(shade, size.width * .42f, floor)
                                }
                            }
                        },
                )
                Icon(
                    painterResource(R.drawable.pdx_spark_a),
                    null,
                    Modifier.align(Alignment.TopEnd)
                        .offset(x = -side + 20.dp, y = 24.dp)
                        .size(17.dp),
                )
                Icon(
                    painterResource(R.drawable.pdx_spark_b),
                    null,
                    Modifier.align(Alignment.TopEnd).offset(x = -side + 4.dp, y = 41.dp).size(8.dp),
                )
                Icon(
                    painterResource(R.drawable.pdx_spark_c),
                    null,
                    Modifier.align(Alignment.BottomEnd)
                        .offset(x = (-15).dp, y = (-17).dp)
                        .size(16.dp),
                )
            }
            Column(
                Modifier.width(maxWidth - side + 18.dp)
                    .heightIn(min = 202.dp)
                    .padding(horizontal = 17.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(painterResource(R.drawable.pdx_spark), null, Modifier.size(15.dp))
                    Text(
                        stringResource(
                            if (item.id == 25) {
                                MR.strings.home_today.resourceId
                            } else {
                                MR.strings.home_discover.resourceId
                            },
                        ),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        lineHeight = 20.sp,
                    )
                }
                Text(
                    item.localizedName(),
                    modifier = Modifier.dexElement(item.id, DetailOrigin.Hero, SharedPart.Title),
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 15.sp,
                        maxFontSize = if (item.localizedName().length > 5) 22.sp else 28.sp,
                        stepSize = 1.sp,
                    ),
                    lineHeight = 34.sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Text(
                        item.number,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        stringResource(item.types.first().label()),
                        Modifier.background(colors.inkBlack, RoundedCornerShape(7.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 11.sp,
                        lineHeight = 18.sp,
                        color = colors.paperWhite,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    stringResource(fact),
                    fontSize = 11.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                )
                Row(
                    Modifier.padding(top = 3.dp)
                        .clip(CircleShape)
                        .background(colors.paperWhite)
                        .testTag("cry")
                        .clickable(enabled = enabled) {
                            player?.release()
                            player = MediaPlayer.create(context, cry)
                            val sound = player
                            if (sound == null) {
                                Toast.makeText(
                                    context,
                                    MR.strings.home_sound_failed.resourceId,
                                    Toast.LENGTH_SHORT,
                                )
                                    .show()
                            } else {
                                sound.setOnCompletionListener {
                                    it.release()
                                    if (player === it) player = null
                                }
                                sound.start()
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(painterResource(R.drawable.pdx_volume), null, Modifier.size(17.dp))
                    Text(
                        stringResource(MR.strings.home_play.resourceId),
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Preview(locale = "zh", widthDp = 372)
@Composable
private fun HeaderPreview() {
    PokemonTheme { Surface { PokemonHeader(false, {}, {}, {}) } }
}

@Preview(locale = "zh", widthDp = 344)
@Preview(locale = "en", widthDp = 239)
@Composable
private fun HeroPreview() {
    PokemonTheme { HeroCard(previewHome.entries.first { it.id == 4 }) {} }
}
