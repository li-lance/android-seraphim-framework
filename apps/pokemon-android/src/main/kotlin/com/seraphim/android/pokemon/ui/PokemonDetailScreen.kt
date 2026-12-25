package com.seraphim.android.pokemon.ui

import android.content.res.Configuration
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seraphim.android.core.framework.Async
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.core.ui.components.PokemonPageState
import com.seraphim.android.core.ui.components.PokemonStateAction
import com.seraphim.android.core.ui.components.PokemonStateView
import com.seraphim.android.core.ui.components.PokemonTypeStyle
import com.seraphim.android.pokemon.DetailIntent
import com.seraphim.android.pokemon.DetailState
import com.seraphim.android.pokemon.Pokemon
import com.seraphim.android.pokemon.Profile
import com.seraphim.android.pokemon.R
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.home_add
import com.seraphim.shared.i18n.home_close
import com.seraphim.shared.i18n.home_error
import com.seraphim.shared.i18n.home_load
import com.seraphim.shared.i18n.home_remove
import com.seraphim.shared.i18n.home_retry

@Composable
internal fun PokemonDetailScreen(
    state: DetailState,
    dark: Boolean,
    origin: DetailOrigin,
    preview: Rect?,
    dispatch: (DetailIntent) -> Unit,
    onBack: () -> Unit,
    onEvolution: (Int) -> Unit,
) {
    PokemonTheme(dark) {
        val palette = MaterialTheme.pokemonColors
        val data = state.profile.value
        val item = data?.item
        val type = item?.types?.firstOrNull()?.colors?.invoke(palette.types)
        val tint = type?.cardBackground ?: type?.background ?: palette.canvas
        Surface(
            Modifier.fillMaxSize(),
            color = palette.canvas,
            contentColor = palette.textPrimary,
        ) {
            if (data == null || item == null) {
                val retryText = stringResource(MR.strings.home_retry.resourceId)
                val pending = if (state.profile is Async.Fail) {
                    PokemonPageState.Error(
                        stringResource(MR.strings.home_error.resourceId),
                        retry = PokemonStateAction(retryText) { dispatch(DetailIntent.Load) },
                    )
                } else {
                    PokemonPageState.Loading(stringResource(MR.strings.home_load.resourceId))
                }
                val tag = if (state.profile is Async.Fail) "detail-error" else "detail-loading"
                Box(Modifier.fillMaxSize().safeDrawingPadding().testTag(tag)) {
                    PokemonStateView(pending, Modifier.fillMaxSize())
                    DetailBack(onBack)
                }
                return@Surface
            }

            var tab by rememberSaveable(item.id) { mutableIntStateOf(0) }
            val pages = rememberSaveableStateHolder()
            val hasTabs = item.id == 1 && data.family.size == 3
            BoxWithConstraints(
                Modifier.fillMaxSize().testTag("detail-" + item.id),
                contentAlignment = Alignment.TopCenter,
            ) {
                val compact = maxHeight < 560.dp || LocalConfiguration.current.fontScale > 1.35f
                val outerScroll = if (compact) {
                    Modifier.verticalScroll(
                        rememberScrollState(),
                    )
                } else {
                    Modifier
                }
                Column(
                    Modifier.widthIn(
                        max = 760.dp,
                    ).fillMaxSize().then(outerScroll).navigationBarsPadding(),
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Box(
                            Modifier.matchParentSize().detailHeader(item.id, origin)
                                .background(tint),
                        )
                        val sides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        val safeTop = WindowInsets.safeDrawing.only(sides)
                        Column(Modifier.windowInsetsPadding(safeTop)) {
                            DetailToolbar(item, origin, state.favorite, onBack) {
                                dispatch(DetailIntent.Favorite)
                            }
                            ProfileHero(item, origin, preview)
                        }
                    }
                    val bounded = if (compact) Modifier else Modifier.weight(1f)
                    Box(Modifier.fillMaxWidth().then(bounded).detailBody(origin)) {
                        Box(Modifier.fillMaxWidth().height(28.dp).background(tint))
                        Column(
                            Modifier.fillMaxWidth().clip(
                                RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            ).background(palette.canvas)
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                                ),
                        ) {
                            if (hasTabs) {
                                DetailTabs(tab) { tab = it }
                                HorizontalDivider(color = palette.divider)
                            }
                            Crossfade(
                                tab,
                                animationSpec = tween(160),
                                label = "Detail tabs",
                            ) { selected ->
                                pages.SaveableStateProvider(selected) {
                                    val innerScroll = if (compact) {
                                        Modifier
                                    } else {
                                        Modifier.verticalScroll(rememberScrollState())
                                    }
                                    Column(
                                        Modifier.fillMaxWidth().then(
                                            innerScroll,
                                        ).testTag(
                                            "detail-body",
                                        ).padding(
                                            horizontal = 20.dp,
                                        ).padding(top = 18.dp, bottom = 16.dp),
                                    ) {
                                        when (selected) {
                                            1 -> AbilityChart(data)

                                            2 -> Matchups()

                                            3 -> EvolutionRoute(data.family) {
                                                if (it == item.id) tab = 0 else onEvolution(it)
                                            }

                                            4 -> MoveTable()

                                            else -> ProfileInfo(item, hasTabs)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailToolbar(
    item: Pokemon,
    origin: DetailOrigin,
    favorite: Boolean,
    onBack: () -> Unit,
    onFavorite: () -> Unit,
) {
    val p = MaterialTheme.pokemonColors
    val icon = if (favorite) R.drawable.pdx_favorite_on else R.drawable.pdx_heart
    val label = if (favorite) MR.strings.home_remove else MR.strings.home_add
    Box(
        Modifier.fillMaxWidth().height(48.dp).detailBody(origin).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            item.number,
            fontFamily = FontFamily.Monospace,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Box(Modifier.align(Alignment.CenterStart)) { DetailBack(onBack) }
        Box(
            Modifier.align(Alignment.CenterEnd).size(48.dp).testTag("detail-favorite")
                .toggleable(favorite, role = Role.Checkbox) { onFavorite() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                stringResource(label.resourceId),
                modifier = Modifier.size(24.dp),
                tint = if (favorite) p.favorite else p.textPrimary,
            )
        }
    }
}

@Preview(widthDp = 412)
@Composable
private fun ToolbarPreview() {
    PokemonTheme { DetailToolbar(previewFamily.first(), DetailOrigin.Grid, false, {}, {}) }
}

@Composable
private fun DetailBack(onBack: () -> Unit) {
    Box(
        Modifier.size(48.dp).testTag("detail-back").clickable(role = Role.Button, onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.pdx_back),
            stringResource(MR.strings.home_close.resourceId),
            Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ProfileHero(item: Pokemon, origin: DetailOrigin, preview: Rect?) {
    val colors = MaterialTheme.pokemonColors
    val zh = LocalConfiguration.current.locales[0].language == "zh"
    val largeText = LocalConfiguration.current.fontScale > 1.2f
    val height = if (largeText) 240.dp else 186.dp
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)) {
        val side = minOf(maxWidth * .52f, 214.dp)
        val nameSize = if (zh && maxWidth >= 376.dp) 33.sp else 25.sp
        Icon(
            painterResource(R.drawable.pdx_pattern),
            null,
            Modifier.align(
                Alignment.CenterEnd,
            ).offset(x = 26.dp).requiredSize(side * 1.29f).rotate(-25f),
            tint = colors.ballPattern,
        )
        Column(
            Modifier.width(
                maxWidth * .485f,
            ).align(
                Alignment.CenterStart,
            ).padding(start = 20.dp, end = 2.dp, top = 14.dp, bottom = 14.dp),
        ) {
            Text(
                item.localizedName(),
                Modifier.dexElement(item.id, origin, SharedPart.Title),
                fontWeight = FontWeight.Black,
                fontSize = nameSize,
                lineHeight = 39.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Column(Modifier.detailBody(origin)) {
                if (zh) {
                    Text(
                        item.english,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textSecondary,
                    )
                }
                Spacer(Modifier.height(16.dp))
                DetailTypes(item)
            }
        }
        PokemonArt(
            item,
            Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)
                .offset(
                    y = (-10).dp,
                ).requiredSize(
                    side,
                ).detailArtwork(item.id, origin, preview).testTag("detail-art-" + item.id),
        )
    }
}

@Composable
internal fun DetailTypes(item: Pokemon) {
    val palette = MaterialTheme.pokemonColors.types
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item.types.forEach { kind ->
            val colors = kind.colors(palette)
            Row(
                Modifier.background(
                    colors.background,
                    CircleShape,
                ).padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(kind.icon), null, Modifier.size(15.dp), tint = colors.text)
                Spacer(Modifier.width(5.dp))
                Text(
                    stringResource(kind.label()),
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }
        }
    }
}

@Composable
private fun DetailTabs(index: Int, onTab: (Int) -> Unit) {
    val colors = MaterialTheme.pokemonColors
    Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 12.dp)) {
        stringArrayResource(R.array.dex_tabs).forEachIndexed { i, s ->
            val active = i == index
            Box(
                Modifier.weight(1f).heightIn(min = 58.dp).testTag("detail-tab-" + i)
                    .selectable(active, role = Role.Tab) {
                        onTab(i)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    s,
                    Modifier.padding(vertical = 10.dp),
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    color = if (active) colors.selected else colors.textSecondary,
                )
                if (active) {
                    Box(
                        Modifier.align(
                            Alignment.BottomCenter,
                        ).padding(
                            bottom = 6.dp,
                        ).size(26.dp, 3.dp).background(colors.selected, CircleShape),
                    )
                }
            }
        }
    }
}

@Preview(locale = "zh", widthDp = 412, heightDp = 884)
@Preview(locale = "en", widthDp = 360, heightDp = 740, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DetailPreview() {
    PokemonDetailScreen(
        DetailState(
            Async.Success(Profile(previewFamily.first(), previewFamily)),
            false,
        ),
        isSystemInDarkTheme(),
        DetailOrigin.Grid,
        null,
        {
        },
        {},
        {},
    )
}

@Preview(locale = "zh")
@Composable
private fun BackPreview() {
    PokemonTheme { DetailBack {} }
}

@Preview(locale = "zh", widthDp = 412)
@Composable
private fun HeroPreview() {
    PokemonTheme { ProfileHero(previewFamily.first(), DetailOrigin.Hero, null) }
}

@Preview(locale = "zh")
@Composable
private fun TagPreview() {
    PokemonTheme { DetailTypes(previewFamily.first()) }
}

@Preview(locale = "zh", widthDp = 412)
@Composable
private fun TabsPreview() {
    PokemonTheme { DetailTabs(0) {} }
}
