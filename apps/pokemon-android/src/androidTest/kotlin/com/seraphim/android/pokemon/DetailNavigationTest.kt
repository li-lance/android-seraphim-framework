package com.seraphim.android.pokemon

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.seraphim.shared.storage.kvContains
import com.seraphim.shared.storage.kvRemove
import com.seraphim.shared.storage.safeKvGet
import com.seraphim.shared.storage.safeKvSave
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DetailNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun tag(name: String) = compose.onNodeWithTag(name)

    @Before
    fun awaitHome() {
        compose.waitUntil(10000) {
            compose.onAllNodesWithTag("hero-25").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    @Test
    fun gridArtTravelsToHeaderAndReturnsToTheSameCard() {
        val clock = compose.mainClock
        val entry = tag("entry-1")
        entry.assertIsDisplayed()
        val before = entry.getUnclippedBoundsInRoot()
        clock.autoAdvance = false
        try {
            entry.performClick()
            val art = tag("detail-art-1")
            clock.advanceTimeBy(80)
            val early = art.getUnclippedBoundsInRoot()
            clock.advanceTimeBy(112)
            val midway = art.getUnclippedBoundsInRoot()
            clock.advanceTimeBy(550)
            val after = art.getUnclippedBoundsInRoot()
            tag("detail-back").performClick()
            clock.advanceTimeBy(160)
            val returning = art.getUnclippedBoundsInRoot()
            clock.advanceTimeBy(460)
            val positions = "early=$early midway=$midway after=$after returning=$returning"

            assertTrue(positions, early.top > midway.top && midway.top > after.top)
            assertTrue(positions, early.width < midway.width && midway.width < after.width)
            assertTrue(positions, returning.top > after.top && returning.top < before.bottom)
            assertEquals(before, entry.getUnclippedBoundsInRoot())
        } finally {
            clock.autoAdvance = true
        }
    }

    @Test
    fun detailsRetainTabsAndEvolutionComparisonWhenPopping() {
        tag("entry-1").performClick()
        tag("detail-tab-1").performClick()
        tag("detail-tab-1").assertIsSelected()
        tag("detail-tab-2").performClick()
        tag("match-2").performClick()
        tag("detail-tab-3").performClick()
        tag("compare-3").performClick()
        tag("evolve-2").performClick()
        tag("detail-2").assertIsDisplayed()
        tag("detail-back").performClick()
        tag("compare-3").assertIsSelected()
        tag("detail-tab-2").performClick()
        tag("match-2").assertIsSelected()
        tag("detail-tab-4").performClick()
        tag("detail-body").performTouchInput { swipeUp() }
        tag("move-14").assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        tag("detail-tab-4").assertIsSelected()
        tag("detail-back").performClick()
        tag("entry-1").assertIsDisplayed()
    }

    @Test
    fun unknownNotificationCanReturnHome() {
        compose.runOnIdle {
            val host = compose.activity
            host.startActivity(
                Intent(host, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(EXTRA_SPECIES, Int.MAX_VALUE),
            )
        }
        compose.waitUntil(10000) {
            compose.onAllNodesWithTag("detail-error").fetchSemanticsNodes().isNotEmpty()
        }
        tag("detail-back").performClick()
        tag("hero-25").assertIsDisplayed()
    }

    @Test
    fun longPressShowsAPreviewButSingleTapOpensDirectly() {
        tag("hero-25").performTouchInput { longClick() }
        tag("preview-detail").performClick()
        tag("detail-25").assertIsDisplayed()
        tag("detail-back").performClick()
        tag("preview-detail").assertDoesNotExist()
        tag("hero-25").performClick()
        tag("detail-25").assertIsDisplayed()
        tag("preview-detail").assertDoesNotExist()
    }

    @Test
    fun exploreAndFavoritesShareTheSameSavedState() {
        val key = favoriteKey.name
        val saved = if (kvContains(key)) safeKvGet(key, "") else null
        try {
            tag("tab-Explore").performClick()
            tag("entry-1").performClick()
            val favorite = tag("detail-favorite")
            if ("1" !in saved.orEmpty().split(',')) favorite.performClick()
            favorite.assertIsOn()
            tag("detail-back").performClick()
            tag("heart-1").assertIsOn()
            tag("tab-Favorites").performClick()
            tag("entry-1").performClick()
            favorite.assertIsOn()
            favorite.performClick()
            tag("detail-back").performClick()
            tag("tab-Favorites").assertIsSelected()
            tag("entry-1").assertDoesNotExist()
        } finally {
            saved?.safeKvSave(key) ?: kvRemove(key)
        }
    }
}
