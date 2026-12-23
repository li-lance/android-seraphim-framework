package com.seraphim.android.core.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seraphim.android.core.theme.PokemonTypeColors
import com.seraphim.android.core.theme.PokemonTypePalette
import com.seraphim.android.core.theme.pokemonColors

/** Visual styles only. Labels, order and domain identifiers belong to the caller. */
enum class PokemonTypeStyle(
    @DrawableRes val icon: Int,
    val colors: (PokemonTypePalette) -> PokemonTypeColors,
) {
    Fire(R.drawable.android_core_ui_components_fire, PokemonTypePalette::fire),
    Water(R.drawable.android_core_ui_components_water, PokemonTypePalette::water),
    Grass(R.drawable.android_core_ui_components_grass, PokemonTypePalette::grass),
    Electric(R.drawable.android_core_ui_components_electric, PokemonTypePalette::electric),
    Normal(R.drawable.android_core_ui_components_normal, PokemonTypePalette::normal),
    Poison(R.drawable.android_core_ui_components_poison, PokemonTypePalette::poison),
    Ghost(R.drawable.android_core_ui_components_ghost, PokemonTypePalette::ghost),
    Fairy(R.drawable.android_core_ui_components_fairy, PokemonTypePalette::fairy),
    Psychic(R.drawable.android_core_ui_components_psychic, PokemonTypePalette::psychic),
    Dragon(R.drawable.android_core_ui_components_dragon, PokemonTypePalette::dragon),
    Flying(R.drawable.android_core_ui_components_flying, PokemonTypePalette::flying),
    Ice(R.drawable.android_core_ui_components_ice, PokemonTypePalette::ice),
    Rock(R.drawable.android_core_ui_components_rock, PokemonTypePalette::rock),
    Ground(R.drawable.android_core_ui_components_ground, PokemonTypePalette::ground),
    Fighting(R.drawable.android_core_ui_components_fighting, PokemonTypePalette::fighting),
    Bug(R.drawable.android_core_ui_components_bug, PokemonTypePalette::bug),
    Steel(R.drawable.android_core_ui_components_steel, PokemonTypePalette::steel),
    Dark(R.drawable.android_core_ui_components_dark, PokemonTypePalette::dark),
}

/** [labels] determines the displayed types and their order. Null means unrestricted. */
@Composable
fun PokemonTypeFilter(
    title: String,
    allText: String,
    labels: Map<PokemonTypeStyle, String>,
    selected: PokemonTypeStyle?,
    onSelect: (PokemonTypeStyle?) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
) {
    val colors = MaterialTheme.pokemonColors
    val entries = labels.entries.toList()
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterLabel(title)
            if (hint != null) {
                Spacer(Modifier.weight(1f))
                Text(hint, color = colors.textHint, fontSize = 12.sp)
            }
        }
        ChoiceGrid(count = entries.size + 1) { index ->
            val entry = entries.getOrNull(index - 1)
            FilterChoice(
                label = entry?.value ?: allText,
                selected = selected == entry?.key,
                onClick = { onSelect(entry?.key) },
                type = entry?.key,
            )
        }
        HorizontalDivider(Modifier.padding(vertical = 14.dp), color = colors.divider)
    }
}

/** A single-choice row, for example generation, height or weight. */
@Composable
fun PokemonFilterRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.widthIn(min = 48.dp, max = 88.dp)) { FilterLabel(label) }
        ChoiceGrid(count = options.size) { index ->
            FilterChoice(
                label = options[index],
                selected = selectedIndex == index,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
fun PokemonFilterToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.pokemonColors
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (checked) colors.selectedBackground else colors.control)
            .toggleable(checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun FilterLabel(label: String) {
    Text(
        text = label,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.pokemonColors.textPrimary,
    )
}

@Composable
private fun ChoiceGrid(count: Int, content: @Composable (Int) -> Unit) {
    if (count == 0) return
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()) {
        val gap = 8.dp
        val columns = ((maxWidth + gap) / (66.dp + gap)).toInt().coerceIn(1, minOf(4, count))
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (start in 0 until count step columns) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    repeat(columns) { offset ->
                        Box(Modifier.weight(1f)) {
                            if (start + offset < count) content(start + offset)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    type: PokemonTypeStyle? = null,
) {
    val colors = MaterialTheme.pokemonColors
    val palette = type?.colors?.invoke(colors.types)
    val foreground = palette?.text ?: colors.textPrimary
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(palette?.background ?: colors.control)
            .then(if (selected) Modifier.border(1.6.dp, colors.selected, shape) else Modifier)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (type != null) {
            Icon(
                painter = painterResource(type.icon),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = foreground,
            )
        }
        Text(
            text = label,
            color = foreground,
            fontSize = 13.sp,
            lineHeight = 22.sp,
            fontWeight = if (selected || type != null) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}
