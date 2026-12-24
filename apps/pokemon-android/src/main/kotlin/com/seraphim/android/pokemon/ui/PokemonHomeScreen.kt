package com.seraphim.android.pokemon.ui

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seraphim.android.core.framework.Async
import com.seraphim.android.core.theme.PokemonDimensions
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.core.ui.components.PokemonButton
import com.seraphim.android.core.ui.components.PokemonButtonStyle
import com.seraphim.android.core.ui.components.PokemonLoadingDialog
import com.seraphim.android.core.ui.components.PokemonPageState
import com.seraphim.android.core.ui.components.PokemonSortBottomSheet
import com.seraphim.android.core.ui.components.PokemonStateAction
import com.seraphim.android.core.ui.components.PokemonStateView
import com.seraphim.android.pokemon.DailySetting
import com.seraphim.android.pokemon.DexFilter
import com.seraphim.android.pokemon.DexOrder
import com.seraphim.android.pokemon.HomeIntent
import com.seraphim.android.pokemon.HomeState
import com.seraphim.android.pokemon.HomeTab
import com.seraphim.android.pokemon.Pokemon
import com.seraphim.android.pokemon.R
import com.seraphim.android.pokemon.thumbnailSheet
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.home_all_entries
import com.seraphim.shared.i18n.home_another
import com.seraphim.shared.i18n.home_browse
import com.seraphim.shared.i18n.home_clear_filter
import com.seraphim.shared.i18n.home_close
import com.seraphim.shared.i18n.home_dark
import com.seraphim.shared.i18n.home_dex
import com.seraphim.shared.i18n.home_error
import com.seraphim.shared.i18n.home_explore
import com.seraphim.shared.i18n.home_favorites
import com.seraphim.shared.i18n.home_guide
import com.seraphim.shared.i18n.home_light
import com.seraphim.shared.i18n.home_load
import com.seraphim.shared.i18n.home_no_favorite
import com.seraphim.shared.i18n.home_offline
import com.seraphim.shared.i18n.home_profile
import com.seraphim.shared.i18n.home_refresh
import com.seraphim.shared.i18n.home_retry
import com.seraphim.shared.i18n.home_save_hint
import com.seraphim.shared.i18n.home_sort
import com.seraphim.shared.i18n.home_theme
import com.seraphim.shared.i18n.home_zero
import com.seraphim.shared.i18n.theme_switch_to_dark
import com.seraphim.shared.i18n.theme_switch_to_light
import kotlinx.coroutines.launch

private enum class Panel {
    Sort,
    Filter,
}

@Composable
internal fun PokemonHomeScreen(
    state: HomeState,
    onIntent: (HomeIntent) -> Unit,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    refreshing: Boolean = false,
    dailySetting: DailySetting = DailySetting.Off,
    onToggleDaily: () -> Unit = {},
    notificationSpecies: Int? = null,
    onNotificationHandled: () -> Unit = {},
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    var panel by rememberSaveable { mutableStateOf<Panel?>(null) }
    var detail by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(notificationSpecies) {
        if (notificationSpecies != null) {
            searching = false
            panel = null
            detail = notificationSpecies
            onNotificationHandled()
        }
    }
    val baseTab = state.tab == HomeTab.Dex
    val grid = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    fun top() {
        scope.launch { grid.scrollToItem(0) }
    }
    fun switch(tab: HomeTab) {
        onIntent(HomeIntent.Switch(tab))
        top()
    }
    BackHandler(!baseTab && !searching) { switch(HomeTab.Dex) }
    val context = LocalContext.current
    val preview = LocalInspectionMode.current
    val thumbnails by
        produceState<Bitmap?>(null, context) {
            if (!preview) value = context.thumbnailSheet()
        }
    CompositionLocalProvider(LocalThumbnails provides thumbnails) {
        PokemonTheme(darkTheme) {
            Surface(Modifier.fillMaxSize()) {
                val colors = MaterialTheme.pokemonColors
                val tint by
                    animateColorAsState(
                        if (baseTab && !searching && state.entries.isNotEmpty()) {
                            colors.species.forHero(state.deck.first()).background
                        } else {
                            colors.canvas
                        },
                        tween(480),
                        label = "Home background",
                    )
                BoxWithConstraints(
                    Modifier.drawWithCache {
                        val backdrop =
                            Brush.verticalGradient(
                                colors = listOf(tint, colors.canvas),
                                endY = 416.dp.toPx(),
                            )
                        onDrawBehind { drawRect(backdrop) }
                    }
                        .safeDrawingPadding()
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val short = maxHeight < 490.dp
                    val content = Modifier.widthIn(max = 760.dp).fillMaxSize()
                    if (searching) {
                        Box(content) {
                            HomeSearch(state, onIntent, { detail = it }, { searching = false })
                        }
                    } else {
                        Column(content) {
                            val local = state.catalog
                            when {
                                state.tab == HomeTab.Profile ->
                                    Profile(
                                        darkTheme,
                                        onToggleTheme,
                                        { onIntent(HomeIntent.Refresh) },
                                        Modifier.weight(1f),
                                        catalog = local,
                                        dailySetting = dailySetting,
                                        onToggleDaily = onToggleDaily,
                                    )

                                state.entries.isEmpty() ->
                                    HomeStatus(local, onIntent, Modifier.fillMaxWidth().weight(1f))

                                else ->
                                    CatalogGrid(
                                        state,
                                        grid,
                                        short,
                                        onIntent,
                                        ::top,
                                        { searching = true },
                                        { panel = it },
                                        { detail = it },
                                        Modifier.weight(1f),
                                    )
                            }
                            HomeNavigation(state.tab, ::switch)
                        }
                    }
                }
                val close = { panel = null }
                when (panel) {
                    Panel.Filter ->
                        HomeFilterSheet(
                            state.filter,
                            {
                                onIntent(HomeIntent.Filter(it))
                                top()
                            },
                            close,
                        )

                    Panel.Sort ->
                        PokemonSortBottomSheet(
                            stringResource(MR.strings.home_sort.resourceId),
                            stringResource(MR.strings.home_close.resourceId),
                            DexOrder.entries.map { stringResource(it.label()) },
                            state.order.ordinal,
                            {
                                onIntent(HomeIntent.Sort(DexOrder.entries[it]))
                                top()
                            },
                            close,
                        )

                    null -> Unit
                }
                state.entries
                    .firstOrNull { it.id == detail }
                    ?.let { item ->
                        PokemonSummary(
                            item,
                            item.id in state.favorites,
                            { onIntent(HomeIntent.Favorite(item.id)) },
                            { detail = null },
                        )
                    }
                if (refreshing) {
                    PokemonLoadingDialog(stringResource(MR.strings.home_load.resourceId))
                }
            }
        }
    }
}

@Composable
private fun HomeStatus(
    catalog: Async<List<Pokemon>>,
    onIntent: (HomeIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state =
        when (catalog) {
            is Async.Fail ->
                PokemonPageState.Error(
                    stringResource(MR.strings.home_error.resourceId),
                    retry =
                        PokemonStateAction(stringResource(MR.strings.home_retry.resourceId)) {
                            onIntent(HomeIntent.Load)
                        },
                )

            is Async.Success ->
                PokemonPageState.Empty(
                    stringResource(MR.strings.home_zero.resourceId),
                    action =
                        PokemonStateAction(stringResource(MR.strings.home_refresh.resourceId)) {
                            onIntent(HomeIntent.Refresh)
                        },
                )

            else -> PokemonPageState.Loading(stringResource(MR.strings.home_load.resourceId))
        }
    PokemonStateView(state, modifier)
}

@Preview(locale = "zh")
@Composable
private fun HomeStatusPreview() {
    PokemonTheme { HomeStatus(Async.Success(emptyList()), {}) }
}

@Composable
private fun CatalogGrid(
    state: HomeState,
    grid: LazyGridState,
    short: Boolean,
    onIntent: (HomeIntent) -> Unit,
    top: () -> Unit,
    onSearch: () -> Unit,
    onPanel: (Panel) -> Unit,
    onDetail: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val local = state.catalog
    val baseTab = state.tab == HomeTab.Dex
    Column(modifier) {
        val list =
            remember(state.entries, state.tab, state.filter, state.order, state.favorites) {
                state.visibleEntries()
            }
        val deck = state.deck
        var previous by remember { mutableStateOf(deck) }
        val progress = remember { Animatable(0f) }
        val drawing = previous != deck
        LaunchedEffect(deck) {
            if (drawing) {
                progress.animateTo(1f, tween(860, easing = LinearEasing))
                previous = deck
                progress.snapTo(0f)
            }
        }
        val draw = {
            if (!drawing) {
                onIntent(HomeIntent.Random)
                if (!baseTab) onIntent(HomeIntent.Switch(HomeTab.Dex))
                top()
            }
        }
        val filtered = state.filter != DexFilter()
        val header: @Composable () -> Unit = {
            PokemonHeader(
                filtered,
                draw,
                { onSearch() },
                { onPanel(Panel.Filter) },
                canDraw = !drawing,
            )
        }
        if (!short) Box(Modifier.padding(horizontal = PokemonDimensions.pageMargin)) { header() }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(146.dp),
            state = grid,
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("grid"),
            contentPadding =
                PaddingValues(
                    start = PokemonDimensions.pageMargin,
                    end = PokemonDimensions.pageMargin,
                    bottom = 16.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(PokemonDimensions.cardGap),
            verticalArrangement = Arrangement.spacedBy(PokemonDimensions.cardGap),
        ) {
            item(key = "sections", span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    if (short) header()
                    if (baseTab) {
                        HeroDeck(state, previous, progress.asState(), draw, onDetail)
                    }
                    if (state.tab == HomeTab.Explore) {
                        if (local is Async.Fail) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(MR.strings.home_offline.resourceId),
                                    Modifier.weight(1f),
                                    fontSize = 13.sp,
                                )
                                TextButton(onClick = { onIntent(HomeIntent.Refresh) }) {
                                    Text(stringResource(MR.strings.home_retry.resourceId))
                                }
                            }
                        }
                        if (local is Async.Loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    HomeTypes(
                        state.filter.type,
                        {
                            onIntent(HomeIntent.Filter(state.filter.copy(type = it)))
                            top()
                        },
                        { onPanel(Panel.Filter) },
                    )
                    Spacer(Modifier.height(10.dp))
                    val title =
                        when (state.tab) {
                            HomeTab.Favorites -> MR.strings.home_favorites.resourceId
                            HomeTab.Explore -> MR.strings.home_all_entries.resourceId
                            else -> MR.strings.home_guide.resourceId
                        }
                    SectionHeading(
                        stringResource(title),
                        stringResource(state.order.label()),
                        R.drawable.pdx_down,
                    ) {
                        onPanel(Panel.Sort)
                    }
                }
            }
            if (list.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val noFavorites = state.tab == HomeTab.Favorites && state.favorites.isEmpty()
                    val empty =
                        if (noFavorites) {
                            PokemonPageState.Empty(
                                stringResource(MR.strings.home_no_favorite.resourceId),
                                stringResource(MR.strings.home_save_hint.resourceId),
                                PokemonStateAction(
                                    stringResource(MR.strings.home_browse.resourceId),
                                ) {
                                    onIntent(HomeIntent.Switch(HomeTab.Dex))
                                    top()
                                },
                            )
                        } else {
                            PokemonPageState.Empty(
                                stringResource(MR.strings.home_zero.resourceId),
                                stringResource(MR.strings.home_another.resourceId),
                                PokemonStateAction(
                                    stringResource(MR.strings.home_clear_filter.resourceId),
                                ) {
                                    onIntent(HomeIntent.Filter(DexFilter()))
                                },
                            )
                        }
                    PokemonStateView(empty, Modifier.fillMaxWidth().heightIn(min = 240.dp))
                }
            }
            items(list, key = { it.id }) { item ->
                PokemonCard(
                    item,
                    item.id in state.favorites,
                    { onIntent(HomeIntent.Favorite(item.id)) },
                    { onDetail(item.id) },
                )
            }
        }
    }
}

@Preview(locale = "zh", widthDp = 412, heightDp = 700)
@Composable
private fun GridPreview() {
    PokemonTheme {
        Surface { CatalogGrid(previewHome, rememberLazyGridState(), false, {}, {}, {}, {}, {}) }
    }
}

private data class TabIcon(val text: Int, val line: Int, val solid: Int)

@Composable
private fun HomeNavigation(tab: HomeTab, onSwitch: (HomeTab) -> Unit) {
    val colors = MaterialTheme.pokemonColors
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(color = colors.divider)
        Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 12.dp)) {
            for (entry in HomeTab.entries) {
                val icon =
                    when (entry) {
                        HomeTab.Dex ->
                            TabIcon(
                                MR.strings.home_dex.resourceId,
                                R.drawable.pdx_dex,
                                R.drawable.pdx_dex_on,
                            )

                        HomeTab.Explore ->
                            TabIcon(
                                MR.strings.home_explore.resourceId,
                                R.drawable.pdx_explore,
                                R.drawable.pdx_explore_on,
                            )

                        HomeTab.Favorites ->
                            TabIcon(
                                MR.strings.home_favorites.resourceId,
                                R.drawable.pdx_favorite,
                                R.drawable.pdx_favorite_on,
                            )

                        HomeTab.Profile ->
                            TabIcon(
                                MR.strings.home_profile.resourceId,
                                R.drawable.pdx_profile,
                                R.drawable.pdx_profile_on,
                            )
                    }
                val active = tab == entry
                val tint = if (active) colors.selected else colors.textSecondary
                Column(
                    Modifier.weight(1f).heightIn(min = 66.dp).testTag("tab-$entry").selectable(
                        active,
                        role = Role.Tab,
                    ) {
                        onSwitch(entry)
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
                ) {
                    Crossfade(
                        active,
                        animationSpec = tween(160),
                        label = "Navigation icon",
                    ) { selected ->
                        Icon(
                            painterResource(if (selected) icon.solid else icon.line),
                            null,
                            Modifier.size(24.dp),
                            tint = tint,
                        )
                    }
                    Text(
                        stringResource(icon.text),
                        color = tint,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun Profile(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    catalog: Async<List<Pokemon>> = Async.Uninitialized,
    dailySetting: DailySetting = DailySetting.Off,
    onToggleDaily: () -> Unit = {},
) {
    val colors = MaterialTheme.pokemonColors
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(MR.strings.home_profile.resourceId),
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
        )
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.control)
                .clickable(onClick = onToggleTheme)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painterResource(if (darkTheme) R.drawable.ic_sun else R.drawable.ic_moon),
                stringResource(
                    if (darkTheme) {
                        MR.strings.theme_switch_to_light.resourceId
                    } else {
                        MR.strings.theme_switch_to_dark.resourceId
                    },
                ),
            )
            Text(
                stringResource(MR.strings.home_theme.resourceId),
                Modifier.weight(1f),
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(
                    if (darkTheme) {
                        MR.strings.home_dark.resourceId
                    } else {
                        MR.strings.home_light.resourceId
                    },
                ),
                color = colors.textSecondary,
            )
            Switch(checked = darkTheme, onCheckedChange = null)
        }
        NotificationPreference(dailySetting, onToggleDaily)
        if (catalog is Async.Fail) {
            Text(
                stringResource(
                    if (catalog.value == null) {
                        MR.strings.home_error.resourceId
                    } else {
                        MR.strings.home_offline.resourceId
                    },
                ),
                color = colors.textSecondary,
                fontSize = 14.sp,
            )
        }
        PokemonButton(
            stringResource(MR.strings.home_refresh.resourceId),
            onRefresh,
            Modifier.fillMaxWidth(),
            style = PokemonButtonStyle.Secondary,
            enabled = catalog !is Async.Loading,
        )
    }
}

@Preview(locale = "zh", widthDp = 412, heightDp = 884)
@Preview(locale = "zh", widthDp = 412, heightDp = 884, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(locale = "en", widthDp = 880, heightDp = 392)
@Composable
private fun HomePreview() {
    PokemonHomeScreen(previewHome, {}, isSystemInDarkTheme(), {})
}

@Preview(locale = "zh")
@Composable
private fun LoadingPreview() {
    PokemonHomeScreen(HomeState(), {}, false, {})
}

@Preview(locale = "zh")
@Composable
private fun EmptyPreview() {
    PokemonHomeScreen(HomeState(Async.Success(emptyList())), {}, false, {})
}

@Preview(locale = "zh")
@Composable
private fun ErrorPreview() {
    PokemonHomeScreen(
        HomeState(Async.Fail(com.seraphim.android.core.framework.RequestProblem("connection"))),
        {},
        false,
        {},
    )
}

@Preview(locale = "zh")
@Composable
private fun NavigationPreview() {
    PokemonTheme { Surface { HomeNavigation(HomeTab.Dex, {}) } }
}

@Preview(locale = "zh", widthDp = 412, heightDp = 884)
@Preview(locale = "en", widthDp = 360, heightDp = 720, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ProfilePreview() {
    val dark = isSystemInDarkTheme()
    PokemonTheme(dark) {
        Surface {
            Profile(
                dark,
                {},
                {},
                dailySetting = if (dark) DailySetting.On else DailySetting.NeedsPermission,
            )
        }
    }
}

@Preview(locale = "zh", widthDp = 320)
@Preview(locale = "en", widthDp = 320, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BlockedProfilePreview() {
    val dark = isSystemInDarkTheme()
    PokemonTheme(dark) { Surface { Profile(dark, {}, {}, dailySetting = DailySetting.Blocked) } }
}
