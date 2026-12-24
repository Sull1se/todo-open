package com.example.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.example.ui.components.UndoMessageHost
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ModalFeedbackTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun destructiveConfirmationTakesSafeFocusAndEscapeDismissesOnlyOnce() {
        val open = mutableStateOf(false)
        var cancelled = 0
        rule.setTodoContent {
            if (open.value) ConfirmDialog(
                title = "删除所选待办？", message = "影响 3 项", confirmLabel = "删除",
                isDestructive = true,
                onConfirm = { error("Escape must not commit") },
                onDismiss = { cancelled++; open.value = false }
            )
        }
        rule.runOnIdle { open.value = true }
        rule.onNodeWithText("取消").assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        rule.onNodeWithText("影响 3 项").assertDoesNotExist()
        assertEquals(1, cancelled)
    }

    @Test
    fun repeatedClickDuringExitCannotCommitTwice() {
        var calls = 0
        val open = mutableStateOf(true)
        rule.setTodoContent {
            if (open.value) ConfirmDialog(
                title = "移除任务？", message = "影响 1 项", confirmLabel = "移除",
                isDestructive = true, onConfirm = { calls++; open.value = false }, onDismiss = {}
            )
        }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("移除").performClick().performClick()
        rule.mainClock.advanceTimeBy(500)
        rule.mainClock.autoAdvance = true
        rule.onNodeWithText("移除").assertDoesNotExist()
        assertEquals(1, calls)
    }

    @Test
    fun separateActionsRetainTimeAcrossPauseAndUndoOnlyTheirOwnTask() {
        fun record(id: Int) = UndoRecord(id.toLong(), id, "任务$id", 1, 0, false, false, UndoActionType.FLAG)
        val records = mutableStateOf(listOf(record(2), record(1)))
        val paused = mutableStateOf(false)
        val expired = mutableListOf<Long>()
        val undone = mutableListOf<Int>()
        rule.mainClock.autoAdvance = false
        rule.setTodoContent {
            UndoMessageHost(
                records.value, paused.value,
                onUndoClick = { item ->
                    undone.add(item.taskId)
                    records.value = records.value - item
                },
                onDismiss = { expired.add(it) }
            )
        }
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1500)
        rule.runOnIdle { paused.value = true }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(6000)
        assertEquals(emptyList<Long>(), expired)
        rule.onNodeWithContentDescription("撤销任务2的操作").assertIsDisplayed().performClick()
        rule.mainClock.advanceTimeBy(100)
        assertEquals(listOf(2), undone)
        rule.onNodeWithContentDescription("撤销任务1的操作").assertExists()
        rule.runOnIdle { paused.value = false }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(2000)
        assertEquals(emptyList<Long>(), expired)
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        assertEquals(listOf(1L), expired)
    }
}
