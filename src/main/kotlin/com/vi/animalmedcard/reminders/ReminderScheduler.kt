package com.vi.animalmedcard.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object ReminderScheduler {
    private const val EXTRA_ID = "notification_id"
    private const val EXTRA_TITLE = "notification_title"
    private const val EXTRA_REPEAT = "repeat_daily"
    private const val EXTRA_TRIGGER = "trigger_at"

    fun idFor(type: String, entryId: Long): Int =
        (type.hashCode() * 31 + entryId.hashCode()) and 0x7fffffff

    fun schedule(context: Context, notificationId: Int, title: String, triggerAt: Long, repeatDaily: Boolean = false) {
        if (triggerAt <= System.currentTimeMillis()) return

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_ID, notificationId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_REPEAT, repeatDaily)
            putExtra(EXTRA_TRIGGER, triggerAt)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun scheduleDaily(context: Context, notificationId: Int, title: String, firstAt: Long) {
        var trigger = firstAt
        val now = System.currentTimeMillis()
        while (trigger <= now) trigger += 24L * 60L * 60L * 1000L
        schedule(context, notificationId, title, trigger, true)
    }

    fun cancel(context: Context, notificationId: Int) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
    }

    fun nextDailyTrigger(previous: Long): Long {
        var next = previous + 24L * 60L * 60L * 1000L
        val now = System.currentTimeMillis()
        while (next <= now) next += 24L * 60L * 60L * 1000L
        return next
    }

    fun todayAt(hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
