package com.example.ui

import android.content.Context
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.TodoApp
import com.example.data.AppDatabase
import com.example.data.Reminder
import com.example.data.TodoRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "zh-rCN-w390dp-h800dp")
@OptIn(ExperimentalTestApi::class)
class DailyEditorTest {
    @get:Rule val ui = createComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: AppDatabase
    private lateinit var repo: TodoRepository
    private val appearance = MemoryAppearance(Appearance(ThemeMode.LIGHT))
    private var work = 0
    private val notes = "先核对数字，写好摘要。\n\n下班路上买一盒牛奶。"

    @Before fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repo = TodoRepository(db.todoDao(), db)
        repo.initializeSummaryOrderIfNeeded(emptySet())
        work = repo.insertList("工作", 0xff1e88e5L).toInt()
        repo.insertList("随记", 0xff43a047L, contentMode = 1)
        Unit
    }

    @After fun close() = db.close()

    private fun start() {
        val prefs = context.getSharedPreferences("daily-editor", Context.MODE_PRIVATE)
        prefs.edit().putInt("last_list_id", work).commit()
        val factory = TodoViewModelFactory(repo, prefs, appearance)
        ui.setContent { TodoApp(factory) }
        ui.waitForText("工作")
    }

    @Test fun cleanDetailTracksRoomAndUndoingInputCatchesUpWithoutWriting() {
        val id = runBlocking { repo.insertTask(work, "初始标题", "初始备注").toInt() }
        start()
        ui.waitForText("初始标题")
        ui.onNodeWithText("初始标题").performClick()
        ui.waitForDetailEditable()
        ui.onNodeWithText("保存").assertIsNotEnabled()
        runBlocking { repo.updateTaskContent(id, "已同步", "远端正文") }
        ui.waitForText("已同步")
        ui.onNodeWithText("远端正文").assertIsDisplayed()
        ui.onNodeWithText("保存").assertIsNotEnabled()
        ui.onNodeWithText("已同步").performTextReplacement("本地输入")
        ui.onNodeWithText("保存").assertIsEnabled()
        runBlocking { repo.updateTaskContent(id, "后续标题", "其他内容") }
        ui.waitForIdle()
        ui.onNodeWithText("本地输入").assertIsDisplayed().performTextReplacement("已同步")
        ui.waitForText("后续标题")
        ui.onNodeWithText("其他内容").assertIsDisplayed()
        ui.onNodeWithText("保存").assertIsNotEnabled()
        runBlocking { repo.deleteTask(id) }
        ui.waitForText("工作")
        ui.onNodeWithText("保存").assertDoesNotExist()
    }

    @Test fun saveAndCancelReturnToTheSamePartOfTheList() {
        val ids = runBlocking { List(16) { repo.insertTask(work, "工作项 ${it + 1}", notes, false).toInt() } }
        start()
        ui.waitForText("工作项 1")
        ui.onNode(hasScrollToIndexAction() and hasAnyDescendant(hasText("工作项 1"))).performScrollToIndex(10)
        ui.onNodeWithText("工作项 12").assertIsDisplayed().performClick()
        ui.waitForDetailEditable()
        ui.onNodeWithText("工作项 12").performTextReplacement("整理周报")
        ui.onNodeWithText("保存").assertIsDisplayed().performClick()
        ui.waitForTask(repo, ids[11]) { it.title == "整理周报" }
        ui.waitForText("整理周报")
        assertEquals("整理周报", runBlocking { repo.getTasksForListSnapshot(work)[11].title })
        ui.onNodeWithText("整理周报").assertIsDisplayed().performClick()
        ui.waitForDetailEditable()
        ui.onNodeWithContentDescription("取消").performClick()
        ui.onNodeWithText("整理周报").assertIsDisplayed()
        ui.onNodeWithText("随记").performClick()
        ui.onNodeWithText("工作").performClick()
        ui.waitForText("工作项 1")
        ui.onNodeWithText("工作项 1").assertIsDisplayed()
    }

    @Test fun escapeClosesOneLayerAndRestoresTheEditedRow() {
        val id = runBlocking { repo.insertTask(work, "整理周报", notes, false).toInt() }
        start()
        ui.waitForText("整理周报")
        val row = ui.onNodeWithText("整理周报")
        row.performSemanticsAction(SemanticsActions.RequestFocus)
        row.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        ui.waitForDetailEditable()
        val content = ui.onNodeWithText("详细信息")
        content.performTextReplacement("下班前发出")
        for (mode in listOf(ThemeMode.DARK, ThemeMode.OLED, ThemeMode.LIGHT)) {
            runBlocking { appearance.save(mode) }
            ui.onNodeWithText("下班前发出").assertIsDisplayed()
        }
        content.performSemanticsAction(SemanticsActions.RequestFocus)
        content.assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        ui.onNodeWithText("继续编辑").assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        ui.onNodeWithText("下班前发出").assertIsDisplayed()
        content.assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        ui.onNodeWithText("放弃").performClick()
        ui.waitForText("先核对数字，写好摘要。\n下班路上买一盒牛奶。")
        row.assertIsFocused().performKeyInput { pressKey(Key.DirectionLeft) }
        ui.onNodeWithContentDescription("完成").assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        ui.waitForTask(repo, id) { it.isCompleted }
        // The Room write and the list's Flow collection finish on different turns.
        ui.waitUntil(ASYNC_WAIT_TIMEOUT_MS) {
            ui.onAllNodes(hasContentDescription("完成") and isOn()).fetchSemanticsNodes().size == 1
        }
        ui.onNodeWithContentDescription("完成").assertIsOn()
        assertEquals(notes, runBlocking { repo.getTaskById(id)!!.content })
    }

    @Test fun nextReminderTracksEditsAndCompletionWithoutReopeningTheList() {
        val first = checkNotNull(parseMinute("2099-02-02 09:00"))
        val times = listOf(60000L, first, first + 3600000L)
        val id = runBlocking {
            repo.insertTask(work, "交材料", notes, true, times.map { Reminder("r$it", 0, it, true, false) }).toInt()
        }
        start()
        ui.waitForText("交材料")
        ui.waitForText("2099-02-02 09:00 +1")
        ui.onNodeWithText("2099-02-02 09:00 +1").assertIsDisplayed()
        runBlocking { db.syncDao().deleteReminder("r$first") }
        ui.waitForText("2099-02-02 10:00")
        ui.onNodeWithContentDescription("完成").performClick()
        ui.waitForTask(repo, id) { it.isCompleted }
        ui.waitUntil(ASYNC_WAIT_TIMEOUT_MS) { ui.onAllNodes(hasText("2099-02-02 10:00")).fetchSemanticsNodes().isEmpty() }
        ui.onNodeWithText("2099-02-02 10:00").assertDoesNotExist()
        ui.onNodeWithContentDescription("完成").performClick()
        ui.onNodeWithText("重新启用未来提醒").assertIsDisplayed()
        ui.onNodeWithText("取消").performClick()
        ui.onNodeWithContentDescription("完成").assertIsOn().performClick()
        ui.onNodeWithText("重新启用未来提醒").performClick()
        ui.onNodeWithText("确认").performClick()
        ui.waitForTask(repo, id) { !it.isCompleted }
        ui.waitForText("2099-02-02 10:00")
        assertEquals(times.filterNot { it == first }, runBlocking { repo.reminders(id).map { it.at } })
    }

    @Test fun bulkReopeningOnlyRemovesFutureRemindersOnCompletedRows() {
        val next = checkNotNull(parseMinute("2099-02-02 09:00"))
        val times = listOf(60000L, next)
        fun alarms(key: String) = times.map { Reminder("$key-$it", 0, it, true, false) }
        val (finished, active) = runBlocking {
            val id = repo.insertTask(work, "已寄出", "", reminders = alarms("a")).toInt()
            repo.completeTask(id)
            id to repo.insertTask(work, "还没寄", "", reminders = alarms("b")).toInt()
        }
        start()
        ui.waitForText("2099-02-02 09:00")
        ui.onNodeWithContentDescription("选择待办").performClick()
        ui.onNodeWithText("全选").performClick()
        ui.onNodeWithText("标记未完成").performClick()
        ui.onNodeWithText("还有 1 个未来提醒", substring = true).assertIsDisplayed()
        ui.onNodeWithText("确认").performClick()
        ui.waitForTask(repo, finished) { !it.isCompleted }
        assertEquals(listOf(60000L), runBlocking { repo.reminders(finished).map { it.at } })
        assertEquals(times, runBlocking { repo.reminders(active).map { it.at } })
    }
}
