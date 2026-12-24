package com.seraphim.android.pokemon

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.seraphim.shared.i18n.MR
import com.seraphim.shared.i18n.daily_label
import com.seraphim.shared.storage.KvKey
import com.seraphim.shared.storage.KvStore
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

internal const val DAILY_CHANNEL = "daily_pokemon"
internal const val DAILY_ID = 1001
internal const val EXTRA_SPECIES = "daily.species"
internal const val ACTION_SAVE = "daily.save"
internal const val ACTION_NEXT = "daily.next"
internal val dailyEnabled = KvKey("daily.enabled", false)
internal val lastDay = KvKey("daily.day", -1L)
internal val lastSpecies = KvKey("daily.last", 0)

internal fun nextMorning(now: ZonedDateTime): Long = now.toLocalDate()
    .plusDays(1)
    .atTime(LocalTime.of(9, 30))
    .atZone(now.zone)
    .toInstant()
    .toEpochMilli()

private fun dailyRequest() = PeriodicWorkRequestBuilder<DailyPokemonWorker>(24, TimeUnit.HOURS)

class DailyPokemonWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters),
    KoinComponent {
    override suspend fun doWork(): Result {
        get<DailyPokemon>().deliver()
        // Anchor the next run to local morning, even after a delayed run or daylight saving change.
        // Update this work ID only. A cancelled subscription must never enqueue a new one.
        if (!isStopped) {
            val next =
                dailyRequest()
                    .setId(id)
                    .setNextScheduleTimeOverride(nextMorning(ZonedDateTime.now()))
                    .build()
            WorkManager.getInstance(applicationContext).updateWork(next).await()
        }
        return Result.success()
    }
}

class DailyPokemonReceiver :
    BroadcastReceiver(),
    KoinComponent {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_SPECIES, 0)
        val daily = get<DailyPokemon>()
        val result = goAsync()
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                when (intent.action) {
                    ACTION_SAVE -> daily.save(id)
                    ACTION_NEXT -> daily.deliver(replace = id)
                }
            } finally {
                result.finish()
            }
        }
    }
}

internal class DailyPokemon(
    private val context: Context,
    private val store: KvStore,
    private val catalog: HomeCatalog,
) {
    private val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))
    private val work
        get() = WorkManager.getInstance(context)

    val enabled
        get() = store[dailyEnabled]

    val channelBlocked
        get() =
            manager.getNotificationChannel(DAILY_CHANNEL)?.importance ==
                NotificationManager.IMPORTANCE_NONE

    fun canPost(): Boolean = manager.areNotificationsEnabled() && !channelBlocked

    fun settings(): Intent = if (channelBlocked && manager.areNotificationsEnabled()) {
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_CHANNEL_ID, DAILY_CHANNEL)
    } else {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
    }
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

    fun schedule() {
        manager.createNotificationChannel(
            NotificationChannel(
                DAILY_CHANNEL,
                context.getString(MR.strings.daily_label.resourceId),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        if (!enabled) store[dailyEnabled] = true
        // First run is immediate. KEEP also makes startup recovery and repeated taps idempotent.
        work.enqueueUniquePeriodicWork(
            DAILY_CHANNEL,
            ExistingPeriodicWorkPolicy.KEEP,
            dailyRequest().build(),
        )
    }

    fun disable() {
        store[dailyEnabled] = false
        work.cancelUniqueWork(DAILY_CHANNEL)
        manager.cancel(DAILY_ID)
    }

    private fun currentNotification(id: Int): Notification? {
        if (!enabled || id <= 0 || id != store[lastSpecies]) return null
        return manager.activeNotifications.firstOrNull { it.id == DAILY_ID }?.notification
    }

    fun save(id: Int) {
        val current = currentNotification(id) ?: return
        store.updateFavorite(id, true)
        post(context.savedNotification(current))
    }

    suspend fun deliver(replace: Int? = null) = withContext(Dispatchers.Main.immediate) {
        val previous = store[lastSpecies]
        fun eligible() = enabled &&
            canPost() &&
            if (replace == null) {
                store[lastDay] != LocalDate.now().toEpochDay()
            } else {
                currentNotification(replace) != null
            }
        if (!eligible()) return@withContext
        val item =
            catalog.index().filterNot { it.id == previous }.randomOrNull() ?: return@withContext
        val image = context.notificationArt(item)
        // The user can dismiss, swap, or disable notifications during the image request.
        if (!eligible()) return@withContext
        val notification =
            context.dailyNotification(
                item,
                image,
                item.id in store.favoriteIds(),
                replace != null,
            )
        if (post(notification)) {
            store[lastSpecies] = item.id
            if (replace == null) store[lastDay] = LocalDate.now().toEpochDay()
        }
    }

    private fun post(notification: Notification): Boolean {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return try {
            manager.notify(DAILY_ID, notification)
            true
        } catch (_: SecurityException) {
            // Notification permission may have been revoked between the check and notify().
            false
        }
    }
}
