package com.seraphim.android.core.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.seraphim.android.core.theme.PokemonDimensions
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors

private val empty = PokemonPageState.Empty(
    title = "没有找到宝可梦",
    message = "换个名称或图鉴编号再试试。",
    action = PokemonStateAction("重置筛选") {},
)

private val failure = PokemonPageState.Error(
    title = "图鉴加载失败",
    message = "请检查网络连接后重试。",
    retry = PokemonStateAction("重新加载") {},
)

private val loading = PokemonPageState.Loading("正在加载图鉴…")

@Preview(name = "空态 · 浅色", locale = "zh", widthDp = 412, heightDp = 640)
@Preview(
    name = "空态 · 深色",
    locale = "zh",
    widthDp = 412,
    heightDp = 640,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun EmptyPreview() = StatePreview(empty)

@Preview(name = "异常 · 浅色", locale = "zh", widthDp = 412, heightDp = 640)
@Preview(
    name = "异常 · 深色",
    locale = "zh",
    widthDp = 412,
    heightDp = 640,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ErrorPreview() = StatePreview(failure)

@Preview(name = "页面加载 · 浅色", locale = "zh", widthDp = 412, heightDp = 640)
@Preview(
    name = "页面加载 · 深色",
    locale = "zh",
    widthDp = 412,
    heightDp = 640,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun LoadingPreview() = StatePreview(loading)

@Composable
private fun StatePreview(state: PokemonPageState) {
    PokemonTheme {
        Surface {
            PokemonStateView(state, Modifier.fillMaxSize())
        }
    }
}

@Preview(name = "嵌入卡片 · 浅色", locale = "zh", widthDp = 372)
@Preview(
    name = "嵌入卡片 · 深色",
    locale = "zh",
    widthDp = 372,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun EmbeddedStatesPreview() {
    PokemonTheme {
        Surface {
            Column(
                modifier = Modifier.padding(PokemonDimensions.pageMargin),
                verticalArrangement = Arrangement.spacedBy(PokemonDimensions.cardGap),
            ) {
                listOf(empty.copy(action = null), failure, loading).forEach { state ->
                    Surface(
                        shape = RoundedCornerShape(PokemonDimensions.cardRadius),
                        color = MaterialTheme.pokemonColors.control,
                    ) {
                        PokemonStateView(
                            state = state,
                            modifier = Modifier.fillMaxWidth().height(172.dp).padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}
