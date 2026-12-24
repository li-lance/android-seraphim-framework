package com.seraphim.android.core.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class PokemonNavigatorTest {
    private data object Home : NavKey

    private data class Detail(val name: String) : NavKey

    @Test
    fun backRestoresPreviousKeyAndNeverPopsTheRoot() {
        val stack = NavBackStack<NavKey>(Home)
        val navigator = PokemonNavigator(stack)
        assertFalse(navigator.goBack())
        navigator.navigate(Detail("pikachu"))
        navigator.navigate(Detail("squirtle"))
        assertEquals(Detail("squirtle"), stack.last())
        assertTrue(navigator.goBack())
        assertEquals(Detail("pikachu"), stack.last())
        assertTrue(navigator.goBack())
        assertFalse(navigator.goBack())
        assertEquals(Home, stack.single())
    }
}
