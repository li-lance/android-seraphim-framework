package com.seraphim.android.pokemon

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.seraphim.android.core.framework.Async
import com.seraphim.android.core.framework.RequestProblem
import com.seraphim.android.core.ui.components.PokemonTypeStyle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class HomeCatalogTest {
    @Test
    fun offlineIndexCoversAllEntriesAndKeepsFeaturedOrder() = runBlocking {
        val index = GlobalContext.get().get<HomeCatalog>().index()
        assertEquals((1..1025).toList(), index.map { it.id })
        assertEquals(index.size, index.distinctBy { it.identifier }.size)
        assertTrue(index.all { it.types.size in 1..2 && it.baseTotal > 0 })
        assertTrue(index.all { it.stats.size == 6 && it.stats.sum() == it.baseTotal })
        assertEquals(listOf(45, 49, 49, 65, 65, 45), index.first().stats)
        val offline = HomeState(catalog = Async.Fail(RequestProblem("connection"), index))
        assertEquals(featuredArtwork.keys.toList(), offline.visibleEntries().map { it.id })
        assertEquals(index, offline.copy(tab = HomeTab.Explore).visibleEntries())
        assertEquals("皮卡丘", index.single { it.matches("#0025") }.chinese)
        assertEquals("Gengar", index.single { it.matches("耿鬼") }.english)
        val legends = offline.copy(
            filter = DexFilter(legendary = true, generation = 3, type = PokemonTypeStyle.Dragon),
            favorites = setOf(384),
            order = DexOrder.Stats,
        )
        assertTrue(legends.visibleEntries().any { it.id == 384 })
        assertEquals(384, legends.copy(tab = HomeTab.Favorites).visibleEntries().single().id)
        val stats = legends.visibleEntries().map { it.baseTotal }
        assertEquals(stats.sortedDescending(), stats)
    }

    @Test
    fun measurementsUseInclusiveLowerBoundsAndMatchSecondaryTypes() {
        val item = Pokemon(
            1, "bulbasaur", "Bulbasaur", "妙蛙种子", 1, 10, 100, 318, false,
            listOf(PokemonTypeStyle.Grass, PokemonTypeStyle.Poison),
        )
        val filter = DexFilter(
            type = PokemonTypeStyle.Poison,
            height = SizeFilter.AtLeast,
            weight = SizeFilter.AtLeast,
        )
        assertTrue(filter.matches(item, emptySet()))
        assertFalse(filter.copy(height = SizeFilter.Below).matches(item, emptySet()))
        assertFalse(filter.copy(weight = SizeFilter.Below).matches(item, emptySet()))
        assertFalse(filter.copy(saved = true).matches(item, emptySet()))
        assertTrue(filter.copy(saved = true).matches(item, setOf(item.id)))
    }
}
