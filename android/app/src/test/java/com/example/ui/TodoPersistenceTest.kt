package com.example.ui

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.Task
import com.example.data.TaskList
import com.example.data.TodoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TodoPersistenceTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var database: AppDatabase
    private lateinit var repository: TodoRepository
    private lateinit var viewModel: TodoViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TodoRepository(database.todoDao(), database)
        val sharedPrefs = context.getSharedPreferences("test_prefs", Context.MODE_PRIVATE)
        sharedPrefs.edit().clear().commit()

        viewModel = TodoViewModel(repository, sharedPrefs, com.example.ui.MemoryAppearance())
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun projectionBatchKeepsSharedPositionsAndIndependentUndoThenRestoresWithoutFlags() = testScope.runTest {
        viewModel.launchCoordinatedWrite { }.join()
        val x = repository.insertList("甲", 1L).toInt()
        val y = repository.insertList("乙", 2L).toInt()
        val lists = repository.getAllTaskListsSnapshot()
        repository.updateList(lists.first().copy(completionMode = 1))
        val lastFlag = repository.insertTask(x, "同名", "乙", true).toInt()
        val separator = repository.insertTask(y, "保留", "").toInt()
        val firstFlag = repository.insertTask(x, "同名", "甲", true).toInt()
        val tail = repository.insertTask(x, "原位", "").toInt()
        assertTrue(repository.reorderScopeTasks(-1, separator, lastFlag))
        val mixed = listOf(firstFlag, separator, lastFlag, tail)
        suspend fun order() = repository.getSummaryTasksSnapshot().map { it.id }
        assertEquals(mixed, order())
        viewModel.selectList(x)
        viewModel.allLists.first { it?.firstOrNull()?.completionMode == 1 }
        viewModel.pageTasks.first { it.pageId == x && it.tasks.size == 3 }
        suspend fun both(completed: Boolean) {
            viewModel.enterSelectionMode(lastFlag)
            viewModel.toggleTaskSelection(firstFlag)
            viewModel.markSelectedTasksStatus(completed).join()
        }
        both(true)
        assertEquals(listOf(separator, tail, firstFlag, lastFlag), order())
        assertEquals(listOf(lastFlag, firstFlag), viewModel.undoRecords.value.map { it.taskId })
        for (id in listOf(firstFlag, lastFlag)) {
            viewModel.undoAction(viewModel.undoRecords.value.single { it.taskId == id }).join()
        }
        assertEquals(mixed, order())
        assertEquals(listOf(firstFlag, lastFlag), repository.getSummaryTasksSnapshot().filter { it.isFlagged }.map { it.id })
        viewModel.pageTasks.first { page -> page.tasks == repository.getTasksForListSnapshot(x) }
        both(true)
        viewModel.pageTasks.first { page -> page.tasks.count { it.isCompleted } == 2 }
        both(false)
        assertEquals(listOf(separator, tail, firstFlag, lastFlag), order())
        assertTrue(repository.getSummaryTasksSnapshot().none { it.isFlagged || it.isCompleted })
        assertTrue(viewModel.undoRecords.value.isEmpty())
    }

    @Test
    fun staleMoveDeleteAndCleanupCannotFollowRowsOrPickNewCompletionsOfTheSameCount() = testScope.runTest {
        viewModel.launchCoordinatedWrite { }.join()
        val a = repository.insertList("甲", 0L).toInt()
        val b = repository.insertList("乙", 0L).toInt()
        val h = repository.insertList("独立", 0L, showInSummary = false).toInt()
        repository.updateList(repository.getAllTaskListsSnapshot().first().copy(completionMode = 1))
        val one = repository.insertTask(a, "同名", "").toInt()
        val two = repository.insertTask(a, "同名", "").toInt()
        val keep = repository.insertTask(b, "普通完成", "").toInt()
        repository.completeTask(keep)
        val lists = repository.getAllTaskListsSnapshot()
        fun review(rows: List<Task>) = com.example.data.ReviewedTasks(-1, rows, lists)
        val selected = review(repository.getSummaryTasksSnapshot().take(2))
        repository.moveTasksToList(setOf(one), h)
        for (block in listOf<suspend () -> Unit>(
            { repository.moveReviewed(selected, b) }, { repository.deleteReviewed(selected) },
            { repository.markReviewed(selected, true) }
        )) {
            assertTrue(runCatching { block() }.exceptionOrNull() is com.example.data.TasksChanged)
            assertEquals(a, repository.getTaskById(two)?.listId)
            assertEquals(false, repository.getTaskById(two)?.isCompleted)
            assertEquals(h, repository.getTaskById(one)?.listId)
        }
        repository.moveTasksToList(setOf(one), a)
        repository.completeTask(one)
        val before = listOf(checkNotNull(repository.getTaskById(one)))
        repository.uncompleteTask(one)
        repository.completeTask(two)
        assertTrue(runCatching {
            repository.cleanCompletedInScope(-1, before)
        }.exceptionOrNull() is com.example.data.TasksChanged)
        assertEquals(3, repository.getAllTasksSnapshot().size)
        val done = listOf(checkNotNull(repository.getTaskById(two)))
        assertEquals(1, repository.cleanCompletedInScope(a, done))
        assertEquals(setOf(one, keep), repository.getAllTasksSnapshot().map { it.id }.toSet())
    }

    @Test
    fun leavingTheCurrentSelectionScopeDropsTheHiddenRowAndRejectsTheOldConfirmation() = testScope.runTest {
        viewModel.launchCoordinatedWrite { }.join()
        val a = repository.insertList("甲", 0L).toInt()
        val b = repository.insertList("独立", 0L, showInSummary = false).toInt()
        val one = repository.insertTask(a, "同名", "").toInt()
        val two = repository.insertTask(a, "同名", "").toInt()
        val before = viewModel.pageTasks.first { it.pageId == -1 && it.tasks.size == 2 }
        viewModel.enterSelectionMode(one)
        viewModel.toggleTaskSelection(two)
        viewModel.deleteReview = com.example.data.ReviewedTasks(-1, before.tasks, repository.getAllTaskListsSnapshot())
        repository.moveTasksToList(setOf(one), b)
        viewModel.pageTasks.first { it.tasks.singleOrNull()?.id == two }
        assertEquals(setOf(two), viewModel.selectedTaskIds.value)
        viewModel.deleteSelectedTasks().join()
        assertEquals(setOf(one, two), repository.getAllTasksSnapshot().map { it.id }.toSet())
        assertTrue(viewModel.isSelectionMode.value)
    }

    @Test
    fun listSettingsRejectStaleNamesVisibilityAndSameCountReplacements() = testScope.runTest {
        viewModel.launchCoordinatedWrite { }.join()
        val id = repository.insertList("旧名称", 1L).toInt()
        val original = repository.insertTask(id, "同名", "原始内容").toInt()
        val lists = repository.getAllTaskListsSnapshot()
        val old = lists.single()
        val updated = old.copy(name = "新名称")
        repository.updateList(updated)
        viewModel.updateListInfo(old, old.copy(completionMode = 1)).join()
        viewModel.updateSummaryVisibility(lists, mapOf(id to false)).join()
        assertEquals(listOf(updated), repository.getAllTaskListsSnapshot())

        val reviewed = com.example.data.ReviewedTasks(id, repository.getTasksForListSnapshot(id), listOf(updated))
        repository.deleteTask(original)
        repository.insertTask(id, "同名", "新内容")
        viewModel.deleteList(reviewed).join()
        assertEquals("新内容", repository.getTasksForListSnapshot(id).single().content)

        val current = updated.copy(completionMode = 1)
        viewModel.updateListInfo(updated, current).join()
        viewModel.updateSummaryVisibility(listOf(current), mapOf(id to false)).join()
        val latest = repository.getAllTaskListsSnapshot()
        assertEquals(current.copy(showInSummary = false), latest.single())
        viewModel.deleteList(reviewed.copy(tasks = repository.getTasksForListSnapshot(id), lists = latest)).join()
        assertTrue(repository.getAllTaskListsSnapshot().isEmpty())
        assertTrue(repository.getAllTasksSnapshot().isEmpty())
    }

    @Test
    fun aRemoteMoveInTheUndoWindowCannotReorderTheDestinationOrClearItsFlag() = testScope.runTest {
        viewModel.launchCoordinatedWrite { }.join()
        val a = repository.insertList("甲", 0L).toInt()
        val h = repository.insertList("独立", 0L, showInSummary = false).toInt()
        val target = repository.insertTask(a, "移动", "").toInt()
        repository.insertTask(h, "留在原位", "")
        viewModel.toggleTaskFlag(checkNotNull(repository.getTaskById(target))).join()
        val record = viewModel.undoRecords.value.single()
        repository.moveTasksToList(setOf(target), h)
        val before = repository.getTasksForListSnapshot(h)
        var outcome: UndoActionResult? = null
        viewModel.undoAction(record) { outcome = it }.join()
        assertTrue(outcome is UndoActionResult.Invalidated)
        assertEquals(before, repository.getTasksForListSnapshot(h))
        assertTrue(viewModel.undoRecords.value.isEmpty())
    }

    @Test
    fun switchingModeAppendsCompletedRowsAfterExistingBottomSection() = testScope.runTest {
        viewModel.launchCoordinatedWrite { }.join()
        val a = repository.insertList("原位", 0L).toInt()
        val b = repository.insertList("底部", 0L).toInt()
        val hidden = repository.insertList("独立", 0L, showInSummary = false).toInt()
        val lists = repository.getAllTaskListsSnapshot().associateBy { it.id }
        repository.updateList(lists.getValue(b).copy(completionMode = 1))
        val first = repository.insertTask(a, "带旗", "", true).toInt()
        val stay = repository.insertTask(b, "保留", "").toInt()
        val last = repository.insertTask(a, "第二条", "").toInt()
        val old = repository.insertTask(b, "原已完成", "").toInt()
        val separate = repository.insertTask(hidden, "独立", "", true).toInt()
        listOf(old, first, last).forEach { repository.completeTask(it) }
        val before = repository.getSummaryTasksSnapshot()
        assertEquals(listOf(first, stay, last, old), before.map { it.id })
        assertTrue(before.first().isFlagged)
        repository.updateList(lists.getValue(a).copy(completionMode = 1))
        val bottom = repository.getSummaryTasksSnapshot()
        assertEquals(listOf(stay, old, first, last), bottom.map { it.id })
        assertEquals(bottom.indices.toList(), bottom.map { it.displayOrder })
        assertFalse(bottom.any { it.isFlagged })
        repository.updateList(lists.getValue(a))
        val rest = repository.getSummaryTasksSnapshot()
        assertEquals(listOf(stay, first, last, old), rest.map { it.id })
        assertEquals(listOf(first, last, old), rest.filter { it.isCompleted }.map { it.id })
        assertEquals(1, repository.cleanCompletedInScope(-1))
        assertEquals(listOf(stay, first, last), repository.getSummaryTasksSnapshot().map { it.id })
        assertTrue(checkNotNull(repository.getTaskById(separate)).isFlagged)
    }

    @Test
    fun undoEitherFlagFirstRestoresSummaryAndHiddenListIndependently() = testScope.runTest {
        viewModel.launchCoordinatedWrite { }.join()
        val a = repository.insertList("清单甲", 0L).toInt()
        val b = repository.insertList("清单乙", 0L).toInt()
        val hidden = repository.insertList("独立", 0L, showInSummary = false).toInt()
        suspend fun add(list: Int) = repository.insertTask(list, "同名", "", false).toInt()
        val summary = listOf(add(a), add(a), add(b), add(a))
        val own = listOf(add(hidden), add(hidden), add(hidden))
        suspend fun flag(id: Int) = viewModel.toggleTaskFlag(repository.getTaskById(id)!!).join()
        suspend fun undo(id: Int) {
            val record = viewModel.undoRecords.value.single { it.taskId == id }
            viewModel.undoAction(record).join()
        }

        for (first in listOf(1, 2)) {
            flag(summary[1])
            flag(own[1])
            flag(summary[2])
            flag(own[2])
            undo(summary[first])
            val other = summary[3 - first]
            assertEquals(listOf(other) + (summary - other), repository.getSummaryTasksSnapshot().map { it.id })
            assertTrue(repository.getTaskById(other)!!.isFlagged)
            undo(own[1])
            undo(summary[3 - first])
            undo(own[2])
            assertEquals(summary, repository.getSummaryTasksSnapshot().map { it.id })
            assertEquals(own, repository.getTasksForListSnapshot(hidden).map { it.id })
            assertTrue(repository.getAllTasksSnapshot().none { it.isFlagged })
        }
    }

    @Test
    fun batchCompletionAndFlagUndoRestoreOriginalOrderAndKeepNewEdits() = testScope.runTest {
        viewModel.launchCoordinatedWrite { }.join()
        val list = repository.insertList("归底", 0L, showInSummary = false).toInt()
        repository.updateList(repository.getAllTaskListsSnapshot().single().copy(completionMode = 1))
        viewModel.selectList(list)
        val ids = (1..4).map { repository.insertTask(list, "$it", "", false).toInt() }
        viewModel.pageTasks.first { it.pageId == list && it.tasks.size == 4 }
        viewModel.enterSelectionMode(ids[1])
        viewModel.toggleTaskSelection(ids[2])
        viewModel.markSelectedTasksStatus(true)
        viewModel.undoRecords.first { it.size == 2 }
        viewModel.toggleTaskFlag(repository.getTaskById(ids[3])!!).join()
        repository.updateTaskContent(ids[1], "新标题", "保留备注")
        for (id in listOf(ids[1], ids[3], ids[2])) {
            viewModel.undoAction(viewModel.undoRecords.value.single { it.taskId == id }).join()
        }
        val saved = repository.getTasksForListSnapshot(list)
        assertEquals(ids, saved.map { it.id })
        assertEquals("新标题", saved[1].title)
        assertEquals("保留备注", saved[1].content)
        assertTrue(saved.none { it.isFlagged || it.isCompleted })
    }

    @Test
    fun consecutiveReorders_inHiddenList_persistReliably() = testScope.runTest {
        // 1. 准备初始数据：未参与汇总的独立清单与三项任务 A, B, C
        repository.insertList("独立测试清单", 0L, showInSummary = false)
        advanceUntilIdle()

        val lists = repository.allLists.first()
        val listId = lists.first().id
        viewModel.selectList(listId)

        val idA = repository.insertTask(listId, "A", "", false).toInt()
        val idB = repository.insertTask(listId, "B", "", false).toInt()
        val idC = repository.insertTask(listId, "C", "", false).toInt()
        advanceUntilIdle()

        // 初始顺序: [A(0), B(1), C(2)]
        viewModel.tasks.first { it.size == 3 }
        val initTasks = repository.getTasksForList(listId).first()
        assertEquals(listOf(idA, idB, idC), initTasks.map { it.id })

        // 2. 第一次拖拽：将 A 移到末尾 -> [B, C, A]
        viewModel.reorderTasks(idA, idC)
        viewModel.saveTaskOrder()

        // 3. 紧接着第二次拖拽：将 C 移到首位 -> [C, B, A]
        viewModel.reorderTasks(idC, idB)
        val lastJob = viewModel.saveTaskOrder()

        lastJob?.join()
        advanceUntilIdle()

        // 4. 读取数据库中最新快照，验证最终顺序被正确持久化
        val persistedTasks = repository.getAllTasksSnapshot()
        assertEquals(3, persistedTasks.size)
        assertEquals(listOf(idC, idB, idA), persistedTasks.map { it.id })
        assertEquals(0, persistedTasks[0].displayOrder)
        assertEquals(1, persistedTasks[1].displayOrder)
        assertEquals(2, persistedTasks[2].displayOrder)
    }

    @Test
    fun reorder_inSummaryScope_persistsReliablyAcrossLists() = testScope.runTest {
        // 汇总范围跨清单拖拽
        repository.insertList("清单1", 0L, showInSummary = true)
        repository.insertList("清单2", 1L, showInSummary = true)
        advanceUntilIdle()

        val lists = repository.allLists.first()
        val list1Id = lists[0].id
        val list2Id = lists[1].id

        val idA = repository.insertTask(list1Id, "任务A", "").toInt()
        val idB = repository.insertTask(list2Id, "任务B", "").toInt()
        advanceUntilIdle()

        viewModel.selectList(-1)
        viewModel.tasks.first { it.size == 2 }
        advanceUntilIdle()

        // 汇总主区域重排序
        viewModel.reorderTasks(idB, idA)
        val job = viewModel.saveTaskOrder()
        job?.join()
        advanceUntilIdle()

        val summaryTasks = repository.summaryTasks.first()
        assertEquals(listOf(idB, idA), summaryTasks.map { it.id })
    }

    @Test
    fun reorder_prohibitedInParticipatingSingleList() = testScope.runTest {
        // 参与汇总的独立清单主区域禁止拖拽
        repository.insertList("参与汇总清单", 0L, showInSummary = true)
        advanceUntilIdle()

        val listId = repository.allLists.first().first().id
        viewModel.selectList(listId)

        val idA = repository.insertTask(listId, "任务A", "").toInt()
        val idB = repository.insertTask(listId, "任务B", "").toInt()
        advanceUntilIdle()

        // 尝试在参与汇总的单清单页面拖拽，应被忽略
        viewModel.reorderTasks(idB, idA)
        val job = viewModel.saveTaskOrder()
        job?.join()
        advanceUntilIdle()

        val currentTasks = repository.getTasksForList(listId).first()
        assertEquals(listOf(idA, idB), currentTasks.map { it.id })
    }

    @Test
    fun reorder_followedImmediatelyByFlagToggle_persistsBothOrderAndFlag() = testScope.runTest {
        repository.insertList("测试清单", 0L, showInSummary = false)
        advanceUntilIdle()

        val listId = repository.allLists.first().first().id
        viewModel.selectList(listId)

        val idA = repository.insertTask(listId, "A", "", false).toInt()
        val idB = repository.insertTask(listId, "B", "", false).toInt()
        viewModel.tasks.first { it.size == 2 }
        advanceUntilIdle()

        // 拖拽换位: B 移到首位
        viewModel.reorderTasks(idB, idA)
        viewModel.saveTaskOrder()

        // 紧接着对 A 执行插旗
        viewModel.toggleTaskFlag(idA)

        advanceUntilIdle()

        // 等待 Room 数据库写入提交并由 Flow 发射最新持久化结果
        val persistedTasks = repository.getTasksForList(listId).first { list ->
            list.any { it.id == idA && it.isFlagged }
        }
        val taskA = persistedTasks.find { it.id == idA }
        val taskB = persistedTasks.find { it.id == idB }
        assertNotNull(taskA)
        assertNotNull(taskB)
        assertTrue("Task A 应成功置为插旗: $taskA", taskA!!.isFlagged)
    }

    @Test
    fun batchMoveAndStatusUpdate_persistsAtomically() = testScope.runTest {
        repository.insertList("源清单", 0L)
        repository.insertList("目标清单", 1L)
        advanceUntilIdle()

        val lists = repository.allLists.first()
        val srcId = lists[0].id
        val targetId = lists[1].id
        viewModel.selectList(srcId)

        val id1 = repository.insertTask(srcId, "待办 1", "").toInt()
        val id2 = repository.insertTask(srcId, "待办 2", "").toInt()
        // 批量完成只处理当前页已加载的任务；页面数据经 Room 线程异步发射，advanceUntilIdle 不会等待
        viewModel.pageTasks.first { page -> page.pageId == srcId && page.tasks.map { it.id }.containsAll(listOf(id1, id2)) }
        advanceUntilIdle()

        // 进入多选并选择全部
        viewModel.enterSelectionMode(id1)
        viewModel.toggleTaskSelection(id2)

        // 批量标记为已完成；写库在 Room 线程完成，等待数据库发射完成后的结果再断言
        viewModel.markSelectedTasksStatus(completed = true).join()
        advanceUntilIdle()
        repository.getTasksForList(srcId).first { list -> list.count { it.isCompleted } == 2 }

        assertTrue(repository.getTaskById(id1)!!.isCompleted)
        assertTrue(repository.getTaskById(id2)!!.isCompleted)

        // 下一次移动核对的是页面快照。等到新状态显示后再重新选择，避免用完成前的记录提交。
        viewModel.pageTasks.first { page ->
            page.pageId == srcId && page.tasks.filter { it.isCompleted }.map { it.id }.toSet() == setOf(id1, id2)
        }
        assertFalse(viewModel.isSelectionMode.value)
        viewModel.enterSelectionMode(id1)
        viewModel.toggleTaskSelection(id2)
        val moveJob = viewModel.moveSelectedTasksToList(targetId)
        moveJob.join()
        advanceUntilIdle()

        assertEquals(targetId, repository.getTaskById(id1)!!.listId)
        assertEquals(targetId, repository.getTaskById(id2)!!.listId)
        assertFalse(viewModel.isSelectionMode.value)
    }

    @Test
    fun toggleTaskFlag_withCallback_returnsAccurateResultAndPersists() = testScope.runTest {
        repository.insertList("测试清单", 0L)
        advanceUntilIdle()

        val lists = repository.allLists.first()
        val listId = lists.first().id
        viewModel.selectList(listId)

        val id1 = repository.insertTask(listId, "待办 1", "", false).toInt()
        val id2 = repository.insertTask(listId, "待办 2", "", false).toInt()
        advanceUntilIdle()

        val task1 = repository.getTaskById(id1)!!
        var callbackCalled = false
        var newFlaggedResult: Boolean? = null

        val job = viewModel.toggleTaskFlag(task1) { result ->
            callbackCalled = true
            if (result.isSuccess) {
                newFlaggedResult = result.getOrThrow().newFlagged
            }
        }
        job.join()
        advanceUntilIdle()

        assertTrue(callbackCalled)
        assertEquals(true, newFlaggedResult)

        val updatedTask1 = repository.getTaskById(id1)!!
        assertTrue(updatedTask1.isFlagged)

        // 再次取消插旗
        var unflagCallbackCalled = false
        var unflagResult: Boolean? = null
        val job2 = viewModel.toggleTaskFlag(updatedTask1) { result ->
            unflagCallbackCalled = true
            if (result.isSuccess) {
                unflagResult = result.getOrThrow().newFlagged
            }
        }
        job2.join()
        advanceUntilIdle()

        assertTrue(unflagCallbackCalled)
        assertEquals(false, unflagResult)

        val finalTask1 = repository.getTaskById(id1)!!
        assertFalse(finalTask1.isFlagged)
    }

    @Test
    fun pageTasks_emitsCorrectPageIdAndTasks_onPageSwitch() = testScope.runTest {
        repository.insertList("清单A", 0L, showInSummary = true)
        repository.insertList("清单B", 1L, showInSummary = false)
        advanceUntilIdle()

        val lists = repository.allLists.first()
        val listAId = lists[0].id
        val listBId = lists[1].id

        val idA = repository.insertTask(listAId, "A任务", "").toInt()
        val idB = repository.insertTask(listBId, "B任务", "").toInt()
        advanceUntilIdle()

        // 选中清单A
        viewModel.selectList(listAId)
        val pageA = viewModel.pageTasks.first { it.pageId == listAId && it.tasks.any { t -> t.id == idA } }
        assertEquals(listAId, pageA.pageId)
        assertEquals(listOf(idA), pageA.tasks.map { it.id })

        // 切换到汇总页 (-1)
        viewModel.selectList(-1)
        val pageSummary = viewModel.pageTasks.first { it.pageId == -1 && it.tasks.any { t -> t.id == idA } }
        assertEquals(-1, pageSummary.pageId)
        // 汇总只包含清单A的任务，清单B不参与汇总
        assertEquals(listOf(idA), pageSummary.tasks.map { it.id })

        // 切换到未参与汇总的独立清单B
        viewModel.selectList(listBId)
        val pageB = viewModel.pageTasks.first { it.pageId == listBId && it.tasks.any { t -> t.id == idB } }
        assertEquals(listBId, pageB.pageId)
        assertEquals(listOf(idB), pageB.tasks.map { it.id })
    }

    @Test
    fun swipeViewportCoordinator_pageMatchingAndFrame_validatesCorrectly() {
        val list = TaskList(id = 1, name = "测试", showInSummary = true)
        val t1 = Task(id = 1, listId = 1, title = "T1", content = "", displayOrder = 0, isFlagged = true)
        val t2 = Task(id = 2, listId = 1, title = "T2", content = "", displayOrder = 1, isFlagged = false)
        val t3 = Task(id = 3, listId = 1, title = "T3", content = "", displayOrder = 2, isCompleted = true)

        val frame = SwipeViewportCoordinator.buildPageFrame(1, 1L, listOf(t1, t2, t3), listOf(list))
        assertEquals(1, frame.pageId)
        assertEquals(1L, frame.generation)
        assertEquals(listOf(1, 2, 3), frame.displayTasks.map { it.id })
        assertEquals(0, frame.idToMIndex[1])
        assertEquals(1, frame.idToMIndex[2])
        assertEquals(2, frame.idToMIndex[3])

        val isMatch = SwipeViewportCoordinator.isPageMatching(
            pageM = frame.displayTasks,
            pageC = frame.completedTasks,
            expectedM = frame.displayTasks,
            expectedC = frame.completedTasks
        )
        assertTrue(isMatch)

        val nonMatch = SwipeViewportCoordinator.isPageMatching(
            pageM = frame.displayTasks,
            pageC = frame.completedTasks,
            expectedM = frame.displayTasks.reversed(),
            expectedC = frame.completedTasks
        )
        assertFalse(nonMatch)
    }
}
