package com.seraphim.android.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

private data object PreviewHome : NavKey

@Preview(name = "Navigation host", showBackground = true)
@Composable
private fun PokemonNavDisplayPreview() {
    val navigator = remember { PokemonNavigator(NavBackStack(PreviewHome)) }
    PokemonNavDisplay(navigator, Modifier.safeDrawingPadding().padding(24.dp)) {
        entry<PreviewHome> { Text("Pokédex", style = MaterialTheme.typography.titleLarge) }
    }
}
