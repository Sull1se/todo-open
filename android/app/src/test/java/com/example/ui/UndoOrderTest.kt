package com.example.ui

import com.example.data.Task
import com.example.data.TaskList
import com.example.data.TaskOrderEngine
import com.example.data.UndoNeighbors
import com.example.data.UndoOrigin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UndoOrderTest {
    private val lists = listOf(
        TaskList(1, "A", displayOrder = 0, completionMode = 1),
        TaskList(2, "B", displayOrder = 1, completionMode = 1)
    )

    // The expected order is the initial list with only the still-active moves applied.
    @Test
    fun anyUndoOrderMatchesRemainingFlagsUnflagsAndCompletions() = runBlocking {
        val ids = listOf(1, 2, 3)
        val orders = ids.flatMap { a -> (ids - a).map { b -> listOf(a, b, 6 - a - b) } }
        val actions = UndoActionType.entries
        for (a in actions) for (b in actions) for (c in actions) {
            val moves = listOf(a, b, c)
            val initial = ids.mapIndexed { index, id ->
                Task(id, id % 2 + 1, "同名", "", displayOrder = index,
                    isFlagged = moves[index] != UndoActionType.FLAG)
            }
            fun replay(active: List<Int>): List<Task> {
                val tasks = initial.toMutableList()
                for (id in active) {
                    val task = tasks.single { it.id == id }
                    tasks.remove(task)
                    when (moves[id - 1]) {
                        UndoActionType.FLAG -> tasks.add(0, task.copy(isFlagged = true))
                        UndoActionType.UNFLAG -> tasks.add(tasks.indexOfFirst { it.isCompleted }
                            .let { if (it < 0) tasks.size else it }, task.copy(isFlagged = false))
                        UndoActionType.COMPLETE -> tasks.add(task.copy(isCompleted = true, isFlagged = false))
                    }
                }
                return tasks.mapIndexed { index, task -> task.copy(displayOrder = index) }
            }
            for (forward in orders) for (reverse in orders) {
                val controller = UndoController()
                var tasks = initial
                for (id in forward) {
                    val task = tasks.single { it.id == id }
                    val action = moves[id - 1]
                    val origin = if (action == UndoActionType.COMPLETE) {
                        val result = TaskOrderEngine.completeTask(tasks, lists, id)
                        tasks = result.updatedTasks
                        checkNotNull(result.origin)
                    } else {
                        val result = TaskOrderEngine.toggleFlag(tasks, lists, id)
                        tasks = result.updatedTasks
                        result.origin
                    }
                    controller.pushRecord(
                        UndoRecord(id.toLong(), id, task.title, task.listId, task.displayOrder, task.isFlagged, false, action),
                        origin
                    )
                }
                val active = forward.toMutableList()
                for (id in reverse) {
                    assertTrue(controller.applyUndo(id.toLong()) { record, neighbors ->
                        tasks = if (record.actionType == UndoActionType.COMPLETE) {
                            TaskOrderEngine.undoComplete(tasks, lists, id, record.originalMIndex, record.originalFlagged, neighbors)
                        } else {
                            TaskOrderEngine.undoFlag(tasks, lists, id, record.originalMIndex, record.originalFlagged, neighbors)
                        }
                    })
                    active.remove(id)
                    assertEquals("$moves / $forward / $reverse / remaining $active", replay(active), tasks)
                }
                assertTrue(controller.undoRecords.value.isEmpty())
            }
        }
    }

    private fun flag(event: Long, id: Int, index: Int) =
        UndoRecord(event, id, "task", 1, index, false, false, UndoActionType.FLAG)

    @Test
    fun newlyAddedRowsSurviveAndRemovedRowsCannotAnchorTheNextUndo() = runBlocking {
        val controller = UndoController()
        controller.pushRecord(flag(1, 3, 2), UndoOrigin(-1, listOf(1, 2, 3, 4)))
        // Delete 2 and add 5 between moves. Both pending positions should stay adjacent.
        controller.pushRecord(flag(2, 4, 2), UndoOrigin(-1, listOf(3, 1, 4, 5)))
        assertTrue(controller.applyUndo(1) { _, near -> assertEquals(UndoNeighbors(1, 5), near) })
        assertTrue(controller.applyUndo(2) { _, near -> assertEquals(UndoNeighbors(3, 5), near) })
    }

    @Test
    fun expiredAndFailedUndosCannotBeConsumedTwiceOrMoveAnotherFlag() = runBlocking {
        val controller = UndoController()
        controller.pushRecord(flag(1, 2, 1), UndoOrigin(-1, listOf(1, 2, 3, 4)))
        controller.pushRecord(flag(2, 3, 2), UndoOrigin(-1, listOf(2, 1, 3, 4)))
        controller.pushRecord(flag(3, 4, 3), UndoOrigin(-1, listOf(3, 2, 1, 4)))
        controller.removeRecord(1)
        val failure = runCatching { controller.applyUndo(2) { _, _ -> error("write failed") } }
        assertEquals("write failed", failure.exceptionOrNull()?.message)
        for (event in 1L..2L) {
            assertFalse(controller.applyUndo(event) { _, _ -> error("stale undo") })
        }
        assertTrue(controller.applyUndo(3) { _, near -> assertEquals(UndoNeighbors(1, null), near) })
        assertTrue(controller.undoRecords.value.isEmpty())
    }

    @Test
    fun deletedNeighborsAreSkippedAndNoTaskIsRecreated() {
        val rows = listOf(4, 1, 3).mapIndexed { index, id ->
            Task(id, 1, "$id", "", displayOrder = index, isFlagged = id == 4)
        }
        // The successor disappeared. The still-present predecessor takes priority over the stale index.
        val restored = TaskOrderEngine.undoFlag(rows, lists, 4, 2, false, UndoNeighbors(1, 2))
        assertEquals(listOf(1, 4, 3), restored.map { it.id })
        assertFalse(restored[1].isFlagged)
    }
}
