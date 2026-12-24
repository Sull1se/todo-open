package com.example.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.DialogInterface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.R
import com.example.data.Reminder
import com.example.data.Task
import com.example.data.TaskList
import com.example.widget.WidgetTaskEditDialog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "zh-rCN-w390dp-h800dp")
class ReminderEditorTest {
    @get:Rule val ui = createComposeRule()
    private val first = Reminder("a", 9, checkNotNull(parseMinute("2099-02-02 09:00")), true, false)
    private val second = first.copy(id = "b", at = first.at + 3600000L)
    private val draft = ReminderDraft().apply { load(listOf(first, second)) }

    @Test fun beijingMinuteRollsForwardAcrossMidnight() {
        val now = checkNotNull(parseMinute("2026-12-31 23:55"))
        assertEquals("2027-01-01 09:00", tomorrowMorning(now))
        val today = first.copy(at = now + 60000)
        val tomorrow = second.copy(at = now + 3600000)
        val rows = listOf(tomorrow, today, first.copy(at = now))
        assertEquals(ReminderPreview("2026-12-31 23:56", R.string.reminder_today, 1), upcomingByTask(rows, now)[9])
        assertEquals(ReminderPreview("2027-01-01 00:55", R.string.reminder_tomorrow, 0),
            upcomingByTask(rows, today.at)[9])
        assertEquals(R.string.reminder_today, upcomingByTask(rows, now + 300000)[9]?.dayLabel)
        assertTrue(upcomingByTask(rows, tomorrow.at).isEmpty())
    }

    @Test fun addingAnotherReminderSuggestsTheNextFreeTime() {
        val now = checkNotNull(parseMinute("2099-02-02 08:59")) + 25_000L
        assertEquals(first.at, suggestedReminder(now - 25_000L, emptyList()))
        assertEquals(parseMinute("2100-01-01 00:00"), suggestedReminder(checkNotNull(parseMinute("2099-12-31 23:59")), emptyList()))
        assertEquals(first.at, suggestedReminder(now, emptyList()))
        assertEquals(parseMinute("2099-02-02 09:01"), suggestedReminder(now, draft.values))
    }

    @Test fun changeDateAndTimeKeepsTheOtherReminder() {
        ui.setTodoContent { ReminderEditor(draft) }
        ui.onNodeWithText("2099-02-02 09:00 · Android").performClick()
        ui.onNodeWithText("2099-02-02").assertIsDisplayed().performClick()
        ui.runOnIdle {
            val picker = ShadowDialog.getLatestDialog() as DatePickerDialog
            picker.updateDate(2099, 1, 3)
            picker.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        }
        ui.onNodeWithText("2099-02-03").assertIsDisplayed()
        ui.onNodeWithText("09:00").performClick()
        ui.runOnIdle {
            val picker = ShadowDialog.getLatestDialog() as TimePickerDialog
            picker.updateTime(18, 30)
            picker.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        }
        ui.onNodeWithText("18:30").assertIsDisplayed()
        assertFalse(draft.edited)
        ui.onNodeWithText("保存").performClick()
        ui.waitForIdle()
        assertEquals(second, draft.values.first())
        assertEquals(first.id, draft.values.last().id)
        assertEquals(parseMinute("2099-02-03 18:30"), draft.values.last().at)
        assertTrue(draft.values.last().phone)
        assertFalse(draft.values.last().ntfy)
    }

    @Test fun shortcutsAndManualEntryOnlyCommitAfterSave() {
        ui.setTodoContent { ReminderEditor(draft) }
        ui.onNodeWithText("添加提醒 · 北京时间").performClick()
        ui.onNodeWithText("10 分钟后").assertIsDisplayed().performClick()
        ui.onNodeWithText("1 小时后").assertIsDisplayed().performClick()
        ui.onNodeWithText("明早 9 点").assertIsDisplayed().performClick()
        ui.onNodeWithText("09:00").assertIsDisplayed()
        ui.onNodeWithContentDescription("手动输入日期和时间").performClick()
        ui.onNodeWithText(tomorrowMorning(System.currentTimeMillis())).performTextReplacement("2099-02-02 09:00")
        ui.onNodeWithText("该时间已有提醒。").assertIsDisplayed()
        ui.onNodeWithText("保存").assertIsNotEnabled()
        ui.onNodeWithText("取消").performClick()
        ui.waitForIdle()
        assertFalse(draft.edited)
        assertEquals(listOf(first, second), draft.values)
    }

    @Test fun widgetConfirmsRemovalAndDoesNotDirtyTheTask() {
        var writes = 0
        var dismissed = false
        ui.setTodoContent {
            WidgetTaskEditDialog(
                task = Task(id = 9, listId = 1, title = "下班取件", content = "东门"),
                list = TaskList(id = 1, name = "日常"),
                reminders = draft,
                persist = { old, new ->
                    assertEquals(first, old)
                    assertEquals(null, new)
                    writes++
                    draft.load(listOf(second))
                },
                onDismiss = { dismissed = true },
                onSave = { _, _, _ -> error("Discard must not save") },
                onDelete = { error("Discard must not delete") }
            )
        }
        ui.onAllNodes(androidx.compose.ui.test.hasText("移除"))[0].performScrollTo().performClick()
        ui.onNodeWithText("移除这条提醒？").assertIsDisplayed()
        ui.onAllNodes(androidx.compose.ui.test.hasText("取消")).run { this[fetchSemanticsNodes().lastIndex].performClick() }
        ui.waitForIdle()
        assertEquals(0, writes)
        ui.onAllNodes(androidx.compose.ui.test.hasText("移除"))[0].performScrollTo().performClick()
        ui.onAllNodes(androidx.compose.ui.test.hasText("移除")).run { this[fetchSemanticsNodes().lastIndex].performClick() }
        ui.waitForIdle()
        assertEquals(1, writes)
        ui.onNodeWithText("保存").assertIsNotEnabled()
        ui.onNodeWithText("2099-02-02 10:00 · Android").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("取消").performClick()
        ui.waitForIdle()
        assertTrue(dismissed)
    }
}
