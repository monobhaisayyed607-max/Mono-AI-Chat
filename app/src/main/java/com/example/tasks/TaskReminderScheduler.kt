package com.example.tasks

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ScheduledTaskItem
import java.util.Calendar

object TaskReminderScheduler {

    private const val TAG = "TaskReminderScheduler"
    const val CHANNEL_ID = "mono_task_reminders"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_TASK_DESCRIPTION = "extra_task_description"
    const val EXTRA_TASK_PROMPT = "extra_task_prompt"
    const val EXTRA_TASK_HOUR = "extra_task_hour"
    const val EXTRA_TASK_MINUTE = "extra_task_minute"
    const val EXTRA_TASK_REPEAT_DAILY = "extra_task_repeat_daily"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Mono AI Task Reminders",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Scheduled daily briefings and custom Mono AI reminders"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun syncAll(context: Context, tasks: List<ScheduledTaskItem>) {
        ensureNotificationChannel(context)
        val now = System.currentTimeMillis()
        tasks.forEach { task ->
            val expiredOneShot = !task.repeatDaily &&
                task.triggerAtMillis != null &&
                task.triggerAtMillis <= now
            if (task.isEnabled && !expiredOneShot) {
                scheduleTask(context, task)
            } else {
                cancelTask(context, task.id)
            }
        }
    }

    fun scheduleTask(context: Context, task: ScheduledTaskItem) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        ensureNotificationChannel(context)

        val now = System.currentTimeMillis()
        val triggerAtMillis = if (!task.repeatDaily && task.triggerAtMillis != null && task.triggerAtMillis > now) {
            task.triggerAtMillis
        } else {
            computeNextTriggerMillis(task.hour, task.minute)
        }
        val pendingIntent = buildReceiverPendingIntent(
            context = context,
            taskId = task.id,
            title = task.title,
            description = task.description,
            prompt = task.promptTemplate,
            hour = task.hour,
            minute = task.minute,
            repeatDaily = task.repeatDaily,
        )

        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
            Log.d(TAG, "Scheduled reminder '${task.title}' at $triggerAtMillis (${task.hour}:${task.minute}, daily=${task.repeatDaily})")
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to schedule alarm for '${task.title}'", t)
        }
    }

    fun cancelTask(context: Context, taskId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TaskReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun showReminderNotification(
        context: Context,
        taskId: String,
        title: String,
        description: String,
        prompt: String,
    ): Boolean {
        ensureNotificationChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_TASK_PROMPT, prompt.ifBlank { title })
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            ("open_$taskId").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "Mono AI Reminder" })
            .setContentText(description.ifBlank { "Tap to run this task with Mono AI." })
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(description.ifBlank { prompt }),
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(taskId.hashCode(), notification)
            true
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification permission not granted", se)
            false
        }
    }

    fun computeNextTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 1_000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    private fun buildReceiverPendingIntent(
        context: Context,
        taskId: String,
        title: String,
        description: String,
        prompt: String,
        hour: Int,
        minute: Int,
        repeatDaily: Boolean,
    ): PendingIntent {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TITLE, title)
            putExtra(EXTRA_TASK_DESCRIPTION, description)
            putExtra(EXTRA_TASK_PROMPT, prompt)
            putExtra(EXTRA_TASK_HOUR, hour)
            putExtra(EXTRA_TASK_MINUTE, minute)
            putExtra(EXTRA_TASK_REPEAT_DAILY, repeatDaily)
        }
        return PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
