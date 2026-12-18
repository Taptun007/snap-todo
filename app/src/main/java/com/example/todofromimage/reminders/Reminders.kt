package com.example.todofromimage.reminders

import android.Manifest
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
import com.example.todofromimage.MainActivity
import com.example.todofromimage.R
import com.example.todofromimage.TodoApp
import com.example.todofromimage.data.TodoEntity
import com.example.todofromimage.util.scheduleLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

const val EXTRA_TASK_ID = "task_id"

object Reminders {
    const val CHANNEL_ID = "todo_reminders"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
    }

    /**
     * Reminder time in millis. Uses task date+time; date only -> 09:00; time only ->
     * today at that time, or tomorrow if already past. Null when neither is usable.
     */
    fun triggerAt(task: TodoEntity, now: Long = System.currentTimeMillis()): Long? {
        val date = task.date?.takeIf { it.isNotBlank() }
        val time = task.time?.takeIf { it.isNotBlank() }
        if (date == null && time == null) return null
        val zone = ZoneId.systemDefault()
        var day = date?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now(zone)
        val clock = time?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: LocalTime.of(9, 0)
        var at = LocalDateTime.of(day, clock).atZone(zone).toInstant().toEpochMilli()
        if (date == null && at <= now) {
            day = day.plusDays(1)
            at = LocalDateTime.of(day, clock).atZone(zone).toInstant().toEpochMilli()
        }
        return at.takeIf { it > now && (date == null || cleanLocalDate(date) != null) }
    }

    private fun cleanLocalDate(raw: String): LocalDate? =
        runCatching { LocalDate.parse(raw) }.getOrNull()

    fun schedule(context: Context, task: TodoEntity) {
        if (task.done) {
            cancel(context, task.id)
            return
        }
        val at = triggerAt(task)
        if (at == null) {
            cancel(context, task.id)
            return
        }
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(context, task.id)
        if (Build.VERSION.SDK_INT >= 31 && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    fun cancel(context: Context, taskId: Long) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(context, taskId))
        context.getSystemService(NotificationManager::class.java)?.cancel(taskId.toInt())
    }

    private fun pendingIntent(context: Context, taskId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_TASK_ID, taskId)
        return PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun show(context: Context, task: TodoEntity) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val contentIntent = PendingIntent.getActivity(
            context,
            task.id.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.title)
            .setContentText("${task.emoji} ${scheduleLabel(task.date, task.time)}")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        manager.notify(task.id.toInt(), notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (id <= 0) return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = (context.applicationContext as TodoApp).repo.byId(id)
                if (task != null && !task.done) Reminders.show(context, task)
            } finally {
                result.finish()
            }
        }
    }
}

/** Re-arms alarms after reboot or app update (system clears them). */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                (context.applicationContext as TodoApp).repo.rescheduleAll()
            } finally {
                result.finish()
            }
        }
    }
}