package com.example.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.MainActivity
import com.example.R
import com.example.data.PhoneReminder
import com.example.widget.WidgetLaunch

internal const val REMINDER_CHANNEL = "todo-reminders"
internal const val COMPLETE = "com.example.reminders.COMPLETE"
internal const val SNOOZE = "com.example.reminders.SNOOZE"
private const val WAKE = "com.example.reminders.WAKE"
private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

internal data class NotificationAccess(val enabled: Boolean, val exact: Boolean)

internal class PhoneNotifications(private val context: Context) {
    private val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))
    private val alarms = checkNotNull(context.getSystemService(AlarmManager::class.java))
    private val title = context.getString(R.string.reminder_channel)

    fun access(): NotificationAccess {
        if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(REMINDER_CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(REMINDER_CHANNEL, title, NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val enabled = (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            manager.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 26 ||
            manager.getNotificationChannel(REMINDER_CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE)
        return NotificationAccess(enabled, Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms())
    }

    // The OS only needs the next wake-up. Re-read Room on every wake-up, even for a stale PendingIntent.
    fun schedule(next: Long?, exact: Boolean): Boolean {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(WAKE)
        val pending = PendingIntent.getBroadcast(context, 0, intent, FLAGS)
        if (next == null) {
            alarms.cancel(pending)
            return false
        }
        if (exact) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
                return true
            } catch (_: SecurityException) {
                // Permission may change between canScheduleExactAlarms and setExact.
            }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
        return false
    }

    private fun action(name: String, label: Int, key: String): NotificationCompat.Action {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(name)
            .setData("todo-reminder://event/$key".toUri())
        val pending = PendingIntent.getBroadcast(context, 1, intent, FLAGS)
        return NotificationCompat.Action.Builder(0, context.getString(label), pending)
            .setAuthenticationRequired(true).build()
    }

    fun cancel(id: String) = manager.cancel(id, 1)

    fun post(row: PhoneReminder? = null, key: String = "", test: Boolean = false, due: Long? = null): Boolean {
        if (!access().enabled) return false
        val smallIcon = R.drawable.ic_launcher_monochrome
        val hidden = NotificationCompat.Builder(context, REMINDER_CHANNEL)
            .setSmallIcon(smallIcon)
            .setContentTitle(context.getString(R.string.reminder_generic))
            .build()
        val target = if (row == null) Intent(context, MainActivity::class.java)
            else WidgetLaunch.openTask(context, row.listId, row.taskId)
        val text = row?.title?.lineSequence()?.firstOrNull { it.isNotBlank() }?.take(200)
            ?: context.getString(if (test) R.string.reminder_test_text else R.string.reminder_missed)
        val notice = NotificationCompat.Builder(context, REMINDER_CHANNEL)
            .setContentTitle(text)
            .setSmallIcon(smallIcon)
            .setContentIntent(PendingIntent.getActivity(context, 0, target, FLAGS))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(hidden)
        if (row != null) {
            if (due != null && due > row.at) {
                notice.setContentText(com.example.ui.snoozeLabel(context, row.at, due))
            }
            notice.addAction(action(COMPLETE, R.string.complete_task, key))
                .addAction(action(SNOOZE, R.string.reminder_snooze, key))
        }
        val tag = row?.id ?: if (test) "test" else "missed"
        return try {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return false
            manager.notify(tag, 1, notice.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
