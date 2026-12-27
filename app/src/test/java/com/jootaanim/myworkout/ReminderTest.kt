package com.jootaanim.myworkout

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko")
class ReminderTest {

    private val zone = ZoneId.of("Asia/Seoul")
    private lateinit var app: Application
    private lateinit var am: AlarmManager
    private lateinit var nm: NotificationManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        am = app.getSystemService(AlarmManager::class.java)
        nm = app.getSystemService(NotificationManager::class.java)
        shadowOf(am).scheduledAlarms.clear()
    }

    @After
    fun tearDown() {
        app.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private val sundayNight = ZonedDateTime.of(LocalDateTime.of(2026, 12, 27, 21, 30), zone)

    @Test
    fun schedule_setsAlarmAtNextMatchingDay() {
        val settings = WorkoutSettings(alarmEnabled = true, alarmHour = 7, alarmMinute = 0, alarmDays = setOf(1, 3, 5))
        val trigger = WorkoutReminder.schedule(app, settings, sundayNight)
        val expected = ZonedDateTime.of(LocalDateTime.of(2026, 12, 28, 7, 0), zone).toInstant().toEpochMilli()
        assertEquals(expected, trigger)
        val alarms = shadowOf(am).scheduledAlarms
        assertEquals(1, alarms.size)
        assertEquals(expected, alarms[0].triggerAtTime)
        assertEquals(AlarmManager.RTC_WAKEUP, alarms[0].type)
        assertTrue(alarms[0].allowWhileIdle)
    }

    @Test
    fun disable_cancelsExistingAlarm_andEmptyDaysSchedulesNothing() {
        val on = WorkoutSettings(alarmEnabled = true, alarmHour = 7, alarmMinute = 0, alarmDays = setOf(1, 2, 3, 4, 5, 6, 7))
        assertNotNull(WorkoutReminder.schedule(app, on, sundayNight))
        assertEquals(1, shadowOf(am).scheduledAlarms.size)

        assertNull(WorkoutReminder.schedule(app, on.copy(alarmEnabled = false), sundayNight))
        assertEquals(0, shadowOf(am).scheduledAlarms.size)

        assertNull(WorkoutReminder.schedule(app, on.copy(alarmDays = emptySet()), sundayNight))
        assertEquals(0, shadowOf(am).scheduledAlarms.size)
    }

    @Test
    fun schedule_nextWeekWhenTodayAlreadyPassed() {
        val settings = WorkoutSettings(alarmEnabled = true, alarmHour = 21, alarmMinute = 0, alarmDays = setOf(7))
        val trigger = WorkoutReminder.schedule(app, settings, sundayNight)
        assertEquals(
            ZonedDateTime.of(LocalDateTime.of(2027, 1, 3, 21, 0), zone).toInstant().toEpochMilli(),
            trigger,
        )
    }

    @Test
    fun notificationTitleBody_useDefaultsWhenBlank_andCustomWhenSet() {
        val blank = WorkoutSettings()
        assertEquals("운동할 시간이에요", WorkoutReminder.notificationTitle(app, blank))
        assertEquals("오늘의 운동을 달력에 기록해 보세요", WorkoutReminder.notificationBody(app, blank))
        val custom = WorkoutSettings(alarmTitle = "  달리기 데이  ", alarmBody = "5km 뛰자")
        assertEquals("달리기 데이", WorkoutReminder.notificationTitle(app, custom))
        assertEquals("5km 뛰자", WorkoutReminder.notificationBody(app, custom))
    }

    @Test
    fun receiver_postsNotificationWithChannel_andReschedulesNextAlarm() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val settings = WorkoutSettings(
            alarmEnabled = true, alarmHour = 7, alarmMinute = 0,
            alarmDays = setOf(1, 2, 3, 4, 5, 6, 7),
            alarmTitle = "운동할 시간", alarmBody = "오늘도 화이팅",
        )
        WorkoutStore(app).save(WorkoutData(settings = settings))

        WorkoutReminderReceiver().onReceive(app, Intent(WorkoutReminder.ACTION_REMIND))

        val notifications = shadowOf(nm).allNotifications
        assertEquals(1, notifications.size)
        val n = notifications[0]
        assertEquals("운동할 시간", n.extras.getString("android.title"))
        assertEquals("오늘도 화이팅", n.extras.getString("android.text"))
        assertEquals(WorkoutReminder.CHANNEL_ID, n.channelId)

        val channel = nm.getNotificationChannel(WorkoutReminder.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals("운동 리마인더", channel.name.toString())

        // 울린 뒤 다음 회차가 다시 예약돼 있다
        val alarms = shadowOf(am).scheduledAlarms
        assertEquals(1, alarms.size)
        assertTrue(alarms[0].triggerAtTime > System.currentTimeMillis())
    }

    @Test
    fun receiver_withoutPermission_doesNotCrashAndStillReschedules() {
        val settings = WorkoutSettings(alarmEnabled = true, alarmDays = setOf(1, 2, 3, 4, 5, 6, 7))
        WorkoutStore(app).save(WorkoutData(settings = settings))
        WorkoutReminderReceiver().onReceive(app, Intent(WorkoutReminder.ACTION_REMIND))
        assertEquals(0, shadowOf(nm).allNotifications.size)
        assertEquals(1, shadowOf(am).scheduledAlarms.size)
    }

    @Test
    fun bootReceiver_reschedulesOnlyWhenEnabled() {
        WorkoutStore(app).save(WorkoutData(settings = WorkoutSettings(alarmEnabled = false)))
        WorkoutBootReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(0, shadowOf(am).scheduledAlarms.size)

        WorkoutStore(app).save(WorkoutData(settings = WorkoutSettings(alarmEnabled = true, alarmDays = setOf(1, 2, 3, 4, 5, 6, 7))))
        WorkoutBootReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(1, shadowOf(am).scheduledAlarms.size)
    }
}
