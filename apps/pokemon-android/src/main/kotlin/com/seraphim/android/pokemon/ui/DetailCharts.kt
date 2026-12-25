package com.seraphim.android.pokemon.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun StatBar(fraction: Float, color: Color) {
    val progress by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(240), label = "Base stat")
    val p = MaterialTheme.pokemonColors
    Box(Modifier.fillMaxWidth().height(7.dp).background(p.divider, CircleShape)) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(color, CircleShape))
    }
}

@Composable
private fun Total(item: Pokemon) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.dex_total),
            color = MaterialTheme.pokemonColors.textSecondary,
            fontSize = 13.sp,
        )
        Text(
            item.baseTotal.toString(),
            Modifier.padding(start = 6.dp),
            color = MaterialTheme.pokemonColors.types.grass.text,
            fontSize = 23.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

@Composable
internal fun AbilityChart(data: Profile) {
    val p = MaterialTheme.pokemonColors
    val green = p.types.grass.text
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { DetailHeading(R.string.dex_base) }
        Total(data.item)
    }
    val order = listOf(0, 1, 2, 5, 4, 3)
    val labels = stringArrayResource(R.array.dex_stat_names)
    val preview = androidx.compose.ui.platform.LocalInspectionMode.current
    val progress = remember { Animatable(if (preview) 1f else 0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(360)) }
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(272.dp),
        contentAlignment = Alignment.Center,
    ) {
        val radius = minOf(maxWidth * .25f, 94.dp)
        val points = remember {
            List(6) {
                val angle = Math.PI * it / 3 - Math.PI / 2
                Offset(cos(angle).toFloat(), sin(angle).toFloat())
            }
        }
        Canvas(Modifier.size(radius * 2)) {
            val r = size.width / 2
            fun polygon(vertices: List<Offset>) = Path().apply {
                moveTo(vertices.first().x, vertices.first().y)
                vertices.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            repeat(4) { ring ->
                val hexagon = polygon(points.map { center + it * (r * (ring + 1) / 4) })
                drawPath(hexagon, p.divider, style = Stroke(1.dp.toPx()))
            }
            points.forEach { drawLine(p.divider, center, center + it * r, 1.dp.toPx()) }
            val values = points.mapIndexed { i, pt ->
                val fraction = data.item.stats[order[i]] / 100f
                center + pt * (r * fraction * progress.value)
            }
            val path = polygon(values)
            drawPath(path, green.copy(alpha = .17f))
            drawPath(path, green, style = Stroke(2.dp.toPx()))
            values.forEach {
                drawCircle(green, 4.dp.toPx(), it)
                drawCircle(p.canvas, 2.dp.toPx(), it)
            }
        }
        order.forEachIndexed { i, index ->
            val point = points[i]
            Row(
                Modifier.offset(x = (maxWidth * .37f) * point.x, y = 115.dp * point.y),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(labels[index], fontSize = 13.sp, color = p.textSecondary)
                Text(
                    data.item.stats[index].toString(),
                    Modifier.padding(start = 5.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().background(p.control, RoundedCornerShape(16.dp)).padding(14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.dex_family),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(stringResource(R.string.dex_base_total), fontSize = 12.sp, color = p.textSecondary)
        }
        data.family.forEach { item ->
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PokemonArt(item, Modifier.size(30.dp))
                Text(
                    item.localizedName(),
                    Modifier.weight(1f).padding(horizontal = 5.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
                val alpha = if (item.id == data.item.id) 1f else .66f
                Box(Modifier.weight(1.65f)) {
                    StatBar(item.baseTotal / 600f, green.copy(alpha = alpha))
                }
                Text(
                    item.baseTotal.toString(),
                    Modifier.width(48.dp),
                    fontSize = 14.sp,
                    textAlign = TextAlign.End,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
internal fun EvolutionRoute(family: List<Pokemon>, onOpen: (Int) -> Unit) {
    val p = MaterialTheme.pokemonColors
    val green = p.types.grass.text
    var selected by rememberSaveable { mutableIntStateOf(0) }
    DetailHeading(R.string.dex_route, stringResource(R.string.dex_route_hint))
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        family.forEachIndexed { i, item ->
            if (i > 0) {
                Column(
                    Modifier.padding(top = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (i == 1) "Lv.16" else "Lv.32",
                        fontSize = 11.sp,
                        color = p.textSecondary,
                        fontFamily = FontFamily.Monospace,
                    )
                    Icon(
                        painterResource(R.drawable.pdx_chevron_right),
                        null,
                        Modifier.size(16.dp),
                        tint = p.textSecondary,
                    )
                }
            }
            val active = i == selected
            val openLabel = stringResource(R.string.dex_view_details)
            val fill = if (active) p.types.grass.background else p.control
            val name = item.localizedName()
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.sizeIn(maxWidth = 86.dp).aspectRatio(1f)
                        .background(fill, CircleShape)
                        .then(if (active) Modifier.border(2.dp, green, CircleShape) else Modifier)
                        .testTag("evolve-" + item.id).semantics { contentDescription = name }
                        .clickable(role = Role.Button, onClickLabel = openLabel) { onOpen(item.id) }
                        .padding(5.dp),
                ) {
                    val art = Modifier.fillMaxSize()
                        .dexElement(item.id, DetailOrigin.Evolution, SharedPart.Art)
                    PokemonArt(item, art)
                }
                Column(
                    Modifier.fillMaxWidth()
                        .testTag("compare-" + item.id)
                        .selectable(active, role = Role.RadioButton) { selected = i }
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        name,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) green else p.textPrimary,
                    )
                    Text(
                        item.number,
                        fontSize = 11.sp,
                        color = p.textSecondary,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
    HorizontalDivider(color = p.divider)
    val item = family[selected]
    val delta = item.baseTotal - family.first().baseTotal
    val note = if (selected == 0) {
        stringResource(R.string.dex_first)
    } else {
        stringResource(R.string.dex_delta, delta)
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            item.localizedName(),
            Modifier.weight(1f, fill = false).padding(end = 6.dp),
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
        )
        TypeTags(item)
        Spacer(Modifier.weight(.6f))
        Total(item)
    }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            "${item.heightDm / 10.0} m  ·  ${item.weightHg / 10.0} kg",
            color = p.textSecondary,
            fontSize = 13.sp,
        )
        Text(
            note,
            color = green,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val labels = stringArrayResource(R.array.dex_stat_names)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        repeat(2) { column ->
            Column(Modifier.weight(1f)) {
                repeat(3) { row ->
                    val idx = column * 3 + row
                    val stat = item.stats[idx]
                    Row(
                        Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(labels[idx], fontSize = 14.sp, color = p.textSecondary)
                        Text(stat.toString(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    StatBar(
                        stat / 100f,
                        if (stat == item.stats.max()) green else green.copy(alpha = .7f),
                    )
                }
            }
        }
    }
    DetailNote(stringArrayResource(R.array.dex_evolution_notes)[selected])
}

@Preview(widthDp = 372, locale = "zh")
@Composable
private fun ChartPreview() {
    PokemonTheme { Column { AbilityChart(Profile(previewFamily.first(), previewFamily)) } }
}

@Preview(widthDp = 372, locale = "zh")
@Composable
private fun RoutePreview() {
    PokemonTheme { Column { EvolutionRoute(previewFamily) {} } }
}

@Preview(widthDp = 166)
@Composable
private fun BarPreview() {
    PokemonTheme { StatBar(.75f, MaterialTheme.pokemonColors.types.grass.text) }
}

@Preview(locale = "zh")
@Composable
private fun TotalPreview() {
    PokemonTheme { Total(previewFamily.first()) }
}
