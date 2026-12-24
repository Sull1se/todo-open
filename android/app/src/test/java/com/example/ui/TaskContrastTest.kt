package com.example.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.todoColors
import design0.platform.D0Theme
import design0.platform.D0Tokens
import design0.platform.materialColors
import com.example.ui.theme.ListThemePalette
import com.example.ui.theme.swatchCheckColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskContrastTest {
    private fun ratio(a: Color, b: Color): Double {
        val x = a.luminance().toDouble() + 0.05
        val y = b.luminance().toDouble() + 0.05
        return maxOf(x, y) / minOf(x, y)
    }

    @Test
    fun originalCombinationsFail() {
        val selected = Color(0xFF353C4D) // Pre-migration selected background
        assertTrue(ratio(Color(0xFF9E9E9E), selected) < 4.5)
        assertTrue(ratio(Color(0xFFE53935), selected) < 3.0)
        for (index in listOf(3, 5)) assertTrue(ratio(Color.White, Color(ListThemePalette[index])) < 3.0)
    }

    @Test
    fun settingsHeadingsUseTextOnFloatingSurfaces() {
        for (theme in D0Theme.entries) {
            val tokens = D0Tokens(theme)
            if (theme != D0Theme.Light) {
                assertTrue("Primary fill must not be used as small text", ratio(tokens.materialColors().primary, tokens.colorSurfaceFloat) < 4.5)
            }
            assertTrue(ratio(tokens.colorTextStrong, tokens.colorSurfaceFloat) >= 4.5)
        }
    }

    @Test
    fun activeRedFlagStaysDistinctFromDeleteAndWorksAcrossSurfaces() {
        for (theme in D0Theme.entries) {
            val tokens = D0Tokens(theme)
            val flag = tokens.todoColors().flag
            assertEquals(if (theme == D0Theme.Light) Color(0xFFCC302D) else Color(0xFFFF8078), flag)
            assertTrue(flag != tokens.colorIconDanger)
            for (background in listOf(tokens.colorSurfaceCanvas, tokens.colorSurfaceFloat, tokens.colorSurfaceRecess)) {
                assertTrue("$theme / $background", ratio(flag, background) >= 3.0)
            }
            if (theme != D0Theme.Light) {
                assertTrue(ratio(Color(0xFFE53935), tokens.colorStateSelectedOnRaised) < 3.0)
            }
        }
    }

    @Test
    fun ordinarySelectedAndSimulatedPressMeetThresholds() {
        for (theme in D0Theme.entries) {
            val tokens = D0Tokens(theme)
            val colors = tokens.todoColors()
            val scheme = tokens.materialColors()
            for (selected in listOf(false, true)) {
                val surface = if (selected) colors.selectedCard else colors.card
                val foreground = if (selected) scheme.onSecondaryContainer else scheme.onSurface
                val completed = if (selected) scheme.onSecondaryContainer else colors.completedText
                for (alpha in listOf(0f, 0.12f)) {
                    val bg = foreground.copy(alpha = alpha).compositeOver(surface)
                    assertTrue("任务标题 ${colors.taskTitle} / $bg", ratio(colors.taskTitle, bg) >= 4.5)
                    assertTrue("完成文字 $completed / $bg", ratio(completed, bg) >= 4.5)
                    assertTrue("插旗 ${colors.flag} / $bg", ratio(colors.flag, bg) >= 3.0)
                }
            }
            for (value in ListThemePalette) {
                val color = Color(value)
                val check = swatchCheckColor(color)
                assertTrue("勾形 $check / $color", ratio(check, color) >= 3.0)
                assertTrue("外环 / 对话框", ratio(scheme.onSurface, scheme.surfaceContainerHigh) >= 3.0)
            }
        }
    }
}
