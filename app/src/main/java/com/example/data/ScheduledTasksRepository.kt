package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val TAG = "ScheduledTasksRepo"
private const val TASKS_FILE_NAME = "mono_scheduled_tasks.json"

class ScheduledTasksRepository(context: Context) {

    private val tasksFile = File(context.applicationContext.filesDir, TASKS_FILE_NAME)
    private val mutex = Mutex()

    suspend fun loadOrDefault(): List<ScheduledTaskItem> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!tasksFile.exists()) return@withLock DefaultWorkspaceCatalog.initialScheduledTasks()
            runCatching {
                val raw = tasksFile.readText()
                if (raw.isBlank()) return@withLock DefaultWorkspaceCatalog.initialScheduledTasks()
                decode(raw).ifEmpty { DefaultWorkspaceCatalog.initialScheduledTasks() }
            }.getOrElse { error ->
                Log.w(TAG, "Failed to read scheduled tasks", error)
                DefaultWorkspaceCatalog.initialScheduledTasks()
            }
        }
    }

    suspend fun save(tasks: List<ScheduledTaskItem>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                tasksFile.parentFile?.mkdirs()
                val encoded = encode(tasks)
                val temp = File(tasksFile.parentFile, "$TASKS_FILE_NAME.tmp")
                temp.writeText(encoded)
                if (!temp.renameTo(tasksFile)) {
                    tasksFile.writeText(encoded)
                    temp.delete()
                }
            }.onFailure { error ->
                Log.w(TAG, "Failed to save scheduled tasks", error)
            }
        }
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                if (tasksFile.exists()) tasksFile.delete()
                File(tasksFile.parentFile, "$TASKS_FILE_NAME.tmp").delete()
            }
        }
    }

    private fun encode(tasks: List<ScheduledTaskItem>): String {
        val arr = JSONArray()
        tasks.forEach { task ->
            arr.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("description", task.description)
                    put("scheduleLabel", task.scheduleLabel)
                    put("promptTemplate", task.promptTemplate)
                    put("isEnabled", task.isEnabled)
                    put("hour", task.hour)
                    put("minute", task.minute)
                    put("repeatDaily", task.repeatDaily)
                    put("isCustom", task.isCustom)
                    if (task.triggerAtMillis != null) {
                        put("triggerAtMillis", task.triggerAtMillis)
                    }
                },
            )
        }
        return arr.toString()
    }

    private fun decode(raw: String): List<ScheduledTaskItem> {
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").ifBlank { continue }
                val title = obj.optString("title", "Reminder")
                val description = obj.optString("description", "")
                val hour = obj.optInt("hour", 8).coerceIn(0, 23)
                val minute = obj.optInt("minute", 0).coerceIn(0, 59)
                add(
                    ScheduledTaskItem(
                        id = id,
                        title = title,
                        description = description,
                        scheduleLabel = obj.optString("scheduleLabel", formatScheduleLabel(hour, minute)),
                        promptTemplate = obj.optString("promptTemplate", description.ifBlank { title }),
                        isEnabled = obj.optBoolean("isEnabled", true),
                        hour = hour,
                        minute = minute,
                        repeatDaily = obj.optBoolean("repeatDaily", true),
                        isCustom = obj.optBoolean("isCustom", false),
                        triggerAtMillis = if (obj.has("triggerAtMillis")) {
                            obj.optLong("triggerAtMillis").takeIf { it > 0L }
                        } else {
                            null
                        },
                    ),
                )
            }
        }
    }
}

fun formatScheduleLabel(hour: Int, minute: Int, repeatDaily: Boolean = true): String {
    val safeHour = hour.coerceIn(0, 23)
    val safeMin = minute.coerceIn(0, 59)
    val period = if (safeHour >= 12) "PM" else "AM"
    val displayHour = when {
        safeHour == 0 -> 12
        safeHour > 12 -> safeHour - 12
        else -> safeHour
    }
    val prefix = if (repeatDaily) "Daily" else "Once"
    return String.format(java.util.Locale.getDefault(), "%s • %d:%02d %s", prefix, displayHour, safeMin, period)
}
