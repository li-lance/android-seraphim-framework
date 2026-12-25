package com.seraphim.android.pokemon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.core.ui.components.PokemonTypeStyle
import com.seraphim.android.pokemon.Pokemon
import com.seraphim.android.pokemon.Profile
import com.seraphim.android.pokemon.R
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.home_base
import com.seraphim.shared.i18n.home_height
import com.seraphim.shared.i18n.home_weight

internal val previewFamily = listOf(
    previewHome.entries.first().copy(stats = listOf(45, 49, 49, 65, 65, 45)),
    Pokemon(
        2, "ivysaur", "Ivysaur", "妙蛙草", 1, 10, 130, 405, false,
        listOf(
            PokemonTypeStyle.Grass,
            PokemonTypeStyle.Poison,
        ),
        listOf(60, 62, 63, 80, 80, 60),
    ),
    Pokemon(
        3, "venusaur", "Venusaur", "妙蛙花", 1, 20, 1000, 525, false,
        listOf(
            PokemonTypeStyle.Grass,
            PokemonTypeStyle.Poison,
        ),
        listOf(80, 82, 83, 100, 100, 80),
    ),
)

@Composable
internal fun DetailHeading(title: Int, trailing: String = "") {
    val p = MaterialTheme.pokemonColors
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(title),
            fontSize = 19.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Black,
            color = p.textPrimary,
        )
        if (trailing.isNotEmpty()) {
            Text(
                trailing,
                Modifier.padding(start = 8.dp),
                color = p.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
internal fun ProfileInfo(item: Pokemon, full: Boolean) {
    val colors = MaterialTheme.pokemonColors
    val summary = when (item.id) {
        1 -> R.string.dex_profile_1
        2 -> R.string.dex_profile_2
        3 -> R.string.dex_profile_3
        4 -> R.string.dex_profile_4
        7 -> R.string.dex_profile_7
        25 -> R.string.dex_profile_25
        39 -> R.string.dex_profile_39
        54 -> R.string.dex_profile_54
        94 -> R.string.dex_profile_94
        133 -> R.string.dex_profile_133
        150 -> R.string.dex_profile_150
        152 -> R.string.dex_profile_152
        155 -> R.string.dex_profile_155
        158 -> R.string.dex_profile_158
        252 -> R.string.dex_profile_252
        255 -> R.string.dex_profile_255
        258 -> R.string.dex_profile_258
        384 -> R.string.dex_profile_384
        else -> R.string.dex_general
    }
    val gen = when (item.generation) {
        1 -> stringResource(R.string.dex_kanto)
        2 -> stringResource(R.string.dex_johto)
        3 -> stringResource(R.string.dex_hoenn)
        else -> stringResource(R.string.dex_generation, item.generation)
    }
    DetailHeading(R.string.dex_intro, gen)
    Text(
        if (summary == R.string.dex_general) {
            stringResource(
                summary,
                item.localizedName(),
                item.generation,
                item.stats.maxOrNull() ?: 0,
            )
        } else {
            stringResource(summary)
        },
        Modifier.padding(top = 9.dp, bottom = 20.dp),
        fontSize = 15.sp,
        lineHeight = 24.sp,
        color = colors.textSecondary,
    )
    val height = MR.strings.home_height.resourceId to "${item.heightDm / 10.0} m"
    val weight = MR.strings.home_weight.resourceId to "${item.weightHg / 10.0} kg"
    val fields = if (full) {
        listOf(R.string.dex_category to stringResource(R.string.dex_seed), height, weight)
    } else {
        listOf(height, weight, MR.strings.home_base.resourceId to item.baseTotal.toString())
    }
    Row(
        Modifier.fillMaxWidth().background(
            colors.control,
            RoundedCornerShape(16.dp),
        ).padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        fields.forEachIndexed { index, (k, value) ->
            if (index > 0) Box(Modifier.size(1.dp, 38.dp).background(colors.divider))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(k),
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    value,
                    fontSize = 16.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    Spacer(Modifier.height(21.dp))
    if (full) {
        DetailHeading(R.string.dex_abilities)
        AbilityRow(PokemonTypeStyle.Grass, R.string.dex_overgrow, R.string.dex_overgrow_text)
        AbilityRow(
            PokemonTypeStyle.Fire,
            R.string.dex_chlorophyll,
            R.string.dex_chlorophyll_text,
            true,
        )
        Spacer(Modifier.height(21.dp))
        DetailHeading(R.string.dex_breeding, stringResource(R.string.dex_eggs))
        val blue = colors.types.water.text
        Row(
            Modifier.padding(
                vertical = 10.dp,
            ).fillMaxWidth().height(7.dp).background(colors.favorite, CircleShape),
        ) {
            Box(Modifier.fillMaxWidth(.875f).height(7.dp).background(blue, CircleShape))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.dex_gender_m), color = blue, fontSize = 13.sp)
            Text(stringResource(R.string.dex_gender_f), color = colors.favorite, fontSize = 13.sp)
        }
    } else if (item.stats.size == 6) {
        DetailHeading(R.string.dex_base, stringResource(R.string.dex_scale))
        val labels = stringArrayResource(R.array.dex_stat_names)
        val best = item.stats.max()
        val accent = item.types.first().colors(colors.types).text
        val zh = LocalConfiguration.current.locales[0].language == "zh"
        val labelWidth = if (zh) 56.dp else 80.dp
        Spacer(Modifier.height(10.dp))
        item.stats.forEachIndexed { i, stat ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 36.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    labels[i],
                    Modifier.width(labelWidth),
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                )
                Box(Modifier.weight(1f)) {
                    val fill = if (stat == best) accent else accent.copy(alpha = .65f)
                    StatBar(stat / 255f, fill)
                }
                Text(
                    stat.toString(),
                    Modifier.width(48.dp),
                    textAlign = TextAlign.End,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp,
                    color = if (stat == best) accent else colors.textPrimary,
                )
            }
        }
        val strongest = labels.filterIndexed { i, _ -> item.stats[i] == best }.joinToString(" / ")
        DetailNote(stringResource(R.string.dex_best, strongest, best, item.stats.average()))
    }
}

@Composable
private fun AbilityRow(
    kind: PokemonTypeStyle,
    title: Int,
    description: Int,
    hidden: Boolean = false,
) {
    val palette = MaterialTheme.pokemonColors
    val color = kind.colors(palette.types)
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(kind.icon),
            null,
            Modifier.size(40.dp).background(color.background, CircleShape).padding(10.dp),
            tint = color.text,
        )
        Column(Modifier.padding(start = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(title), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (hidden) {
                    Text(
                        stringResource(R.string.dex_hidden),
                        Modifier.padding(
                            start = 8.dp,
                        ).background(
                            palette.control,
                            RoundedCornerShape(6.dp),
                        ).padding(horizontal = 7.dp, vertical = 2.dp),
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
            Text(
                stringResource(description),
                color = palette.textSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
            )
        }
    }
}

@Composable
internal fun DetailNote(note: String) {
    val palette = MaterialTheme.pokemonColors
    Text(
        note,
        Modifier.fillMaxWidth().padding(
            top = 12.dp,
        ).background(palette.control, RoundedCornerShape(12.dp)).padding(10.dp),
        color = palette.textSecondary,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        textAlign = TextAlign.Center,
    )
}

@Preview(widthDp = 372, locale = "zh")
@Composable
private fun InfoPreview() {
    PokemonTheme { Column { ProfileInfo(previewFamily.first(), true) } }
}

@Preview(widthDp = 372, locale = "zh")
@Composable
private fun CompactPreview() {
    PokemonTheme { Column { ProfileInfo(previewFamily.last(), false) } }
}

@Preview(locale = "zh")
@Composable
private fun AbilityPreview() {
    PokemonTheme {
        AbilityRow(PokemonTypeStyle.Grass, R.string.dex_overgrow, R.string.dex_overgrow_text)
    }
}

@Preview(locale = "en")
@Composable
private fun HeadingPreview() {
    PokemonTheme { DetailHeading(R.string.dex_base) }
}

@Preview(locale = "zh")
@Composable
private fun NotePreview() {
    PokemonTheme { DetailNote(stringResource(R.string.dex_eggs)) }
}
