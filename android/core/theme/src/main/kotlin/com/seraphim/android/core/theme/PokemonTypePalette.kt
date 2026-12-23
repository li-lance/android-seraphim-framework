package com.seraphim.android.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.pokemon_card_background_electric
import com.seraphim.shared.i18n.pokemon_card_background_fire
import com.seraphim.shared.i18n.pokemon_card_background_grass
import com.seraphim.shared.i18n.pokemon_card_background_normal
import com.seraphim.shared.i18n.pokemon_card_background_water
import com.seraphim.shared.i18n.pokemon_type_bug_background
import com.seraphim.shared.i18n.pokemon_type_bug_text
import com.seraphim.shared.i18n.pokemon_type_dark_background
import com.seraphim.shared.i18n.pokemon_type_dark_text
import com.seraphim.shared.i18n.pokemon_type_dragon_background
import com.seraphim.shared.i18n.pokemon_type_dragon_text
import com.seraphim.shared.i18n.pokemon_type_electric_background
import com.seraphim.shared.i18n.pokemon_type_electric_text
import com.seraphim.shared.i18n.pokemon_type_fairy_background
import com.seraphim.shared.i18n.pokemon_type_fairy_text
import com.seraphim.shared.i18n.pokemon_type_fighting_background
import com.seraphim.shared.i18n.pokemon_type_fighting_text
import com.seraphim.shared.i18n.pokemon_type_fire_background
import com.seraphim.shared.i18n.pokemon_type_fire_text
import com.seraphim.shared.i18n.pokemon_type_flying_background
import com.seraphim.shared.i18n.pokemon_type_flying_text
import com.seraphim.shared.i18n.pokemon_type_ghost_background
import com.seraphim.shared.i18n.pokemon_type_ghost_text
import com.seraphim.shared.i18n.pokemon_type_grass_background
import com.seraphim.shared.i18n.pokemon_type_grass_text
import com.seraphim.shared.i18n.pokemon_type_ground_background
import com.seraphim.shared.i18n.pokemon_type_ground_text
import com.seraphim.shared.i18n.pokemon_type_ice_background
import com.seraphim.shared.i18n.pokemon_type_ice_text
import com.seraphim.shared.i18n.pokemon_type_normal_background
import com.seraphim.shared.i18n.pokemon_type_normal_text
import com.seraphim.shared.i18n.pokemon_type_poison_background
import com.seraphim.shared.i18n.pokemon_type_poison_text
import com.seraphim.shared.i18n.pokemon_type_psychic_background
import com.seraphim.shared.i18n.pokemon_type_psychic_text
import com.seraphim.shared.i18n.pokemon_type_rock_background
import com.seraphim.shared.i18n.pokemon_type_rock_text
import com.seraphim.shared.i18n.pokemon_type_steel_background
import com.seraphim.shared.i18n.pokemon_type_steel_text
import com.seraphim.shared.i18n.pokemon_type_water_background
import com.seraphim.shared.i18n.pokemon_type_water_text
import dev.icerock.moko.resources.ColorResource

/** Only types with a separate card color in Figma have a [cardBackground]. */
@Immutable
data class PokemonTypeColors(
    val background: Color,
    val text: Color,
    val cardBackground: Color? = null,
)

@Immutable
class PokemonTypePalette internal constructor(resolve: (ColorResource) -> Color) {
    val normal = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_normal_background),
        text = resolve(MR.colors.pokemon_type_normal_text),
        cardBackground = resolve(MR.colors.pokemon_card_background_normal),
    )
    val fire = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_fire_background),
        text = resolve(MR.colors.pokemon_type_fire_text),
        cardBackground = resolve(MR.colors.pokemon_card_background_fire),
    )
    val water = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_water_background),
        text = resolve(MR.colors.pokemon_type_water_text),
        cardBackground = resolve(MR.colors.pokemon_card_background_water),
    )
    val electric = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_electric_background),
        text = resolve(MR.colors.pokemon_type_electric_text),
        cardBackground = resolve(MR.colors.pokemon_card_background_electric),
    )
    val grass = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_grass_background),
        text = resolve(MR.colors.pokemon_type_grass_text),
        cardBackground = resolve(MR.colors.pokemon_card_background_grass),
    )
    val ice = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_ice_background),
        text = resolve(MR.colors.pokemon_type_ice_text),
    )
    val fighting = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_fighting_background),
        text = resolve(MR.colors.pokemon_type_fighting_text),
    )
    val poison = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_poison_background),
        text = resolve(MR.colors.pokemon_type_poison_text),
    )
    val ground = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_ground_background),
        text = resolve(MR.colors.pokemon_type_ground_text),
    )
    val flying = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_flying_background),
        text = resolve(MR.colors.pokemon_type_flying_text),
    )
    val psychic = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_psychic_background),
        text = resolve(MR.colors.pokemon_type_psychic_text),
    )
    val bug = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_bug_background),
        text = resolve(MR.colors.pokemon_type_bug_text),
    )
    val rock = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_rock_background),
        text = resolve(MR.colors.pokemon_type_rock_text),
    )
    val ghost = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_ghost_background),
        text = resolve(MR.colors.pokemon_type_ghost_text),
    )
    val dragon = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_dragon_background),
        text = resolve(MR.colors.pokemon_type_dragon_text),
    )
    val dark = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_dark_background),
        text = resolve(MR.colors.pokemon_type_dark_text),
    )
    val steel = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_steel_background),
        text = resolve(MR.colors.pokemon_type_steel_text),
    )
    val fairy = PokemonTypeColors(
        background = resolve(MR.colors.pokemon_type_fairy_background),
        text = resolve(MR.colors.pokemon_type_fairy_text),
    )
}
