package com.example.data

import androidx.room.withTransaction
import com.example.data.transfer.BackupData
import com.example.data.transfer.ReminderBackupDto
import com.example.data.transfer.TaskListBackupDto
import com.example.data.transfer.TaskBackupDto
import com.example.data.transfer.currentIsoTimestamp
import kotlinx.coroutines.flow.Flow

data class UndoFlagResult(
    val taskId: Int,
    val updatedTasks: List<Task>,
    val lists: List<TaskList>
)

internal class TasksChanged : IllegalStateException()

internal data class ReviewedTasks(val pageId: Int, val tasks: List<Task>, val lists: List<TaskList>) {
    val ids = tasks.mapTo(mutableSetOf()) { it.id }
}

internal data class CompletedBatch(val origin: UndoOrigin, val moved: List<Task>)

class TodoRepository(
    private val todoDao: TodoDao,
    private val database: AppDatabase
) {
    val allLists: Flow<List<TaskList>> = todoDao.getAllTaskLists()
    val allTasks: Flow<List<Task>> = todoDao.getAllTasks()
    val summaryTasks: Flow<List<Task>> = todoDao.getSummaryTasks()
    val reminders: Flow<List<Reminder>> = database.syncDao().observeReminders()

    fun getTasksForList(listId: Int): Flow<List<Task>> {
        return todoDao.getTasksForList(listId)
    }

    suspend fun getTaskById(taskId: Int): Task? {
        return todoDao.getTaskById(taskId)
    }

    suspend fun getAllTaskListsSnapshot(): List<TaskList> = todoDao.getAllTaskListsSnapshot()

    suspend fun getAllTasksSnapshot(): List<Task> = todoDao.getAllTasksSnapshot()

    suspend fun getSummaryTasksSnapshot(): List<Task> = todoDao.getSummaryTasksSnapshot()

    suspend fun getTasksForListSnapshot(listId: Int): List<Task> = todoDao.getTasksForListSnapshot(listId)

    /**
     * 首次启动初始化（幂等）：根据旧 SharedPreferences 排除项设置 showInSummary，并对任务按范围规范化排序。
     */
    suspend fun initializeSummaryOrderIfNeeded(oldExcludedIds: Set<Int>): Boolean = database.withTransaction {
        val meta = todoDao.getAppMetadata()
        if (meta?.summaryOrderInitialized == true) {
            return@withTransaction false
        }

        val lists = todoDao.getAllTaskListsSnapshot()
        val existingListIds = lists.map { it.id }.toSet()
        val validExcludedIds = oldExcludedIds.intersect(existingListIds)

        val updatedLists = lists.map {
            if (it.id in validExcludedIds) it.copy(showInSummary = false) else it.copy(showInSummary = true)
        }
        todoDao.updateTaskLists(updatedLists)

        val allTasks = todoDao.getAllTasksSnapshot()
        val listMap = updatedLists.associateBy { it.id }

        // 分别提取 S 与各 L 范围
        val sTasks = allTasks.filter { listMap[it.listId]?.showInSummary == true }
        val (sM, sC) = TaskOrderEngine.partitionScope(sTasks, updatedLists)
        val normalizedSTasks = TaskOrderEngine.reindexScope(sM, sC)

        val hiddenListIds = updatedLists.filter { !it.showInSummary }.map { it.id }
        val normalizedHiddenTasks = mutableListOf<Task>()
        for (hId in hiddenListIds) {
            val hTasks = allTasks.filter { it.listId == hId }
            val (hM, hC) = TaskOrderEngine.partitionScope(hTasks, updatedLists)
            normalizedHiddenTasks.addAll(TaskOrderEngine.reindexScope(hM, hC))
        }

        val allNormalized = normalizedSTasks + normalizedHiddenTasks
        if (allNormalized.isNotEmpty()) {
            todoDao.updateTasks(allNormalized)
        }

        todoDao.setAppMetadata(AppMetadata(id = 1, summaryOrderInitialized = true))
        return@withTransaction true
    }

    suspend fun insertList(
        name: String,
        themeColor: Long,
        showInSummary: Boolean = true,
        contentMode: Int = TaskContentMode.TITLE_AND_DETAIL
    ): Long = database.withTransaction {
        val maxOrder = todoDao.getMaxListDisplayOrder() ?: -1
        todoDao.insertTaskList(
            TaskList(
                name = name,
                themeColor = themeColor,
                displayOrder = maxOrder + 1,
                showInSummary = showInSummary,
                contentMode = contentMode
            )
        )
    }

    internal suspend fun commitListOrder(before: List<Int>, ordered: List<Int>) = database.withTransaction {
        val current = todoDao.getAllTaskListsSnapshot()
        val rows = current.associateBy { it.id }
        if (current.map { it.id } != before || ordered.size != before.size || ordered.toSet() != rows.keys) {
            throw TasksChanged()
        }
        val next = ordered.mapIndexed { index, id -> rows.getValue(id).copy(displayOrder = index) }
        todoDao.updateTaskLists(next)
        next
    }

    suspend fun updateList(taskList: TaskList, expected: TaskList? = null) = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        val oldList = allLists.find { it.id == taskList.id }
        if (expected != null && oldList != expected) throw TasksChanged()
        if (oldList == null) return@withTransaction
        if (oldList.completionMode != taskList.completionMode) {
            // Partition by the previous mode first, or newly completed rows precede the old bottom section.
            val scopeTasks = if (oldList.showInSummary) {
                todoDao.getSummaryTasksSnapshot()
            } else {
                todoDao.getTasksForListSnapshot(taskList.id)
            }
            val reordered = TaskOrderEngine.handleListCompletionModeChange(
                scopeTasks = scopeTasks,
                lists = allLists,
                listId = taskList.id,
                newMode = taskList.completionMode
            )
            todoDao.updateTasks(reordered)
        }
        todoDao.updateTaskList(taskList.copy(showInSummary = oldList.showInSummary))
        if (oldList.showInSummary != taskList.showInSummary) {
            updateSummaryVisibility(mapOf(taskList.id to taskList.showInSummary))
        }

        // 合并格式切回默认：信息首行已是标题，其余行作为详细信息并去掉首尾空行
        if (oldList.contentMode == TaskContentMode.MERGED &&
            taskList.contentMode == TaskContentMode.TITLE_AND_DETAIL
        ) {
            val normalized = todoDao.getTasksForListSnapshot(taskList.id).mapNotNull { task ->
                val content = TaskText.trimBlankLines(task.content)
                if (content != task.content) task.copy(content = content) else null
            }
            if (normalized.isNotEmpty()) {
                todoDao.updateTasks(normalized)
            }
        }
    }

    internal suspend fun deleteReviewedList(review: ReviewedTasks) = database.withTransaction {
        val expected = review.lists.find { it.id == review.pageId } ?: throw TasksChanged()
        if (todoDao.getAllTaskListsSnapshot().find { it.id == review.pageId } != expected ||
            todoDao.getTasksForListSnapshot(review.pageId) != review.tasks) throw TasksChanged()
        deleteList(review.pageId)
    }

    suspend fun deleteList(listId: Int) = database.withTransaction {
        val list = todoDao.getAllTaskListsSnapshot().find { it.id == listId }
        todoDao.deleteTaskList(listId)

        if (list != null && list.showInSummary) {
            val currentLists = todoDao.getAllTaskListsSnapshot()
            val remainingSTasks = todoDao.getSummaryTasksSnapshot()
            val (sM, sC) = TaskOrderEngine.partitionScope(remainingSTasks, currentLists)
            val reordered = TaskOrderEngine.reindexScope(sM, sC)
            if (reordered.isNotEmpty()) {
                todoDao.updateTasks(reordered)
            }
        }
    }

    suspend fun insertTask(
        listId: Int,
        title: String,
        content: String,
        isFlagged: Boolean = false,
        reminders: List<Reminder> = emptyList()
    ): Long = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        val list = allLists.find { it.id == listId }
            ?: throw IllegalArgumentException("清单 $listId 不存在，无法创建待办")

        val scopeTasks = if (list.showInSummary) {
            todoDao.getSummaryTasksSnapshot()
        } else {
            todoDao.getTasksForListSnapshot(listId)
        }

        val dummyTask = Task(
            id = 0,
            listId = listId,
            title = title,
            content = content,
            isFlagged = isFlagged,
            displayOrder = 0
        )

        val newScopeTasks = TaskOrderEngine.insertTask(scopeTasks, allLists, dummyTask)
        val newTaskId = todoDao.insertTask(dummyTask)

        val updatedScopeTasks = newScopeTasks.map {
            if (it.id == 0) it.copy(id = newTaskId.toInt()) else it
        }
        todoDao.updateTasks(updatedScopeTasks)
        replaceReminders(newTaskId.toInt(), reminders)
        newTaskId
    }


    suspend fun reminders(taskId: Int) = database.syncDao().forTask(taskId)

    fun observeTask(taskId: Int) = todoDao.observeTask(taskId)
    fun observeReminders(taskId: Int) = database.syncDao().observe(taskId)
    val phoneSchedule = database.syncDao().phoneSchedule()

    // Only touch this occurrence. Reject stale dialogs, including a concurrent reschedule or completion.
    suspend fun changeReminder(taskId: Int, previous: Reminder?, replacement: Reminder?) = database.withTransaction {
        val dao = database.syncDao()
        val task = checkNotNull(todoDao.getTaskById(taskId))
        check(!task.isCompleted)
        val key = (previous ?: checkNotNull(replacement)).id
        check(dao.reminder(key) == previous && (previous == null || previous.taskId == taskId))
        if (replacement == null) {
            dao.deleteReminder(key)
        } else {
            require(replacement.id == key && replacement.priority in 1..5 && replacement.phone && !replacement.ntfy)
            require(replacement.at % 60_000L == 0L && replacement.at > System.currentTimeMillis())
            require(dao.forTask(taskId).none { it.id != key && it.at == replacement.at })
            dao.put(listOf(replacement.copy(taskId = taskId)))
        }
    }

    private suspend fun replaceReminders(taskId: Int, reminders: List<Reminder>) {
        val dao = database.syncDao()
        require(reminders.distinctBy { it.at }.size == reminders.size)
        require(reminders.all { it.at > 0L && it.at % 60000L == 0L && it.phone && !it.ntfy && it.priority in 1..5 })
        val old = dao.forTask(taskId)
        val current = reminders.map { it.copy(taskId = taskId) }
        for (reminder in old) if (current.none { it.id == reminder.id }) dao.deleteReminder(reminder.id)
        dao.put(current.filterNot { it in old })
    }

    suspend fun updateTaskContent(
        taskId: Int, title: String, content: String, reminders: List<Reminder>? = null
    ) = database.withTransaction {
        val existing = todoDao.getTaskById(taskId) ?: return@withTransaction
        todoDao.updateTask(existing.copy(title = title, content = content))
        if (reminders != null && !existing.isCompleted) replaceReminders(taskId, reminders)
    }

    internal data class EditedTask(val original: Task, val toggle: TaskOrderEngine.ToggleFlagResult?)

    // Readers must never observe new text with the old flag half-way through saving.
    internal suspend fun saveEdit(
        taskId: Int, title: String, content: String, flagged: Boolean, reminders: List<Reminder>? = null
    ): EditedTask? = database.withTransaction {
        val original = todoDao.getTaskById(taskId) ?: return@withTransaction null
        updateTaskContent(taskId, title, content, reminders)
        val locked = original.isCompleted && todoDao.getAllTaskListsSnapshot()
            .any { it.id == original.listId && it.completionMode == 1 }
        EditedTask(original, if (!locked && original.isFlagged != flagged) toggleTaskFlag(taskId) else null)
    }

    suspend fun toggleTaskFlag(taskId: Int): TaskOrderEngine.ToggleFlagResult = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        val task = todoDao.getTaskById(taskId)
            ?: throw IllegalArgumentException("任务 $taskId 不存在")
        val list = allLists.find { it.id == task.listId }

        val scopeTasks = if (list?.showInSummary == true) {
            todoDao.getSummaryTasksSnapshot()
        } else {
            todoDao.getTasksForListSnapshot(task.listId)
        }

        val result = TaskOrderEngine.toggleFlag(scopeTasks, allLists, taskId)
        todoDao.updateTasks(result.updatedTasks)
        result
    }

    suspend fun completeTask(taskId: Int): TaskOrderEngine.CompleteTaskResult = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        val task = todoDao.getTaskById(taskId)
            ?: throw IllegalArgumentException("任务 $taskId 不存在")
        val list = allLists.find { it.id == task.listId }

        val scopeTasks = if (list?.showInSummary == true) {
            todoDao.getSummaryTasksSnapshot()
        } else {
            todoDao.getTasksForListSnapshot(task.listId)
        }

        val result = TaskOrderEngine.completeTask(scopeTasks, allLists, taskId)
        todoDao.updateTasks(result.updatedTasks)
        result
    }

    suspend fun uncompleteTask(taskId: Int, enableReminders: Boolean = true) = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        val task = todoDao.getTaskById(taskId)
            ?: throw IllegalArgumentException("任务 $taskId 不存在")
        val list = allLists.find { it.id == task.listId }

        val scopeTasks = if (list?.showInSummary == true) {
            todoDao.getSummaryTasksSnapshot()
        } else {
            todoDao.getTasksForListSnapshot(task.listId)
        }

        val updated = TaskOrderEngine.uncompleteTask(scopeTasks, allLists, taskId)
        if (task.isCompleted && !enableReminders) {
            database.syncDao().deleteFutureForTask(taskId, System.currentTimeMillis())
        }
        todoDao.updateTasks(updated)
    }

    suspend fun undoComplete(
        taskId: Int,
        originalMIndex: Int,
        originalFlagged: Boolean,
        neighbors: UndoNeighbors = UndoNeighbors(null, null),
        expected: TaskPlacement? = null
    ) = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        val task = todoDao.getTaskById(taskId)
            ?: throw IllegalArgumentException("任务 $taskId 不存在")
        val list = allLists.find { it.id == task.listId }
        if (expected != null && (list == null || task.placement(list) != expected)) throw TasksChanged()

        val scopeTasks = if (list?.showInSummary == true) {
            todoDao.getSummaryTasksSnapshot()
        } else {
            todoDao.getTasksForListSnapshot(task.listId)
        }

        val updated = TaskOrderEngine.undoComplete(
            scopeTasks = scopeTasks,
            lists = allLists,
            taskId = taskId,
            originalMIndex = originalMIndex,
            originalFlagged = originalFlagged,
            neighbors = neighbors
        )
        todoDao.updateTasks(updated)
    }

    suspend fun undoFlag(
        taskId: Int,
        originalMIndex: Int,
        originalFlagged: Boolean,
        neighbors: UndoNeighbors = UndoNeighbors(null, null),
        expected: TaskPlacement? = null
    ): UndoFlagResult = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        val task = todoDao.getTaskById(taskId)
            ?: throw IllegalArgumentException("任务 $taskId 不存在")
        val list = allLists.find { it.id == task.listId }
        if (expected != null && (list == null || task.placement(list) != expected)) throw TasksChanged()

        val scopeTasks = if (list?.showInSummary == true) {
            todoDao.getSummaryTasksSnapshot()
        } else {
            todoDao.getTasksForListSnapshot(task.listId)
        }

        val updated = TaskOrderEngine.undoFlag(
            scopeTasks = scopeTasks,
            lists = allLists,
            taskId = taskId,
            originalMIndex = originalMIndex,
            originalFlagged = originalFlagged,
            neighbors = neighbors
        )
        todoDao.updateTasks(updated)
        UndoFlagResult(
            taskId = taskId,
            updatedTasks = updated,
            lists = allLists
        )
    }

    suspend fun reorderScopeTasks(
        scopeListId: Int, // -1 表示汇总 S, 正数表示某个隐藏清单 L(id)
        movedTaskId: Int,
        targetTaskId: Int
    ): Boolean = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        val scopeTasks = if (scopeListId == -1) {
            todoDao.getSummaryTasksSnapshot()
        } else {
            val list = allLists.find { it.id == scopeListId }
            if (list?.showInSummary == true) {
                // 参与汇总的独立清单禁止拖拽
                return@withTransaction false
            }
            todoDao.getTasksForListSnapshot(scopeListId)
        }

        val updated = TaskOrderEngine.reorderM(
            scopeTasks = scopeTasks,
            lists = allLists,
            movedTaskId = movedTaskId,
            targetTaskId = targetTaskId
        ) ?: return@withTransaction false

        todoDao.updateTasks(updated)
        return@withTransaction true
    }

    suspend fun commitScopeReorder(
        scopeListId: Int, // -1 表示汇总 S, 正数表示某个隐藏清单 L(id)
        orderedMIds: List<Int>,
        expected: List<TaskPlacement>? = null
    ): Result<List<Task>> = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        if (scopeListId != -1) {
            val list = allLists.find { it.id == scopeListId }
            if (list?.showInSummary == true) {
                return@withTransaction Result.failure(IllegalStateException("参与汇总的独立清单禁止拖拽"))
            }
        }
        val scopeTasks = if (scopeListId == -1) {
            todoDao.getSummaryTasksSnapshot()
        } else {
            todoDao.getTasksForListSnapshot(scopeListId)
        }
        val (currentM, currentC) = TaskOrderEngine.partitionScope(scopeTasks, allLists)
        if (expected != null && currentM.placements(allLists) != expected) {
            return@withTransaction Result.failure(TasksChanged())
        }
        val currentMIds = currentM.map { it.id }
        if (orderedMIds.size != currentMIds.size || orderedMIds.toSet() != currentMIds.toSet()) {
            return@withTransaction Result.failure(IllegalStateException("待办列表已发生变动，重排冲突"))
        }
        val map = currentM.associateBy { it.id }
        val reorderedM = orderedMIds.mapNotNull { map[it] }
        if (reorderedM.size != orderedMIds.size) {
            return@withTransaction Result.failure(IllegalStateException("重排任务成员不匹配"))
        }
        val reindexed = TaskOrderEngine.reindexScope(reorderedM, currentC)
        todoDao.updateTasks(reindexed)
        Result.success(reindexed)
    }

    suspend fun updateTasks(tasks: List<Task>) = database.withTransaction {
        todoDao.updateTasks(tasks)
    }

    // Confirm against the rows the user actually saw, inside the transaction
    // that changes them. A later refresh must never expand the selection.
    private suspend fun verifySelection(review: ReviewedTasks, destination: Int? = null) {
        val lists = todoDao.getAllTaskListsSnapshot()
        val page = if (review.pageId == -1) todoDao.getSummaryTasksSnapshot()
            else todoDao.getTasksForListSnapshot(review.pageId)
        val selected = page.filter { it.id in review.ids }
        val owners = selected.mapTo(mutableSetOf()) { it.listId }
        if (destination != null) {
            if (lists.none { it.id == destination }) throw TasksChanged()
            owners.add(destination)
        }
        if (selected != review.tasks || review.ids.isEmpty() ||
            lists.filter { it.id in owners } != review.lists.filter { it.id in owners }) throw TasksChanged()
    }

    internal suspend fun moveReviewed(review: ReviewedTasks, destination: Int) = database.withTransaction {
        verifySelection(review, destination)
        moveTasksToList(review.ids, destination)
    }

    internal suspend fun deleteReviewed(review: ReviewedTasks) = database.withTransaction {
        verifySelection(review)
        deleteTasks(review.ids)
    }

    internal suspend fun markReviewed(
        review: ReviewedTasks, completed: Boolean, enableReminders: Boolean = true
    ): CompletedBatch =
        database.withTransaction {
            verifySelection(review)
            val lists = todoDao.getAllTaskListsSnapshot()
            val owners = lists.associateBy { it.id }
            val list = owners.getValue(review.tasks.first().listId)
            val scope = if (list.showInSummary) -1 else list.id
            val rows = if (scope == -1) todoDao.getSummaryTasksSnapshot() else todoDao.getTasksForListSnapshot(scope)
            val (main, bottom) = TaskOrderEngine.partitionScope(rows, lists)
            val moved = mutableListOf<Task>()
            val nextMain = mutableListOf<Task>()
            for (task in main) {
                if (task.id !in review.ids || task.isCompleted == completed) nextMain.add(task)
                else if (completed && owners.getValue(task.listId).completionMode == 1) moved.add(task)
                else nextMain.add(task.copy(isCompleted = completed))
            }
            val nextBottom = if (completed) {
                bottom + moved.map { it.copy(isFlagged = false, isCompleted = true) }
            } else {
                val (restored, remaining) = bottom.partition { it.id in review.ids }
                nextMain.addAll(restored.map { it.copy(isCompleted = false) })
                remaining
            }
            if (!completed && !enableReminders) {
                val now = System.currentTimeMillis()
                for (task in review.tasks) {
                    if (task.isCompleted) database.syncDao().deleteFutureForTask(task.id, now)
                }
            }
            todoDao.updateTasks(TaskOrderEngine.reindexScope(nextMain, nextBottom))
            CompletedBatch(UndoOrigin(scope, main.map { it.id }), moved)
        }

    suspend fun moveTasksToList(taskIds: Set<Int>, targetListId: Int) = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        val allTasks = todoDao.getAllTasksSnapshot()

        val updated = TaskOrderEngine.moveTasksToList(
            allTasks = allTasks,
            allLists = allLists,
            taskIds = taskIds,
            targetListId = targetListId
        )
        todoDao.updateTasks(updated)
    }

    suspend fun deleteTasks(taskIds: Set<Int>) = database.withTransaction {
        if (taskIds.isEmpty()) return@withTransaction
        val lists = todoDao.getAllTaskListsSnapshot()
        val affected = if (taskIds.size == 1) setOfNotNull(todoDao.getTaskById(taskIds.single())?.listId)
            else todoDao.getAllTasksSnapshot().filter { it.id in taskIds }.map { it.listId }.toSet()
        for (batch in taskIds.chunked(500)) todoDao.deleteTasksByIds(batch)
        val scopes = lists.filter { it.id in affected }.map { if (it.showInSummary) -1 else it.id }.toSet()
        for (scope in scopes) {
            val remaining = if (scope == -1) todoDao.getSummaryTasksSnapshot() else todoDao.getTasksForListSnapshot(scope)
            val (main, completed) = TaskOrderEngine.partitionScope(remaining, lists)
            val updated = TaskOrderEngine.reindexScope(main, completed)
            if (updated.isNotEmpty()) todoDao.updateTasks(updated)
        }
    }

    suspend fun deleteTask(taskId: Int) = deleteTasks(setOf(taskId))

    suspend fun cleanCompletedInScope(scopeListId: Int, expected: List<Task>? = null): Int = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        val scopeTasks = if (scopeListId == -1) {
            todoDao.getSummaryTasksSnapshot()
        } else {
            todoDao.getTasksForListSnapshot(scopeListId)
        }

        val listMap = allLists.associateBy { it.id }
        val candidates = scopeTasks.filter {
            it.isCompleted && listMap[it.listId]?.completionMode == 1
        }
        if (expected != null && candidates != expected) throw TasksChanged()
        val toDeleteIds = candidates.map { it.id }

        if (toDeleteIds.isEmpty()) return@withTransaction 0

        deleteTasks(toDeleteIds.toSet())
        toDeleteIds.size
    }

    suspend fun updateSummaryVisibility(
        newVisibilityMap: Map<Int, Boolean>, expected: List<TaskList>? = null
    ) = database.withTransaction {
        val allLists = todoDao.getAllTaskListsSnapshot()
        if (expected != null && allLists != expected) throw TasksChanged()
        val allTasks = todoDao.getAllTasksSnapshot()

        val updatedTasks = TaskOrderEngine.handleSummaryDisplayChanges(
            allTasks = allTasks,
            allLists = allLists,
            newVisibilityMap = newVisibilityMap
        )

        val updatedLists = allLists.map {
            if (newVisibilityMap.containsKey(it.id)) it.copy(showInSummary = newVisibilityMap[it.id]!!) else it
        }

        todoDao.updateTaskLists(updatedLists)
        if (updatedTasks.isNotEmpty()) {
            todoDao.updateTasks(updatedTasks)
        }
    }

    suspend fun exportBackup(versionName: String): BackupData = database.withTransaction {
        val lists = todoDao.getAllTaskListsSnapshot()
        val allTasks = todoDao.getAllTasksSnapshot()

        // 规范导出顺序：S 优先，随后按隐藏清单 Tab 顺序，各范围 displayOrder
        val listMap = lists.associateBy { it.id }
        val sTasks = allTasks.filter { listMap[it.listId]?.showInSummary == true }
            .sortedWith(compareBy({ it.displayOrder }, { it.timestamp }, { it.id }))

        val hiddenLists = lists.filter { !it.showInSummary }
            .sortedWith(compareBy({ it.displayOrder }, { it.timestamp }, { it.id }))

        val hiddenTasks = mutableListOf<Task>()
        for (hl in hiddenLists) {
            val tasksInHl = allTasks.filter { it.listId == hl.id }
                .sortedWith(compareBy({ it.displayOrder }, { it.timestamp }, { it.id }))
            hiddenTasks.addAll(tasksInHl)
        }

        val exportTasks = sTasks + hiddenTasks
        val reminders = database.syncDao().reminders()

        BackupData(
            format = BackupData.BACKUP_FORMAT,
            formatVersion = when {
                reminders.isEmpty() -> BackupData.WITHOUT_REMINDERS_VERSION
                reminders.all { it.priority == 3 } -> 4
                else -> BackupData.CURRENT_FORMAT_VERSION
            },
            reminders = reminders.map { ReminderBackupDto(it.taskId, it.at, it.phone, it.ntfy, it.priority) },
            exportedAt = currentIsoTimestamp(),
            sourceAppVersion = versionName,
            lists = lists.map {
                TaskListBackupDto(
                    id = it.id,
                    name = it.name,
                    themeColor = it.themeColor,
                    displayOrder = it.displayOrder,
                    completionMode = it.completionMode,
                    timestamp = it.timestamp,
                    showInSummary = it.showInSummary,
                    contentMode = it.contentMode
                )
            },
            tasks = exportTasks.map {
                TaskBackupDto(
                    id = it.id,
                    listId = it.listId,
                    title = it.title,
                    content = it.content,
                    isCompleted = it.isCompleted,
                    isFlagged = it.isFlagged,
                    displayOrder = it.displayOrder,
                    timestamp = it.timestamp
                )
            }
        )
    }

    /**
     * 导入备份数据。返回被清旗的收至底部已完成项数量。
     */
    suspend fun importBackup(backup: BackupData, isOverwrite: Boolean): Int = database.withTransaction {
        var unflaggedCount = 0
        // Task ids in the staging lists refer to the backup only. Resolve after scope reordering.
        val localIds = mutableMapOf<Int, Int>()
        suspend fun insertRemapped(tasks: List<Task>) {
            val inserted = todoDao.insertTasks(tasks.map { it.copy(id = 0) })
            for ((index, task) in tasks.withIndex()) localIds[task.id] = inserted[index].toInt()
        }

        if (isOverwrite) {
            todoDao.deleteAllTasks()
            todoDao.deleteAllTaskLists()

            val idMapping = mutableMapOf<Int, Int>()
            val insertedLists = mutableListOf<TaskList>()

            for (listDto in backup.lists) {
                val list = TaskList(
                    id = 0,
                    name = listDto.name,
                    themeColor = listDto.themeColor,
                    displayOrder = listDto.displayOrder,
                    completionMode = listDto.completionMode,
                    timestamp = listDto.timestamp,
                    showInSummary = listDto.showInSummary,
                    contentMode = listDto.contentMode
                )
                val newId = todoDao.insertTaskList(list).toInt()
                idMapping[listDto.id] = newId
                insertedLists.add(list.copy(id = newId))
            }

            val listMap = insertedLists.associateBy { it.id }
            val remappedTasks = mutableListOf<Task>()

            for (taskDto in backup.tasks) {
                val newListId = idMapping[taskDto.listId]
                    ?: throw IllegalStateException("待办引用的清单 ID ${taskDto.listId} 未能完成重映射")
                val targetList = listMap[newListId]
                val willUnflag = taskDto.isCompleted && targetList?.completionMode == 1 && taskDto.isFlagged
                if (willUnflag) {
                    unflaggedCount++
                }
                remappedTasks.add(
                    Task(
                        id = taskDto.id,
                        listId = newListId,
                        title = taskDto.title,
                        content = taskDto.content,
                        isCompleted = taskDto.isCompleted,
                        displayOrder = taskDto.displayOrder,
                        timestamp = taskDto.timestamp,
                        isFlagged = if (taskDto.isCompleted && targetList?.completionMode == 1) false else taskDto.isFlagged
                    )
                )
            }

            // 按各范围稳定规范重排后插入
            val sTasks = remappedTasks.filter { listMap[it.listId]?.showInSummary == true }
            val (sM, sC) = TaskOrderEngine.partitionScope(sTasks, insertedLists)
            val finalSTasks = TaskOrderEngine.reindexScope(sM, sC)

            val hiddenLists = insertedLists.filter { !it.showInSummary }
            val finalHTasks = mutableListOf<Task>()
            for (hl in hiddenLists) {
                val hTasks = remappedTasks.filter { it.listId == hl.id }
                val (hM, hC) = TaskOrderEngine.partitionScope(hTasks, insertedLists)
                finalHTasks.addAll(TaskOrderEngine.reindexScope(hM, hC))
            }

            val allToInsert = finalSTasks + finalHTasks
            if (allToInsert.isNotEmpty()) {
                insertRemapped(allToInsert)
            }

            // 确保 metadata 保持已初始化
            todoDao.setAppMetadata(AppMetadata(id = 1, summaryOrderInitialized = true))
        } else {
            // 追加模式
            val currentLists = todoDao.getAllTaskListsSnapshot()
            val baseListOrder = todoDao.getMaxListDisplayOrder() ?: -1
            val sortedLists = backup.lists.sortedWith(
                compareBy({ it.displayOrder }, { it.timestamp }, { it.id })
            )

            val idMapping = mutableMapOf<Int, Int>()
            val newlyInsertedLists = mutableListOf<TaskList>()

            for ((index, listDto) in sortedLists.withIndex()) {
                val newDisplayOrder = Math.addExact(baseListOrder, index + 1)
                val list = TaskList(
                    id = 0,
                    name = listDto.name,
                    themeColor = listDto.themeColor,
                    displayOrder = newDisplayOrder,
                    completionMode = listDto.completionMode,
                    timestamp = listDto.timestamp,
                    showInSummary = listDto.showInSummary,
                    contentMode = listDto.contentMode
                )
                val newId = todoDao.insertTaskList(list).toInt()
                idMapping[listDto.id] = newId
                newlyInsertedLists.add(list.copy(id = newId))
            }

            val allCombinedLists = currentLists + newlyInsertedLists
            val listMap = allCombinedLists.associateBy { it.id }

            val remappedNewTasks = mutableListOf<Task>()
            for (taskDto in backup.tasks) {
                val newListId = idMapping[taskDto.listId]
                    ?: throw IllegalStateException("待办引用的清单 ID ${taskDto.listId} 未能完成重映射")
                val targetList = listMap[newListId]
                val willUnflag = taskDto.isCompleted && targetList?.completionMode == 1 && taskDto.isFlagged
                if (willUnflag) {
                    unflaggedCount++
                }
                remappedNewTasks.add(
                    Task(
                        id = taskDto.id,
                        listId = newListId,
                        title = taskDto.title,
                        content = taskDto.content,
                        isCompleted = taskDto.isCompleted,
                        displayOrder = taskDto.displayOrder,
                        timestamp = taskDto.timestamp,
                        isFlagged = if (taskDto.isCompleted && targetList?.completionMode == 1) false else taskDto.isFlagged
                    )
                )
            }

            // 针对新参与汇总的清单：成块合并（F 置于已有 S.M 首部，U 置于尾部，C 置于已有 S.C 尾部）
            val existingSTasks = todoDao.getSummaryTasksSnapshot()
            val (existingSM, existingSC) = TaskOrderEngine.partitionScope(existingSTasks, allCombinedLists)

            val newSTasks = remappedNewTasks.filter { listMap[it.listId]?.showInSummary == true }
            val (newSM, newSC) = TaskOrderEngine.partitionScope(newSTasks, allCombinedLists)

            val newSMFlagged = newSM.filter { it.isFlagged }
            val newSMUnflagged = newSM.filter { !it.isFlagged }

            val combinedSM = newSMFlagged + existingSM + newSMUnflagged
            val combinedSC = existingSC + newSC
            val reindexedS = TaskOrderEngine.reindexScope(combinedSM, combinedSC)

            // 更新已存在的 S 任务（displayOrder 可能微调）
            val oldListIds = currentLists.map { it.id }.toSet()
            val (existingToUpdate, newToInsertS) = reindexedS.partition { it.listId in oldListIds }
            if (existingToUpdate.isNotEmpty()) {
                todoDao.updateTasks(existingToUpdate)
            }
            if (newToInsertS.isNotEmpty()) {
                insertRemapped(newToInsertS)
            }

            // 针对新加入的隐藏清单：各清单独立重排后插入
            val newHiddenLists = newlyInsertedLists.filter { !it.showInSummary }
            for (nhl in newHiddenLists) {
                val hTasks = remappedNewTasks.filter { it.listId == nhl.id }
                val (hM, hC) = TaskOrderEngine.partitionScope(hTasks, allCombinedLists)
                val reindexedH = TaskOrderEngine.reindexScope(hM, hC)
                if (reindexedH.isNotEmpty()) {
                    insertRemapped(reindexedH)
                }
            }
        }
        val now = System.currentTimeMillis()
        val completed = backup.tasks.filter { it.isCompleted }.map { it.id }.toSet()
        val schedules = backup.reminders.filter { it.phone && it.at > now && it.taskId !in completed }
        database.syncDao().put(schedules.map { r ->
            Reminder(java.util.UUID.randomUUID().toString(), localIds.getValue(r.taskId), r.at, phone = true, ntfy = false)
        })
        unflaggedCount
    }
}
