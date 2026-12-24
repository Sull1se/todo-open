package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import design0.platform.D0Theme
import design0.platform.D0Tokens

/** 清单任务的激活状态色。独立于危险动作，跟随系统的桌面资源由 WidgetViewsTest 校验。 */
internal val D0Tokens.activeFlagColor: Color
    get() = when (theme) {
        D0Theme.Light -> Color(0xFFCC302D)
        D0Theme.Dark, D0Theme.Oled -> Color(0xFFFF8078)
    }

private val swatchDark = D0Tokens().colorTextStrong
private val swatchLight = D0Tokens().colorSurfaceRaised

/** 清单可选主题色（新建与设置共用），仅作色条与圆点标识，不承载文字。 */
val ListThemePalette: List<Long> = listOf(
    0xFFE53935L, 0xFF1E88E5L, 0xFF43A047L, 0xFFFFB300L, 0xFF8E24AAL, 0xFF00ACC1L
)

/** 清单不存在时的色条兜底色。 */
const val ListColorFallback: Long = 0xFFD3E3FDL

/** 从现有深色前景与白色中选对比度更高的一项，保持清单标识和外环不变。 */
internal fun swatchCheckColor(background: Color): Color {
    val luminance = background.luminance() + 0.05f
    val darkContrast = luminance / (swatchDark.luminance() + 0.05f)
    val whiteContrast = (swatchLight.luminance() + 0.05f) / luminance
    return if (darkContrast >= whiteContrast) swatchDark else swatchLight
}
