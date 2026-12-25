package com.seraphim.android.pokemon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.core.ui.components.PokemonTypeStyle
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Bug
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Dark
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Dragon
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Electric
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Fairy
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Fighting
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Fire
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Flying
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Ghost
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Grass
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Ground
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Ice
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Normal
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Poison
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Psychic
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Rock
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Steel
import com.seraphim.android.core.ui.components.PokemonTypeStyle.Water
import com.seraphim.android.pokemon.Pokemon
import com.seraphim.android.pokemon.Profile
import com.seraphim.android.pokemon.R

private val typeOrder = listOf(
    Normal, Fire, Water, Electric, Grass, Ice, Fighting, Poison, Ground,
    Flying, Psychic, Bug, Rock, Ghost, Dragon, Dark, Steel, Fairy,
)

// Incoming damage against Grass/Poison, then Grass and Poison moves against single types.
private val multipliers = listOf(
    listOf(1f, 2f, .5f, .5f, .25f, 2f, .5f, 1f, 1f, 2f, 2f, 1f, 1f, 1f, 1f, 1f, 1f, .5f),
    listOf(1f, .5f, 2f, 1f, .5f, 1f, 1f, .5f, 2f, .5f, 1f, .5f, 2f, 1f, .5f, 1f, .5f, 1f),
    listOf(1f, 1f, 1f, 1f, 2f, 1f, 1f, .5f, .5f, 1f, 1f, 1f, .5f, .5f, 1f, 1f, 0f, 2f),
)

@Composable
internal fun Matchups() {
    val p = MaterialTheme.pokemonColors
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val defense = mode == 0
    val green = p.types.grass.text
    val high = if (defense) p.selected else green
    val low = if (defense) green else p.selected
    Row(
        Modifier.fillMaxWidth().background(
            p.control,
            RoundedCornerShape(14.dp),
        ).padding(4.dp).selectableGroup(),
    ) {
        stringArrayResource(R.array.dex_match_modes).forEachIndexed { i, label ->
            val active = mode == i
            Box(
                Modifier.weight(1f).heightIn(min = 40.dp).testTag("match-" + i)
                    .then(
                        if (active) {
                            Modifier.background(
                                p.canvas,
                                RoundedCornerShape(11.dp),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .selectable(active, role = Role.Tab) {
                        mode = i
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (active) p.textPrimary else p.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    DetailHeading(
        if (defense) R.string.dex_received else R.string.dex_dealt,
        if (defense) stringResource(Grass.label()) + " + " + stringResource(Poison.label()) else "",
    )
    val zh = LocalConfiguration.current.locales[0].language == "zh"
    val columns = if (zh && LocalConfiguration.current.fontScale <= 1.2f) 3 else 2
    typeOrder.chunked(columns).forEachIndexed { row, types ->
        Row(
            Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            types.forEachIndexed { i, kind ->
                val factor = multipliers[mode][row * columns + i]
                val color = when {
                    factor == 0f -> p.textPrimary
                    factor > 1 -> high
                    factor < 1 -> low
                    else -> p.textSecondary
                }
                val bg = if (factor == 1f) p.control else color.copy(alpha = .11f)
                Row(
                    Modifier.weight(
                        1f,
                    ).heightIn(
                        min = 40.dp,
                    ).background(bg, RoundedCornerShape(9.dp)).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(kind.icon),
                        null,
                        Modifier.size(15.dp),
                        tint = kind.colors(p.types).text,
                    )
                    Text(
                        stringResource(kind.label()),
                        Modifier.weight(1f).padding(start = 4.dp),
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    val value = when (factor) {
                        .25f -> "¼"
                        .5f -> "½"
                        else -> factor.toInt().toString()
                    }
                    Text(value + "×", fontSize = 14.sp, color = color, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    val legend = listOf(
        (if (defense) R.string.dex_weak else R.string.dex_effective) to high,
        R.string.dex_normal to p.textSecondary,
        (if (defense) R.string.dex_resist else R.string.dex_poor) to low,
    ) + if (mode == 2) listOf(R.string.dex_immune to p.textPrimary) else emptyList()
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    ) {
        legend.forEach { (label, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(color, CircleShape))
                Text(
                    stringResource(label),
                    Modifier.padding(start = 4.dp),
                    color = p.textSecondary,
                    fontSize = 12.sp,
                )
            }
        }
    }
    val (title, body) = when (mode) {
        0 -> R.string.dex_ground_title to R.string.dex_ground_text
        1 -> R.string.dex_grass_title to R.string.dex_grass_text
        else -> R.string.dex_poison_title to R.string.dex_poison_text
    }
    Text(stringResource(title), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Text(stringResource(body), fontSize = 13.sp, lineHeight = 20.sp, color = p.textSecondary)
}

private data class Move(
    val level: Int,
    val type: PokemonTypeStyle,
    val power: Int? = null,
    val accuracy: Int? = 100,
    val special: Boolean = false,
)

private val moves = listOf(
    Move(1, Normal), Move(1, Normal, 40), Move(3, Grass, 45), Move(6, Normal, accuracy = null),
    Move(
        9,
        Grass,
        accuracy = 90,
    ),
    Move(12, Grass, 55, 95), Move(15, Poison, accuracy = 75), Move(15, Grass, accuracy = 75),
    Move(
        18,
        Grass,
        80,
    ),
    Move(21, Normal, 90, 85), Move(24, Normal), Move(27, Grass, accuracy = null),
    Move(30, Grass), Move(33, Grass, 120, 85), Move(36, Grass, 120, special = true),
)

@Composable
internal fun MoveTable() {
    val p = MaterialTheme.pokemonColors
    val labels = stringArrayResource(R.array.dex_move_labels)
    val names = stringArrayResource(R.array.dex_move_names)
    val classes = stringArrayResource(R.array.dex_classes)
    val config = LocalConfiguration.current
    val zh = config.locales[0].language == "zh"
    DetailHeading(
        R.string.dex_move_title,
        stringResource(R.string.dex_version) + "  ·  " + moves.size,
    )
    val minWidth = (if (zh) 324.dp else 428.dp) * maxOf(config.fontScale, 1f)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxOf(minWidth, maxWidth)
        val weights = if (zh) {
            listOf(
                .7f,
                1.54f,
                1f,
                1f,
                .9f,
                1.08f,
            )
        } else {
            listOf(.6f, 1.84f, 1f, 1.22f, .84f, 1.04f)
        }
        Column(Modifier.horizontalScroll(rememberScrollState()).width(width)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 42.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                labels.forEachIndexed { i, s ->
                    Text(
                        s,
                        Modifier.weight(weights[i]),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = p.textSecondary,
                        textAlign = when (i) {
                            0, 1 -> TextAlign.Start
                            2, 3 -> TextAlign.Center
                            else -> TextAlign.End
                        },
                    )
                }
            }
            moves.forEachIndexed { i, m ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 45.dp).testTag("move-" + i),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        m.level.toString().padStart(2, '0'),
                        Modifier.weight(weights[0]),
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        color = p.textSecondary,
                    )
                    Text(
                        names[i],
                        Modifier.weight(weights[1]),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    val style = m.type.colors(p.types)
                    Box(Modifier.weight(weights[2]), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(m.type.label()),
                            Modifier.background(
                                style.background,
                                RoundedCornerShape(6.dp),
                            ).padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = style.text,
                        )
                    }
                    val category = when {
                        m.power == null -> 2
                        m.special -> 1
                        else -> 0
                    }
                    Text(
                        classes[category],
                        Modifier.weight(weights[3]),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = p.textSecondary,
                    )
                    Text(
                        m.power?.toString() ?: "—",
                        Modifier.weight(weights[4]),
                        fontSize = 13.sp,
                        textAlign = TextAlign.End,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        m.accuracy?.let {
                            it.toString() + "%"
                        } ?: "—",
                        Modifier.weight(weights[5]),
                        fontSize = 13.sp,
                        textAlign = TextAlign.End,
                        fontWeight = FontWeight.Bold,
                    )
                }
                HorizontalDivider(color = p.divider)
            }
        }
    }
}

@Preview(widthDp = 372, locale = "zh")
@Composable
private fun MatchupsPreview() {
    PokemonTheme { Column { Matchups() } }
}

@Preview(widthDp = 372, locale = "zh")
@Composable
private fun MovesPreview() {
    PokemonTheme { Column { MoveTable() } }
}
