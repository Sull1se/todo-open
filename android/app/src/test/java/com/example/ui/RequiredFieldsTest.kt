package com.example.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.example.data.TaskContentMode
import com.example.data.TaskList
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RequiredFieldsTest {
    @get:Rule val rule = createComposeRule()

    private val lists = listOf(
        TaskList(id = 1, name = "工作"),
        TaskList(id = 2, name = "随记", contentMode = TaskContentMode.MERGED)
    )

    private fun show(listId: Int? = 1) {
        rule.setContent {
            MyApplicationTheme {
                QuickAddTaskDialog(lists, listId, {}, {}) { _, _, _, _ -> error("Unexpected submit") }
            }
        }
    }

    @Test
    fun whitespaceIsExplainedAfterBlurAndClearedWhileCorrecting() {
        show()
        val title = rule.onNodeWithText("标题")
        title.performClick().performTextReplacement("   ")
        rule.onNodeWithText("保存").assertIsNotEnabled()
        val error = "请输入标题，不能只填空格"
        rule.onNodeWithText(error).assertDoesNotExist()
        rule.onNodeWithText("详细信息").performClick()
        title.assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, error))
        title.performTextReplacement("整理")
        rule.onNodeWithText(error).assertDoesNotExist()
        rule.onNodeWithText("保存").assertIsEnabled()
    }

    @Test
    fun switchingFormatsWithoutEditingPreservesDetailOnlyDraftAndBlankLines() {
        show()
        val notes = "草稿 A\n\n草稿 B\n"
        rule.onNodeWithText("详细信息").performTextReplacement(notes)
        rule.onNodeWithText("工作").performClick()
        rule.onNodeWithText("随记").performClick()
        rule.onNode(hasText("\n$notes")).assertExists()
        rule.onNodeWithText("随记").performClick()
        rule.onNode(hasText("随记") and SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)).assertIsSelected()
        rule.onNodeWithText("工作").performClick()
        rule.onNodeWithText(notes).assertExists()
        rule.onNodeWithText("保存").assertIsNotEnabled()
    }

    @Test
    fun aDeletedDefaultReassignsAnEmptyFormButKeepsEnteredMergedTextForReview() {
        val available = mutableStateOf(lists)
        val initial = mutableStateOf(1)
        var saved: Triple<Int, String, String>? = null
        rule.setContent {
            MyApplicationTheme {
                QuickAddTaskDialog(available.value, initial.value, {}, {}) { id, title, body, _ ->
                    saved = Triple(id, title, body)
                }
            }
        }
        rule.runOnIdle { initial.value = 2 }
        rule.onNodeWithText("随记").assertExists()
        rule.onNodeWithText("信息").performTextReplacement("保留内容\n第二行")
        rule.runOnIdle {
            available.value = lists.take(1)
            initial.value = 1
        }
        rule.onNodeWithText("保存").assertIsNotEnabled()
        rule.onNodeWithText("保留内容\n第二行").assertExists()
        rule.onNodeWithText("归属清单").performClick()
        rule.onNodeWithText("工作").performClick()
        rule.onNodeWithText("保存").assertIsEnabled().performClick()
        rule.waitForIdle()
        assertEquals(Triple(1, "保留内容", "第二行"), saved)
    }

    @Test
    fun missingOwnerBlocksSaveUntilAnExistingListIsChosen() {
        show(99)
        rule.onNodeWithText("标题").performTextReplacement("草稿")
        rule.onNodeWithText("保存").assertIsNotEnabled()
        rule.onNodeWithText("归属清单").performClick()
        rule.onNodeWithText("工作").performClick()
        rule.onNodeWithText("保存").assertIsEnabled()
    }
}
