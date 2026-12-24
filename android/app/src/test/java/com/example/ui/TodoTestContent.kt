package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import com.example.ui.theme.MyApplicationTheme

/** Direct component tests need the same token provider as TodoApp and widget windows. */
internal fun ComposeContentTestRule.setTodoContent(content: @Composable () -> Unit) {
    setContent { MyApplicationTheme(content = content) }
}
