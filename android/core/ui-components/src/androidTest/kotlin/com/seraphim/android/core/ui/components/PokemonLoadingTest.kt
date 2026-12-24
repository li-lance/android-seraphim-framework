package com.seraphim.android.core.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.seraphim.android.core.theme.PokemonTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PokemonLoadingTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun bothLocalAnimationsRenderTransparentBackgroundsAndChangingFrames() {
        checkAnimation(R.raw.android_core_ui_components_pokedex_loading, width = 360, regions = 5)
        checkAnimation(R.raw.android_core_ui_components_pokeball_loading, width = 96, regions = 1)
    }

    @Test
    fun pageLoadingKeepsNavigationInteractive() {
        compose.mainClock.autoAdvance = false
        var navigated = false
        compose.setContent {
            PokemonTheme(darkTheme = false) {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                        .safeDrawingPadding(),
                ) {
                    PokemonPageLoading("正在加载图鉴")
                    PokemonButton("收藏", {
                        navigated = true
                    }, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
        compose.mainClock.advanceTimeBy(300)
        val page = compose.onNodeWithText("正在加载图鉴")
        page.assertIsDisplayed()
            .assert(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
        waitForArtwork(page, isPage = true)
        compose.onNodeWithText("收藏").performClick()
        compose.runOnIdle { assertTrue(navigated) }
    }

    @Test
    fun blockingDialogConsumesBackAndOutsideTapsUntilRemoved() {
        compose.mainClock.autoAdvance = false
        val loading = mutableStateOf(true)
        var taps = 0
        compose.setContent {
            PokemonTheme(darkTheme = true) {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                        .safeDrawingPadding().padding(48.dp),
                ) {
                    PokemonButton("刷新", { taps++ }, Modifier.align(Alignment.TopCenter))
                    if (loading.value) PokemonLoadingDialog("请稍候")
                }
            }
        }
        compose.mainClock.advanceTimeBy(300)
        val dialog = compose.onNodeWithText("请稍候")
        dialog.assertIsDisplayed().assert(
            hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate),
        )
        val button = compose.onNodeWithText("刷新")
        val center = button.fetchSemanticsNode().boundsInWindow.center
        waitForArtwork(dialog, isPage = false)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        tapScreen(center.x, center.y)
        compose.mainClock.advanceTimeBy(300)
        dialog.assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(0, taps)
            loading.value = false
        }
        compose.mainClock.advanceTimeBy(300)
        dialog.assertDoesNotExist()
        compose.waitUntil(timeoutMillis = 5_000) { compose.activity.hasWindowFocus() }
        tapScreen(center.x, center.y)
        compose.mainClock.advanceTimeBy(100)
        compose.runOnIdle { assertEquals(1, taps) }
    }

    // Lottie parses resources off the main thread. Advance Compose until the artwork is drawn.
    private fun waitForArtwork(node: SemanticsNodeInteraction, isPage: Boolean) {
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.mainClock.advanceTimeBy(96)
            val pixels = node.captureToImage().toPixelMap()
            val centerY = if (isPage) pixels.height / 3 else pixels.height / 2
            val radius = minOf(pixels.width, pixels.height) / 4
            (centerY - radius until centerY + radius step 6).any { y ->
                (0 until pixels.width step 6).any { x ->
                    val color = pixels[x, y]
                    if (isPage) {
                        color.red in 0.55f..0.8f && color.blue in 0.6f..0.85f
                    } else {
                        color.red > 0.8f && color.blue < 0.4f
                    }
                }
            }
        }
    }

    // Send real input through the window manager so the dialog must intercept the tap.
    private fun tapScreen(x: Float, y: Float) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val start = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x, y, 0)
            try {
                instrumentation.sendPointerSync(event)
            } finally {
                event.recycle()
            }
        }
        instrumentation.waitForIdleSync()
    }

    private fun checkAnimation(resource: Int, width: Int, regions: Int) {
        val result = LottieCompositionFactory.fromRawResSync(compose.activity, resource)
        val composition = checkNotNull(result.value) { result.exception.toString() }
        assertEquals(30f, composition.frameRate, 0.01f)
        assertEquals(1800f, composition.duration, 2f)
        assertTrue(composition.images.isEmpty())
        val drawable = LottieDrawable()
        drawable.setComposition(composition)
        drawable.setBounds(0, 0, width, 96)
        fun render(progress: Float): Bitmap {
            val frame = Bitmap.createBitmap(width, 96, Bitmap.Config.ARGB_8888)
            drawable.progress = progress
            drawable.draw(Canvas(frame))
            for (x in listOf(0, width - 1)) {
                for (y in listOf(0, 95)) assertEquals(Color.TRANSPARENT, frame.getPixel(x, y))
            }
            return frame
        }
        val first = render(0f)
        val next = render(0.27f)
        val span = width / regions
        repeat(regions) { region ->
            val start = region * span
            val original = Bitmap.createBitmap(first, start, 0, span, 96)
            val animated = Bitmap.createBitmap(next, start, 0, span, 96)
            assertTrue("Static region $region", !original.sameAs(animated))
        }
    }
}
