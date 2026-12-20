package com.example.ai

import java.util.Calendar
import java.util.Locale

data class ParsedReminderIntent(
    val title: String,
    val description: String,
    val hour: Int,
    val minute: Int,
    val repeatDaily: Boolean,
    val triggerAtMillis: Long?,
    val humanScheduleLabel: String,
)

object ReminderIntentParser {

    private val QUESTION_PREFIX_REGEX = Regex(
        "^(?:what|why|how|who|where|explain|tell me about|kya\\s+hai|kaise)\\b",
        RegexOption.IGNORE_CASE,
    )

    private val TRIGGER_PHRASE_REGEX = Regex(
        "(?i)(" +
            "\\bremind\\s+me\\b|" +
            "\\bset\\s+(?:a\\s+|an\\s+)?(?:reminder|alarm)\\b|" +
            "\\b(?:add|create|make|put)\\s+(?:a\\s+)?(?:reminder|calendar\\s+event|event|meeting|appointment)\\b|" +
            "\\badd\\s+.{0,40}\\s+to\\s+(?:my\\s+)?calendar\\b|" +
            "\\bschedule\\s+(?:a\\s+|an\\s+|my\\s+)?\\w+|" +
            "\\bwake\\s+me\\s+up\\b|" +
            "\\bnotify\\s+me\\b|" +
            "\\balert\\s+me\\b|" +
            "\\bdon'?t\\s+let\\s+me\\s+forget\\b|" +
            "\\breminder\\s+(?:for|to)\\b|" +
            "\\byaad\\s+dila(?:na|o|dena|do|iye)?\\b|" +
            "\\b(?:reminder|alarm)\\s+(?:laga|lagao|laga\\s+do|set\\s+kar|set\\s+karo|daal)\\b|" +
            "\\bschedule\\s+kar(?:o|na|do)?\\b|" +
            "\\bcalendar\\s+(?:mein|me|pe)\\b|" +
            "रिमाइंडर|याद\\s*दिला|अलार्म|कैलेंडर" +
            ")",
    )

    private val REPEAT_DAILY_REGEX = Regex(
        "(?i)(\\bdaily\\b|\\bevery\\s*day\\b|\\bhar\\s+(?:roz|din)\\b|\\broz\\b|रोज़|रोज|प्रतिदिन)",
    )

    private val RELATIVE_HOURS_MINUTES_REGEX = Regex(
        "(?i)(?:\\bin\\s+)?(\\d+)\\s*(?:hours?|hrs?|ghante|ghanta|घंटे|घंटा)\\s*(?:and\\s+)?(?:(\\d+)\\s*(?:minutes?|mins?|min|मिनट))?\\s*(?:baad|बाद)?",
    )

    private val RELATIVE_ONLY_MINUTES_REGEX = Regex(
        "(?i)(?:\\bin\\s+(\\d+)\\s*(?:minutes?|mins?|min)|(\\d+)\\s*(?:minutes?|mins?|min)\\s*(?:baad|later|from\\s+now)|(\\d+)\\s*मिनट\\s*बाद)",
    )

    private val RELATIVE_ONLY_HOURS_REGEX = Regex(
        "(?i)(?:\\bin\\s+(\\d+)\\s*(?:hours?|hrs?)|(\\d+)\\s*(?:hours?|hrs?|ghante|ghanta)\\s*(?:baad|later|from\\s+now)|(\\d+)\\s*(?:घंटे|घंटा)\\s*बाद)",
    )

    private val HALF_HOUR_REGEX = Regex(
        "(?i)(\\bin\\s+(?:half\\s+an?\\s+hour|30\\s*mins?)|\\baadh[ae]\\s+ghante\\s+baad\\b|आधे\\s*घंटे\\s*बाद)",
    )

    private val CLOCK_TIME_REGEX = Regex(
        "(?i)(?:\\b(?:at|@|for|ko|par|pe)\\s+)?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|a\\.m\\.|p\\.m\\.|baje|बजे)?",
    )

    private val TOMORROW_REGEX = Regex("(?i)(\\btomorrow\\b|\\bkal\\b|कल)")
    private val DAY_AFTER_REGEX = Regex("(?i)(\\bday\\s+after\\s+tomorrow\\b|\\bparson\\b|परसों)")
    private val MORNING_REGEX = Regex("(?i)(\\bmorning\\b|\\bsubah\\b|सुबह)")
    private val AFTERNOON_REGEX = Regex("(?i)(\\bafternoon\\b|\\bdopahar\\b|दोपहर)")
    private val EVENING_REGEX = Regex("(?i)(\\bevening\\b|\\bshaa?m\\b|शाम)")
    private val NIGHT_REGEX = Regex("(?i)(\\btonight\\b|\\bnight\\b|\\braat\\b|रात)")

    fun parse(
        userMessage: String,
        nowCalendar: Calendar = Calendar.getInstance(),
    ): ParsedReminderIntent? {
        val raw = userMessage.trim()
        if (raw.length < 5) return null
        if (QUESTION_PREFIX_REGEX.containsMatchIn(raw) && !raw.contains("remind me", ignoreCase = true)) {
            return null
        }
        if (!TRIGGER_PHRASE_REGEX.containsMatchIn(raw)) return null

        val isDaily = REPEAT_DAILY_REGEX.containsMatchIn(raw)
        val hasRelativeHalfHour = HALF_HOUR_REGEX.containsMatchIn(raw)

        // 1. Check relative time expressions first (e.g., "in 15 minutes", "2 ghante baad")
        var resolvedHour: Int? = null
        var resolvedMinute: Int? = null
        var exactTriggerMillis: Long? = null
        var isRelative = false

        val hmMatch = RELATIVE_HOURS_MINUTES_REGEX.find(raw)
        val hasRelativeHint = raw.contains(Regex("(?i)(\\bin\\s+\\d+|baad|later|from\\s+now|बाद)"))
        if (hasRelativeHalfHour) {
            val target = (nowCalendar.clone() as Calendar).apply {
                add(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            resolvedHour = target.get(Calendar.HOUR_OF_DAY)
            resolvedMinute = target.get(Calendar.MINUTE)
            exactTriggerMillis = target.timeInMillis
            isRelative = true
        } else if (hasRelativeHint) {
            val minMatch = RELATIVE_ONLY_MINUTES_REGEX.find(raw)
            val hrMatch = RELATIVE_ONLY_HOURS_REGEX.find(raw)
            if (hmMatch != null && hmMatch.groupValues.getOrNull(2)?.isNotEmpty() == true) {
                val hrs = hmMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 72) ?: 0
                val mins = hmMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
                if (hrs > 0 || mins > 0) {
                    val target = (nowCalendar.clone() as Calendar).apply {
                        add(Calendar.HOUR_OF_DAY, hrs)
                        add(Calendar.MINUTE, mins)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    resolvedHour = target.get(Calendar.HOUR_OF_DAY)
                    resolvedMinute = target.get(Calendar.MINUTE)
                    exactTriggerMillis = target.timeInMillis
                    isRelative = true
                }
            } else if (minMatch != null) {
                val mins = (minMatch.groupValues[1].ifEmpty {
                    minMatch.groupValues[2].ifEmpty { minMatch.groupValues[3] }
                }).toIntOrNull()?.coerceIn(1, 1440)
                if (mins != null) {
                    val target = (nowCalendar.clone() as Calendar).apply {
                        add(Calendar.MINUTE, mins)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    resolvedHour = target.get(Calendar.HOUR_OF_DAY)
                    resolvedMinute = target.get(Calendar.MINUTE)
                    exactTriggerMillis = target.timeInMillis
                    isRelative = true
                }
            } else if (hrMatch != null) {
                val hrs = (hrMatch.groupValues[1].ifEmpty {
                    hrMatch.groupValues[2].ifEmpty { hrMatch.groupValues[3] }
                }).toIntOrNull()?.coerceIn(1, 72)
                if (hrs != null) {
                    val target = (nowCalendar.clone() as Calendar).apply {
                        add(Calendar.HOUR_OF_DAY, hrs)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    resolvedHour = target.get(Calendar.HOUR_OF_DAY)
                    resolvedMinute = target.get(Calendar.MINUTE)
                    exactTriggerMillis = target.timeInMillis
                    isRelative = true
                }
            }
        }

        // 2. Check explicit clock time (e.g., "7:30 pm", "subah 6 baje", "14:00")
        if (!isRelative) {
            val isMorning = MORNING_REGEX.containsMatchIn(raw)
            val isAfternoon = AFTERNOON_REGEX.containsMatchIn(raw)
            val isEvening = EVENING_REGEX.containsMatchIn(raw)
            val isNight = NIGHT_REGEX.containsMatchIn(raw)

            val clockMatch = CLOCK_TIME_REGEX.findAll(raw).firstOrNull { match ->
                val rawHour = match.groupValues[1].toIntOrNull() ?: return@firstOrNull false
                val hasColon = match.groupValues[2].isNotEmpty()
                val hasSuffix = match.groupValues[3].isNotEmpty()
                val hasAtPrefix = match.value.trimStart().matches(Regex("(?i)(?:at|@|for|ko|par|pe)\\s+.*"))
                rawHour in 0..23 && (hasColon || hasSuffix || hasAtPrefix)
            }

            if (clockMatch != null) {
                var h = clockMatch.groupValues[1].toInt()
                val m = clockMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
                val suffix = clockMatch.groupValues[3].lowercase(Locale.ROOT).replace(".", "")

                when {
                    suffix == "pm" && h in 1..11 -> h += 12
                    suffix == "am" && h == 12 -> h = 0
                    suffix.isEmpty() || suffix == "baje" || suffix == "बजे" -> {
                        when {
                            (isEvening || isNight) && h in 1..11 -> h += 12
                            isAfternoon && h in 1..6 -> h += 12
                            isMorning && h == 12 -> h = 0
                        }
                    }
                }
                resolvedHour = h.coerceIn(0, 23)
                resolvedMinute = m
            } else {
                // Period-only defaults
                when {
                    isMorning -> { resolvedHour = 8; resolvedMinute = 0 }
                    isAfternoon -> { resolvedHour = 14; resolvedMinute = 0 }
                    isEvening -> { resolvedHour = 18; resolvedMinute = 0 }
                    isNight -> { resolvedHour = 21; resolvedMinute = 0 }
                }
            }

            // Default time when none specified
            if (resolvedHour == null || resolvedMinute == null) {
                val target = (nowCalendar.clone() as Calendar).apply {
                    if (TOMORROW_REGEX.containsMatchIn(raw) || DAY_AFTER_REGEX.containsMatchIn(raw)) {
                        set(Calendar.HOUR_OF_DAY, 9)
                        set(Calendar.MINUTE, 0)
                    } else {
                        add(Calendar.HOUR_OF_DAY, 1)
                        set(Calendar.MINUTE, 0)
                    }
                }
                resolvedHour = target.get(Calendar.HOUR_OF_DAY)
                resolvedMinute = target.get(Calendar.MINUTE)
            }

            if (!isDaily) {
                val target = (nowCalendar.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, resolvedHour)
                    set(Calendar.MINUTE, resolvedMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                when {
                    DAY_AFTER_REGEX.containsMatchIn(raw) -> target.add(Calendar.DAY_OF_YEAR, 2)
                    TOMORROW_REGEX.containsMatchIn(raw) -> target.add(Calendar.DAY_OF_YEAR, 1)
                    target.timeInMillis <= nowCalendar.timeInMillis + 1_000L -> {
                        target.add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                exactTriggerMillis = target.timeInMillis
            }
        }

        val finalHour = (resolvedHour ?: 9).coerceIn(0, 23)
        val finalMinute = (resolvedMinute ?: 0).coerceIn(0, 59)
        val title = extractCleanTitle(raw)
        val scheduleLabel = buildHumanLabel(
            hour = finalHour,
            minute = finalMinute,
            repeatDaily = isDaily,
            rawMessage = raw,
            isRelative = isRelative,
        )

        return ParsedReminderIntent(
            title = title,
            description = raw,
            hour = finalHour,
            minute = finalMinute,
            repeatDaily = isDaily,
            triggerAtMillis = if (isDaily) null else exactTriggerMillis,
            humanScheduleLabel = scheduleLabel,
        )
    }

    private fun extractCleanTitle(raw: String): String {
        var cleaned = raw
            .replace(
                Regex(
                    "(?i)^(?:please\\s+|hey\\s+mono\\s+|mono\\s+|mujhe\\s+|bhai\\s+)*" +
                        "(?:remind\\s+me\\s+(?:to|about|that)?|" +
                        "set\\s+(?:a\\s+|an\\s+)?(?:reminder|alarm)\\s+(?:to|for)?|" +
                        "(?:add|create|make|put)\\s+(?:a\\s+)?(?:reminder|calendar\\s+event|event|meeting|appointment)\\s+(?:to|for)?|" +
                        "schedule\\s+(?:a\\s+|an\\s+|my\\s+)?|" +
                        "wake\\s+me\\s+up\\s+(?:for|to|at)?|" +
                        "notify\\s+me\\s+(?:to|about|for)?|" +
                        "alert\\s+me\\s+(?:to|about|for)?|" +
                        "don'?t\\s+let\\s+me\\s+forget\\s+(?:to)?|" +
                        "reminder\\s+(?:for|to)|" +
                        "yaad\\s+dila(?:na|o|dena|do|iye)?\\s*(?:ki|ke|ko)?|" +
                        "(?:reminder|alarm)\\s+(?:laga|lagao|laga\\s+do|set\\s+kar|set\\s+karo|daal)\\s*(?:for|to|ka|ki)?|" +
                        "schedule\\s+kar(?:o|na|do)?\\s*)\\s*",
                ),
                "",
            )
            .replace(HALF_HOUR_REGEX, " ")
            .replace(RELATIVE_ONLY_MINUTES_REGEX, " ")
            .replace(RELATIVE_ONLY_HOURS_REGEX, " ")
            .replace(
                Regex(
                    "(?i)(?:\\b(?:at|@)\\s*)?\\d{1,2}(?::\\d{2})?\\s*(?:am|pm|a\\.m\\.|p\\.m\\.|baje|बजे)\\b",
                ),
                " ",
            )
            .replace(Regex("(?i)\\b(?:at|@)\\s*\\d{1,2}(?::\\d{2})?\\b"), " ")
            .replace(REPEAT_DAILY_REGEX, " ")
            .replace(DAY_AFTER_REGEX, " ")
            .replace(TOMORROW_REGEX, " ")
            .replace(MORNING_REGEX, " ")
            .replace(AFTERNOON_REGEX, " ")
            .replace(EVENING_REGEX, " ")
            .replace(NIGHT_REGEX, " ")
            .replace(Regex("(?i)\\b(?:to\\s+my\\s+calendar|on\\s+my\\s+calendar|calendar\\s+mein|calendar\\s+me|today|aaj|please|ki|ko|par|pe|ka|for|at|in|on|baad|yaad\\s+dilana|yaad\\s+dila\\s+dena)\\b"), " ")
            .replace(Regex("[,.!]+$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimStart('-', ':', ',')
            .trim()

        if (cleaned.length < 2) {
            cleaned = raw.take(36).trim()
        }
        return cleaned.take(48).replaceFirstChar { it.uppercaseChar() }
    }

    private fun buildHumanLabel(
        hour: Int,
        minute: Int,
        repeatDaily: Boolean,
        rawMessage: String,
        isRelative: Boolean,
    ): String {
        val period = if (hour >= 12) "PM" else "AM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val timeText = String.format(Locale.getDefault(), "%d:%02d %s", displayHour, minute, period)
        return when {
            repeatDaily -> "Daily • $timeText"
            isRelative -> "Today • $timeText"
            DAY_AFTER_REGEX.containsMatchIn(rawMessage) -> "In 2 days • $timeText"
            TOMORROW_REGEX.containsMatchIn(rawMessage) -> "Tomorrow • $timeText"
            else -> "Once • $timeText"
        }
    }
}
