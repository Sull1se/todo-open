package design0.platform

import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.DialogProperties
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class D0Preference { System, Light, Dark, Oled }

private val Context.design0Store by preferencesDataStore("design0")
private val preferenceKey = stringPreferencesKey("theme")

fun Context.d0Preferences() = applicationContext.design0Store.data.map { data ->
    D0Preference.entries.find { it.name == data[preferenceKey] } ?: D0Preference.System
}.catch { error ->
    if (error is IOException || error is SecurityException) emit(D0Preference.System) else throw error
}

suspend fun Context.saveD0Preference(value: D0Preference) {
    applicationContext.design0Store.edit { it[preferenceKey] = value.name }
}

fun D0Preference.resolve(dark: Boolean): D0Theme = when (this) {
    D0Preference.System -> if (dark) D0Theme.Dark else D0Theme.Light
    D0Preference.Light -> D0Theme.Light
    D0Preference.Dark -> D0Theme.Dark
    D0Preference.Oled -> D0Theme.Oled
}

val LocalD0 = compositionLocalOf<D0Tokens> { error("需要 Design0Theme") }

@Composable
fun Design0Theme(preference: D0Preference, script: D0Script, content: @Composable () -> Unit) {
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor
    val configuration = LocalConfiguration.current
    val tokens = D0Tokens(
        theme = preference.resolve(isSystemInDarkTheme()),
        script = script,
        window = d0Window(configuration.screenWidthDp.dp),
        input = if (configuration.touchscreen == Configuration.TOUCHSCREEN_NOTOUCH) D0Input.Fine else D0Input.Coarse,
        motion = if (scale == 0f) D0Motion.Reduce else D0Motion.NoPreference,
    )
    CompositionLocalProvider(LocalD0 provides tokens, LocalAbsoluteTonalElevation provides 0.dp,
        LocalTonalElevationEnabled provides false) {
        MaterialTheme(colorScheme = tokens.materialColors(), typography = tokens.materialTypography(),
            shapes = tokens.materialShapes(), content = content)
    }
}

@Composable
fun D0DensityRegion(density: D0Density, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalD0 provides LocalD0.current.copy(density = density), content = content)
}

fun D0Tokens.materialColors(): ColorScheme {
    val inverse = copy(theme = if (theme == D0Theme.Light) D0Theme.Dark else D0Theme.Light)
    val fixed = copy(theme = D0Theme.Light)
    return lightColorScheme(
        primary = colorButtonPrimaryBg, onPrimary = colorButtonPrimaryText,
        primaryContainer = colorStateSelectedAccentOnCanvas, onPrimaryContainer = colorTextStrong,
        secondary = colorTextStrong, onSecondary = colorSurfaceCanvas,
        secondaryContainer = colorSurfaceRaised, onSecondaryContainer = colorTextStrong,
        tertiary = colorTextBody, onTertiary = colorSurfaceCanvas,
        tertiaryContainer = colorSurfaceRecess, onTertiaryContainer = colorTextStrong,
        background = colorSurfaceCanvas, onBackground = colorTextBody,
        surface = colorSurfaceCanvas, onSurface = colorTextBody,
        surfaceVariant = colorSurfaceRecess, onSurfaceVariant = colorTextSecondary,
        surfaceTint = Color.Transparent, inverseSurface = inverse.colorSurfaceCanvas,
        inverseOnSurface = inverse.colorTextBody, inversePrimary = inverse.colorAccentLink,
        error = colorStatusErrorText, onError = colorSurfaceCanvas,
        errorContainer = colorStatusErrorBgOnCanvas, onErrorContainer = colorStatusErrorText,
        outline = colorStrokeControl, outlineVariant = colorStrokeWeakOnCanvas, scrim = colorScrim,
        surfaceBright = colorSurfaceFloat, surfaceDim = colorSurfaceDeepRecess,
        surfaceContainerLowest = colorSurfaceDeepRecess, surfaceContainerLow = colorSurfaceRecess,
        surfaceContainer = colorSurfaceCanvas, surfaceContainerHigh = colorSurfaceRaised,
        surfaceContainerHighest = colorSurfaceFloat,
        primaryFixed = fixed.colorButtonPrimaryBg, primaryFixedDim = fixed.colorButtonPrimaryBgPressed,
        onPrimaryFixed = fixed.colorButtonPrimaryText, onPrimaryFixedVariant = fixed.colorButtonPrimaryText,
        secondaryFixed = fixed.colorSurfaceRaised, secondaryFixedDim = fixed.colorSurfaceCanvas,
        onSecondaryFixed = fixed.colorTextStrong, onSecondaryFixedVariant = fixed.colorTextSecondary,
        tertiaryFixed = fixed.colorSurfaceRecess, tertiaryFixedDim = fixed.colorSurfaceDeepRecess,
        onTertiaryFixed = fixed.colorTextStrong, onTertiaryFixedVariant = fixed.colorTextSecondary,
    )
}

fun D0Tokens.materialShapes() = Shapes(
    extraSmall = RoundedCornerShape(radiusXs), small = RoundedCornerShape(radiusSm),
    medium = RoundedCornerShape(radiusMd), large = RoundedCornerShape(radiusLg),
    extraLarge = RoundedCornerShape(radiusXl), largeIncreased = RoundedCornerShape(radiusXl),
    extraLargeIncreased = RoundedCornerShape(radius2xl), extraExtraLarge = RoundedCornerShape(radius2xl),
)

fun d0InnerRadius(outer: Dp, inset: Dp) = maxOf(0.dp, outer - inset)

fun Modifier.d0Shadow(shape: Shape, value: D0Shadow): Modifier =
    if (value.color.alpha == 0f || value.blur == 0.dp) this
    else dropShadow(shape, Shadow(radius = value.blur, color = value.color,
        spread = value.spread, offset = DpOffset(value.x, value.y)))

// 宿主自行绘制 colorScrim 时关闭系统 dim。
fun d0DialogProperties() = DialogProperties(scrimAlpha = 0f)
fun <T> d0Tween(duration: Int, easing: Easing) = tween<T>(durationMillis = duration, easing = easing)

@Composable
fun d0IconPainter(drawable: Int): androidx.compose.ui.graphics.painter.Painter {
    val resources = LocalResources.current
    val host = LocalContext.current.theme
    val mask = remember(resources, host) {
        resources.newTheme().apply { setTo(host); applyStyle(R.style.D0IconMask, true) }
    }
    val vector = remember(drawable, mask, LocalConfiguration.current) {
        ImageVector.vectorResource(mask, resources, drawable)
    }
    return rememberVectorPainter(vector)
}
