package com.seraphim.android.pokemon

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.seraphim.shared.storage.KvStore
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class DailyPokemonTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext
    private val manager = checkNotNull(app.getSystemService(NotificationManager::class.java))
    private val work = WorkManager.getInstance(app)
    private val koin = GlobalContext.get()

    @Test
    fun localMorningSurvivesDaylightSavingAndYearRollover() {
        val zone = ZoneId.of("America/Los_Angeles")
        for (date in listOf("2026-03-07", "2026-10-31", "2026-12-31")) {
            val now = LocalDate.parse(date).atTime(23, 55).atZone(zone)
            val next = Instant.ofEpochMilli(nextMorning(now)).atZone(zone)
            assertEquals(now.toLocalDate().plusDays(1), next.toLocalDate())
            assertEquals(LocalTime.of(9, 30), next.toLocalTime())
        }
    }

    @Test
    fun localizedNotificationMatchesTheDesignAndHasAnOfflineImage() = runBlocking {
        val catalog = koin.get<HomeCatalog>().index()
        val sheet = checkNotNull(app.thumbnailSheet())
        assertNotNull(sheet.thumbnail(1025))
        val pikachu = catalog.single { it.id == 25 }
        val image = checkNotNull(app.notificationArt(pikachu))
        val zh = app.createConfigurationContext(Configuration().apply { setLocale(Locale.CHINESE) })
        val en = app.createConfigurationContext(Configuration().apply { setLocale(Locale.ENGLISH) })
        val sample = zh.dailyNotification(pikachu, image, false, false)
        assertEquals("今日宝可梦 · 皮卡丘", sample.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("它的脸颊里藏着什么？", sample.extras.getString(Notification.EXTRA_TEXT))
        assertTrue(
            sample.extras.getString(Notification.EXTRA_BIG_TEXT)!!.startsWith("#0025 · 电属性\n"),
        )
        assertEquals(listOf("加入收藏", "换一只"), sample.actions.map { it.title.toString() })
        assertNotNull(sample.contentIntent)
        assertEquals(R.drawable.ic_stat_pokedex, sample.smallIcon.resId)
        assertNotNull(sample.getLargeIcon())
        val other = catalog.single { it.id == 94 }
        val saved = en.dailyNotification(other, sheet.thumbnail(other.id), true, true)
        assertTrue(saved.extras.getString(Notification.EXTRA_TITLE)!!.contains("Gengar"))
        assertTrue(saved.extras.getString(Notification.EXTRA_BIG_TEXT)!!.contains("40.5 kg"))
        assertEquals(1, saved.actions.size)
        val generation = zh.dailyNotification(catalog.single { it.id == 3 }, null, false, false)
        val stats = en.dailyNotification(catalog.single { it.id == 5 }, null, false, false)
        assertTrue(generation.extras.getString(Notification.EXTRA_BIG_TEXT)!!.contains("第 1 世代"))
        assertTrue(stats.extras.getString(Notification.EXTRA_BIG_TEXT)!!.contains("405"))
    }

    @Test
    fun realPeriodicWorkerDeduplicatesSavesSwapsAndCancels() {
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(
                app.packageName,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        }
        val daily = koin.get<DailyPokemon>()
        val store = koin.get<KvStore>()
        val oldFavorites = store[favoriteKey]
        val previousDay = store[lastDay]
        val previousId = store[lastSpecies]
        val enabled = daily.enabled
        try {
            daily.disable()
            store.remove(lastDay)
            store.remove(favoriteKey)
            daily.schedule()
            daily.schedule()
            await {
                notification() != null &&
                    activeWork().singleOrNull()?.state == WorkInfo.State.ENQUEUED
            }
            val first = store[lastSpecies]
            assertTrue(first in 1..1025)
            assertEquals(LocalDate.now().toEpochDay(), store[lastDay])
            val request = activeWork().single()
            assertEquals(nextMorning(ZonedDateTime.now()), request.nextScheduleTimeMillis)
            runBlocking { daily.deliver() }
            assertEquals(first, store[lastSpecies])

            val original = checkNotNull(notification())
            original.actions.first().actionIntent.send()
            await { first in store.favoriteIds() && notification()?.actions?.size == 1 }
            original.actions.first().actionIntent.send()
            original.actions.last().actionIntent.send()
            await { store[lastSpecies] != first && notification()?.actions?.size == 2 }
            val second = store[lastSpecies]
            assertTrue(first in store.favoriteIds())
            runBlocking { daily.deliver(replace = first) }
            assertEquals(second, store[lastSpecies])
            store[lastDay] = LocalDate.now().minusDays(1).toEpochDay()
            runBlocking { daily.deliver() }
            assertNotEquals(second, store[lastSpecies])
            assertEquals(request.id, activeWork().single().id)
            daily.disable()
            await { activeWork().isEmpty() && notification() == null }
            assertFalse(daily.enabled)
        } finally {
            daily.disable()
            store[favoriteKey] = oldFavorites
            store[lastDay] = previousDay
            store[lastSpecies] = previousId
            if (enabled) daily.schedule()
        }
    }

    private fun activeWork() =
        work.getWorkInfosForUniqueWork(DAILY_CHANNEL).get(5, TimeUnit.SECONDS).filterNot {
            it.state.isFinished
        }

    private fun notification() =
        manager.activeNotifications.singleOrNull { it.id == DAILY_ID }?.notification

    private fun await(condition: () -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + 20000
        while (!condition()) {
            check(SystemClock.elapsedRealtime() < deadline) {
                "Timed out waiting for daily notification"
            }
            SystemClock.sleep(100)
        }
    }
}
