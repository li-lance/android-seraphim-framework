package com.seraphim.android.pokemon

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.seraphim.android.core.theme.PokemonTheme
import com.seraphim.android.pokemon.ui.NotificationPreference
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.daily_blocked
import com.seraphim.shared.i18n.daily_blocked_later
import com.seraphim.shared.i18n.daily_blocked_settings
import com.seraphim.shared.i18n.daily_blocked_title
import com.seraphim.shared.i18n.daily_off
import com.seraphim.shared.i18n.daily_permission_continue
import com.seraphim.shared.i18n.daily_permission_skip
import com.seraphim.shared.i18n.daily_permission_title
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationPreferenceTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val setting = mutableStateOf(DailySetting.NeedsPermission)
    private val actions = mutableListOf<DailySetting>()

    private fun render(initial: DailySetting, dark: Boolean = false) {
        setting.value = initial
        compose.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                PokemonTheme(dark) {
                    NotificationPreference(setting.value) { actions.add(setting.value) }
                }
            }
        }
    }

    private fun text(id: Int) = compose.onNodeWithText(compose.activity.getString(id))

    @Test
    fun permissionIsOnlyRequestedAfterConfirmation() {
        render(DailySetting.NeedsPermission)
        text(MR.strings.daily_off.resourceId).assertIsDisplayed()
        val row = compose.onNodeWithTag("daily-reminder")
        row.performClick()
        val dialog = compose.onNodeWithTag("daily-permission")
        dialog.assertIsDisplayed().assertWidthIsEqualTo(304.dp)
        text(MR.strings.daily_permission_title.resourceId).assertIsDisplayed()
        text(MR.strings.daily_permission_skip.resourceId).performClick()
        dialog.assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, actions.size) }
        row.performClick()
        text(MR.strings.daily_permission_continue.resourceId).performClick()
        dialog.assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(DailySetting.NeedsPermission), actions) }
    }

    @Test
    fun blockedPermissionOffersSettingsAndAllowsDeferral() {
        render(DailySetting.Blocked, dark = true)
        text(MR.strings.daily_blocked.resourceId).assertIsDisplayed()
        val row = compose.onNodeWithTag("daily-reminder")
        row.performClick()
        text(MR.strings.daily_blocked_title.resourceId).assertIsDisplayed()
        text(MR.strings.daily_blocked_later.resourceId).performClick()
        compose.onNodeWithTag("daily-permission").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, actions.size) }
        row.performClick()
        text(MR.strings.daily_blocked_settings.resourceId).performClick()
        compose.onNodeWithTag("daily-permission").assertDoesNotExist()
        compose.runOnIdle { assertEquals(listOf(DailySetting.Blocked), actions) }
    }

    @Test
    fun grantedAccessDismissesStaleDialogAndUsesSubscriptionSwitch() {
        render(DailySetting.NeedsPermission)
        val row = compose.onNodeWithTag("daily-reminder")
        row.performClick()
        compose.onNodeWithTag("daily-permission").assertIsDisplayed()
        compose.runOnIdle { setting.value = DailySetting.Off }
        compose.onNodeWithTag("daily-permission").assertDoesNotExist()
        row.assertIsOff().performClick()
        compose.runOnIdle { setting.value = DailySetting.On }
        row.assertIsOn().performClick()
        compose.runOnIdle { assertEquals(listOf(DailySetting.Off, DailySetting.On), actions) }
    }
}
