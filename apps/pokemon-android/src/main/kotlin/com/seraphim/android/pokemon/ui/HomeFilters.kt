package com.seraphim.android.pokemon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.core.ui.components.PokemonBottomSheet
import com.seraphim.android.core.ui.components.PokemonButton
import com.seraphim.android.core.ui.components.PokemonButtonStyle
import com.seraphim.android.core.ui.components.PokemonFilterBottomSheet
import com.seraphim.android.core.ui.components.PokemonFilterRow
import com.seraphim.android.core.ui.components.PokemonFilterToggle
import com.seraphim.android.core.ui.components.PokemonTypeFilter
import com.seraphim.android.core.ui.components.PokemonTypeStyle
import com.seraphim.android.pokemon.DexFilter
import com.seraphim.android.pokemon.DexOrder
import com.seraphim.android.pokemon.Pokemon
import com.seraphim.android.pokemon.R
import com.seraphim.android.pokemon.SizeFilter
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.home_add
import com.seraphim.shared.i18n.home_all
import com.seraphim.shared.i18n.home_all_types
import com.seraphim.shared.i18n.home_any
import com.seraphim.shared.i18n.home_apply
import com.seraphim.shared.i18n.home_ascending
import com.seraphim.shared.i18n.home_base
import com.seraphim.shared.i18n.home_close
import com.seraphim.shared.i18n.home_descending
import com.seraphim.shared.i18n.home_filter
import com.seraphim.shared.i18n.home_first
import com.seraphim.shared.i18n.home_generation
import com.seraphim.shared.i18n.home_heavier
import com.seraphim.shared.i18n.home_height
import com.seraphim.shared.i18n.home_height_sort
import com.seraphim.shared.i18n.home_legendary
import com.seraphim.shared.i18n.home_lighter
import com.seraphim.shared.i18n.home_one
import com.seraphim.shared.i18n.home_only_saved
import com.seraphim.shared.i18n.home_remove
import com.seraphim.shared.i18n.home_reset
import com.seraphim.shared.i18n.home_second
import com.seraphim.shared.i18n.home_shorter
import com.seraphim.shared.i18n.home_stats_sort
import com.seraphim.shared.i18n.home_taller
import com.seraphim.shared.i18n.home_third
import com.seraphim.shared.i18n.home_type
import com.seraphim.shared.i18n.home_types
import com.seraphim.shared.i18n.home_weight
import com.seraphim.shared.i18n.home_weight_sort

internal fun DexOrder.label() = when (this) {
    DexOrder.Number -> MR.strings.home_ascending.resourceId
    DexOrder.Reverse -> MR.strings.home_descending.resourceId
    DexOrder.Height -> MR.strings.home_height_sort.resourceId
    DexOrder.Weight -> MR.strings.home_weight_sort.resourceId
    DexOrder.Stats -> MR.strings.home_stats_sort.resourceId
}

@Composable
internal fun HomeTypes(
    selected: PokemonTypeStyle?,
    select: (PokemonTypeStyle?) -> Unit,
    openFilters: () -> Unit,
) {
    val colors = MaterialTheme.pokemonColors
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SectionHeading(
            stringResource(MR.strings.home_types.resourceId),
            stringResource(MR.strings.home_all_types.resourceId),
            R.drawable.pdx_next,
            openFilters,
        )
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (type in listOf(null) + PokemonTypeStyle.entries) {
                val palette = type?.colors?.invoke(colors.types)
                val color = palette?.text ?: colors.textPrimary
                val chosen = type == selected
                Row(
                    Modifier.clip(CircleShape)
                        .background(palette?.background ?: colors.control)
                        .then(if (chosen) Modifier.border(1.5.dp, color, CircleShape) else Modifier)
                        .testTag("type-$type")
                        .selectable(chosen) { select(type) }
                        .heightIn(min = 36.dp)
                        .padding(horizontal = if (type == null) 17.dp else 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (type != null) {
                        Icon(painterResource(type.icon), null, Modifier.size(17.dp), tint = color)
                    }
                    Text(
                        stringResource(type?.label() ?: MR.strings.home_all.resourceId),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = color,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SectionHeading(title: String, action: String, icon: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.pokemonColors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 30.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            Modifier.weight(1f),
            fontSize = 18.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Black,
        )
        Row(
            Modifier.clip(CircleShape).clickable(onClick = onClick).padding(vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                action,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary,
            )
            Icon(painterResource(icon), null, Modifier.size(16.dp), tint = colors.textSecondary)
        }
    }
}

@Composable
internal fun HomeFilterSheet(
    initial: DexFilter,
    onApply: (DexFilter) -> Unit,
    onClose: () -> Unit,
) {
    var draft by remember(initial) { mutableStateOf(initial) }
    PokemonFilterBottomSheet(
        title = stringResource(MR.strings.home_filter.resourceId),
        closeLabel = stringResource(MR.strings.home_close.resourceId),
        resetText = stringResource(MR.strings.home_reset.resourceId),
        applyText = stringResource(MR.strings.home_apply.resourceId),
        onReset = { draft = DexFilter() },
        onApply = { onApply(draft) },
        onDismissRequest = onClose,
    ) {
        val any = stringResource(MR.strings.home_any.resourceId)
        val types = PokemonTypeStyle.entries.associateWith { stringResource(it.label()) }
        PokemonTypeFilter(
            stringResource(MR.strings.home_type.resourceId),
            any,
            types,
            draft.type,
            { draft = draft.copy(type = it) },
            hint = stringResource(MR.strings.home_one.resourceId),
        )
        PokemonFilterRow(
            stringResource(MR.strings.home_generation.resourceId),
            listOf(
                any,
                stringResource(MR.strings.home_first.resourceId),
                stringResource(MR.strings.home_second.resourceId),
                stringResource(MR.strings.home_third.resourceId),
            ),
            draft.generation,
            { draft = draft.copy(generation = it) },
        )
        PokemonFilterRow(
            stringResource(MR.strings.home_height.resourceId),
            listOf(
                any,
                stringResource(MR.strings.home_shorter.resourceId),
                stringResource(MR.strings.home_taller.resourceId),
            ),
            draft.height.ordinal,
            { draft = draft.copy(height = SizeFilter.entries[it]) },
        )
        PokemonFilterRow(
            stringResource(MR.strings.home_weight.resourceId),
            listOf(
                any,
                stringResource(MR.strings.home_lighter.resourceId),
                stringResource(MR.strings.home_heavier.resourceId),
            ),
            draft.weight.ordinal,
            { draft = draft.copy(weight = SizeFilter.entries[it]) },
        )
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PokemonFilterToggle(
                stringResource(MR.strings.home_legendary.resourceId),
                draft.legendary,
                { draft = draft.copy(legendary = it) },
                Modifier.weight(1f),
            )
            PokemonFilterToggle(
                stringResource(MR.strings.home_only_saved.resourceId),
                draft.saved,
                { draft = draft.copy(saved = it) },
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun PokemonSummary(
    item: Pokemon,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onClose: () -> Unit,
    onDetail: (Rect?) -> Unit = {},
) {
    var artRect by remember(item.id) { mutableStateOf<Rect?>(null) }
    val colors = MaterialTheme.pokemonColors
    PokemonBottomSheet(
        title = item.localizedName() + "  " + item.number,
        closeLabel = stringResource(MR.strings.home_close.resourceId),
        onDismissRequest = onClose,
        footer = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PokemonButton(
                    stringResource(
                        if (favorite) {
                            MR.strings.home_remove.resourceId
                        } else {
                            MR.strings.home_add.resourceId
                        },
                    ),
                    onFavorite,
                    Modifier.weight(1f),
                    style = PokemonButtonStyle.Secondary,
                )
                PokemonButton(
                    stringResource(R.string.dex_view_details),
                    { onDetail(artRect) },
                    Modifier.weight(1.35f).testTag("preview-detail"),
                )
            }
        },
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PokemonArt(
                item,
                Modifier.size(172.dp).onGloballyPositioned {
                    artRect = it.screenRect()
                },
            )
            TypeTags(item)
            Row(
                Modifier.fillMaxWidth().padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                for (
                (label, value) in
                listOf(
                    MR.strings.home_height.resourceId to "${item.heightDm / 10.0} m",
                    MR.strings.home_weight.resourceId to "${item.weightHg / 10.0} kg",
                    MR.strings.home_base.resourceId to item.baseTotal.toString(),
                )
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(value, fontWeight = FontWeight.Bold)
                        Text(stringResource(label), fontSize = 12.sp, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@Preview(locale = "zh", widthDp = 372)
@Composable
private fun TypesPreview() {
    PokemonTheme { HomeTypes(null, {}, {}) }
}

@Preview(locale = "zh", widthDp = 372)
@Composable
private fun HeadingPreview() {
    PokemonTheme { SectionHeading("宝可梦图鉴", "编号升序", R.drawable.pdx_down, {}) }
}

@Preview(locale = "zh")
@Composable
private fun FilterSheetPreview() {
    PokemonTheme { HomeFilterSheet(DexFilter(), {}, {}) }
}

@Preview(locale = "zh")
@Composable
private fun SummaryPreview() {
    PokemonTheme { PokemonSummary(previewHome.entries.last(), false, {}, {}) }
}
