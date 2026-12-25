package com.seraphim.android.pokemon.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.seraphim.android.core.framework.Async
import com.seraphim.android.core.theme.PokemonDimensions
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.core.ui.components.PokemonTypeStyle
import com.seraphim.android.pokemon.HomeState
import com.seraphim.android.pokemon.Pokemon
import com.seraphim.android.pokemon.R
import com.seraphim.android.pokemon.artwork
import com.seraphim.android.pokemon.localArtwork
import com.seraphim.android.pokemon.thumbnail
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.home_add
import com.seraphim.shared.i18n.home_bug
import com.seraphim.shared.i18n.home_dark_type
import com.seraphim.shared.i18n.home_dragon
import com.seraphim.shared.i18n.home_electric
import com.seraphim.shared.i18n.home_fairy
import com.seraphim.shared.i18n.home_fighting
import com.seraphim.shared.i18n.home_fire
import com.seraphim.shared.i18n.home_flying
import com.seraphim.shared.i18n.home_ghost
import com.seraphim.shared.i18n.home_grass
import com.seraphim.shared.i18n.home_ground
import com.seraphim.shared.i18n.home_ice
import com.seraphim.shared.i18n.home_normal
import com.seraphim.shared.i18n.home_poison
import com.seraphim.shared.i18n.home_psychic
import com.seraphim.shared.i18n.home_remove
import com.seraphim.shared.i18n.home_rock
import com.seraphim.shared.i18n.home_steel
import com.seraphim.shared.i18n.home_water

internal fun PokemonTypeStyle.label() = when (this) {
    PokemonTypeStyle.Fire -> MR.strings.home_fire.resourceId
    PokemonTypeStyle.Water -> MR.strings.home_water.resourceId
    PokemonTypeStyle.Grass -> MR.strings.home_grass.resourceId
    PokemonTypeStyle.Electric -> MR.strings.home_electric.resourceId
    PokemonTypeStyle.Normal -> MR.strings.home_normal.resourceId
    PokemonTypeStyle.Poison -> MR.strings.home_poison.resourceId
    PokemonTypeStyle.Ghost -> MR.strings.home_ghost.resourceId
    PokemonTypeStyle.Fairy -> MR.strings.home_fairy.resourceId
    PokemonTypeStyle.Psychic -> MR.strings.home_psychic.resourceId
    PokemonTypeStyle.Dragon -> MR.strings.home_dragon.resourceId
    PokemonTypeStyle.Flying -> MR.strings.home_flying.resourceId
    PokemonTypeStyle.Ice -> MR.strings.home_ice.resourceId
    PokemonTypeStyle.Rock -> MR.strings.home_rock.resourceId
    PokemonTypeStyle.Ground -> MR.strings.home_ground.resourceId
    PokemonTypeStyle.Fighting -> MR.strings.home_fighting.resourceId
    PokemonTypeStyle.Bug -> MR.strings.home_bug.resourceId
    PokemonTypeStyle.Steel -> MR.strings.home_steel.resourceId
    PokemonTypeStyle.Dark -> MR.strings.home_dark_type.resourceId
}

@Composable
internal fun Pokemon.localizedName(): String =
    if (LocalConfiguration.current.locales[0].language == "zh") chinese else english

internal val LocalThumbnails = staticCompositionLocalOf<Bitmap?> { null }

@Composable
internal fun PokemonArt(item: Pokemon, modifier: Modifier = Modifier) {
    val drawable = item.localArtwork
    val sheet = LocalThumbnails.current
    if (LocalInspectionMode.current && drawable != null) {
        androidx.compose.foundation.Image(painterResource(drawable), null, modifier)
        return
    }
    val context = LocalContext.current
    // Reuse the decoded source image on the first transition frame, including offline.
    val request = remember(context, item.id) {
        val key = "pokedex-art-" + item.id
        ImageRequest.Builder(context).data(item.artwork)
            .memoryCacheKey(key).placeholderMemoryCacheKey(key).build()
    }
    val placeholder = remember(sheet, item.id) {
        if (drawable ==
            null
        ) {
            sheet?.thumbnail(item.id)?.let { BitmapPainter(it.asImageBitmap()) }
        } else {
            null
        }
    }
    AsyncImage(
        model = request,
        contentDescription = null,
        modifier = modifier,
        placeholder = placeholder,
        error = placeholder,
    )
}

@Composable
internal fun TypeTags(item: Pokemon) {
    val palette = MaterialTheme.pokemonColors.types
    Row(horizontalArrangement = Arrangement.spacedBy(PokemonDimensions.tagGap)) {
        item.types.forEach { type ->
            val colors = type.colors(palette)
            Text(
                stringResource(type.label()),
                Modifier.background(colors.background, RoundedCornerShape(7.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                color = colors.text,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun PokemonCard(
    item: Pokemon,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onOpen: () -> Unit,
    origin: DetailOrigin = DetailOrigin.Grid,
    onPreview: () -> Unit = {},
) {
    val colors = MaterialTheme.pokemonColors
    val type = item.types.first().colors(colors.types)
    val shape = RoundedCornerShape(PokemonDimensions.cardRadius)
    val name = item.localizedName()
    Box(
        Modifier.fillMaxWidth()
            .clip(shape)
            .testTag("entry-${item.id}")
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onPreview,
                onLongClickLabel = stringResource(R.string.dex_preview),
            ),
    ) {
        Box(
            Modifier.matchParentSize()
                .dexElement(item.id, origin, SharedPart.Surface)
                .background(type.cardBackground ?: type.background.copy(alpha = .6f)),
        )
        Column {
            Box(Modifier.fillMaxWidth().height(139.dp)) {
                Icon(
                    painterResource(R.drawable.pdx_pattern),
                    null,
                    Modifier.align(Alignment.Center)
                        .offset(y = 8.dp)
                        .requiredSize(161.dp).rotate(-25f),
                    tint = colors.ballPattern,
                )
                PokemonArt(
                    item,
                    Modifier.align(
                        Alignment.BottomCenter,
                    )
                        .padding(bottom = 2.dp)
                        .dexElement(item.id, origin, SharedPart.Art)
                        .size(113.dp),
                )
                Text(
                    item.number,
                    Modifier.padding(start = 14.dp, top = 14.dp),
                    color = colors.textSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Box(
                    Modifier.align(Alignment.TopEnd)
                        .size(46.dp, 44.dp)
                        .testTag("heart-${item.id}")
                        .toggleable(favorite, role = Role.Checkbox) { onFavorite() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(
                            if (favorite) R.drawable.pdx_favorite_on else R.drawable.pdx_heart,
                        ),
                        stringResource(
                            if (favorite) {
                                MR.strings.home_remove.resourceId
                            } else {
                                MR.strings.home_add.resourceId
                            },
                        ) + " " + name,
                        Modifier.size(if (favorite) 23.dp else 21.dp),
                        tint = if (favorite) colors.favorite else colors.textSecondary,
                    )
                }
            }
            val separate = name.length > 5 || LocalConfiguration.current.fontScale > 1.15f
            Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        Modifier.weight(
                            1f,
                        ).wrapContentWidth(
                            Alignment.Start,
                        ).dexElement(item.id, origin, SharedPart.Title),
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        lineHeight = 26.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!separate) TypeTags(item)
                }
                if (separate) TypeTags(item)
            }
        }
    }
}

internal val previewHome =
    HomeState(
        catalog =
            Async.Success(
                listOf(
                    Pokemon(
                        1,
                        "bulbasaur",
                        "Bulbasaur",
                        "妙蛙种子",
                        1,
                        7,
                        69,
                        318,
                        false,
                        listOf(PokemonTypeStyle.Grass, PokemonTypeStyle.Poison),
                    ),
                    Pokemon(
                        4,
                        "charmander",
                        "Charmander",
                        "小火龙",
                        1,
                        6,
                        85,
                        309,
                        false,
                        listOf(PokemonTypeStyle.Fire),
                    ),
                    Pokemon(
                        25,
                        "pikachu",
                        "Pikachu",
                        "皮卡丘",
                        1,
                        4,
                        60,
                        320,
                        false,
                        listOf(PokemonTypeStyle.Electric),
                    ),
                ),
            ),
        favorites = setOf(4),
    )

@Preview(locale = "zh", widthDp = 180)
@Composable
private fun PokemonCardPreview() {
    PokemonTheme { PokemonCard(previewHome.entries.first(), false, {}, {}) }
}

@Preview
@Composable
private fun TypeTagsPreview() {
    PokemonTheme { TypeTags(previewHome.entries.first()) }
}

@Preview
@Composable
private fun PokemonArtPreview() {
    PokemonArt(previewHome.entries.last(), Modifier.size(120.dp))
}
