package com.seraphim.android.core.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.core.theme.pokemonColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PokemonComponentsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun buttonsFollowThemeAndIgnoreDisabledOrBusyTaps() {
        val dark = mutableStateOf(false)
        val busy = mutableStateOf(true)
        var expected = Color.Unspecified
        var pressed = Color.Unspecified
        var taps = 0
        compose.setContent {
            PokemonTheme(darkTheme = dark.value) {
                val colors = MaterialTheme.pokemonColors
                SideEffect {
                    expected = colors.actionPrimary
                    pressed = colors.actionPressed
                }
                Column(Modifier.padding(48.dp)) {
                    PokemonButton("应用筛选", { taps++ })
                    PokemonButton(
                        text = "重置",
                        onClick = { taps++ },
                        style = PokemonButtonStyle.Secondary,
                        enabled = false,
                    )
                    PokemonButton(
                        text = "随机探索",
                        onClick = { taps++ },
                        style = PokemonButtonStyle.Text,
                        size = PokemonButtonSize.Compact,
                        loading = busy.value,
                    )
                }
            }
        }
        val primary = compose.onNodeWithText("应用筛选")
        fun background(): Color {
            val image = primary.captureToImage()
            return image.toPixelMap()[image.width / 10, image.height / 2]
        }
        val lightColor = background()
        assertEquals(expected, lightColor)
        primary.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(200)
        assertEquals(pressed, background())
        primary.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(160)
        assertEquals(lightColor, background())
        compose.onNodeWithText("重置").assertIsNotEnabled().performTouchInput { click() }
        val explore = compose.onNodeWithText("随机探索")
        explore.assertIsNotEnabled().performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(1, taps)
            busy.value = false
            dark.value = true
        }
        explore.assertIsEnabled().performClick()
        compose.mainClock.advanceTimeBy(160)
        val darkColor = background()
        assertEquals(expected, darkColor)
        assertTrue(lightColor != darkColor)
        compose.runOnIdle { assertEquals(2, taps) }
    }

    @Test
    fun cancelAndConfirmUseSeparateActionsAndNoticeOmitsCancel() {
        val confirmation = mutableStateOf(true)
        var confirmed = 0
        compose.setContent {
            PokemonTheme {
                PokemonDialog(
                    title = "移出收藏",
                    message = "要将这只宝可梦移出收藏吗？",
                    confirmText = "确认",
                    dismissText = if (confirmation.value) "取消" else null,
                    onConfirm = { confirmed++ },
                    onDismissRequest = { confirmation.value = false },
                )
            }
        }
        compose.onNodeWithText("取消").performClick()
        compose.onNodeWithText("取消").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, confirmed) }
        compose.onNodeWithText("确认").performClick()
        compose.runOnIdle { assertEquals(1, confirmed) }
    }

    @Test
    fun sortSelectsOneOptionAndCloses() {
        val visible = mutableStateOf(true)
        var result = 0
        compose.setContent {
            PokemonTheme(darkTheme = true) {
                if (visible.value) {
                    PokemonSortBottomSheet(
                        title = "图鉴排序",
                        closeLabel = "关闭",
                        options = listOf("编号升序", "编号降序", "身高从高到低"),
                        selectedIndex = result,
                        onSelect = { result = it },
                        onDismissRequest = { visible.value = false },
                    )
                }
            }
        }
        compose.onNodeWithText("编号升序").assertIsSelected()
        compose.onNodeWithText("编号降序").performClick()
        compose.onNodeWithText("图鉴排序").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, result) }
    }

    @Test
    fun filterScrollsIndependentlyOfActionsAndResetsBeforeApply() {
        val type = mutableStateOf<PokemonTypeStyle?>(null)
        val generation = mutableStateOf(0)
        val favorite = mutableStateOf(false)
        val visible = mutableStateOf(true)
        var applied = false
        compose.setContent {
            PokemonTheme {
                if (visible.value) {
                    PokemonFilterBottomSheet(
                        title = "筛选",
                        closeLabel = "关闭",
                        resetText = "重置",
                        applyText = "查看结果",
                        onReset = {
                            type.value = null
                            generation.value = 0
                            favorite.value = false
                        },
                        onApply = { applied = type.value == PokemonTypeStyle.Water },
                        onDismissRequest = { visible.value = false },
                    ) {
                        PokemonTypeFilter(
                            title = "属性",
                            allText = "全部",
                            labels = PokemonTypeStyle.entries.associateWith { it.name },
                            selected = type.value,
                            onSelect = { type.value = it },
                        )
                        PokemonFilterRow(
                            label = "世代",
                            options = listOf("不限", "第一世代", "第二世代", "第三世代"),
                            selectedIndex = generation.value,
                            onSelect = { generation.value = it },
                        )
                        repeat(18) { Text("筛选条件 $it") }
                        PokemonFilterToggle("仅看收藏", favorite.value, { favorite.value = it })
                    }
                }
            }
        }
        // A long sheet must open fully, with its footer visible before the first scroll.
        compose.onNodeWithText("查看结果").assertIsDisplayed()
        compose.onNodeWithText("Fire").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithText("第一世代").performScrollTo().performClick().assertIsSelected()
        val favorites = compose.onNodeWithText("仅看收藏")
        favorites.performScrollTo().performClick().assertIsOn()
        compose.onNodeWithText("重置").assertIsDisplayed().performClick()
        favorites.assertIsOff()
        compose.onNodeWithText("不限").assertIsSelected()
        compose.onNodeWithText("全部").performScrollTo().assertIsSelected()
        compose.onNodeWithText("Water").performClick()
        compose.onNodeWithText("查看结果").assertIsDisplayed().performClick()
        compose.onNodeWithText("筛选").assertDoesNotExist()
        compose.runOnIdle { assertTrue(applied) }
    }

    @Test
    fun customSheetClosesFromAccessibleCloseButton() {
        val visible = mutableStateOf(true)
        compose.setContent {
            PokemonTheme {
                if (visible.value) {
                    PokemonBottomSheet("详情", "关闭", { visible.value = false }) {
                        Text("皮卡丘")
                    }
                }
            }
        }
        compose.onNodeWithText("皮卡丘").assertIsDisplayed()
        compose.onNodeWithContentDescription("关闭").performClick()
        compose.onNodeWithText("皮卡丘").assertDoesNotExist()
    }
}
