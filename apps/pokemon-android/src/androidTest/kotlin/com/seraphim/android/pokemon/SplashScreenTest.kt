package com.seraphim.android.pokemon

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.VectorDrawable
import android.os.Build
import android.view.ContextThemeWrapper
import androidx.core.content.res.use
import androidx.core.splashscreen.R as SplashR
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.pokemon_background_canvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SplashScreenTest {
    @Test
    fun lightSplashMatchesHome() = checkSplash(Configuration.UI_MODE_NIGHT_NO)

    @Test
    fun darkSplashMatchesHome() = checkSplash(Configuration.UI_MODE_NIGHT_YES)

    private fun checkSplash(nightMode: Int) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val config = Configuration().apply { uiMode = nightMode }
        val themed = ContextThemeWrapper(
            context.createConfigurationContext(config),
            R.style.Theme_Pokemon_Starting,
        )
        val attributes = intArrayOf(
            SplashR.attr.windowSplashScreenBackground,
            SplashR.attr.windowSplashScreenAnimatedIcon,
            SplashR.attr.windowSplashScreenAnimationDuration,
            SplashR.attr.postSplashScreenTheme,
        )
        themed.obtainStyledAttributes(attributes).use {
            assertEquals(MR.colors.pokemon_background_canvas.getColor(themed), it.getColor(0, 0))
            assertEquals(800, it.getInt(2, 0))
            assertEquals(R.style.Theme_Pokemon, it.getResourceId(3, 0))
            val icon = requireNotNull(it.getDrawable(1))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                assertTrue(icon is AnimatedVectorDrawable)
            } else {
                assertTrue(icon is VectorDrawable)
            }

            // Check the artwork itself, before the system applies its circular mask.
            val bitmap = Bitmap.createBitmap(288, 288, Bitmap.Config.ARGB_8888)
            icon.setBounds(0, 0, bitmap.width, bitmap.height)
            icon.draw(Canvas(bitmap))
            assertEquals(255, Color.alpha(bitmap.getPixel(144, 144)))
            for (x in listOf(0, 287)) {
                for (y in listOf(0, 287)) {
                    assertEquals(Color.TRANSPARENT, bitmap.getPixel(x, y))
                }
            }
        }
    }
}
