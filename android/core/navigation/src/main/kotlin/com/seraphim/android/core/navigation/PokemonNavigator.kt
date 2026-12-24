package com.seraphim.android.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay

/** Use serializable keys containing only the arguments needed to reopen each screen. */
class PokemonNavigator internal constructor(internal val backStack: NavBackStack<NavKey>) {
    fun navigate(destination: NavKey) {
        backStack.add(destination)
    }

    /** Returns false at the root so its host can handle Back. */
    fun goBack(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }
}

@Composable
fun rememberPokemonNavigator(start: NavKey): PokemonNavigator {
    val backStack = rememberNavBackStack(start)
    return remember(backStack) { PokemonNavigator(backStack) }
}

/** Resolve each screen's ViewModel inside its entry to bind it to that entry's lifetime. */
@Composable
fun PokemonNavDisplay(
    navigator: PokemonNavigator,
    modifier: Modifier = Modifier,
    entries: EntryProviderScope<NavKey>.() -> Unit,
) {
    NavDisplay(
        backStack = navigator.backStack,
        modifier = modifier,
        onBack = { navigator.goBack() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider(builder = entries),
    )
}
