package com.example.ui

import android.app.DatePickerDialog
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Reminder
import design0.platform.D0Theme
import design0.platform.LocalD0
import design0.platform.R as D0R
import design0.platform.d0IconPainter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import org.json.JSONArray

internal fun beijingFormat() = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("Asia/Shanghai")
    isLenient = false
}

internal fun parseMinute(raw: String): Long? {
    if (!raw.matches(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}"))) return null
    val formatter = beijingFormat()
    return runCatching { formatter.parse(raw)?.time }.getOrNull()?.takeIf { formatter.format(Date(it)) == raw }
}

class ReminderDraft {
    var values by mutableStateOf<List<Reminder>>(emptyList())
        private set
    var edited by mutableStateOf(false)
        private set

    fun load(rows: List<Reminder>) {
        if (!edited) values = rows
    }
    fun change(rows: List<Reminder>) {
        values = rows.sortedBy { it.at }
        edited = true
    }

    companion object {
        val saver = Saver<ReminderDraft, String>(
            save = { draft ->
                val rows = JSONArray()
                for (r in draft.values) rows.put(JSONArray(listOf(r.id, r.taskId, r.at, r.phone, r.ntfy, r.priority)))
                JSONArray().put(draft.edited).put(rows).toString()
            },
            restore = { raw ->
                val saved = JSONArray(raw)
                val rows = saved.getJSONArray(1)
                ReminderDraft().apply {
                    edited = saved.getBoolean(0)
                    values = List(rows.length()) { i ->
                        val r = rows.getJSONArray(i)
                        Reminder(r.getString(0), r.getInt(1), r.getLong(2), r.getBoolean(3), r.getBoolean(4), r.optInt(5, 3))
                    }
                }
            }
        )
    }
}

@Composable
internal fun rememberReminderDraft() = rememberSaveable(saver = ReminderDraft.saver) { ReminderDraft() }

internal fun suggestedReminder(now: Long, rows: List<Reminder>): Long {
    val occupied = rows.mapTo(hashSetOf()) { it.at }
    var suggested = now - now % 60_000L + 60_000L
    while (suggested in occupied) suggested += 60_000L
    return suggested
}

internal typealias PersistReminder = suspend (Reminder?, Reminder?) -> Unit

@Composable
internal fun ReminderEditor(
    draft: ReminderDraft,
    schedule: Map<String, Delayed> = emptyMap(),
    persist: PersistReminder? = null
) {
    val scope = rememberCoroutineScope()
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<Reminder?>(null) }
    var original by rememberSaveable { mutableStateOf<String?>(null) }
    var raw by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf(false) }
    var expired by remember { mutableStateOf<String?>(null) }

    fun edit(record: Reminder?) {
        editing = record?.id ?: UUID.randomUUID().toString()
        original = record?.toString()
        val at = record?.at ?: suggestedReminder(System.currentTimeMillis(), draft.values)
        raw = beijingFormat().format(Date(at))
        expired = null
        failure = false
    }
    fun submit(previous: Reminder?, next: Reminder?) {
        if (busy) return
        if (next != null && next.at <= System.currentTimeMillis()) {
            expired = raw
            return
        }
        val values = draft.values.filterNot { it.id == (previous ?: next)?.id } + listOfNotNull(next)
        if (next != null && previous == next) {
            editing = null
            return
        }
        if (persist == null) {
            draft.change(values)
            editing = null
            removing = null
            return
        }
        busy = true
        failure = false
        scope.launch {
            try {
                persist(previous, next)
                editing = null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                failure = true
            } finally {
                removing = null
                busy = false
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        for (r in draft.values) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                TodoTextButton(onClick = { edit(r) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                    val delayed = r.delayIn(schedule)
                    val label = if (delayed == null) beijingFormat().format(Date(r.at))
                        else snoozeLabel(LocalContext.current, r.at, delayed.due)
                    Text(label + " · Android")
                }
                TodoTextButton(onClick = { removing = r }, enabled = !busy) {
                    Text(stringResource(R.string.reminder_remove), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        TodoTextButton(onClick = { edit(null) }, enabled = !busy) { Text(stringResource(R.string.reminder_add)) }
        if (failure && editing == null) Text(stringResource(R.string.reminder_save_failed), color = MaterialTheme.colorScheme.error)
        if (draft.values.any { it.phone }) ReminderSettings(compact = true)
    }
    removing?.let { row ->
        ConfirmDialog(
            title = stringResource(R.string.reminder_remove_title),
            message = stringResource(R.string.reminder_remove_message, beijingFormat().format(Date(row.at))),
            confirmLabel = stringResource(R.string.reminder_remove),
            onDismiss = { removing = null },
            onConfirm = { submit(row, null) },
            enabled = !busy,
            isDestructive = true
        )
    }
    editing?.let { alarmId ->
        val time = parseMinute(raw)
        val previous = draft.values.find { it.id == alarmId }
        val duplicate = draft.values.any { it.id != alarmId && it.at == time }
        val error = when {
            previous?.toString() != original -> R.string.reminder_save_failed
            time == null -> R.string.reminder_invalid
            time <= System.currentTimeMillis() || expired == raw -> R.string.reminder_expired
            duplicate -> R.string.reminder_duplicate
            else -> null
        }
        TodoDialog(
            onDismissRequest = { if (!busy) { editing = null; failure = false } },
            dismissOnBack = !busy,
            title = { Text(stringResource(R.string.reminder_time)) },
            text = {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (busy) {
                        androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    ReminderTime(raw) { if (!busy) { raw = it; failure = false } }
                    if (error != null || failure) Text(stringResource(error ?: R.string.reminder_save_failed), color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TodoTextButton(enabled = error == null && !busy, onClick = {
                    if (time != null && error == null) {
                        submit(previous, Reminder(alarmId, previous?.taskId ?: 0, time, phone = true, ntfy = false))
                    }
                }) { Text(stringResource(if (busy) R.string.reminder_saving else R.string.action_save)) }
            },
            dismissButton = {
                TodoTextButton(enabled = !busy, onClick = closing { editing = null; failure = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ReminderTime(raw: String, update: (String) -> Unit) {
    var manual by rememberSaveable { mutableStateOf(false) }
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val padding = PaddingValues(horizontal = 8.dp)
        for (minutes in listOf(10, 60)) {
            TodoTextButton(onClick = {
                update(beijingFormat().format(Date(System.currentTimeMillis() + minutes * 60_000L)))
                manual = false
            }, contentPadding = padding) {
                val text = if (minutes == 60) stringResource(R.string.reminder_in_hour)
                    else stringResource(R.string.reminder_in_minutes, minutes)
                Text(text)
            }
        }
        TodoTextButton(onClick = {
            update(tomorrowMorning(System.currentTimeMillis()))
            manual = false
        }, contentPadding = padding) { Text(stringResource(R.string.reminder_morning)) }
    }
    if (manual) {
        TodoField(raw, update, R.string.reminder_format, singleLine = true, modifier = Modifier.fillMaxWidth())
        return
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TodoTextButton(onClick = { picker = "date" }, modifier = Modifier.weight(1.5f)) {
            Text(raw.substringBefore(' '))
        }
        TodoTextButton(onClick = { picker = "time" }, modifier = Modifier.weight(1f)) {
            Text(raw.substringAfter(' '))
        }
        IconButton(onClick = { manual = true }) {
            Icon(d0IconPainter(D0R.drawable.d0_pencil_md), stringResource(R.string.reminder_manual))
        }
    }
    val context = LocalContext.current
    val theme = if (LocalD0.current.theme == D0Theme.Light) {
        android.R.style.Theme_Material_Light_Dialog_Alert
    } else {
        android.R.style.Theme_Material_Dialog_Alert
    }
    picker?.let { kind ->
        // Only calendar components cross the picker boundary. Do not reinterpret them in the phone's zone.
        DisposableEffect(kind, context) {
            val (year, month, day, hour, minute) = raw.split('-', ' ', ':').map { it.toInt() }
            val dialog = if (kind == "date") {
                DatePickerDialog(context, theme, { _, y, m, d ->
                    update(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d) + raw.substring(10))
                }, year, month - 1, day)
            } else {
                TimePickerDialog(context, theme, { _, h, m ->
                    update(raw.substring(0, 11) + String.format(Locale.US, "%02d:%02d", h, m))
                }, hour, minute, true)
            }
            dialog.setCanceledOnTouchOutside(false)
            dialog.setOnDismissListener { picker = null }
            dialog.show()
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }
}

internal class ReopenChoice(val count: Int, val first: String, val submit: (Boolean) -> Unit)

@Composable
internal fun ReopenDialog(choice: ReopenChoice, close: () -> Unit) {
    var enable by rememberSaveable { mutableStateOf(false) }
    TodoDialog(
        onDismissRequest = close,
        title = { Text(stringResource(R.string.mark_undone)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.reminder_reopen, choice.count, choice.first))
                ReminderOption(stringResource(R.string.trash_enable), enable) { enable = it }
            }
        },
        dismissButton = {
            TodoTextButton(onClick = closing(close)) { Text(stringResource(R.string.action_cancel)) }
        },
        confirmButton = {
            TodoTextButton(onClick = closing {
                close()
                choice.submit(enable)
            }) { Text(stringResource(R.string.reminder_reopen_confirm)) }
        }
    )
}

@Composable
private fun ReminderOption(label: String, checked: Boolean, set: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox, onValueChange = set),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked, onCheckedChange = null, modifier = Modifier.padding(12.dp))
        Text(label)
    }
}
