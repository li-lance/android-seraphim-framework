package com.seraphim.android.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.pokemon_card_background_electric
import com.seraphim.shared.i18n.pokemon_card_background_fire
import com.seraphim.shared.i18n.pokemon_card_background_grass
import com.seraphim.shared.i18n.pokemon_card_background_normal
import com.seraphim.shared.i18n.pokemon_card_background_water
import com.seraphim.shared.i18n.pokemon_palette_bulbasaur_accent
import com.seraphim.shared.i18n.pokemon_palette_bulbasaur_primary
import com.seraphim.shared.i18n.pokemon_palette_charmander_accent
import com.seraphim.shared.i18n.pokemon_palette_charmander_primary
import com.seraphim.shared.i18n.pokemon_palette_eevee_accent
import com.seraphim.shared.i18n.pokemon_palette_eevee_primary
import com.seraphim.shared.i18n.pokemon_palette_pikachu_accent
import com.seraphim.shared.i18n.pokemon_palette_pikachu_primary
import com.seraphim.shared.i18n.pokemon_palette_squirtle_accent
import com.seraphim.shared.i18n.pokemon_palette_squirtle_primary
import dev.icerock.moko.resources.ColorResource

@Immutable
data class PokemonSpeciesColors(val primary: Color, val accent: Color, val background: Color)

@Immutable
class PokemonSpeciesPalette internal constructor(resolve: (ColorResource) -> Color) {
    val pikachu = PokemonSpeciesColors(
        primary = resolve(MR.colors.pokemon_palette_pikachu_primary),
        accent = resolve(MR.colors.pokemon_palette_pikachu_accent),
        background = resolve(MR.colors.pokemon_card_background_electric),
    )
    val bulbasaur = PokemonSpeciesColors(
        primary = resolve(MR.colors.pokemon_palette_bulbasaur_primary),
        accent = resolve(MR.colors.pokemon_palette_bulbasaur_accent),
        background = resolve(MR.colors.pokemon_card_background_grass),
    )
    val charmander = PokemonSpeciesColors(
        primary = resolve(MR.colors.pokemon_palette_charmander_primary),
        accent = resolve(MR.colors.pokemon_palette_charmander_accent),
        background = resolve(MR.colors.pokemon_card_background_fire),
    )
    val squirtle = PokemonSpeciesColors(
        primary = resolve(MR.colors.pokemon_palette_squirtle_primary),
        accent = resolve(MR.colors.pokemon_palette_squirtle_accent),
        background = resolve(MR.colors.pokemon_card_background_water),
    )
    val eevee = PokemonSpeciesColors(
        primary = resolve(MR.colors.pokemon_palette_eevee_primary),
        accent = resolve(MR.colors.pokemon_palette_eevee_accent),
        background = resolve(MR.colors.pokemon_card_background_normal),
    )
}
