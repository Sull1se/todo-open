package com.example.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.data.AppDatabase
import com.example.data.Task
import com.example.data.TaskList
import com.example.data.TodoRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * UI 与 UX 规范落地的行为验证：已完成区倒序（APP-037）、系统返回退出多选（UX-14）、
 * 完成控件复选框语义与自定义无障碍操作（UX-16/17）、英文资源（UX-22）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiUxSpecTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var database: AppDatabase
    private lateinit var repository: TodoRepository
    private lateinit var viewModel: TodoViewModel
    private var bottomListId = 0

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TodoRepository(database.todoDao(), database)
        val prefs = context.getSharedPreferences("test_ui_ux_spec_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        bottomListId = database.todoDao().insertTaskList(
            TaskList(id = 0, name = "归底清单", themeColor = 0xFF1E88E5L, displayOrder = 0, completionMode = 1)
        ).toInt()
        database.todoDao().insertTask(Task(id = 0, listId = bottomListId, title = "进行中", content = "", displayOrder = 0))
        // 已完成区存储顺序：最早完成在前
        listOf("最早完成", "其次完成", "最近完成").forEachIndexed { index, title ->
            database.todoDao().insertTask(
                Task(id = 0, listId = bottomListId, title = title, content = "", isCompleted = true, displayOrder = index + 1)
            )
        }
        viewModel = TodoViewModel(repository, prefs, com.example.ui.MemoryAppearance())
        viewModel.selectList(bottomListId)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun showHome(fontScale: Float = 1f) {
        composeTestRule.setTodoContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                HomeScreen(viewModel = viewModel, onTaskClick = {})
            }
        }
        composeTestRule.waitUntil(5000) {
            runCatching { composeTestRule.onNodeWithText("进行中").fetchSemanticsNode() }.isSuccess
        }
    }

    private fun topOf(text: String): Float =
        composeTestRule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

    @Test
    @Config(qualifiers = "+h1000dp") // 加高窗口，让已完成区全部项同时进入可见区域
    fun completedSection_showsMostRecentlyCompletedFirst() {
        showHome()
        composeTestRule.onNodeWithText("已完成（3）").performClick()
        composeTestRule.waitForIdle()

        val newest = topOf("最近完成")
        val middle = topOf("其次完成")
        val oldest = topOf("最早完成")
        assertTrue("最近完成应在最上方", newest < middle)
        assertTrue("最早完成应在最下方", middle < oldest)
        // 倒序只影响显示，存储顺序不变
        val stored = runBlocking { repository.getTasksForListSnapshot(bottomListId) }
            .filter { it.isCompleted }
            .map { it.title }
        assertEquals(listOf("最早完成", "其次完成", "最近完成"), stored)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "zh-rCN-w361dp-h265dp")
    fun shortWindow_createAndSelectAreSeparateAndFirstTitleRemainsVisible() {
        showHome()
        val create = composeTestRule.onNodeWithContentDescription("新建待办").fetchSemanticsNode().boundsInRoot
        val select = composeTestRule.onNodeWithContentDescription("选择待办").fetchSemanticsNode().boundsInRoot
        assertFalse("新建 $create 遮挡多选 $select", create.overlaps(select))
        assertTrue("新建应进入工具行", create.bottom <= topOf("进行中"))
        composeTestRule.onNodeWithContentDescription("选择待办").performClick()
        composeTestRule.onNodeWithText("全选").performClick()
        composeTestRule.onNodeWithText("进行中").assertIsDisplayed()
        assertFullText("已选择 4 项")
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "zh-rCN-w361dp-h397dp")
    fun halfHeightKeepsUndoBelowActions() {
        showHome()
        val actions = composeTestRule.onNodeWithContentDescription("选择待办").fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithContentDescription("完成").performClick()
        composeTestRule.waitForText("撤销")
        assertTrue(actions.bottom <= topOf("撤销"))
        composeTestRule.onNodeWithText("撤销").performClick()
        composeTestRule.waitForText("进行中")
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "en-w800dp-h361dp-land")
    fun landscapeSelectionAtDoubleFontSize() {
        showHome(2f)
        composeTestRule.onNodeWithContentDescription("Select tasks").performClick()
        composeTestRule.onNodeWithText("Select all").performClick()
        assertFullText("4 selected")
        assertFullText("Complete")
        assertFullText("Uncomplete")
        composeTestRule.onNodeWithText("进行中").assertIsDisplayed()
    }

    private fun assertFullText(text: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText(text, useUnmergedTree = true)
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        assertEquals(text.length, layout.getLineEnd(layout.lineCount - 1))
        assertFalse("$text 被截断", layout.hasVisualOverflow || layout.isLineEllipsized(layout.lineCount - 1))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "zh-rCN-w361dp-h800dp")
    fun largeChineseSelectionActionsAreDistinct() {
        showHome(2f)
        composeTestRule.onNodeWithContentDescription("选择待办").performClick()
        assertFullText("标记完成")
        assertFullText("标记未完成")
        assertFullText("已选择 0 项")
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(qualifiers = "en-w361dp-h800dp")
    fun largeEnglishSelectionCountFits() {
        showHome(2f)
        composeTestRule.onNodeWithContentDescription("Select tasks").performClick()
        assertFullText("0 selected")
        composeTestRule.onNodeWithText("Select all").performClick()
        assertFullText("4 selected")
    }

    @Test
    fun backDuringDragRestoresOrderAndLateReleaseCannotPersist() {
        viewModel.selectList(-1)
        val other = runBlocking { repository.insertTask(bottomListId, "第二项", "", false).toInt() }
        showHome()
        composeTestRule.waitForText("第二项")
        val before = viewModel.pageTasks.value.tasks
        val first = before.first { it.title == "进行中" }.id
        val token = composeTestRule.runOnIdle {
            val token = requireNotNull(viewModel.startDragSession(first))
            requireNotNull(viewModel.reorderTasks(first, other))
            token
        }
        composeTestRule.runOnIdle {
            assertFalse(viewModel.pageTasks.value.tasks == before)
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.runOnIdle {
            assertFalse(composeTestRule.activity.isFinishing)
            assertEquals(null, viewModel.activeDragSession)
            assertEquals(null, viewModel.saveTaskOrder(token))
            assertEquals(before, viewModel.pageTasks.value.tasks)
        }
        assertEquals(before, runBlocking { repository.summaryTasks.first() })
    }

    @Test
    fun windowGuttersChangeOnlyAtDesignBreakpoints() {
        mapOf(320 to 16, 599 to 16, 600 to 24, 839 to 24, 840 to 32, 1199 to 32, 1200 to 48, 1600 to 48)
            .forEach { (width, gutter) -> assertEquals(gutter.dp, pageHorizontalPadding(width.dp)) }
        assertEquals(840.dp, ContentMaxWidth)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun slowLoadingAnnouncesOnceAndResetsOnPageChangeAndCompletion() {
        val page = mutableStateOf(1)
        val loaded = mutableStateOf(false)
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setTodoContent {
            Box(androidx.compose.ui.Modifier.fillMaxSize()) { SlowPageIndicator(page.value, loaded.value) }
        }
        val status = composeTestRule.onNodeWithText("正在加载待办…")
        composeTestRule.mainClock.advanceTimeBy(1_900)
        status.assertDoesNotExist()
        composeTestRule.runOnIdle { page.value = 2 }
        composeTestRule.mainClock.advanceTimeBy(300)
        status.assertDoesNotExist()
        composeTestRule.mainClock.advanceTimeBy(2_100)
        composeTestRule.mainClock.autoAdvance = true
        status.assertExists()
        status.assertIsDisplayed()
        assertEquals(androidx.compose.ui.semantics.LiveRegionMode.Polite,
            status.fetchSemanticsNode().config[SemanticsProperties.LiveRegion])
        composeTestRule.runOnIdle { loaded.value = true }
        composeTestRule.mainClock.advanceTimeBy(64)
        status.assertDoesNotExist()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun noListsOffersCreationAndDoesNotClaimAnEmptyTaskList() {
        runBlocking { repository.deleteList(bottomListId) }
        viewModel.selectList(-1)
        composeTestRule.setTodoContent { HomeScreen(viewModel = viewModel, onTaskClick = {}) }
        composeTestRule.waitForText("还没有清单")
        composeTestRule.onNodeWithText("新建待办前需要先创建一个清单。").assertIsDisplayed()
        composeTestRule.onNodeWithText("暂无待办").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "+w600dp")
    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    fun keyboardReordersOnlyRealListsAndKeepsCurrentSelection() {
        runBlocking {
            database.todoDao().insertTaskList(TaskList(id = 0, name = "另一清单", themeColor = 0xFF1E88E5L, displayOrder = 1))
        }
        showHome()
        composeTestRule.waitForText("另一清单")
        val current = composeTestRule.onNodeWithText("归底清单")
        current.performSemanticsAction(SemanticsActions.RequestFocus)
        current.assertIsFocused()
        current.performKeyInput {
            keyDown(Key.CtrlLeft)
            pressKey(Key.DirectionLeft) // 边界，不允许跨过汇总
            pressKey(Key.DirectionRight)
            keyUp(Key.CtrlLeft)
        }
        composeTestRule.waitUntil(5000) {
            runBlocking { repository.allLists.first().lastOrNull()?.id == bottomListId }
        }
        current.assertIsDisplayed()
        assertEquals(bottomListId, viewModel.selectedListId.value)
        composeTestRule.onNodeWithText("进行中").assertIsDisplayed()
    }

    @Test
    fun backDuringTabDragLeavesListOrderIntact() {
        runBlocking {
            database.todoDao().insertTaskList(TaskList(id = 0, name = "另一清单", themeColor = 0xFF1E88E5L, displayOrder = 1))
        }
        showHome()
        composeTestRule.waitUntil(5000) { viewModel.allLists.value?.size == 2 }
        val before = requireNotNull(viewModel.allLists.value)
        val token = composeTestRule.runOnIdle {
            val token = requireNotNull(viewModel.startListDrag())
            viewModel.reorderLists(0, 1)
            token
        }
        composeTestRule.runOnIdle {
            assertEquals(before.reversed(), viewModel.allLists.value)
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.runOnIdle {
            assertFalse(composeTestRule.activity.isFinishing)
            assertFalse(viewModel.isDraggingList)
            assertEquals(null, viewModel.saveListOrder(token))
            assertEquals(before, viewModel.allLists.value)
        }
        assertEquals(before, runBlocking { repository.allLists.first() })
    }

    @Test
    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    fun escapeDismissesOnlyTopConfirmationThenExitsSelectionWithoutDeleting() {
        showHome()
        composeTestRule.onNodeWithContentDescription("选择待办").performClick()
        composeTestRule.onNodeWithText("全选").performClick()
        composeTestRule.onNodeWithText("删除").performScrollTo().performClick()
        composeTestRule.onNodeWithText("取消").assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        composeTestRule.onNodeWithText("删除所选待办？").assertDoesNotExist()
        composeTestRule.onNodeWithText("删除").assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        composeTestRule.runOnIdle { assertFalse(viewModel.isSelectionMode.value) }
        assertEquals(4, runBlocking { repository.getTasksForListSnapshot(bottomListId).size })
    }

    @Test
    fun listConfirmationCountsCompletedAndActiveTasks() {
        showHome()
        composeTestRule.onNodeWithContentDescription("清单设置").performClick()
        composeTestRule.onNodeWithText("删除清单").performScrollTo().performClick()
        composeTestRule.onNodeWithText("清单“归底清单”及其中的 4 项待办将被永久删除，此操作无法撤销。")
            .assertExists()
    }

    @Test
    fun listDeletionCannotIncludeANewTaskAfterOpeningConfirmation() {
        showHome()
        composeTestRule.onNodeWithContentDescription("清单设置").performClick()
        composeTestRule.onNodeWithText("删除清单").performScrollTo().performClick()
        runBlocking { repository.insertTask(bottomListId, "另一端新增", "") }
        composeTestRule.onNodeWithText("删除").performClick()
        composeTestRule.waitForText("待办或清单已变化，请重新核对")
        val titles = runBlocking { repository.getTasksForListSnapshot(bottomListId).map { it.title } }
        assertEquals(5, titles.size)
        assertTrue("另一端新增" in titles)
    }

    @Test
    fun systemBack_exitsSelectionModeFirst() {
        showHome()
        val taskId = runBlocking { repository.allTasks.first().first { it.title == "进行中" }.id }
        composeTestRule.runOnUiThread { viewModel.enterSelectionMode(taskId) }
        composeTestRule.waitForIdle()
        assertTrue(viewModel.isSelectionMode.value)

        composeTestRule.runOnUiThread { composeTestRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()

        assertFalse(viewModel.isSelectionMode.value)
        assertFalse("返回只退出多选，不结束页面", composeTestRule.activity.isFinishing)
    }

    @Test
    fun taskCard_exposesCheckboxRoleAndCustomActions() {
        showHome()
        val checkbox = composeTestRule.onNode(
            hasContentDescription("完成") and
                SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState)
        )
        checkbox.assertIsOff()

        val card = composeTestRule.onNodeWithText("进行中", useUnmergedTree = false).fetchSemanticsNode()
        val labels = generateSequence(card) { it.parent }
            .mapNotNull { node -> node.config.getOrNull(SemanticsActions.CustomActions) }
            .flatten()
            .map { it.label }
            .toList()
        assertTrue("应提供插旗替代操作：$labels", "插旗" in labels)
    }

    @Test
    @Config(qualifiers = "en")
    fun englishResourcesAreProvided() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("New task", context.getString(R.string.new_task))
        assertEquals("Summary", context.getString(R.string.summary))
        assertEquals("Completed (2)", context.getString(R.string.completed_header, 2))
    }

    @Test
    fun chineseResourcesUseGlossaryTerms() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("新建待办", context.getString(R.string.new_task))
        assertEquals("已完成（2）", context.getString(R.string.completed_header, 2))
    }
}
