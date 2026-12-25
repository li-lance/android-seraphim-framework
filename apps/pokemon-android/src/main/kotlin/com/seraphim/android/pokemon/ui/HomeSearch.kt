package com.seraphim.android.pokemon.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seraphim.android.core.theme.PokemonDimensions
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import com.seraphim.android.core.ui.components.PokemonPageState
import com.seraphim.android.core.ui.components.PokemonStateAction
import com.seraphim.android.core.ui.components.PokemonStateView
import com.seraphim.android.pokemon.HomeIntent
import com.seraphim.android.pokemon.HomeState
import com.seraphim.android.pokemon.R
import com.seraphim.android.pokemon.featuredArtwork
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.home_all_entries
import com.seraphim.shared.i18n.home_another
import com.seraphim.shared.i18n.home_cancel
import com.seraphim.shared.i18n.home_clear
import com.seraphim.shared.i18n.home_hint
import com.seraphim.shared.i18n.home_matches
import com.seraphim.shared.i18n.home_query
import com.seraphim.shared.i18n.home_recent
import com.seraphim.shared.i18n.home_suggestions
import com.seraphim.shared.i18n.home_zero

@Composable
internal fun HomeSearch(
    state: HomeState,
    onIntent: (HomeIntent) -> Unit,
    onOpen: (Int) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val search = rememberTextFieldState()
    val query = search.text.toString()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val colors = MaterialTheme.pokemonColors
    val found =
        remember(query, state.entries) {
            if (query.isBlank()) {
                state.entries.sortedByDescending { it.id in featuredArtwork }
            } else {
                state.entries
                    .filter { it.matches(query) }
                    .sortedByDescending { it.id == query.trim().removePrefix("#").toIntOrNull() }
            }
        }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = PokemonDimensions.pageMargin)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f)
                    .background(colors.control, RoundedCornerShape(PokemonDimensions.searchRadius))
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painterResource(R.drawable.pdx_search),
                    null,
                    Modifier.size(21.dp),
                    tint = colors.textSecondary,
                )
                BasicTextField(
                    search,
                    Modifier.weight(1f).testTag("query").focusRequester(focus),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    inputTransformation = InputTransformation.maxLength(64),
                    textStyle =
                        LocalTextStyle.current.copy(fontSize = 14.sp, color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.actionPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = {
                        onIntent(HomeIntent.Remember(query))
                        keyboard?.hide()
                    },
                    decorator = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    stringResource(MR.strings.home_query.resourceId),
                                    fontSize = 14.sp,
                                    color = colors.textHint,
                                    maxLines = 1,
                                )
                            }
                            inner()
                        }
                    },
                )
                if (query.isNotEmpty()) {
                    Text(
                        "×",
                        Modifier.clickable { search.clearText() }.padding(6.dp),
                        fontSize = 18.sp,
                    )
                }
            }
            TextButton(onClick = onClose) {
                Text(stringResource(MR.strings.home_cancel.resourceId))
            }
        }
        key(query) {
            LazyColumn(Modifier.fillMaxSize()) {
                if (query.isBlank()) {
                    if (state.recent.isNotEmpty()) {
                        item {
                            SearchChips(
                                stringResource(MR.strings.home_recent.resourceId),
                                state.recent,
                                { search.setTextAndPlaceCursorAtEnd(it) },
                                { onIntent(HomeIntent.ClearRecent) },
                            )
                        }
                    }
                    item {
                        SearchChips(
                            stringResource(MR.strings.home_suggestions.resourceId),
                            listOf("皮", "char", "#00", "小", "eev"),
                            { search.setTextAndPlaceCursorAtEnd(it) },
                        )
                    }
                }
                item {
                    Text(
                        stringResource(
                            if (query.isBlank()) {
                                MR.strings.home_all_entries.resourceId
                            } else {
                                MR.strings.home_matches.resourceId
                            },
                        ),
                        Modifier.padding(vertical = 14.dp),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                if (found.isEmpty()) {
                    item {
                        PokemonStateView(
                            PokemonPageState.Empty(
                                stringResource(MR.strings.home_zero.resourceId),
                                stringResource(MR.strings.home_another.resourceId),
                                PokemonStateAction(
                                    stringResource(MR.strings.home_clear.resourceId),
                                ) {
                                    search.clearText()
                                },
                            ),
                            Modifier.fillMaxWidth(),
                        )
                    }
                }
                items(found, key = { it.id }) { item ->
                    val name = item.localizedName()
                    val type = item.types.first().colors(colors.types)
                    Row(
                        Modifier.fillMaxWidth()
                            .testTag("result-${item.id}")
                            .clickable {
                                keyboard?.hide()
                                onIntent(HomeIntent.Remember(query.ifBlank { name }))
                                onOpen(item.id)
                            }
                            .padding(vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PokemonArt(
                            item,
                            Modifier.size(56.dp)
                                .background(
                                    type.cardBackground ?: type.background,
                                    RoundedCornerShape(16.dp),
                                )
                                .padding(
                                    3.dp,
                                ).dexElement(item.id, DetailOrigin.Search, SharedPart.Art),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                item.number +
                                    "  " +
                                    if (name == item.english) item.chinese else item.english,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TypeTags(item)
                        Icon(
                            painterResource(R.drawable.pdx_next),
                            null,
                            Modifier.size(16.dp),
                            tint = colors.textSecondary,
                        )
                    }
                    HorizontalDivider(color = colors.divider)
                }
            }
        }
    }
    var focusOnOpen by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        if (focusOnOpen) {
            focus.requestFocus()
            focusOnOpen = false
        }
    }
}

@Composable
private fun SearchChips(
    title: String,
    values: List<String>,
    onPick: (String) -> Unit,
    clear: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.pokemonColors
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold)
        if (clear != null) {
            TextButton(onClick = clear) { Text(stringResource(MR.strings.home_clear.resourceId)) }
        } else {
            Text(
                stringResource(MR.strings.home_hint.resourceId),
                color = colors.textSecondary,
                fontSize = 12.sp,
            )
        }
    }
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        values.forEach { value ->
            Row(
                Modifier.clip(RoundedCornerShape(if (clear == null) 12.dp else 20.dp))
                    .background(if (clear == null) colors.selectedBackground else colors.control)
                    .clickable { onPick(value) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (clear != null) {
                    Icon(
                        painterResource(R.drawable.pdx_history),
                        null,
                        Modifier.size(15.dp),
                        tint = colors.textSecondary,
                    )
                }
                Text(
                    value,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = if (clear == null) colors.selected else colors.textPrimary,
                )
            }
        }
    }
}

@Preview(locale = "zh", widthDp = 412, heightDp = 884)
@Composable
private fun SearchPreview() {
    PokemonTheme { Surface { HomeSearch(previewHome, {}, {}, {}) } }
}

@Preview(locale = "zh")
@Composable
private fun HistoryPreview() {
    PokemonTheme { Column { SearchChips("最近搜索", listOf("皮卡丘", "胖丁"), {}, {}) } }
}
