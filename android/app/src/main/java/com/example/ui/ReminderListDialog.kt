package com.example.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import java.util.Date

@Composable
internal fun ReminderListDialog(viewModel: TodoViewModel, close: () -> Unit, open: (Int) -> Unit) {
    val context = LocalContext.current
    val rows by viewModel.reminders.collectAsStateWithLifecycle(initialValue = emptyList())
    val tasks by viewModel.reminderTasks.collectAsStateWithLifecycle(initialValue = emptyList())
    val schedule by viewModel.delayed.collectAsStateWithLifecycle(initialValue = emptyMap())
    val pending = tasks.filterNot { it.isCompleted }.associateBy { it.id }
    val active = rows.filter { it.taskId in pending }.sortedBy { it.delayIn(schedule)?.due ?: it.at }
    val protected = OpenEditors.hasOpenEdit()
    TodoDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.reminder_list)) },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                if (protected) item { Text(stringResource(R.string.reminder_finish_edit)) }
                if (active.isEmpty()) item { Text(stringResource(R.string.reminder_list_empty)) }
                items(active, key = { it.id }) { row ->
                    TodoTextButton(modifier = Modifier.fillMaxWidth(), enabled = !protected, onClick = closing { open(row.taskId) }) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(pending.getValue(row.taskId).title, maxLines = 2)
                            val delayed = row.delayIn(schedule)
                            Text(if (delayed == null) beijingFormat().format(Date(row.at))
                                else snoozeLabel(context, row.at, delayed.due),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TodoTextButton(onClick = closing(close)) { Text(stringResource(R.string.action_close)) }
        }
    )
}
