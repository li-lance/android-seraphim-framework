package com.seraphim.android.core.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.seraphim.android.core.theme.PokemonDimensions
import com.seraphim.android.core.theme.PokemonTheme
import kotlinx.coroutines.delay

private enum class Overlay { Confirm, Loading, Sort, Filter }

@Preview(name = "底部面板 · 可滚动内容", locale = "zh", widthDp = 412, heightDp = 640)
@Composable
private fun PokemonBottomSheetPreview() {
    PokemonTheme {
        PokemonBottomSheet(
            title = "属性列表",
            closeLabel = "关闭",
            onDismissRequest = {},
            footer = { PokemonButton("完成", {}, Modifier.fillMaxWidth()) },
        ) {
            previewTypes.values.forEach { Text(it, Modifier.padding(vertical = 8.dp)) }
        }
    }
}

@Preview(name = "浅色", locale = "zh", widthDp = 412, heightDp = 760)
@Preview(
    name = "深色",
    locale = "zh",
    widthDp = 412,
    heightDp = 760,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PokemonComponentsPreview() {
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    var sort by remember { mutableIntStateOf(0) }
    var applied by remember { mutableStateOf<PokemonTypeStyle?>(null) }
    val close = { overlay = null }
    PokemonTheme {
        Surface {
            Column(
                modifier = Modifier.padding(PokemonDimensions.pageMargin),
                verticalArrangement = Arrangement.spacedBy(PokemonDimensions.cardGap),
            ) {
                PokemonPageLoading("正在加载图鉴", Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PokemonButton(
                        text = "排序",
                        onClick = { overlay = Overlay.Sort },
                        modifier = Modifier.weight(1f),
                        style = PokemonButtonStyle.Secondary,
                        size = PokemonButtonSize.Compact,
                    )
                    PokemonButton(
                        text = "筛选",
                        onClick = { overlay = Overlay.Filter },
                        modifier = Modifier.weight(1f),
                        size = PokemonButtonSize.Compact,
                    )
                }
                PokemonButton("刷新图鉴", { overlay = Overlay.Confirm }, Modifier.fillMaxWidth())
            }
        }
        when (overlay) {
            Overlay.Confirm -> PokemonDialog(
                title = "刷新图鉴",
                message = "重新获取图鉴数据吗？",
                confirmText = "刷新",
                dismissText = "取消",
                onConfirm = { overlay = Overlay.Loading },
                onDismissRequest = close,
            )

            Overlay.Loading -> {
                PokemonLoadingDialog("正在刷新")
                LaunchedEffect(Unit) {
                    delay(3600)
                    close()
                }
            }

            Overlay.Sort -> PokemonSortBottomSheet(
                title = "图鉴排序",
                closeLabel = "关闭",
                options = listOf("编号升序", "编号降序", "身高从高到低", "体重从重到轻", "种族值从高到低"),
                selectedIndex = sort,
                onSelect = { sort = it },
                onDismissRequest = close,
            )

            Overlay.Filter -> {
                var draft by remember { mutableStateOf(applied) }
                PokemonFilterBottomSheet(
                    title = "筛选图鉴",
                    closeLabel = "关闭",
                    resetText = "重置",
                    applyText = "查看结果",
                    onReset = { draft = null },
                    onApply = { applied = draft },
                    onDismissRequest = close,
                ) {
                    PokemonTypeFilter(
                        title = "属性",
                        allText = "不限",
                        labels = previewTypes,
                        selected = draft,
                        onSelect = { draft = it },
                        hint = "单选",
                    )
                }
            }

            null -> Unit
        }
    }
}

private val previewTypes = mapOf(
    PokemonTypeStyle.Fire to "火",
    PokemonTypeStyle.Water to "水",
    PokemonTypeStyle.Grass to "草",
    PokemonTypeStyle.Electric to "电",
    PokemonTypeStyle.Normal to "一般",
    PokemonTypeStyle.Poison to "毒",
    PokemonTypeStyle.Ghost to "幽灵",
    PokemonTypeStyle.Fairy to "妖精",
    PokemonTypeStyle.Psychic to "超能力",
    PokemonTypeStyle.Dragon to "龙",
    PokemonTypeStyle.Flying to "飞行",
    PokemonTypeStyle.Ice to "冰",
    PokemonTypeStyle.Rock to "岩石",
    PokemonTypeStyle.Ground to "地面",
    PokemonTypeStyle.Fighting to "格斗",
    PokemonTypeStyle.Bug to "虫",
    PokemonTypeStyle.Steel to "钢",
    PokemonTypeStyle.Dark to "恶",
)
