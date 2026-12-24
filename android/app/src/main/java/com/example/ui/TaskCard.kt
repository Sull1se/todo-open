package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Task
import com.example.data.TaskText
import com.example.ui.theme.FlagFilledIcon
import com.example.ui.theme.TodoTheme
import design0.platform.R as D0R
import design0.platform.d0IconPainter

@Composable
fun TaskCard(
    task: Task,
    listThemeColor: Long,
    isMergedInfo: Boolean = false,
    modifier: Modifier = Modifier,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    reminderLabel: String? = null,
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
    onToggleTask: () -> Unit,
    onClick: () -> Unit
) {
    val colors = TodoTheme.colors
    val marked = isSelectionMode && isSelected
    val (title, detail) = if (isMergedInfo) {
        TaskText.displayLines(task.title, task.content)
    } else {
        task.title to TaskText.preview(task.content)
    }
    val interactions = remember(task.id, isSelectionMode) { MutableInteractionSource() }
    val selection = if (isSelectionMode) {
        val state = stringResource(if (marked) R.string.state_selected else R.string.state_not_selected)
        val description = if (task.isCompleted) stringResource(R.string.selection_completed, state) else state
        Modifier.toggleable(
            value = marked,
            role = Role.Checkbox,
            interactionSource = interactions,
            onValueChange = { onClick() }
        ).semantics {
            selected = marked
            stateDescription = description
        }
    } else Modifier
    val edit = if (isSelectionMode) Modifier else {
        val editor = remember { FocusRequester() }
        var focused by remember { mutableStateOf(false) }
        var restoreFocus by rememberSaveable(task.id) { mutableStateOf(false) }
        // Restore the keyboard target when returning from detail, without moving touch users.
        LaunchedEffect(task.id) {
            if (restoreFocus) {
                restoreFocus = false
                editor.requestFocus()
            }
        }
        Modifier.focusRequester(editor).onFocusChanged { focused = it.isFocused }
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.edit_task)) {
                restoreFocus = focused
                onClick()
            }
            .semantics { if (accessibilityActions.isNotEmpty()) customActions = accessibilityActions }
    }

    // 普通模式下三个可操作区域横向并列。多选时只有外层这一处切换，不触发完成或编辑。
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = TodoTheme.taskShape,
        border = BorderStroke(1.dp, colors.cardBorder),
        colors = CardDefaults.cardColors(
            containerColor = if (marked) colors.selectedCard else colors.card,
            contentColor = if (marked) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().then(selection).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (task.listId > 0) {
                // Inset only the marker, keeping the check target and text column in place.
                Box(
                    Modifier.offset(x = 4.dp)
                        .size(width = 4.dp, height = if (detail.isBlank()) 24.dp else 40.dp)
                        .background(Color(listThemeColor), CircleShape)
                )
            }
            val complete = if (isSelectionMode) Modifier else {
                val label = stringResource(R.string.complete_task)
                Modifier.toggleable(
                    value = task.isCompleted,
                    interactionSource = interactions,
                    role = Role.Checkbox,
                    onValueChange = { onToggleTask() }
                ).semantics { contentDescription = label }
            }
            Box(modifier = Modifier.size(48.dp).then(complete), contentAlignment = Alignment.Center) {
                TaskCheck(
                    checked = if (isSelectionMode) marked else task.isCompleted,
                    selection = isSelectionMode,
                    interactions = interactions,
                    title = title
                )
            }
            Row(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).then(edit).padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val foreground = if (marked) MaterialTheme.colorScheme.onSecondaryContainer else colors.completedText
                val decoration = if (task.isCompleted) TextDecoration.LineThrough else null
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (task.isCompleted) foreground else colors.taskTitle,
                        textDecoration = decoration,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (detail.isNotBlank()) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = foreground,
                            textDecoration = decoration,
                            maxLines = TaskText.SECONDARY_MAX_LINES,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (reminderLabel != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Notifications, null, Modifier.size(16.dp), tint = foreground)
                            Text(
                                text = reminderLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (task.isFlagged) {
                    Icon(FlagFilledIcon, stringResource(R.string.flagged), Modifier.size(20.dp), tint = colors.flag)
                }
            }
            if (!isSelectionMode && accessibilityActions.size > 1) {
                TaskActionMenu(title, accessibilityActions)
            }
        }
    }
}

@Composable
private fun TaskCheck(
    checked: Boolean,
    selection: Boolean,
    interactions: MutableInteractionSource,
    title: String
) {
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val colors = TodoTheme.colors
    val fill = when {
        !checked -> Color.Transparent
        pressed -> colors.checkPressed
        hovered -> colors.checkHover
        else -> MaterialTheme.colorScheme.primary
    }
    // T-E1 仅完成控件保留圆形，勾选状态与选择状态的语义互相独立。
    val shape = if (selection) MaterialTheme.shapes.extraSmall else CircleShape
    Box(
        modifier = Modifier.size(20.dp).clip(shape).background(fill)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .then(if (selection) Modifier else Modifier.semantics { contentDescription = title }),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

@Composable
private fun TaskActionMenu(title: String, actions: List<CustomAccessibilityAction>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(48.dp)) {
            Icon(d0IconPainter(D0R.drawable.d0_ellipsis_lg), stringResource(R.string.task_options, title))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    onClick = {
                        expanded = false
                        action.action()
                    }
                )
            }
        }
    }
}
