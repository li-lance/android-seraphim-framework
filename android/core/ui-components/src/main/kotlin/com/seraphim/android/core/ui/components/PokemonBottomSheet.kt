package com.seraphim.android.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seraphim.android.core.theme.PokemonDimensions
import com.seraphim.android.core.theme.pokemonColors

/** The title and optional footer stay visible while the body scrolls. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PokemonBottomSheet(
    title: String,
    closeLabel: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.pokemonColors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = colors.canvas,
        contentColor = colors.textPrimary,
        scrimColor = colors.scrim,
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = 9.dp)
                    .size(38.dp, 4.dp)
                    .background(colors.divider, CircleShape),
            )
        },
    ) {
        val margin = PokemonDimensions.pageMargin
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = margin, end = margin - 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(1f).semantics { heading() },
                fontSize = 21.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Black,
            )
            IconButton(onClick = onDismissRequest) {
                Box(
                    Modifier.size(36.dp).background(colors.control, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.android_core_ui_components_close),
                        contentDescription = closeLabel,
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = margin, end = margin, top = 6.dp, bottom = margin),
            content = content,
        )
        if (footer != null) {
            HorizontalDivider(color = colors.divider)
            Box(Modifier.fillMaxWidth().padding(margin)) { footer() }
        }
    }
}

/** [selectedIndex] refers to the caller's ordered, localized [options]. */
@Composable
fun PokemonSortBottomSheet(
    title: String,
    closeLabel: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.pokemonColors
    PokemonBottomSheet(title, closeLabel, onDismissRequest, modifier) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEachIndexed { index, label ->
                val selected = selectedIndex == index
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) colors.selectedBackground else colors.control)
                        .selectable(selected, role = Role.RadioButton) {
                            onSelect(index)
                            onDismissRequest()
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        color = if (selected) colors.selected else colors.textPrimary,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (selected) RadioButton(selected = true, onClick = null)
                }
            }
        }
    }
}

/** Keep draft selections in the caller. Reset edits the draft, and apply closes the sheet. */
@Composable
fun PokemonFilterBottomSheet(
    title: String,
    closeLabel: String,
    resetText: String,
    applyText: String,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    PokemonBottomSheet(
        title = title,
        closeLabel = closeLabel,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(PokemonDimensions.cardGap)) {
                PokemonButton(
                    text = resetText,
                    onClick = onReset,
                    modifier = Modifier.width(110.dp),
                    style = PokemonButtonStyle.Secondary,
                )
                PokemonButton(
                    text = applyText,
                    onClick = {
                        onApply()
                        onDismissRequest()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        },
        content = content,
    )
}
