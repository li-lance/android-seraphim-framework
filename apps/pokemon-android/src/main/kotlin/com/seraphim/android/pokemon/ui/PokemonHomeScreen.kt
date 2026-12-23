package com.seraphim.android.pokemon.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.seraphim.android.pokemon.R
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.pokemon_empty_description
import com.seraphim.shared.i18n.pokemon_empty_title
import com.seraphim.shared.i18n.theme_switch_to_dark
import com.seraphim.shared.i18n.theme_switch_to_light

private val lightColors = lightColorScheme(
    surface = Color(0xFFF7F9FC),
    onSurface = Color(0xFF1D283C),
    onSurfaceVariant = Color(0xFF59677C),
    secondaryContainer = Color(0xFFE7ECF4),
    onSecondaryContainer = Color(0xFF25354F),
)

private val darkColors = darkColorScheme(
    surface = Color(0xFF111927),
    onSurface = Color(0xFFF1F5FC),
    onSurfaceVariant = Color(0xFFB2C0D7),
    secondaryContainer = Color(0xFF283750),
    onSecondaryContainer = Color(0xFFFFD675),
)

@Composable
internal fun PokemonHomeScreen(darkTheme: Boolean, onToggleTheme: () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) darkColors else lightColors) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.safeDrawingPadding().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PokemonHeader(darkTheme, onToggleTheme)
                BoxWithConstraints(Modifier.weight(1f)) {
                    EmptyCollection(compact = maxHeight < 420.dp)
                }
            }
        }
    }
}

@Composable
private fun PokemonHeader(darkTheme: Boolean, onToggleTheme: () -> Unit) {
    Row(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.ic_dex), contentDescription = null)
        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier.weight(1f).padding(start = 10.dp),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
        )
        FilledTonalIconButton(onClick = onToggleTheme) {
            val label = if (darkTheme) {
                MR.strings.theme_switch_to_light
            } else {
                MR.strings.theme_switch_to_dark
            }
            Icon(
                painter = painterResource(if (darkTheme) R.drawable.ic_sun else R.drawable.ic_moon),
                contentDescription = stringResource(label.resourceId),
            )
        }
    }
}

@Composable
private fun EmptyCollection(compact: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = if (compact) 16.dp else 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.empty_collection),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(if (compact) 108.dp else 240.dp),
        )
        Text(
            text = stringResource(MR.strings.pokemon_empty_title.resourceId),
            modifier = Modifier.padding(top = if (compact) 8.dp else 24.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(MR.strings.pokemon_empty_description.resourceId),
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(locale = "zh")
@Composable
private fun PokemonHomePreview() {
    PokemonHomeScreen(darkTheme = false, onToggleTheme = {})
}
