package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.BorderStroke
import design0.platform.D0Theme
import design0.platform.LocalD0
import design0.platform.R as D0R
import design0.platform.d0IconPainter
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavBackStackEntry
import com.example.R
import com.example.data.Task
import com.example.data.TaskContentMode
import com.example.data.TaskText
import kotlinx.coroutines.flow.first

// Restore the comparison row together with the editor, even when Room changed
// while the activity was recreated. A clean restored editor can then catch up.
internal val taskBaselineSaver = androidx.compose.runtime.saveable.listSaver<Task?, Any>(
    save = { t -> if (t == null) emptyList() else listOf(
        t.id, t.listId, t.title, t.content, t.isCompleted, t.displayOrder, t.timestamp, t.isFlagged
    ) },
    restore = { row -> if (row.isEmpty()) null else Task(
        row[0] as Int, row[1] as Int, row[2] as String, row[3] as String,
        row[4] as Boolean, row[5] as Int, row[6] as Long, row[7] as Boolean
    ) }
)

sealed class DetailExitAction {
    data class Save(
        val taskId: Int, val title: String, val content: String, val isFlagged: Boolean,
        val reminders: List<com.example.data.Reminder>? = null
    ) : DetailExitAction()
    data class Delete(val taskId: Int) : DetailExitAction()
    data object Cancel : DetailExitAction()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    taskId: Int?,
    viewModel: TodoViewModel,
    backStackEntry: NavBackStackEntry,
    onExitRequest: (DetailExitAction) -> Unit
) {
    var title by rememberSaveable(taskId) { mutableStateOf("") }
    var content by rememberSaveable(taskId) { mutableStateOf("") }
    // 合并格式清单编辑的“信息”，保存时拆回标题与详细信息
    var info by rememberSaveable(taskId) { mutableStateOf("") }
    var isFlagged by rememberSaveable(taskId) { mutableStateOf(false) }
    var draftInitialized by rememberSaveable(taskId) { mutableStateOf(false) }
    var existingTask by rememberSaveable(taskId, stateSaver = taskBaselineSaver) { mutableStateOf<Task?>(null) }
    val reminders = rememberReminderDraft()
    val deleteFocus = remember { FocusRequester() }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    var exitRequested by remember(backStackEntry) { mutableStateOf(false) }

    var lifecycleState by remember(backStackEntry) {
        mutableStateOf(backStackEntry.lifecycle.currentState)
    }
    DisposableEffect(backStackEntry) {
        val observer = LifecycleEventObserver { _, _ ->
            lifecycleState = backStackEntry.lifecycle.currentState
        }
        backStackEntry.lifecycle.addObserver(observer)
        onDispose {
            backStackEntry.lifecycle.removeObserver(observer)
        }
    }

    val isEntryResumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    val canInteract = !exitRequested && isEntryResumed

    val handleExit: (DetailExitAction) -> Unit = remember(backStackEntry, onExitRequest) {
        { action ->
            if (!exitRequested && backStackEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                exitRequested = true
                onExitRequest(action)
            }
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val delayed by viewModel.delayed.collectAsState(initial = emptyMap())
    val lists by viewModel.allLists.collectAsState()
    val taskList = lists?.find { it.id == existingTask?.listId }
    val isTaskInBottomCompleted = existingTask != null && existingTask!!.isCompleted && taskList?.completionMode == 1

    var loaded by remember(taskId) { mutableStateOf(false) }
    val canEdit = canInteract && loaded && existingTask != null && taskList != null && draftInitialized
    val isMerged = taskList?.contentMode == TaskContentMode.MERGED
    val hasText = if (isMerged) info.isNotBlank() else title.isNotBlank()

    // 内容与打开时不同即视为有修改；关闭、系统返回都先确认“放弃修改？”（规范 4.4 决定 3）
    val original = existingTask
    val isDirty = draftInitialized && original != null && (
        isFlagged != original.isFlagged ||
            if (isMerged) {
                TaskText.split(info) != TaskText.split(TaskText.merge(original.title, original.content))
            } else {
                title != original.title || content != original.content
            }
        )
    DisposableEffect(taskId, isDirty) {
        if (isDirty) OpenEditors.beginEdit()
        onDispose { if (isDirty) OpenEditors.endEdit() }
    }
    val requestClose: () -> Unit = {
        if (isDirty) {
            showDiscardConfirm = true
        } else {
            handleExit(DetailExitAction.Cancel)
        }
    }

    BackHandler(enabled = isDirty && canInteract) {
        showDiscardConfirm = true
    }

    var latest by remember(taskId) { mutableStateOf<Task?>(null) }
    LaunchedEffect(taskId) {
        if (taskId == null) loaded = true else viewModel.observeTask(taskId).collect {
            latest = it
            loaded = true
        }
    }
    LaunchedEffect(taskId, loaded, latest, isDirty, isMerged) {
        if (!loaded || exitRequested) return@LaunchedEffect
        // Check the live text again just before applying the observed row.
        val old = existingTask
        if (old != null && (isFlagged != old.isFlagged ||
            (if (isMerged) TaskText.split(info) != TaskText.split(TaskText.merge(old.title, old.content))
             else title != old.title || content != old.content))) return@LaunchedEffect
        val task = latest
        if (task == null) {
            snapshotFlow { lifecycleState }.first { it.isAtLeast(Lifecycle.State.RESUMED) }
            if (!exitRequested && latest == null) {
                android.widget.Toast.makeText(context, R.string.task_not_found, android.widget.Toast.LENGTH_SHORT).show()
                handleExit(DetailExitAction.Cancel)
            }
        } else {
            if (!draftInitialized || (old != null && old != task)) {
                title = task.title
                content = task.content
                info = TaskText.merge(task.title, task.content)
                isFlagged = task.isFlagged
                draftInitialized = true
            }
            existingTask = task
        }
    }
    LaunchedEffect(taskId) {
        if (taskId != null) viewModel.observeReminders(taskId).collect { reminders.load(it) }
    }

    Scaffold(
        modifier = Modifier.onEscape(canInteract && !showDeleteConfirm && !showDiscardConfirm, requestClose),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.edit_task)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = { requestClose() },
                        enabled = canInteract
                    ) {
                        Icon(d0IconPainter(D0R.drawable.d0_x_lg), contentDescription = stringResource(R.string.action_cancel))
                    }
                },
                actions = {
                    // 底部已完成项禁止插旗
                    if (!isTaskInBottomCompleted) {
                        FlagToggleButton(isFlagged = isFlagged, onToggle = { isFlagged = !isFlagged }, enabled = canEdit)
                    }
                    if (taskId != null) {
                        IconButton(
                            modifier = Modifier.focusRequester(deleteFocus).focusProperties { canFocus = true },
                            onClick = { showDeleteConfirm = true },
                            enabled = canEdit
                        ) {
                            Icon(
                                d0IconPainter(D0R.drawable.d0_trash_lg),
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (isDirty && hasText && taskId != null && existingTask != null) {
                                val (savedTitle, savedContent) = if (isMerged) TaskText.split(info) else title to content
                                handleExit(DetailExitAction.Save(
                                    taskId, savedTitle, savedContent, isFlagged
                                ))
                            }
                        },
                        enabled = canEdit && hasText && isDirty,
                        border = if (canEdit && hasText && isDirty && LocalD0.current.theme != D0Theme.Light) {
                            BorderStroke(1.dp, LocalD0.current.colorButtonBoundary)
                        } else null,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                // 输入法弹出时内容区让出键盘高度，输入框保持可见（规范 7）
                .imePadding()
        ) {
            val horizontalPadding = pageHorizontalPadding(maxWidth)
            // 窄横屏或软键盘展开时，避免 weight 把备注栏压到零高度。
            val scrollForm = reminders.values.isNotEmpty() || maxHeight < 360.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.5f
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
                    .fillMaxSize()
                    .then(if (scrollForm) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = horizontalPadding, vertical = 16.dp),
                verticalArrangement = Arrangement.Top
            ) {
                if (isMerged) {
                    TodoField(
                        value = info,
                        onValueChange = { info = it },
                        labelRes = R.string.field_info,
                        minLines = 3,
                        enabled = canEdit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (scrollForm) Modifier else Modifier.weight(1f)),
                        textStyle = MaterialTheme.typography.bodyLarge
                    )
                } else {
                    TodoField(
                        value = title,
                        onValueChange = { title = it },
                        labelRes = R.string.field_title,
                        enabled = canEdit,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        textStyle = MaterialTheme.typography.titleLarge
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    TodoField(
                        value = content,
                        onValueChange = { content = it },
                        labelRes = R.string.field_detail,
                        required = false,
                        minLines = 2,
                        enabled = canEdit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (scrollForm) Modifier else Modifier.weight(1f)),
                        textStyle = MaterialTheme.typography.bodyLarge
                    )
                }
                if (taskId != null && existingTask?.isCompleted == false && canEdit) {
                    ReminderEditor(reminders, delayed) { old, new -> viewModel.changeReminder(taskId, old, new) }
                }
            }
        }

        if (showDeleteConfirm) {
            ConfirmDialog(
                title = stringResource(R.string.delete_task_title),
                message = stringResource(R.string.delete_task_message),
                confirmLabel = stringResource(R.string.action_delete),
                isDestructive = true,
                enabled = canInteract,
                onConfirm = {
                    showDeleteConfirm = false
                    taskId?.let { handleExit(DetailExitAction.Delete(it)) }
                },
                onDismiss = { showDeleteConfirm = false; deleteFocus.requestFocus() }
            )
        }

        if (showDiscardConfirm) {
            DiscardChangesDialog(
                onKeepEditing = { showDiscardConfirm = false },
                onDiscard = {
                    showDiscardConfirm = false
                    handleExit(DetailExitAction.Cancel)
                }
            )
        }
    }
}
