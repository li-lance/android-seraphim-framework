package com.seraphim.android.pokemon

import android.app.LocaleConfig
import android.content.res.Configuration
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.pokemon_background_canvas
import com.seraphim.shared.i18n.pokemon_empty_description
import com.seraphim.shared.i18n.pokemon_empty_title
import com.seraphim.shared.i18n.theme_switch_to_dark
import com.seraphim.shared.i18n.theme_switch_to_light
import com.seraphim.shared.storage.kvContains
import com.seraphim.shared.storage.kvRemove
import com.seraphim.shared.storage.safeKvGet
import com.seraphim.shared.storage.safeKvSave
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private var originalTheme: Boolean? = null

    @Before
    fun resetTheme() {
        if (kvContains(DARK_THEME_KEY)) originalTheme = safeKvGet(DARK_THEME_KEY, false)
        kvRemove(DARK_THEME_KEY)
    }

    @After
    fun restoreTheme() {
        originalTheme?.safeKvSave(DARK_THEME_KEY) ?: kvRemove(DARK_THEME_KEY)
    }

    @Test
    @SdkSuppress(minSdkVersion = 33)
    fun systemLanguagePickerOffersEnglishAndChinese() {
        val config = LocaleConfig(compose.activity)
        assertEquals(LocaleConfig.STATUS_SUCCESS, config.status)
        val languages = config.supportedLocales?.toLanguageTags()?.split(',')?.toSet()
        assertEquals(setOf("en", "zh"), languages)
    }

    @Test
    fun sharedStringsResolveChineseEnglishAndFallback() {
        val activity = compose.activity
        fun title(languageTag: String): String {
            val config = Configuration(activity.resources.configuration)
            config.setLocale(Locale.forLanguageTag(languageTag))
            return activity.createConfigurationContext(config)
                .getString(MR.strings.pokemon_empty_title.resourceId)
        }

        assertEquals("图鉴还是空的", title("zh-CN"))
        assertEquals("Your Pokédex is empty", title("en-US"))
        assertEquals("Your Pokédex is empty", title("fr-FR"))
    }

    @Test
    fun launcherShowsCollectionAndKeepsThemeAcrossRecreation() {
        val activity = compose.activity
        compose.onNodeWithText(activity.getString(R.string.app_name)).assertIsDisplayed()
        compose.onNodeWithText(activity.getString(MR.strings.pokemon_empty_title.resourceId))
            .assertIsDisplayed()
        compose.onNodeWithText(activity.getString(MR.strings.pokemon_empty_description.resourceId))
            .assertIsDisplayed()

        val nightMode = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val dark = nightMode == Configuration.UI_MODE_NIGHT_YES
        assertHomeCanvas(dark)
        val switchToLight = activity.getString(MR.strings.theme_switch_to_light.resourceId)
        val switchToDark = activity.getString(MR.strings.theme_switch_to_dark.resourceId)
        compose.onNodeWithContentDescription(
            if (dark) switchToLight else switchToDark,
        ).performClick()
        val toggle = compose.onNodeWithContentDescription(if (dark) switchToDark else switchToLight)
        toggle.assertIsDisplayed()
        assertHomeCanvas(!dark)
        assertEquals(!dark, safeKvGet(DARK_THEME_KEY, dark))
        compose.activityRule.scenario.recreate()
        toggle.assertIsDisplayed()
        assertHomeCanvas(!dark)

        kvRemove(DARK_THEME_KEY)
        compose.onNodeWithContentDescription(if (dark) switchToLight else switchToDark)
            .assertIsDisplayed()
        assertHomeCanvas(dark)
        (!dark).safeKvSave(DARK_THEME_KEY)
        toggle.assertIsDisplayed()
    }

    private fun assertHomeCanvas(dark: Boolean) {
        val config = Configuration().apply {
            uiMode = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }
        val context = compose.activity.createConfigurationContext(config)
        val expected = MR.colors.pokemon_background_canvas.getColor(context)
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        // Sample the empty side margin, clear of content and system bars.
        assertEquals(expected, pixels[1, pixels.height / 2].toArgb())
    }
}
