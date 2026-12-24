package com.example.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.Task
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "+w320dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TaskActionsTest {
    @get:Rule val rule = createComposeRule()
    private val task = Task(id = 1, listId = 2, title = "核对草稿 Draft", content = "第一行\n第二行", isFlagged = true)

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-xxhdpi")
    fun markerStaysAlignedAndClearsCornersForSingleAndMultilineTasks() {
        val blue = 0xFF1E88E5L
        val detail = mutableStateOf("")
        rule.setContent {
            MyApplicationTheme(ThemeMode.LIGHT) {
                TaskCard(
                    task = task.copy(content = detail.value), listThemeColor = blue,
                    isSelected = false, isSelectionMode = false, onToggleTask = {}, onClick = {}
                )
            }
        }
        for ((text, height) in listOf("" to 24, "  " to 24, "Notes" to 40)) {
            rule.runOnIdle { detail.value = text }
            val image = rule.onRoot().captureToImage().asAndroidBitmap()
            val mid = image.height / 2
            val start = with(rule.density) { 20.dp.roundToPx() }
            val width = with(rule.density) { 4.dp.roundToPx() }
            val halfHeight = with(rule.density) { height.dp.roundToPx() } / 2
            fun isBar(x: Int, y: Int) = image.getPixel(x, y) == blue.toInt()
            assertEquals((start until start + width).toList(), (0 until image.width).filter { isBar(it, mid) })
            val center = start + width / 2
            // Sample inside the antialiased end caps and just beyond both ends.
            for (sign in listOf(-1, 1)) {
                assertTrue(isBar(center, mid + sign * (halfHeight - 2)))
                assertTrue(!isBar(center, mid + sign * (halfHeight + 1)))
                assertTrue(!isBar(start, mid + sign * (halfHeight - 1)))
            }
        }
    }

    @Test
    fun editingCompletingAndMovingHaveDistinctTouchTargetsAndCallbacks() {
        var completed = 0
        var edited = 0
        val moves = mutableListOf<String>()
        rule.setContent {
            MyApplicationTheme {
                TaskCard(
                    task = task,
                    listThemeColor = 0xFF1E88E5L,
                    isSelected = false,
                    isSelectionMode = false,
                    accessibilityActions = listOf("取消插旗", "下移").map { label ->
                        CustomAccessibilityAction(label) { moves.add(label) }
                    },
                    onToggleTask = { completed++ },
                    onClick = { edited++ }
                )
            }
        }
        val check = rule.onNodeWithContentDescription("完成")
        val body = rule.onNodeWithText(task.title)
        val menu = rule.onNodeWithContentDescription("核对草稿 Draft的操作")
        val bounds = listOf(check, body, menu).map { it.getUnclippedBoundsInRoot() }
        bounds.forEach { assertTrue("实际命中区 $it", it.right - it.left >= 48.dp && it.bottom - it.top >= 48.dp) }
        assertTrue(bounds[0].right <= bounds[1].left && bounds[1].right <= bounds[2].left)
        assertEquals(Role.Button, body.fetchSemanticsNode().config[SemanticsProperties.Role])
        assertEquals(listOf("完成", task.title), check.fetchSemanticsNode().config[SemanticsProperties.ContentDescription])
        check.performClick()
        assertEquals(1, completed)
        assertEquals(0, edited)
        body.performClick()
        menu.performClick()
        rule.onNodeWithText("下移").assertIsDisplayed().performClick()
        rule.onNodeWithText("下移").assertDoesNotExist()
        assertEquals(listOf("下移"), moves)
        assertEquals(1, completed)
        assertEquals(1, edited)
    }

    @Test
    fun completedButUnselectedCanBeSelectedWithoutUndoingCompletion() {
        val selected = mutableStateOf(false)
        rule.setContent {
            MyApplicationTheme(ThemeMode.OLED) {
                TaskCard(
                    task = task.copy(isCompleted = true),
                    listThemeColor = 0xFF1E88E5L,
                    isSelected = selected.value,
                    isSelectionMode = true,
                    onToggleTask = { error("多选不能触发完成") },
                    onClick = { selected.value = !selected.value }
                )
            }
        }
        val row = rule.onNodeWithText(task.title)
        rule.onNodeWithContentDescription("完成").assertDoesNotExist()
        row.assertIsOff()
        assertEquals("已完成，未选中", row.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        row.performClick()
        row.assertIsOn().assertIsSelected()
        assertEquals("已完成，已选中", row.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        rule.onNodeWithContentDescription("核对草稿 Draft的操作").assertDoesNotExist()
    }
}
