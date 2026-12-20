package com.example.tasks

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.ScheduledTaskItem
import com.example.data.formatScheduleLabel

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_ID).orEmpty()
        if (taskId.isBlank()) return

        val title = intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_TITLE).orEmpty()
            .ifBlank { "Mono AI Reminder" }
        val description = intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_DESCRIPTION).orEmpty()
        val prompt = intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_PROMPT).orEmpty()
            .ifBlank { description.ifBlank { title } }
        val hour = intent.getIntExtra(TaskReminderScheduler.EXTRA_TASK_HOUR, 8)
        val minute = intent.getIntExtra(TaskReminderScheduler.EXTRA_TASK_MINUTE, 0)
        val repeatDaily = intent.getBooleanExtra(TaskReminderScheduler.EXTRA_TASK_REPEAT_DAILY, true)

        TaskReminderScheduler.showReminderNotification(
            context = context,
            taskId = taskId,
            title = title,
            description = description,
            prompt = prompt,
        )

        if (repeatDaily) {
            TaskReminderScheduler.scheduleTask(
                context = context,
                task = ScheduledTaskItem(
                    id = taskId,
                    title = title,
                    description = description,
                    scheduleLabel = formatScheduleLabel(hour, minute, repeatDaily = true),
                    promptTemplate = prompt,
                    isEnabled = true,
                    hour = hour,
                    minute = minute,
                    repeatDaily = true,
                ),
            )
        }
    }
}
