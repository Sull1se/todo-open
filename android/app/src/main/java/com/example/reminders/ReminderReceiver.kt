package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppDatabase
import com.example.widget.WidgetRefresher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import androidx.room.InvalidationTracker

internal object PhoneRuntime {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val refreshes = Channel<Unit>(Channel.CONFLATED)
    private lateinit var schedule: ReminderSchedule
    private var started = false

    @Synchronized
    fun start(app: Context, db: AppDatabase) {
        if (started) return
        schedule = ReminderSchedule(db, PhoneNotifications(app))
        started = true
        scope.launch {
            for (ignored in refreshes) refresh()
        }
        db.invalidationTracker.addObserver(object : InvalidationTracker.Observer(arrayOf("tasks", "task_lists", "reminders")) {
            override fun onInvalidated(tables: Set<String>) = request()
        })
        request()
    }

    fun request() {
        refreshes.trySend(Unit)
    }

    suspend fun refresh(action: String? = null, key: String? = null) {
        try {
            schedule.refresh(action, key)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            android.util.Log.w("TodoReminder", "Could not refresh local reminder schedule")
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetRefresher.start(app)
                PhoneRuntime.refresh(intent.action, intent.data?.path?.removePrefix("/"))
                if (intent.action == COMPLETE) WidgetRefresher.requestRefresh()
            } finally {
                result.finish()
            }
        }
    }
}
