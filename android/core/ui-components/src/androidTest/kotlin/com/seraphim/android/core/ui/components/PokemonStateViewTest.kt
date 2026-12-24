package com.seraphim.android.core.ui.components

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PokemonStateViewTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun retryShowsLoadingUntilHostSuppliesEmptyAndThenContent() {
        compose.mainClock.autoAdvance = false
        val state = mutableStateOf<PokemonPageState?>(null)
        var attempts = 0
        state.value = PokemonPageState.Error(
            title = "图鉴加载失败",
            message = "请检查网络连接后重试。",
            retry = PokemonStateAction("重新加载") {
                attempts++
                state.value = PokemonPageState.Loading("正在加载图鉴…")
            },
        )
        compose.setContent {
            PokemonTheme {
                Box(Modifier.fillMaxSize()) {
                    val current = state.value
                    if (current != null) {
                        PokemonStateView(current, Modifier.fillMaxSize())
                    } else {
                        Text("图鉴内容")
                    }
                }
            }
        }
        compose.onNodeWithText("重新加载").assertIsDisplayed().performClick()
        compose.mainClock.advanceTimeBy(2200)
        compose.onNodeWithText("正在加载图鉴…").assertIsDisplayed()
            .assert(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
        compose.onNodeWithText("图鉴加载失败").assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, attempts)
            state.value = PokemonPageState.Empty(
                title = "没有找到宝可梦",
                action = PokemonStateAction("重置筛选") { state.value = null },
            )
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("正在加载图鉴…").assertDoesNotExist()
        compose.onNodeWithText("重置筛选").assertIsDisplayed().performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("图鉴内容").assertExists()
        compose.onNodeWithText("没有找到宝可梦").assertDoesNotExist()
    }

    @Test
    fun lazyListMeasuresStatesWithoutTakingOverTheParent() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            PokemonTheme {
                LazyColumn(Modifier.safeDrawingPadding().width(224.dp)) {
                    item { Text("前一项") }
                    item { PokemonStateView(PokemonPageState.Empty("还没有收藏")) }
                    item { PokemonStateView(PokemonPageState.Loading()) }
                    item { Text("后一项") }
                }
            }
        }
        compose.mainClock.advanceTimeBy(160)
        compose.onNodeWithText("前一项").assertIsDisplayed()
        compose.onNodeWithText("还没有收藏").assertIsDisplayed()
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertIsDisplayed()
        compose.onNodeWithText("后一项").assertIsDisplayed()
        compose.onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun fullWidthListItemWrapsItsContentAndKeepsTheNextItemVisible() {
        compose.setContent {
            PokemonTheme {
                LazyColumn(Modifier.safeDrawingPadding().size(320.dp, 148.dp)) {
                    item {
                        PokemonStateView(
                            PokemonPageState.Error(
                                "加载失败",
                                "请稍后再试",
                                PokemonStateAction("重试") {},
                            ),
                            Modifier.fillMaxWidth(),
                        )
                    }
                    item { Text("下一项") }
                }
            }
        }
        compose.onNodeWithText("重试").assertIsDisplayed()
        compose.onNodeWithText("下一项").assertIsDisplayed()
    }

    @Test
    fun stateInsideSheetUsesTheHostScrollAndCloseAction() {
        val visible = mutableStateOf(true)
        compose.setContent {
            PokemonTheme(darkTheme = true) {
                if (visible.value) {
                    PokemonBottomSheet(
                        title = "收藏",
                        closeLabel = "关闭",
                        onDismissRequest = { visible.value = false },
                    ) {
                        PokemonStateView(
                            state = PokemonPageState.Empty(
                                title = "还没有收藏",
                                action = PokemonStateAction("去探索") { visible.value = false },
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("还没有收藏").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("去探索").performScrollTo().performClick()
        compose.onNodeWithText("收藏").assertDoesNotExist()
    }

    @Test
    fun largeTextInNarrowContainerKeepsRetryReachable() {
        var retried = false
        compose.setContent {
            PokemonTheme {
                CompositionLocalProvider(
                    LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.8f),
                ) {
                    PokemonStateView(
                        state = PokemonPageState.Error(
                            title = "暂时无法获取图鉴数据",
                            message = "请检查设备的网络连接，然后再试一次。",
                            retry = PokemonStateAction("重新加载") { retried = true },
                        ),
                        modifier = Modifier.size(186.dp, 196.dp).testTag("small"),
                    )
                }
            }
        }
        compose.onNodeWithTag("small").assertWidthIsEqualTo(186.dp).assertHeightIsEqualTo(196.dp)
        compose.onNodeWithText("重新加载").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(retried) }
    }

    @Test
    fun cardsFitAllStatesAndUseTheExplicitAppTheme() {
        compose.mainClock.autoAdvance = false
        val dark = mutableStateOf(false)
        compose.setContent {
            PokemonTheme(darkTheme = dark.value) {
                val colors = MaterialTheme.pokemonColors
                Column(
                    modifier = Modifier.safeDrawingPadding().width(372.dp)
                        .testTag("cards").background(colors.canvas).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    listOf(
                        PokemonPageState.Empty("没有找到宝可梦", "换个名称或图鉴编号再试试。"),
                        PokemonPageState.Error(
                            "图鉴加载失败",
                            "请检查网络连接后重试。",
                            PokemonStateAction("重新加载") {},
                        ),
                        PokemonPageState.Loading("正在加载图鉴…"),
                    ).forEachIndexed { index, state ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.control,
                        ) {
                            PokemonStateView(
                                state = state,
                                modifier = Modifier.fillMaxWidth().height(144.dp)
                                    .testTag("state$index").padding(12.dp),
                            )
                        }
                    }
                }
            }
        }
        for (night in listOf(false, true)) {
            compose.runOnIdle { dark.value = night }
            compose.mainClock.advanceTimeBy(300)
            repeat(3) {
                compose.onNodeWithTag("state$it").assertIsDisplayed().assertHeightIsEqualTo(144.dp)
            }
            compose.onNodeWithText("没有找到宝可梦").assertIsDisplayed()
            compose.onNodeWithText("重新加载").assertIsDisplayed()
            compose.onNodeWithText("正在加载图鉴…").assertIsDisplayed()
            val cards = compose.onNodeWithTag("cards")
            compose.waitUntil(timeoutMillis = 5000) {
                compose.mainClock.advanceTimeBy(80)
                val pixels = compose.onNodeWithTag("state2").captureToImage().toPixelMap()
                pixels.hasMutedInk(pixels.width, night)
            }
            repeat(2) {
                val pixels = compose.onNodeWithTag("state$it").captureToImage().toPixelMap()
                assertTrue(
                    "Missing line art in state $it",
                    pixels.hasMutedInk(pixels.width / 3, night),
                )
            }
            val snapshot = cards.captureToImage()
            assertEquals(night, snapshot.toPixelMap()[0, 0].red < 0.5f)
            val output = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
            if (output != null) {
                val file = if (night) "states-dark.png" else "states-light.png"
                File(output, file).outputStream().use {
                    snapshot.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }

    // Sample the artwork, avoiding the labels below the animation and the edges of the cards.
    private fun PixelMap.hasMutedInk(end: Int, dark: Boolean): Boolean {
        val background = this[width / 2, 2].red
        var count = 0
        for (y in height / 4 until height / 2 step 2) {
            for (x in 0 until end step 2) {
                val pixel = this[x, y]
                val difference = if (dark) pixel.red - background else background - pixel.red
                if (difference > 0.1f) {
                    assertTrue("Artwork contrast too high", difference < 0.45f)
                    assertTrue("Expected neutral art", abs(pixel.red - pixel.blue) < 0.1f)
                    count++
                }
            }
        }
        return count > 8
    }
}
