package com.seraphim.android.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.pokemon_action_foreground
import com.seraphim.shared.i18n.pokemon_action_pressed
import com.seraphim.shared.i18n.pokemon_action_primary
import com.seraphim.shared.i18n.pokemon_background_canvas
import com.seraphim.shared.i18n.pokemon_background_control
import com.seraphim.shared.i18n.pokemon_background_dialog
import com.seraphim.shared.i18n.pokemon_background_scrim
import com.seraphim.shared.i18n.pokemon_brand_electric_yellow
import com.seraphim.shared.i18n.pokemon_brand_ink_black
import com.seraphim.shared.i18n.pokemon_brand_logo
import com.seraphim.shared.i18n.pokemon_brand_paper_white
import com.seraphim.shared.i18n.pokemon_decoration_ball_pattern
import com.seraphim.shared.i18n.pokemon_divider
import com.seraphim.shared.i18n.pokemon_splash_outline
import com.seraphim.shared.i18n.pokemon_state_favorite
import com.seraphim.shared.i18n.pokemon_state_selected
import com.seraphim.shared.i18n.pokemon_state_selected_background
import com.seraphim.shared.i18n.pokemon_status_bar_icons
import com.seraphim.shared.i18n.pokemon_text_hint
import com.seraphim.shared.i18n.pokemon_text_primary
import com.seraphim.shared.i18n.pokemon_text_secondary
import dev.icerock.moko.resources.ColorResource

@Immutable
class PokemonColors internal constructor(resolve: (ColorResource) -> Color) {
    val electricYellow = resolve(MR.colors.pokemon_brand_electric_yellow)
    val inkBlack = resolve(MR.colors.pokemon_brand_ink_black)
    val paperWhite = resolve(MR.colors.pokemon_brand_paper_white)
    val brandLogo = resolve(MR.colors.pokemon_brand_logo)

    val canvas = resolve(MR.colors.pokemon_background_canvas)
    val control = resolve(MR.colors.pokemon_background_control)
    val dialog = resolve(MR.colors.pokemon_background_dialog)
    val scrim = resolve(MR.colors.pokemon_background_scrim)

    val textPrimary = resolve(MR.colors.pokemon_text_primary)
    val textSecondary = resolve(MR.colors.pokemon_text_secondary)
    val textHint = resolve(MR.colors.pokemon_text_hint)
    val divider = resolve(MR.colors.pokemon_divider)

    val actionPrimary = resolve(MR.colors.pokemon_action_primary)
    val actionPressed = resolve(MR.colors.pokemon_action_pressed)
    val actionForeground = resolve(MR.colors.pokemon_action_foreground)

    val favorite = resolve(MR.colors.pokemon_state_favorite)
    val selected = resolve(MR.colors.pokemon_state_selected)
    val selectedBackground = resolve(MR.colors.pokemon_state_selected_background)

    val ballPattern = resolve(MR.colors.pokemon_decoration_ball_pattern)
    val statusBarIcons = resolve(MR.colors.pokemon_status_bar_icons)
    val splashOutline = resolve(MR.colors.pokemon_splash_outline)

    val types = PokemonTypePalette(resolve)
    val species = PokemonSpeciesPalette(resolve)
}
