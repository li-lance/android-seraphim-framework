package com.seraphim.android.core.theme

import androidx.activity.ComponentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PokemonThemeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun figmaSpacingAndRadiiUseDensityIndependentUnits() {
        assertEquals(20.dp, PokemonDimensions.pageMargin)
        assertEquals(12.dp, PokemonDimensions.cardGap)
        assertEquals(4.dp, PokemonDimensions.tagGap)
        assertEquals(20.dp, PokemonDimensions.cardRadius)
        assertEquals(16.dp, PokemonDimensions.searchRadius)
    }

    @Test
    fun defaultThemeFollowsSystemAppearance() {
        compose.setContent {
            val systemDark = isSystemInDarkTheme()
            PokemonTheme {
                val surface = MaterialTheme.colorScheme.surface
                SideEffect {
                    assertEquals(if (systemDark) Color(0xFF202129) else Color.White, surface)
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun explicitAppearanceUpdatesMaterialAndTypeColorsTogether() {
        val dark = mutableStateOf(false)
        lateinit var scheme: ColorScheme
        lateinit var colors: PokemonColors
        compose.setContent {
            PokemonTheme(darkTheme = dark.value) {
                val currentScheme = MaterialTheme.colorScheme
                val currentColors = MaterialTheme.pokemonColors
                SideEffect {
                    scheme = currentScheme
                    colors = currentColors
                }
            }
        }
        compose.runOnIdle {
            assertEquals(Color.White, scheme.surface)
            assertEquals(Color(0xFFDC2638), scheme.primary)
            assertEquals(Color(0xFF202129), scheme.onSurface)
            assertEquals(Color(0x6E000000), scheme.scrim)
            assertEquals(Color(0xFF1B6D44), colors.types.grass.text)
            assertEquals(Color(0xFFC9EED4), colors.types.grass.background)
            assertEquals(Color(0xFFDFF4ED), colors.types.grass.cardBackground)
            assertNull(colors.types.ghost.cardBackground)
            assertEquals(Color(0xFFFFD83E), colors.species.pikachu.primary)
            assertEquals(Color(0xFFFFF2BA), colors.species.pikachu.background)
            assertEquals(colors.types.grass.cardBackground, colors.species.bulbasaur.background)
            dark.value = true
        }
        compose.runOnIdle {
            assertEquals(Color(0xFF202129), scheme.surface)
            assertEquals(Color(0xFFFF8491), scheme.primary)
            assertEquals(Color.White, scheme.onSurface)
            assertEquals(Color(0x99000000), scheme.scrim)
            assertEquals(Color(0xFFA0F0C5), colors.types.grass.text)
            assertEquals(Color(0xFF20523F), colors.types.grass.background)
            assertEquals(Color(0xFF233F38), colors.types.grass.cardBackground)
            assertEquals(Color(0x1AFFFFFF), colors.ballPattern)
            assertEquals(Color(0xFFDC2638), colors.brandLogo)
            assertEquals(Color(0xFFE84B33), colors.species.pikachu.accent)
            assertEquals(Color(0xFF463D25), colors.species.pikachu.background)
            assertEquals(colors.types.fire.cardBackground, colors.species.charmander.background)
            assertEquals(colors.types.water.cardBackground, colors.species.squirtle.background)
            assertEquals(colors.types.normal.cardBackground, colors.species.eevee.background)
        }
    }
}
