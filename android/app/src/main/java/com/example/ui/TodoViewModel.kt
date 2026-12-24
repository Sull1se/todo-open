package com.example.ui

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ExternalTaskChanges
import com.example.data.Task
import com.example.data.TaskContentMode
import com.example.data.TaskList
import com.example.data.TaskOrderEngine
import com.example.data.TodoRepository
import com.example.data.UndoFlagResult
import com.example.R
import com.example.data.ReviewedTasks
import com.example.data.TaskPlacement
import com.example.data.TasksChanged
import com.example.data.placement
import com.example.data.placements
import com.example.data.readDefaultListId
import com.example.data.saveDefaultListId
import com.example.data.transfer.BackupData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class PageTasks(
    val pageId: Int,
    val tasks: List<Task>,
    val revision: Long = 0L
)

data class DragSession(
    val token: Long,
    val pageId: Int,
    val scopeId: Int,
    val baseTasks: List<Task>,
    val initialMain: List<TaskPlacement>,
    val orderedMIds: List<Int>,
    val revision: Long,
    val hasMoved: Boolean = false
)

data class PendingDragCommit(
    val token: Long,
    val pageId: Int,
    val orderedMIds: List<Int>,
    val revision: Long
)

sealed class UndoActionResult {
    data class Applied(
        val eventId: Long,
        val taskId: Int,
        val actionType: UndoActionType,
        val flagResult: UndoFlagResult? = null
    ) : UndoActionResult()
    data class Invalidated(val eventId: Long) : UndoActionResult()
    data class Failed(val eventId: Long, val cause: Throwable) : UndoActionResult()
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TodoViewModel(
    private val repository: TodoRepository,
    private val sharedPrefs: SharedPreferences,
    private val appearanceSource: AppearanceSource
) : ViewModel() {

    val appearance = appearanceSource.states.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val _failedChoice = MutableStateFlow<ThemeMode?>(null)
    val failedChoice = _failedChoice.asStateFlow()
    private val _savingAppearance = MutableStateFlow(false)
    val savingAppearance = _savingAppearance.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        if (!_savingAppearance.compareAndSet(expect = false, update = true)) return
        _failedChoice.value = null
        viewModelScope.launch {
            try {
                appearanceSource.save(mode)
            } catch (_: java.io.IOException) {
                _failedChoice.value = mode
            } catch (_: SecurityException) {
                _failedChoice.value = mode
            } finally {
                _savingAppearance.value = false
            }
        }
    }

    fun retryAppearance() {
        _failedChoice.value?.let { setThemeMode(it) } ?: appearanceSource.retryRead()
    }

    val selectedListId = MutableStateFlow(sharedPrefs.getInt("last_list_id", -1))

    val isSelectionMode = MutableStateFlow(false)
    val selectedTaskIds = MutableStateFlow<Set<Int>>(emptySet())
    val isListsLoaded = MutableStateFlow(false)
    val isInitialized = MutableStateFlow(false)

    private val _allLists = MutableStateFlow<List<TaskList>?>(null)
    val allLists: StateFlow<List<TaskList>?> = _allLists
    internal var defaultListId by mutableStateOf<Int?>(null)
        private set

    internal fun setDefaultList(id: Int?) {
        val lists = _allLists.value ?: return
        if (id != null && lists.none { it.id == id }) return
        sharedPrefs.saveDefaultListId(id)
        defaultListId = id
    }

    private val _pageTasks = MutableStateFlow(PageTasks(sharedPrefs.getInt("last_list_id", -1), emptyList(), 0L))
    val pageTasks: StateFlow<PageTasks> = _pageTasks
    internal val reminderTasks = repository.allTasks.distinctUntilChanged()
    internal val reminders = repository.reminders.distinctUntilChanged()
    internal val delayed = repository.phoneSchedule.distinctUntilChanged().map(::delayedReminders)
    internal val upcomingReminders = kotlinx.coroutines.flow.combine(reminders, delayed) { rows, schedule ->
        rows to schedule
    }.flatMapLatest { (rows, schedule) -> reminderPreviews(rows, schedule) }
    internal fun observeTask(id: Int) = repository.observeTask(id)
    internal fun observeReminders(id: Int) = repository.observeReminders(id)
    internal suspend fun changeReminder(id: Int, old: com.example.data.Reminder?, new: com.example.data.Reminder?) =
        repository.changeReminder(id, old, new)

    val tasks: StateFlow<List<Task>> = _pageTasks.map { it.tasks }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptyList()
    )

    val undoController = UndoController()
    val undoRecords: StateFlow<List<UndoRecord>> = undoController.undoRecords
    private val notices = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val taskNotices = notices.asSharedFlow()
    internal var cleanupReview by mutableStateOf<ReviewedTasks?>(null)
    internal var moveReview by mutableStateOf<ReviewedTasks?>(null)
    internal var deleteReview by mutableStateOf<ReviewedTasks?>(null)
    internal var listSettingsReview by mutableStateOf<ReviewedTasks?>(null)

    private var dragSessionCounter = 0L
    var activeDragSession by mutableStateOf<DragSession?>(null)
        private set
    var latestPendingCommit by mutableStateOf<PendingDragCommit?>(null)
        private set

    val latestDbTasksByPage = mutableMapOf<Int, List<Task>>()
    val writeMutex = Mutex()

    fun launchCoordinatedWrite(block: suspend () -> Unit): Job {
        return viewModelScope.launch {
            writeMutex.withLock {
                block()
            }
        }
    }

    init {
        // 1. 执行首次 Room 5->6 状态初始化与旧偏好迁移
        viewModelScope.launch {
            writeMutex.withLock {
                val rawExcluded = sharedPrefs.getStringSet("summary_excluded_list_ids", emptySet())
                val oldExcludedIds = rawExcluded?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
                repository.initializeSummaryOrderIfNeeded(oldExcludedIds)

                // 移除已废弃的 SharedPreferences 键
                sharedPrefs.edit()
                    .remove("summary_excluded_list_ids")
                    .remove("all_list_completion_mode")
                    .apply()

                isInitialized.value = true
            }
        }

        // 2. 监听全部清单
        viewModelScope.launch {
            repository.allLists.collect { lists ->
                // 新的数据库快照优先于未提交的标签拖动，不让旧顺序覆盖新增或删除。
                activeListDrag = null
                defaultListId = sharedPrefs.readDefaultListId(lists)
                _allLists.value = lists
                isListsLoaded.value = true
            }
        }

        // 3. 页面外的改动使旧撤销失效
        viewModelScope.launch {
            ExternalTaskChanges.taskIds.collect { taskId ->
                undoController.invalidateTask(taskId)
            }
        }

        // 4. 监听当前选定视图任务
        viewModelScope.launch {
            selectedListId.flatMapLatest { listId ->
                val sourceFlow = if (listId == -1) {
                    repository.summaryTasks
                } else {
                    repository.getTasksForList(listId)
                }
                sourceFlow.map { PageTasks(listId, it) }
            }.collect { pageData ->
                onDbTasksEmitted(pageData.pageId, pageData.tasks)
            }
        }
    }

    private fun onDbTasksEmitted(pageId: Int, dbTasks: List<Task>) {
        latestDbTasksByPage[pageId] = dbTasks
        if (pageId != selectedListId.value) return
        if (selectedTaskIds.value.isNotEmpty()) {
            selectedTaskIds.value = selectedTaskIds.value.intersect(dbTasks.map { it.id }.toSet())
        }

        val session = activeDragSession
        val pending = latestPendingCommit
        val lists = _allLists.value ?: emptyList()

        if (session != null) {
            val (sessionM, sessionC) = TaskOrderEngine.partitionScope(session.baseTasks, lists)
            val (dbM, dbC) = TaskOrderEngine.partitionScope(dbTasks, lists)
            val sessionMIds = sessionM.map { it.id }.toSet()
            val dbMIds = dbM.map { it.id }.toSet()
            val sessionCIds = sessionC.map { it.id }.toSet()
            val dbCIds = dbC.map { it.id }.toSet()

            if (sessionMIds != dbMIds || sessionCIds != dbCIds ||
                dbM.placements(lists) != session.initialMain) {
                // 范围成员或分区变动，取消尚未提交的临时会话
                activeDragSession = null
                notices.tryEmit(R.string.tasks_changed)
                val rev = _pageTasks.value.revision + 1
                _pageTasks.value = PageTasks(pageId, dbTasks, rev)
            } else {
                // 成员相同，合并非排序字段
                val dbMap = dbTasks.associateBy { it.id }
                val merged = _pageTasks.value.tasks.map { t ->
                    dbMap[t.id]?.let { dbT ->
                        t.copy(title = dbT.title, content = dbT.content, timestamp = dbT.timestamp)
                    } ?: t
                }
                _pageTasks.value = _pageTasks.value.copy(tasks = merged)
            }
        } else if (pending != null) {
            val (pendingM, _) = TaskOrderEngine.partitionScope(_pageTasks.value.tasks, lists)
            val (dbM, _) = TaskOrderEngine.partitionScope(dbTasks, lists)
            if (pendingM.map { it.id }.toSet() != dbM.map { it.id }.toSet()) {
                latestPendingCommit = null
                val rev = _pageTasks.value.revision + 1
                _pageTasks.value = PageTasks(pageId, dbTasks, rev)
            }
        } else {
            val rev = _pageTasks.value.revision + 1
            _pageTasks.value = PageTasks(pageId, dbTasks, rev)
        }
    }

    fun selectList(listId: Int) {
        if (selectedListId.value != listId) {
            cancelDrag()
            cancelListDrag()
            exitSelectionMode()
            selectedListId.value = listId
            cleanupReview = null
            listSettingsReview = null
            sharedPrefs.edit().putInt("last_list_id", listId).apply()
        }
    }

    fun addList(
        name: String,
        themeColor: Long,
        showInSummary: Boolean = true,
        contentMode: Int = TaskContentMode.TITLE_AND_DETAIL
    ) {
        launchCoordinatedWrite {
            repository.insertList(name, themeColor, showInSummary, contentMode)
        }
    }

    private fun changeListSettings(action: suspend () -> Unit) = launchCoordinatedWrite {
        try {
            action()
        } catch (_: TasksChanged) {
            notices.tryEmit(R.string.tasks_changed)
        }
    }

    internal fun updateListInfo(list: TaskList, updated: TaskList) = changeListSettings {
        repository.updateList(updated, expected = list)
        undoController.invalidateList(list.id)
    }

    internal fun deleteList(review: ReviewedTasks) = changeListSettings {
        repository.deleteReviewedList(review)
        undoController.invalidateList(review.pageId)
        if (selectedListId.value == review.pageId) selectList(-1)
    }

    internal fun updateSummaryVisibility(lists: List<TaskList>, visibility: Map<Int, Boolean>) = changeListSettings {
        repository.updateSummaryVisibility(visibility, expected = lists)
        lists.filter { visibility[it.id] != null && visibility[it.id] != it.showInSummary }
            .forEach { undoController.invalidateList(it.id) }
    }

    fun addTask(
        listId: Int,
        title: String,
        content: String,
        isFlagged: Boolean = false,
        reminders: List<com.example.data.Reminder> = emptyList(),
        onCreated: ((Long) -> Unit)? = null
    ) {
        launchCoordinatedWrite {
            val newTaskId = repository.insertTask(listId, title, content, isFlagged, reminders)
            onCreated?.invoke(newTaskId)
        }
    }

    fun toggleTaskFlag(
        task: Task,
        onComplete: ((Result<TaskOrderEngine.ToggleFlagResult>) -> Unit)? = null
    ): Job {
        return launchCoordinatedWrite {
            try {
                undoController.invalidateTask(task.id)
                val result = repository.toggleTaskFlag(task.id)
                rememberFlagChange(task, result)
                onComplete?.invoke(Result.success(result))
            } catch (t: Throwable) {
                onComplete?.invoke(Result.failure(t))
            }
        }
    }

    private fun rememberFlagChange(task: Task, result: TaskOrderEngine.ToggleFlagResult) {
        val record = UndoRecord(
            eventId = undoController.nextEventId(),
            taskId = task.id,
            taskTitle = task.title,
            listId = task.listId,
            originalMIndex = result.oldMIndex,
            originalFlagged = !result.newFlagged,
            originalCompleted = task.isCompleted,
            actionType = if (result.newFlagged) UndoActionType.FLAG else UndoActionType.UNFLAG
        )
        undoController.pushRecord(record, result.origin)
    }

    fun completeTask(task: Task) {
        launchCoordinatedWrite {
            undoController.invalidateTask(task.id)
            val result = repository.completeTask(task.id)
            if (result.movedToBottom) {
                val record = UndoRecord(
                    eventId = undoController.nextEventId(),
                    taskId = task.id,
                    taskTitle = task.title,
                    listId = task.listId,
                    originalMIndex = result.oldMIndex,
                    originalFlagged = result.oldFlagged,
                    originalCompleted = false,
                    actionType = UndoActionType.COMPLETE
                )
                undoController.pushRecord(record, checkNotNull(result.origin))
            }
        }
    }

    fun uncompleteTask(task: Task, enableReminders: Boolean = true) {
        launchCoordinatedWrite {
            undoController.invalidateTask(task.id)
            repository.uncompleteTask(task.id, enableReminders)
        }
    }

    fun undoAction(
        record: UndoRecord,
        onResult: ((UndoActionResult) -> Unit)? = null
    ): Job {
        return launchCoordinatedWrite {
            try {
                var flagResult: UndoFlagResult? = null
                val applied = undoController.applyUndo(record.eventId) { removed, neighbors ->
                    when (removed.actionType) {
                        UndoActionType.COMPLETE -> repository.undoComplete(
                            removed.taskId, removed.originalMIndex, removed.originalFlagged, neighbors, removed.expected
                        )
                        UndoActionType.FLAG, UndoActionType.UNFLAG -> flagResult = repository.undoFlag(
                            removed.taskId, removed.originalMIndex, removed.originalFlagged, neighbors, removed.expected
                        )
                    }
                }
                onResult?.invoke(
                    if (applied) UndoActionResult.Applied(record.eventId, record.taskId, record.actionType, flagResult)
                    else UndoActionResult.Invalidated(record.eventId)
                )
            } catch (_: TasksChanged) {
                notices.tryEmit(R.string.tasks_changed)
                onResult?.invoke(UndoActionResult.Invalidated(record.eventId))
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                onResult?.invoke(UndoActionResult.Failed(record.eventId, t))
            }
        }
    }

    fun dismissUndoRecord(eventId: Long) {
        undoController.removeRecord(eventId)
    }

    private data class ListDrag(val token: Long, val before: List<TaskList>)
    private var activeListDrag by mutableStateOf<ListDrag?>(null)
    val isDraggingList get() = activeListDrag != null

    fun startListDrag(): Long? {
        if (activeDragSession != null || isSelectionMode.value) return null
        cancelListDrag()
        val before = _allLists.value ?: return null
        val token = ++dragSessionCounter
        activeListDrag = ListDrag(token, before)
        return token
    }

    fun cancelListDrag(token: Long? = null) {
        val drag = activeListDrag ?: return
        if (token != null && token != drag.token) return
        activeListDrag = null
        _allLists.value = drag.before
    }

    fun moveList(fromIndex: Int, toIndex: Int) {
        val token = startListDrag() ?: return
        reorderLists(fromIndex, toIndex)
        saveListOrder(token)
    }

    fun reorderLists(fromIndex: Int, toIndex: Int) {
        if (!isDraggingList) return
        val currentLists = _allLists.value?.toMutableList() ?: return
        if (fromIndex !in currentLists.indices || toIndex !in currentLists.indices) return

        val movedList = currentLists.removeAt(fromIndex)
        currentLists.add(toIndex, movedList)

        _allLists.value = currentLists
    }

    fun saveListOrder(token: Long): Job? {
        val drag = activeListDrag?.takeIf { it.token == token } ?: return null
        activeListDrag = null
        val snapshot = _allLists.value?.toList() ?: return null
        if (snapshot == drag.before) return null
        return launchCoordinatedWrite {
            try {
                _allLists.value = repository.commitListOrder(drag.before.map { it.id }, snapshot.map { it.id })
            } catch (_: TasksChanged) {
                _allLists.value = repository.getAllTaskListsSnapshot()
                notices.tryEmit(R.string.tasks_changed)
            }
        }
    }

    fun toggleTaskFlag(taskId: Int) {
        val task = _pageTasks.value.tasks.find { it.id == taskId }
        if (task != null) {
            toggleTaskFlag(task)
        } else {
            launchCoordinatedWrite {
                val dbTask = repository.getTaskById(taskId) ?: return@launchCoordinatedWrite
                toggleTaskFlag(dbTask)
            }
        }
    }

    suspend fun reminders(taskId: Int) = repository.reminders(taskId)

    fun updateTaskDetail(
        taskId: Int, title: String, content: String, isFlagged: Boolean,
        reminders: List<com.example.data.Reminder>? = null
    ) {
        OpenEditors.beginEdit()
        launchCoordinatedWrite {
            val change = repository.saveEdit(taskId, title, content, isFlagged, reminders) ?: return@launchCoordinatedWrite
            change.toggle?.let {
                undoController.invalidateTask(taskId)
                rememberFlagChange(change.original, it)
            }
        }.invokeOnCompletion { OpenEditors.endEdit() }
    }

    fun startDragSession(taskId: Int): Long? {
        if (isDraggingList || isSelectionMode.value) return null
        val pageId = selectedListId.value
        if (_pageTasks.value.pageId != pageId) return null
        val lists = _allLists.value ?: return null
        if (pageId != -1) {
            val list = lists.find { it.id == pageId }
            if (list?.showInSummary == true) {
                // 参与汇总单清单主区域禁止拖拽
                return null
            }
        }
        val (mTasks, _) = TaskOrderEngine.partitionScope(_pageTasks.value.tasks, lists)
        if (mTasks.none { it.id == taskId }) {
            // C 区域任务或非当前页任务禁止拖拽
            return null
        }

        if (activeDragSession != null) {
            cancelDrag()
        }

        val token = ++dragSessionCounter
        val session = DragSession(
            token = token,
            pageId = pageId,
            scopeId = pageId,
            baseTasks = _pageTasks.value.tasks,
            initialMain = mTasks.placements(lists),
            orderedMIds = mTasks.map { it.id },
            revision = _pageTasks.value.revision,
            hasMoved = false
        )
        activeDragSession = session
        return token
    }

    fun reorderTasks(fromTaskId: Int, toTaskId: Int): PageTasks? {
        if (activeDragSession == null) {
            startDragSession(fromTaskId) ?: return null
        }
        val session = activeDragSession ?: return null
        val lists = _allLists.value ?: return null

        val fromIndex = session.orderedMIds.indexOf(fromTaskId)
        val toIndex = session.orderedMIds.indexOf(toTaskId)
        if (fromIndex == -1 || toIndex == -1 || fromIndex == toIndex) return null

        val mutableM = session.orderedMIds.toMutableList()
        val moved = mutableM.removeAt(fromIndex)
        mutableM.add(toIndex, moved)

        val (baseM, baseC) = TaskOrderEngine.partitionScope(session.baseTasks, lists)
        val idMap = baseM.associateBy { it.id }
        val reorderedM = mutableM.mapNotNull { idMap[it] }
        if (reorderedM.size != mutableM.size) return null

        val reindexed = TaskOrderEngine.reindexScope(reorderedM, baseC)
        val newRev = _pageTasks.value.revision + 1
        val newPageTasks = PageTasks(session.pageId, reindexed, newRev)

        _pageTasks.value = newPageTasks
        activeDragSession = session.copy(
            orderedMIds = mutableM,
            revision = newRev,
            hasMoved = true
        )
        return newPageTasks
    }

    fun cancelDrag(token: Long? = null) {
        val session = activeDragSession ?: return
        if (token != null && session.token != token) return
        activeDragSession = null
        val realTasks = latestDbTasksByPage[session.pageId] ?: session.baseTasks
        val newRev = _pageTasks.value.revision + 1
        _pageTasks.value = PageTasks(session.pageId, realTasks, newRev)
    }

    fun saveTaskOrder(token: Long? = null): Job? {
        val session = activeDragSession
        if (session == null || (token != null && session.token != token)) {
            return null
        }
        activeDragSession = null
        if (!session.hasMoved) {
            return null
        }

        val pending = PendingDragCommit(
            token = session.token,
            pageId = session.pageId,
            orderedMIds = session.orderedMIds,
            revision = session.revision
        )
        latestPendingCommit = pending

        return launchCoordinatedWrite {
            try {
                val result = repository.commitScopeReorder(pending.pageId, pending.orderedMIds, session.initialMain)
                result.onSuccess { committedTasks ->
                    if (activeDragSession == null && latestPendingCommit?.token == pending.token) {
                        latestPendingCommit = null
                        val newRev = _pageTasks.value.revision + 1
                        _pageTasks.value = PageTasks(pending.pageId, committedTasks, newRev)
                    }
                }.onFailure {
                    notices.tryEmit(R.string.tasks_changed)
                    if (latestPendingCommit?.token == pending.token) {
                        latestPendingCommit = null
                        val realTasks = latestDbTasksByPage[pending.pageId] ?: session.baseTasks
                        val newRev = _pageTasks.value.revision + 1
                        _pageTasks.value = PageTasks(pending.pageId, realTasks, newRev)
                    }
                }
            } catch (_: Throwable) {
                if (latestPendingCommit?.token == pending.token) {
                    latestPendingCommit = null
                    val realTasks = latestDbTasksByPage[pending.pageId] ?: session.baseTasks
                    val newRev = _pageTasks.value.revision + 1
                    _pageTasks.value = PageTasks(pending.pageId, realTasks, newRev)
                }
            }
        }
    }

    fun saveTaskOrder(movedTaskId: Int, targetTaskId: Int): Job? {
        val currentScopeId = selectedListId.value
        val lists = _allLists.value ?: return null
        if (currentScopeId != -1) {
            val list = lists.find { it.id == currentScopeId }
            if (list?.showInSummary == true) {
                cancelDrag()
                return null
            }
        }

        cancelDrag()
        undoController.invalidateTask(movedTaskId)

        return launchCoordinatedWrite {
            repository.reorderScopeTasks(
                scopeListId = currentScopeId,
                movedTaskId = movedTaskId,
                targetTaskId = targetTaskId
            )
        }
    }

    fun cleanCompletedInCurrentScope(onResult: (Int) -> Unit) {
        val review = cleanupReview ?: return
        cleanupReview = null
        launchCoordinatedWrite {
            try {
                val count = repository.cleanCompletedInScope(review.pageId, review.tasks)
                review.ids.forEach(undoController::invalidateTask)
                onResult(count)
            } catch (_: TasksChanged) {
                notices.tryEmit(R.string.tasks_changed)
            }
        }
    }

    suspend fun getTaskById(taskId: Int): Task? {
        return repository.getTaskById(taskId)
    }

    fun updateTaskContent(taskId: Int, title: String, content: String) {
        launchCoordinatedWrite {
            repository.updateTaskContent(taskId, title, content)
        }
    }

    fun deleteTask(taskId: Int) {
        launchCoordinatedWrite {
            undoController.invalidateTask(taskId)
            repository.deleteTask(taskId)
        }
    }

    fun toggleTaskSelection(taskId: Int) {
        val current = selectedTaskIds.value.toMutableSet()
        if (current.contains(taskId)) {
            current.remove(taskId)
        } else {
            current.add(taskId)
        }
        selectedTaskIds.value = current
    }

    fun selectAllTasks(taskIds: List<Int>) {
        if (selectedTaskIds.value.containsAll(taskIds) && selectedTaskIds.value.size == taskIds.size && taskIds.isNotEmpty()) {
            selectedTaskIds.value = emptySet()
        } else {
            selectedTaskIds.value = taskIds.toSet()
        }
    }

    fun enterSelectionMode(taskId: Int) {
        cancelDrag()
        isSelectionMode.value = true
        selectedTaskIds.value = setOf(taskId)
    }

    fun exitSelectionMode() {
        moveReview = null
        deleteReview = null
        isSelectionMode.value = false
        selectedTaskIds.value = emptySet()
    }

    internal fun reviewSelection(frame: PageFrame): ReviewedTasks =
        ReviewedTasks(frame.pageId, frame.rawTasks.filter { it.id in selectedTaskIds.value }, frame.lists)

    private fun changeSelection(
        preview: ReviewedTasks?, moving: Boolean = false, action: suspend (ReviewedTasks) -> Unit
    ): Job {
        val page = _pageTasks.value
        val ids = selectedTaskIds.value
        val review = preview ?: ReviewedTasks(
            page.pageId, page.tasks.filter { it.id in ids }, _allLists.value.orEmpty()
        )
        moveReview = null
        deleteReview = null
        return launchCoordinatedWrite {
            try {
                if (review.ids != ids || review.pageId != selectedListId.value || ids != selectedTaskIds.value)
                    throw TasksChanged()
                if (moving) {
                    val owners = review.lists.associateBy { it.id }
                    if (review.tasks.any { TaskOrderEngine.isBottomCompleted(it, owners[it.listId]) }) {
                        notices.tryEmit(R.string.move_bottom_blocked)
                        return@launchCoordinatedWrite
                    }
                }
                action(review)
                exitSelectionMode()
            } catch (_: TasksChanged) {
                notices.tryEmit(R.string.tasks_changed)
            }
        }
    }

    fun deleteSelectedTasks() = changeSelection(deleteReview) { review ->
        repository.deleteReviewed(review)
        review.ids.forEach(undoController::invalidateTask)
    }

    fun moveSelectedTasksToList(targetListId: Int) = changeSelection(moveReview, moving = true) { selected ->
        repository.moveReviewed(selected, targetListId)
        selected.ids.forEach(undoController::invalidateTask)
    }

    fun markSelectedTasksStatus(completed: Boolean, frame: PageFrame? = null, enableReminders: Boolean = true) =
        changeSelection(frame?.let(::reviewSelection)) { review ->
            val batch = repository.markReviewed(review, completed, enableReminders)
            review.tasks.filter { it.isCompleted != completed }.forEach { undoController.invalidateTask(it.id) }
            val indices = batch.origin.mainIds.withIndex().associate { it.value to it.index }
            val owners = review.lists.associateBy { it.id }
            val records = batch.moved.mapIndexed { offset, task ->
                UndoRecord(
                    eventId = undoController.nextEventId(), taskId = task.id, taskTitle = task.title,
                    listId = task.listId, originalMIndex = indices.getValue(task.id) - offset,
                    originalFlagged = task.isFlagged, originalCompleted = false, actionType = UndoActionType.COMPLETE,
                    expected = task.copy(isCompleted = true, isFlagged = false).placement(owners.getValue(task.listId))
                )
            }
            undoController.pushCompletions(records, batch.origin)
        }

    internal val importSession by lazy {
        ImportSession(viewModelScope, ::getCurrentDataCounts) { data, overwrite ->
            importBackup(data, overwrite)
        }
    }

    internal val exportSession by lazy { ExportSession(viewModelScope) }

    suspend fun exportBackup(versionName: String): BackupData {
        return writeMutex.withLock {
            repository.exportBackup(versionName)
        }
    }

    suspend fun importBackup(backup: BackupData, isOverwrite: Boolean): Int {
        return writeMutex.withLock {
            val unflaggedCount = repository.importBackup(backup, isOverwrite)
            if (isOverwrite) {
                undoController.clearAll()
                selectedListId.value = -1
                sharedPrefs.edit().putInt("last_list_id", -1).apply()
                isSelectionMode.value = false
                selectedTaskIds.value = emptySet()
            }
            unflaggedCount
        }
    }

    suspend fun getCurrentDataCounts(): Pair<Int, Int> {
        return writeMutex.withLock {
            val lists = repository.getAllTaskListsSnapshot()
            val tasks = repository.getAllTasksSnapshot()
            Pair(lists.size, tasks.size)
        }
    }
}

class TodoViewModelFactory(
    private val repository: TodoRepository,
    private val sharedPrefs: SharedPreferences,
    private val appearanceSource: AppearanceSource
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TodoViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TodoViewModel(repository, sharedPrefs, appearanceSource) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
