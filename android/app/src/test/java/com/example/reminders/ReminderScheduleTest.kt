package com.example.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.Reminder
import com.example.data.TodoRepository
import com.example.ui.beijingFormat
import com.example.ui.parseMinute
import com.example.widget.WidgetLaunch
import java.util.Date
import java.util.TimeZone
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "zh-rCN")
class ReminderScheduleTest {
    private val context: Application = ApplicationProvider.getApplicationContext()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val repo = TodoRepository(db.todoDao(), db)
    private val phone = PhoneNotifications(context)
    private val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val manager = checkNotNull(context.getSystemService(NotificationManager::class.java))
    private val minute = 60_000L
    private val start = System.currentTimeMillis() / minute * minute
    private var now = start
    private val schedule = ReminderSchedule(db, phone) { now }
    private lateinit var first: Reminder
    private lateinit var second: Reminder
    private var task = 0

    @Before fun setUp() = runBlocking<Unit> {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val list = repo.insertList("清单", 7L).toInt()
        repo.updateList(repo.getAllTaskListsSnapshot().single().copy(completionMode = 1))
        task = repo.insertTask(list, "私密标题", "私密正文", true).toInt()
        first = Reminder(java.util.UUID.randomUUID().toString(), task, start + minute, true, true)
        second = Reminder(java.util.UUID.randomUUID().toString(), task, start + 30 * minute, true, false)
        db.syncDao().put(listOf(first, second, Reminder(java.util.UUID.randomUUID().toString(), task, start + 2 * minute, false, true)))
    }

    @After fun tearDown() {
        manager.cancelAll()
        db.close()
    }

    private fun notice(tag: String) = manager.activeNotifications.single { it.tag == tag }.notification
    private fun key(n: Notification, index: Int) =
        checkNotNull(shadowOf(n.actions[index].actionIntent).savedIntent.data?.path).removePrefix("/")

    @Test fun independentSnoozeSurvivesRestartAndCompletesByListRule() = runBlocking<Unit> {
        val receipt = checkNotNull(schedule.refresh())
        assertEquals(2, receipt.length())
        assertTrue(receipt.keys().asSequence().map { receipt.getJSONObject(it) }.all { it.getString("state") == "exact" })
        assertEquals(first.at, alarms.scheduledAlarms.single().triggerAtMs)
        assertTrue(manager.activeNotifications.isEmpty())
        now = first.at
        schedule.refresh()
        val posted = notice(first.id)
        assertEquals("私密标题", posted.extras.getCharSequence(Notification.EXTRA_TITLE))
        assertNull(posted.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertEquals(Notification.VISIBILITY_PRIVATE, posted.visibility)
        assertFalse(posted.publicVersion.extras.getCharSequence(Notification.EXTRA_TITLE).toString().contains("私密"))
        assertNull(posted.publicVersion.actions)
        assertTrue(posted.actions.all { it.isAuthenticationRequired })
        assertEquals(task, WidgetLaunch.parse(shadowOf(posted.contentIntent).savedIntent)?.taskId)
        val oldKey = key(posted, 1)
        val delayed = checkNotNull(schedule.refresh(SNOOZE, oldKey)).getJSONObject(first.id)
        assertEquals(first.at, delayed.getLong("at"))
        assertEquals(now + 10 * minute, delayed.getLong("due"))
        assertTrue(manager.activeNotifications.isEmpty())
        assertEquals(now + 10 * minute, alarms.scheduledAlarms.single().triggerAtMs)
        val restart = ReminderSchedule(db, phone) { now }
        now += minute
        restart.refresh(COMPLETE, oldKey)
        assertFalse(checkNotNull(repo.getTaskById(task)).isCompleted)
        assertEquals(first.at + 10 * minute, alarms.scheduledAlarms.single().triggerAtMs)
        assertEquals(listOf(first.at, start + 2 * minute, second.at), repo.reminders(task).map { it.at })
        now = first.at + 10 * minute
        restart.refresh()
        val delayedText = notice(first.id).extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        assertTrue(delayedText.contains("已稍后至") || delayedText.contains("Snoozed until"))
        assertNull(notice(first.id).publicVersion.extras.getCharSequence(Notification.EXTRA_TEXT))
        val current = key(notice(first.id), 0)
        assertNotEquals(oldKey, current)
        assertEquals(second.at, alarms.scheduledAlarms.single().triggerAtMs)
        restart.refresh(COMPLETE, current)
        restart.refresh(COMPLETE, current)
        assertTrue(checkNotNull(repo.getTaskById(task)).isCompleted)
        assertFalse(checkNotNull(repo.getTaskById(task)).isFlagged)
        assertTrue(alarms.scheduledAlarms.isEmpty())
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test fun repeatedSnoozeUsesTheLastTapAcrossMidnightAndRetainsTheOriginalTime() = runBlocking<Unit> {
        val at = checkNotNull(parseMinute("2099-12-31 23:52"))
        val row = first.copy(at = at)
        db.syncDao().put(listOf(row))
        now = at - minute
        schedule.refresh()
        now = at
        schedule.refresh()
        val before = key(notice(row.id), 1)
        now = at + 3 * minute + 17000
        val firstTap = now
        fun JSONObject.forFirst() = getJSONObject(row.id)
        val initial = checkNotNull(schedule.refresh(SNOOZE, before)).forFirst()
        assertEquals(firstTap + 10 * minute, initial.getLong("due"))
        assertEquals(at, initial.getLong("at"))
        val label = com.example.ui.snoozeLabel(context, at, initial.getLong("due"))
        assertTrue(label.contains("2099-12-31 23:52") && label.contains("2100-01-01 00:05"))
        now = firstTap + 10 * minute
        schedule.refresh()
        val again = key(notice(row.id), 1)
        now += 2 * minute
        val next = checkNotNull(schedule.refresh(SNOOZE, again)).forFirst()
        assertNotEquals(again, before)
        assertEquals(at, next.getLong("at"))
        assertEquals(now + 10 * minute, next.getLong("due"))
        assertEquals("snoozed", next.getString("state"))
        assertEquals(now + 10 * minute, alarms.scheduledAlarms.single().triggerAtMs)
        assertEquals(at, db.syncDao().reminder(row.id)?.at)
        db.syncDao().deleteReminder(row.id)
        schedule.refresh()
        assertTrue(alarms.scheduledAlarms.isEmpty())
    }

    @Test fun deniedNotificationsAndInexactPermissionAreDistinctAndRepairable() = runBlocking<Unit> {
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val receipt = checkNotNull(schedule.refresh())
        assertTrue(receipt.keys().asSequence().map { receipt.getJSONObject(it) }.all { it.getString("state") == "blocked" })
        assertTrue(alarms.scheduledAlarms.isEmpty())
        assertFalse(phone.post(test = true))
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val repaired = checkNotNull(schedule.refresh())
        assertTrue(repaired.keys().asSequence().map { repaired.getJSONObject(it) }.all { it.getString("state") == "approximate" })
        assertTrue(phone.post(test = true))
        assertNull(notice("test").actions)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        schedule.refresh()
        assertEquals(first.at, alarms.scheduledAlarms.single().triggerAtMs)
    }

    @Test fun reschedulingDeletingOrChangingChannelsPreventsStaleActions() = runBlocking<Unit> {
        schedule.refresh()
        now = first.at
        schedule.refresh()
        val stale = key(notice(first.id), 0)
        db.syncDao().put(listOf(first.copy(at = start + 5 * minute), second.copy(phone = false, ntfy = true)))
        schedule.refresh(COMPLETE, stale)
        assertFalse(checkNotNull(repo.getTaskById(task)).isCompleted)
        assertTrue(manager.activeNotifications.isEmpty())
        assertEquals(start + 5 * minute, alarms.scheduledAlarms.single().triggerAtMs)
        repo.deleteTask(task)
        now = second.at
        schedule.refresh()
        assertTrue(alarms.scheduledAlarms.isEmpty())
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test fun lateBacklogProducesJustOneGenericNoticeAndDoesNotReplay() = runBlocking<Unit> {
        schedule.refresh()
        now += 60 * minute
        val receipt = checkNotNull(schedule.refresh())
        assertTrue(receipt.keys().asSequence().map { receipt.getJSONObject(it) }.all { it.getString("state") == "missed" })
        assertEquals(1, manager.activeNotifications.size)
        assertNull(notice("missed").actions)
        manager.cancelAll()
        schedule.refresh()
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test fun firstLoadOfPastEventsIsSilentAndTimeIsAlwaysBeijing() = runBlocking<Unit> {
        now += 60 * minute
        schedule.refresh()
        assertTrue(manager.activeNotifications.isEmpty())
        val zone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/London"))
            val at = checkNotNull(parseMinute("2027-01-02 09:00"))
            TimeZone.setDefault(TimeZone.getTimeZone("America/Chicago"))
            assertEquals("2027-01-02 09:00", beijingFormat().format(Date(at)))
            assertEquals(3_600_000L, at % 86_400_000L)
            assertNull(parseMinute("2027-02-29 09:00"))
        } finally {
            TimeZone.setDefault(zone)
        }
    }
}
