package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import com.example.ui.ThemeMode
import design0.platform.D0Script
import design0.platform.D0Tokens
import design0.platform.Design0Theme
import design0.platform.LocalD0

/** Product roles that Material's ColorScheme cannot distinguish. */
@Immutable
data class TodoColors(
    val card: Color,
    val cardBorder: Color,
    val taskTitle: Color,
    val checkPressed: Color,
    val checkHover: Color,
    val selectedCard: Color,
    val flag: Color,
    val completedText: Color,
    val swipeFlagContainer: Color,
    val onSwipeFlagContainer: Color
)

internal fun D0Tokens.todoColors() = TodoColors(
    card = colorSurfaceRaised,
    cardBorder = colorStrokeWeakOnRaised,
    taskTitle = colorTextStrong,
    checkPressed = colorButtonPrimaryBgPressed,
    checkHover = colorButtonPrimaryBgHover,
    selectedCard = colorStateSelectedOnRaised,
    flag = activeFlagColor,
    completedText = colorTextSecondary,
    swipeFlagContainer = colorSurfaceRecess,
    onSwipeFlagContainer = colorTextStrong
)

private val LocalTodoColors = staticCompositionLocalOf { D0Tokens().todoColors() }

object TodoTheme {
    /** A-06 B. Match the resting card, swipe background and drag outline. */
    val taskShape: androidx.compose.ui.graphics.Shape
        @Composable
        get() = androidx.compose.material3.MaterialTheme.shapes.extraLargeIncreased

    val colors: TodoColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTodoColors.current
}

@Composable
fun MyApplicationTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val language = LocalConfiguration.current.locales[0].language
    val script = if (language in listOf("zh", "ja", "ko")) D0Script.Cjk else D0Script.Latin
    Design0Theme(preference = mode.preference, script = script) {
        CompositionLocalProvider(LocalTodoColors provides LocalD0.current.todoColors(), content = content)
    }
}
