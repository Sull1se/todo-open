package com.example.reminders

import androidx.room.withTransaction
import com.example.data.AppDatabase
import com.example.data.ExternalTaskChanges
import com.example.data.PhoneReminder
import com.example.data.TodoRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

private const val LOCAL = "phone-notifications"
private const val MINUTE = 60_000L

private data class Occurrence(val at: Long, val task: Int, val due: Long, val state: String) {
    fun key(id: String) = "$id/$at/$task/$due"
    fun json() = obj("at" to at, "task" to task, "due" to due, "state" to state)

    companion object {
        fun load(saved: JSONObject?, row: PhoneReminder): Occurrence? {
            val entry = saved?.optJSONObject(row.id) ?: return null
            if (entry.getLong("at") != row.at || entry.getInt("task") != row.taskId) return null
            return Occurrence(row.at, row.taskId, entry.getLong("due"), entry.getString("state"))
        }
    }
}

internal class ReminderSchedule(
    private val db: AppDatabase,
    private val phone: PhoneNotifications,
    private val now: () -> Long = System::currentTimeMillis
) {
    private val checkpoint = AlarmCheckpoint(db)
    private val mutex = Mutex()

    // The alarm state is local only. A snooze never moves a second reminder or another channel.
    suspend fun refresh(action: String? = null, key: String? = null): JSONObject = mutex.withLock {
        var completed: Int? = null
        val report = db.withTransaction {
            val saved = checkpoint.read(LOCAL)
            val active = db.syncDao().phoneReminders().associateBy { it.id }.toMutableMap()
            val prior = saved?.keys()?.asSequence()?.toList().orEmpty()
            val time = now()
            val access = phone.access()
            val target = key?.substringBefore('/')?.let(active::get)
            val clicked = target?.let { Occurrence.load(saved, it) }
            if (target != null && clicked?.state == "posted" && clicked.key(target.id) == key) {
                when (action) {
                    COMPLETE -> {
                        TodoRepository(db.todoDao(), db).completeTask(target.taskId)
                        completed = target.taskId
                        active.values.removeAll { it.taskId == target.taskId }
                    }
                    SNOOZE -> {
                        phone.cancel(target.id)
                        saved?.put(target.id, clicked.copy(due = time + 10 * MINUTE, state = "snoozed").json())
                    }
                }
            }
            for (id in prior) if (id !in active) phone.cancel(id)
            val plan = mutableMapOf<String, Occurrence>()
            var missed = false
            var next: Long? = null
            for ((id, row) in active) {
                val last = Occurrence.load(saved, row)
                if (last == null && saved?.has(id) == true) phone.cancel(id)
                val due = last?.due ?: row.at
                val state = when {
                    last?.state in setOf("posted", "missed") -> checkNotNull(last).state
                    !access.enabled -> "blocked"
                    due > time -> {
                        next = minOf(next ?: due, due)
                        if (due != row.at) "snoozed" else "exact"
                    }
                    last == null || last.state == "blocked" || time - due > 15 * MINUTE -> {
                        if (last != null && last.state != "blocked") missed = true
                        "missed"
                    }
                    phone.post(row, last.key(id), due = due) -> "posted"
                    else -> "blocked"
                }
                plan[id] = Occurrence(row.at, row.taskId, due, state)
            }
            if (missed) phone.post()
            val exact = phone.schedule(next, access.exact)
            val updated = JSONObject()
            for ((id, entry) in plan) {
                val mode = if (entry.state == "exact" && !exact) "approximate" else entry.state
                updated.put(id, entry.copy(state = mode).json())
            }
            if (saved != null || plan.isNotEmpty()) {
                // A snooze changed the in-memory copy above, so compare with the persisted version.
                if (action == SNOOZE || saved?.toString() != updated.toString()) {
                    checkpoint.write(LOCAL, updated.takeIf { plan.isNotEmpty() })
                }
            }
            updated
        }
        completed?.let(ExternalTaskChanges::notifyChanged)
        report
    }
}
