package com.jootaanim.myworkout

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.ZonedDateTime

/** 운동 알람 예약·알림·재부팅 후 재예약. */
object WorkoutReminder {
    const val CHANNEL_ID = "workout_reminder"
    const val NOTIFICATION_ID = 2001
    const val ACTION_REMIND = "com.jootaanim.myworkout.action.REMIND"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.alarm_notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.alarm_notif_channel_desc)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WorkoutReminderReceiver::class.java).setAction(ACTION_REMIND)
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** 다음 알림 시각(ms). 알림이 꺼져 있거나 요일이 비어 있으면 null. */
    fun nextTriggerMillis(settings: WorkoutSettings, now: ZonedDateTime = ZonedDateTime.now()): Long? {
        if (!settings.alarmEnabled) return null
        val next = WorkoutCalculator.nextAlarm(now, settings.alarmHour, settings.alarmMinute, settings.alarmDays) ?: return null
        return next.toInstant().toEpochMilli()
    }

    /** 알람을 (다시) 예약한다. 꺼져 있으면 기존 예약만 취소한다. */
    fun schedule(context: Context, settings: WorkoutSettings, now: ZonedDateTime = ZonedDateTime.now()): Long? {
        val am = context.getSystemService(AlarmManager::class.java) ?: return null
        val pi = pendingIntent(context)
        am.cancel(pi)
        if (!settings.alarmEnabled) return null
        val triggerAt = nextTriggerMillis(settings, now) ?: return null
        // 정확한 알람 권한 없이 배터리 절약 중에도 울리도록 허용(idle에서도 1회) — 반복은 수신 시 재예약
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        return triggerAt
    }

    fun notificationTitle(context: Context, settings: WorkoutSettings): String =
        settings.alarmTitle.trim().ifBlank { context.getString(R.string.alarm_title_default) }

    fun notificationBody(context: Context, settings: WorkoutSettings): String =
        settings.alarmBody.trim().ifBlank { context.getString(R.string.alarm_body_default) }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    /** 지금 알림을 띄운다. 권한이 없으면 조용히 넘어간다(알람 예약은 유지). */
    fun notifyNow(context: Context, settings: WorkoutSettings) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)
        val content = PendingIntent.getActivity(
            context,
            1,
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(notificationTitle(context, settings))
            .setContentText(notificationBody(context, settings))
            .setStyle(NotificationCompat.BigTextStyle().bigText(notificationBody(context, settings)))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(content)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            // 권한이 도중에 사라진 경우 — 다음 알람은 계속 예약된다.
        }
    }
}

class WorkoutReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val store = WorkoutStore(context)
        val data = store.load()
        WorkoutReminder.notifyNow(context, data.settings)
        // 다음 회차 예약 (마지막 울림 시각 이후 → 다음 요일/다음 날)
        WorkoutReminder.schedule(context, data.settings)
    }
}

class WorkoutBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val data = WorkoutStore(context).load()
        if (data.settings.alarmEnabled) WorkoutReminder.schedule(context, data.settings)
    }
}
