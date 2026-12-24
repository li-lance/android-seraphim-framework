package com.seraphim.android.pokemon

import android.app.LocaleConfig
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.home_apply
import com.seraphim.shared.i18n.home_ascending
import com.seraphim.shared.i18n.home_cancel
import com.seraphim.shared.i18n.home_close
import com.seraphim.shared.i18n.home_descending
import com.seraphim.shared.i18n.home_first
import com.seraphim.shared.i18n.home_today
import com.seraphim.shared.i18n.home_type
import com.seraphim.shared.i18n.home_zero
import com.seraphim.shared.i18n.pokemon_background_canvas
import com.seraphim.shared.i18n.pokemon_empty_description
import com.seraphim.shared.i18n.pokemon_empty_title
import com.seraphim.shared.i18n.pokemon_palette_bulbasaur_primary
import com.seraphim.shared.i18n.pokemon_palette_charmander_primary
import com.seraphim.shared.i18n.pokemon_palette_pikachu_primary
import com.seraphim.shared.i18n.pokemon_palette_squirtle_primary
import com.seraphim.shared.i18n.theme_switch_to_dark
import com.seraphim.shared.i18n.theme_switch_to_light
import com.seraphim.shared.storage.kvContains
import com.seraphim.shared.storage.kvRemove
import com.seraphim.shared.storage.safeKvGet
import com.seraphim.shared.storage.safeKvSave
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        awaitHome()
        compose.onNodeWithText(
            activity.getString(MR.strings.home_today.resourceId),
        ).assertIsDisplayed()
        compose.onNodeWithTag("tab-Profile").performClick()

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

    @Test
    fun notificationOpensTheRequestedEntryAndIsConsumedOnce() {
        awaitHome()
        compose.onNodeWithTag("tab-Profile").performClick()
        compose.onNodeWithTag("daily-reminder").assertIsDisplayed()
        compose.runOnIdle {
            val activity = compose.activity
            activity.startActivity(
                Intent(activity, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(EXTRA_SPECIES, 517),
            )
        }
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("#0517", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(
            compose.activity.getString(MR.strings.home_close.resourceId),
        ).performClick()
        compose.waitForIdle()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        compose.onNodeWithText("#0517", substring = true).assertDoesNotExist()
    }

    private fun awaitHome() {
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("hero-25").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun searchByChineseEnglishAndNumberAndRestoreHistory() {
        val key = historyKey.name
        val old = if (kvContains(key)) safeKvGet(key, "") else null
        try {
            awaitHome()
            compose.onNodeWithTag("search").performClick()
            val field = compose.onNodeWithTag("query")
            field.performTextInput("妙蛙种子")
            compose.onNodeWithTag("result-1").assertIsDisplayed()
            field.performTextReplacement("notfoundxyz")
            compose.onNodeWithText(
                compose.activity.getString(MR.strings.home_zero.resourceId),
            ).assertExists()
            field.performTextReplacement("pIkA")
            compose.onNodeWithTag("result-25").assertIsDisplayed()
            field.performTextReplacement("#0094")
            field.performImeAction()
            compose.onNodeWithTag("result-94").performClick()
            compose.onNodeWithContentDescription(
                compose.activity.getString(MR.strings.home_close.resourceId),
            ).performClick()
            assertTrue(safeKvGet(key, "").startsWith("#0094"))
            compose.onNodeWithText(
                compose.activity.getString(MR.strings.home_cancel.resourceId),
            ).performClick()
            compose.onNodeWithTag("tab-Dex").assertIsSelected()
        } finally {
            old?.safeKvSave(key) ?: kvRemove(key)
        }
    }

    @Test
    fun drawUsesTheNextCardAndItsColorForBothButtonAndSwipe() {
        awaitHome()
        val palette = mapOf(
            1 to MR.colors.pokemon_palette_bulbasaur_primary,
            4 to MR.colors.pokemon_palette_charmander_primary,
            7 to MR.colors.pokemon_palette_squirtle_primary,
            25 to MR.colors.pokemon_palette_pikachu_primary,
        )
        fun checkFace(): Int {
            val id = palette.keys.single {
                compose.onAllNodesWithTag("hero-$it").fetchSemanticsNodes().isNotEmpty()
            }
            val pixels = compose.onNodeWithTag("hero-$id").captureToImage().toPixelMap()
            // Sample a clear area and allow for the grain and light on the printed surface.
            val primary = Color(palette.getValue(id).getColor(compose.activity))
            val samples = (76..84).map { pixels[pixels.width / 35, pixels.height * it / 100] }
            assertEquals(primary.red, samples.map { it.red }.average().toFloat(), .1f)
            assertEquals(primary.green, samples.map { it.green }.average().toFloat(), .1f)
            assertEquals(primary.blue, samples.map { it.blue }.average().toFloat(), .1f)
            compose.onNodeWithTag("cry").assertIsEnabled()
            return id
        }

        assertEquals(25, checkFace())
        val draw = compose.onNodeWithTag("random")
        compose.mainClock.autoAdvance = false
        try {
            draw.performClick()
            compose.mainClock.advanceTimeBy(160)
            draw.assertIsNotEnabled()
            compose.onNodeWithTag("hero-25").assertIsNotEnabled()
            compose.mainClock.advanceTimeBy(900)
        } finally {
            compose.mainClock.autoAdvance = true
        }
        draw.assertIsEnabled()
        val next = checkFace()
        compose.onNodeWithTag("hero-deck").performTouchInput { swipeLeft() }
        val last = checkFace()
        assertEquals(3, setOf(25, next, last).size)
        compose.onNodeWithTag("hero-$last").performClick()
        compose.onNodeWithContentDescription(
            compose.activity.getString(MR.strings.home_close.resourceId),
        ).performClick()
        assertEquals(last, checkFace())
    }

    @Test
    fun filterSortFavoriteAndSwitchTabs() {
        val key = favoriteKey.name
        val old = if (kvContains(key)) safeKvGet(key, "") else null
        try {
            awaitHome()
            compose.onNodeWithTag("type-Fire").performClick()
            compose.onNodeWithTag("entry-4").assertExists()
            compose.onNodeWithTag("entry-1").assertDoesNotExist()
            compose.onNodeWithTag("type-null").performClick()
            compose.onNodeWithTag("filter").performClick()
            compose.onNodeWithText(
                compose.activity.getString(MR.strings.home_first.resourceId),
            ).performClick()
            compose.onNodeWithText(
                compose.activity.getString(MR.strings.home_apply.resourceId),
            ).performClick()
            compose.onNodeWithText(
                compose.activity.getString(MR.strings.home_ascending.resourceId),
            ).performClick()
            compose.onNodeWithText(
                compose.activity.getString(MR.strings.home_descending.resourceId),
            ).performClick()
            compose.onNodeWithTag("entry-151").assertExists()
            val heart = compose.onNodeWithTag("heart-151")
            if ("151" !in old.orEmpty().split(',')) heart.performClick()
            heart.assertIsOn()
            assertTrue("151" in safeKvGet(key, "").split(','))
            compose.onNodeWithTag("tab-Favorites").performClick()
            compose.onNodeWithTag("heart-151").assertIsOn()
            compose.activityRule.scenario.recreate()
            compose.onNodeWithTag("heart-151").assertIsOn()
            compose.onNodeWithTag("tab-Explore").performClick()
            compose.onNodeWithTag("entry-1025").assertExists()
            compose.onNodeWithTag("tab-Dex").performClick()
            compose.onNodeWithTag("random").performClick()
            compose.onNodeWithTag("hero-25").assertDoesNotExist()
        } finally {
            old?.safeKvSave(key) ?: kvRemove(key)
        }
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
