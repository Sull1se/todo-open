package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.data.Reminder
import java.util.Date
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow

internal data class Delayed(val original: Long, val due: Long, val taskId: Int)

internal fun delayedReminders(parts: List<String>): Map<String, Delayed> {
    if (parts.isEmpty()) return emptyMap()
    val schedule = org.json.JSONObject(parts.joinToString(""))
    return buildMap {
        for (id in schedule.keys()) {
            val item = schedule.getJSONObject(id)
            if (item.getLong("due") > item.getLong("at") && item.getString("state") in setOf("snoozed", "posted", "missed", "blocked")) {
                put(id, Delayed(item.getLong("at"), item.getLong("due"), item.getInt("task")))
            }
        }
    }
}

internal fun Reminder.delayIn(schedule: Map<String, Delayed>) =
    schedule[id]?.takeIf { phone && it.original == at && it.taskId == taskId }

internal fun snoozeLabel(context: android.content.Context, at: Long, due: Long): String {
    val format = beijingFormat()
    val start = format.format(Date(at))
    val end = format.format(Date(due))
    val sameDay = start.take(10) == end.take(10) && end.take(10) == format.format(Date()).take(10)
    return context.getString(R.string.reminder_delayed,
        if (sameDay) start.takeLast(5) else start, if (sameDay) end.takeLast(5) else end)
}

internal data class ReminderPreview(val dateTime: String, val dayLabel: Int?, val more: Int, val delayed: Delayed? = null) {
    @Composable
    fun label(): String {
        val first = if (delayed != null) snoozeLabel(androidx.compose.ui.platform.LocalContext.current, delayed.original, delayed.due)
            else if (dayLabel == null) dateTime else stringResource(dayLabel, dateTime.substringAfter(' '))
        return if (more == 0) first else stringResource(R.string.reminder_more, first, more)
    }
}

internal fun tomorrowMorning(now: Long): String =
    beijingFormat().format(Date(now + 86_400_000L)).substringBefore(' ') + " 09:00"

// The same Room query feeds every visible card. Time passing must also retire a reminder,
// even when the device is offline and there are no database changes.
internal fun reminderPreviews(rows: List<Reminder>, schedule: Map<String, Delayed> = emptyMap()) = flow {
    while (true) {
        val now = System.currentTimeMillis()
        val current = upcomingByTask(rows, now, schedule)
        emit(current)
        if (current.isEmpty()) break
        val next = current.values.mapNotNull { it.delayed?.due }.minOrNull()
        delay(minOf(60_000L - now % 60_000L, next?.minus(now) ?: 60_000L))
    }
}

internal fun upcomingByTask(rows: List<Reminder>, now: Long, schedule: Map<String, Delayed> = emptyMap()): Map<Int, ReminderPreview> {
    if (rows.isEmpty()) return emptyMap()
    val format = beijingFormat()
    val today = format.format(Date(now)).substringBefore(' ')
    val tomorrow = format.format(Date(now + 86_400_000L)).substringBefore(' ')
    fun due(r: Reminder) = r.delayIn(schedule)?.due ?: r.at
    return rows.filter { due(it) > now }.groupBy { it.taskId }.mapValues { (_, alarms) ->
        val next = alarms.minBy(::due)
        val first = format.format(Date(due(next)))
        val day = when (first.substringBefore(' ')) {
            today -> R.string.reminder_today
            tomorrow -> R.string.reminder_tomorrow
            else -> null
        }
        ReminderPreview(first, day, alarms.size - 1, next.delayIn(schedule))
    }
}
