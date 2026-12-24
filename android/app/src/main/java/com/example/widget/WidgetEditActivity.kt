package com.example.widget

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import design0.platform.R as D0R
import design0.platform.d0IconPainter
import com.example.ui.TodoDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.TodoField
import androidx.compose.material3.Text
import com.example.ui.TodoTextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Task
import com.example.data.TaskContentMode
import com.example.data.TaskList
import com.example.data.TaskText
import com.example.ui.ConfirmDialog
import com.example.ui.DiscardChangesDialog
import com.example.ui.FlagToggleButton
import com.example.ui.ReminderDraft
import com.example.ui.ReminderEditor
import com.example.ui.rememberReminderDraft
import kotlinx.coroutines.launch

/**
 * 点卡片中的待办弹出的透明编辑窗口，可改正文、提醒和旗帜，保存后直接回到桌面。
 */
class WidgetEditTaskActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val taskId = intent?.getIntExtra(WidgetLaunch.EXTRA_TASK_ID, -1) ?: -1
        if (taskId <= 0) {
            finish()
            return
        }
        WidgetRefresher.start(this)
        val appContext = applicationContext

        setContent {
            WidgetDialogTheme {
                var loaded by remember { mutableStateOf<Pair<Task, TaskList?>?>(null) }
                val reminders = rememberReminderDraft()
                var schedule by remember { mutableStateOf(emptyMap<String, com.example.ui.Delayed>()) }
                LaunchedEffect(taskId) {
                    val repository = WidgetDataAccess.ensureReady(appContext)
                    launch { repository.observeReminders(taskId).collect { reminders.load(it) } }
                    launch { repository.phoneSchedule.distinctUntilChanged().collect { schedule = com.example.ui.delayedReminders(it) } }
                    combine(repository.observeTask(taskId), repository.allLists) { task, lists ->
                        task?.let { row -> row to lists.find { it.id == row.listId } }
                    }.collect { latest ->
                        if (latest == null) {
                            Toast.makeText(appContext, R.string.task_not_found, Toast.LENGTH_SHORT).show()
                            WidgetRefresher.refreshNow(appContext)
                            finish()
                        } else loaded = latest
                    }
                }
                loaded?.let { (task, list) ->
                    WidgetTaskEditDialog(
                        task = task,
                        list = list,
                        reminders = reminders,
                        schedule = schedule,
                        persist = { old, new ->
                            WidgetDataAccess.ensureReady(appContext).changeReminder(task.id, old, new)
                            WidgetRefresher.requestRefresh()
                        },
                        onDismiss = { finish() },
                        onSave = { title, content, isFlagged ->
                            // 写入放在进程级作用域，窗口立即关闭也不会中断保存
                            com.example.ui.OpenEditors.beginEdit()
                            WidgetRefresher.scope.launch {
                                WidgetTaskActions.saveEdit(appContext, task.id, title, content, isFlagged)
                                WidgetRefresher.refreshNow(appContext)
                            }.invokeOnCompletion { com.example.ui.OpenEditors.endEdit() }
                            finish()
                        },
                        onDelete = {
                            WidgetRefresher.scope.launch {
                                WidgetTaskActions.delete(appContext, task.id)
                                WidgetRefresher.refreshNow(appContext)
                            }
                            finish()
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun WidgetTaskEditDialog(
    task: Task,
    list: TaskList?,
    reminders: ReminderDraft? = null,
    schedule: Map<String, com.example.ui.Delayed> = emptyMap(),
    persist: com.example.ui.PersistReminder? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, isFlagged: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val isMerged = list?.contentMode == TaskContentMode.MERGED
    val originalInfo = TaskText.merge(task.title, task.content)
    var title by rememberSaveable(task.id) { mutableStateOf(task.title) }
    var content by rememberSaveable(task.id) { mutableStateOf(task.content) }
    var info by rememberSaveable(task.id) { mutableStateOf(originalInfo) }
    var isFlagged by rememberSaveable(task.id) { mutableStateOf(task.isFlagged) }
    val deleteFocus = remember { FocusRequester() }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirm by rememberSaveable { mutableStateOf(false) }
    // 收至底部清单中的已完成项禁止插旗，与应用编辑页一致
    val canFlag = !(task.isCompleted && list?.completionMode == 1)
    val hasText = if (isMerged) info.isNotBlank() else title.isNotBlank()
    // 与应用详情页一致：有修改时，取消、返回与点击遮罩都先确认“放弃修改？”
    var savedBase by rememberSaveable(task.id, stateSaver = com.example.ui.taskBaselineSaver) { mutableStateOf<Task?>(task) }
    val baseline = savedBase ?: task
    fun hasChanges() = isFlagged != baseline.isFlagged ||
        if (isMerged) TaskText.split(info) != TaskText.split(TaskText.merge(baseline.title, baseline.content))
        else (title != baseline.title || content != baseline.content)
    val isDirty = hasChanges()
    DisposableEffect(isDirty) {
        if (isDirty) com.example.ui.OpenEditors.beginEdit()
        onDispose { if (isDirty) com.example.ui.OpenEditors.endEdit() }
    }
    LaunchedEffect(task, isDirty) {
        if (!hasChanges() && task != baseline) {
            title = task.title
            content = task.content
            info = originalInfo
            isFlagged = task.isFlagged
            savedBase = task
        }
    }
    val requestClose: () -> Unit = {
        if (isDirty) {
            showDiscardConfirm = true
        } else {
            onDismiss()
        }
    }

    TodoDialog(
        onDismissRequest = requestClose,
        dismissOnOutside = true,
        confirmBeforeDismiss = isDirty,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.edit_task), modifier = Modifier.weight(1f))
                if (canFlag) {
                    FlagToggleButton(isFlagged = isFlagged, onToggle = { isFlagged = !isFlagged })
                }
                IconButton(modifier = Modifier.focusRequester(deleteFocus).focusProperties { canFocus = true }, onClick = { showDeleteConfirm = true }) {
                    Icon(
                        d0IconPainter(D0R.drawable.d0_trash_lg),
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (isMerged) {
                    TodoField(
                        value = info,
                        onValueChange = { info = it },
                        labelRes = R.string.field_info,
                        minLines = 3,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    TodoField(
                        value = title,
                        onValueChange = { title = it },
                        labelRes = R.string.field_title,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TodoField(
                        value = content,
                        onValueChange = { content = it },
                        labelRes = R.string.field_detail,
                        required = false,
                        minLines = 2,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (reminders != null && !task.isCompleted) ReminderEditor(reminders, schedule, persist)
            }
        },
        confirmButton = {
            TodoTextButton(
                onClick = closing {
                    if (isDirty && hasText) {
                        val (savedTitle, savedContent) = if (isMerged) TaskText.split(info) else title to content
                        onSave(savedTitle, savedContent, isFlagged)
                    }
                },
                enabled = isDirty && hasText
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TodoTextButton(onClick = if (isDirty) requestClose else closing(requestClose)) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.delete_task_title),
            message = stringResource(R.string.delete_task_message),
            confirmLabel = stringResource(R.string.action_delete),
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false; deleteFocus.requestFocus() }
        )
    }

    if (showDiscardConfirm) {
        DiscardChangesDialog(
            onKeepEditing = { showDiscardConfirm = false },
            onDiscard = {
                showDiscardConfirm = false
                onDismiss()
            }
        )
    }
}
