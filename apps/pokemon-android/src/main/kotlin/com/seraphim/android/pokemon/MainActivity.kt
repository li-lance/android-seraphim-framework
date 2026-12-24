package com.seraphim.android.pokemon

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.seraphim.android.core.permissions.SeraphimPermissionRequestContract
import com.seraphim.android.core.storage.compose.collectAsStateWithLifecycle
import com.seraphim.shared.storage.KvKey
import com.seraphim.shared.storage.KvStore
import org.koin.android.ext.android.inject

internal const val DARK_THEME_KEY = "appearance.dark"

internal enum class DailySetting {
    Off,
    NeedsPermission,
    On,
    Blocked,
}

class MainActivity : ComponentActivity() {
    private val store by inject<KvStore>()
    private val daily by inject<DailyPokemon>()
    private val notificationPromptSeen = KvKey("daily.prompt_seen", false)
    private var setting by mutableStateOf(DailySetting.Off)
    private var selectedSpecies by mutableStateOf<Int?>(null)

    private val permission =
        registerForActivityResult(
            SeraphimPermissionRequestContract(showExplanation = false),
        ) { granted ->
            if (granted) {
                enableDaily()
            } else {
                // A cancelled system prompt must remain requestable.
                if (
                    Build.VERSION.SDK_INT >= 33 &&
                    shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                ) {
                    store[notificationPromptSeen] = true
                }
                refreshDailySetting()
            }
        }

    private val settings =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            enableDaily()
        }

    private fun refreshDailySetting() {
        if (daily.canPost()) {
            setting = if (daily.enabled) DailySetting.On else DailySetting.Off
            return
        }
        if (daily.enabled) daily.disable()
        setting =
            if (canRequestNotifications()) DailySetting.NeedsPermission else DailySetting.Blocked
    }

    private fun canRequestNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < 33 || daily.channelBlocked) return false
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) return false
        return !store[notificationPromptSeen] || shouldShowRequestPermissionRationale(permission)
    }

    private fun enableDaily() {
        if (daily.canPost()) {
            if (!daily.enabled) store[notificationPromptSeen] = true
            daily.schedule()
        }
        refreshDailySetting()
    }

    private fun toggleDaily() {
        when (setting) {
            DailySetting.On -> {
                daily.disable()
                refreshDailySetting()
            }

            DailySetting.Off -> enableDaily()

            DailySetting.Blocked -> settings.launch(daily.settings())

            DailySetting.NeedsPermission -> {
                if (Build.VERSION.SDK_INT >= 33) {
                    permission.launch(
                        SeraphimPermissionRequestContract.Input(
                            permissions = arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                        ),
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDailySetting()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        selectedSpecies = intent.species()
    }

    private fun Intent.species() = getIntExtra(EXTRA_SPECIES, 0).takeIf { it > 0 }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) selectedSpecies = intent.species()
        if (daily.enabled) enableDaily() else refreshDailySetting()
        enableEdgeToEdge()
        // Begin the handoff as soon as the first frame is ready, even mid-animation.
        splash.setOnExitAnimationListener { screen ->
            screen.view
                .animate()
                .alpha(0f)
                .setDuration(160L)
                .withEndAction { screen.remove() }
                .start()
        }
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        setContent {
            val darkTheme = KvKey(DARK_THEME_KEY, isSystemInDarkTheme())
            val isDark by store.collectAsStateWithLifecycle(darkTheme)
            SideEffect {
                bars.isAppearanceLightStatusBars = !isDark
                bars.isAppearanceLightNavigationBars = !isDark
            }
            PokemonNavigation(
                darkTheme = isDark,
                onToggleTheme = { store[darkTheme] = !isDark },
                dailySetting = setting,
                onToggleDaily = ::toggleDaily,
                notificationSpecies = selectedSpecies,
                onNotificationHandled = { selectedSpecies = null },
            )
        }
    }
}
