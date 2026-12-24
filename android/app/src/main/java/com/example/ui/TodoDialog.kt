package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import design0.platform.LocalD0
import design0.platform.d0DialogProperties
import design0.platform.d0Shadow
import design0.platform.d0Tween

/** Only terminal actions request an exit. Opening a child keeps the parent and its draft alive. */
internal class DialogActions(private val requestExit: (() -> Unit) -> Unit) {
    fun closing(action: () -> Unit): () -> Unit = { requestExit(action) }
}

@Composable
internal fun TodoDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable DialogActions.() -> Unit,
    dismissButton: (@Composable DialogActions.() -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: @Composable DialogActions.() -> Unit,
    dismissOnBack: Boolean = true,
    dismissOnOutside: Boolean = false,
    confirmBeforeDismiss: Boolean = false
) {
    val t = LocalD0.current
    val shape = MaterialTheme.shapes.extraLarge
    val progress = remember { Animatable(if (t.motionDurationNormal == 0) 1f else 0f) }
    var exit by remember { mutableStateOf<(() -> Unit)?>(null) }
    val actions = remember { DialogActions { callback -> if (exit == null) exit = callback } }
    val dismiss by rememberUpdatedState {
        if (exit == null) {
            if (confirmBeforeDismiss) onDismissRequest() else exit = onDismissRequest
        }
    }
    val outside by rememberUpdatedState(dismissOnOutside)
    Dialog(
        onDismissRequest = { if (dismissOnBack) dismiss() },
        properties = DialogProperties(
            dismissOnBackPress = dismissOnBack,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            scrimAlpha = d0DialogProperties().scrimAlpha
        )
    ) {
        val view = LocalView.current
        LaunchedEffect(view) {
            (view.parent as? DialogWindowProvider)?.window?.setWindowAnimations(0)
        }
        LaunchedEffect(exit, t.motion) {
            val finish = exit
            val target = if (finish == null) 1f else 0f
            val duration = if (finish == null) t.motionDurationNormal else t.motionDurationNormalExit
            if (duration == 0) progress.snapTo(target)
            else progress.animateTo(target, d0Tween(duration, if (finish == null) t.motionEasingEnter else t.motionEasingExit))
            finish?.invoke()
        }
        Box(
            Modifier.fillMaxSize().onEscape(dismissOnBack) { dismiss() }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (exit != null) event.changes.forEach { it.consume() }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = progress.value }
                    .background(t.colorScrim)
                    .pointerInput(Unit) { detectTapGestures { if (outside) dismiss() } }
            )
            BoxWithConstraints(
                Modifier.safeDrawingPadding().imePadding().padding(t.spaceFloatEdgeSafe)
                    .widthIn(max = t.sizeReadingMaxWidth)
            ) {
                // The shorter usable dimension may be reduced by a real split or the IME.
                // Keep a complete editable line and the action row in the viewport.
                val compact = maxHeight < 280.dp
                val spacing = if (compact) t.copy(density = design0.platform.D0Density.Compact) else t
                val vertical = if (compact) 0.dp else spacing.spaceCardPadding
                Surface(
                    modifier = Modifier.graphicsLayer {
                        alpha = progress.value
                        scaleX = t.motionScaleDialog + (1f - t.motionScaleDialog) * progress.value
                        scaleY = scaleX
                    }.d0Shadow(shape, t.shadowHigh),
                    shape = shape,
                    color = t.colorSurfaceFloat,
                    contentColor = t.colorTextBody,
                    border = BorderStroke(1.dp, t.colorStrokeFloatOnFloat),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = spacing.spaceCardPadding, vertical = vertical)) {
                        if (title != null) {
                            CompositionLocalProvider(LocalContentColor provides t.colorTextStrong) {
                                Box(Modifier.semantics { heading() }) {
                                    ProvideTextStyle(MaterialTheme.typography.titleLarge, title)
                                }
                            }
                            Spacer(Modifier.height(spacing.spaceRelated))
                        }
                        Box(Modifier.weight(1f, fill = false)) {
                            ProvideTextStyle(MaterialTheme.typography.bodyLarge) { actions.text() }
                        }
                        Spacer(Modifier.height(if (compact) spacing.spaceRelated else spacing.spaceGroup))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(t.spaceRelated, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(t.spaceRelated)
                        ) {
                            dismissButton?.invoke(actions)
                            actions.confirmButton()
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DialogAction(
    label: String,
    destructive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (destructive) {
        val tokens = LocalD0.current
        OutlinedButton(
            modifier = modifier,
            enabled = enabled,
            onClick = onClick,
            border = BorderStroke(1.dp, tokens.colorStrokeControl),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.colorStatusErrorText)
        ) { Text(label) }
    } else {
        TodoTextButton(modifier = modifier, enabled = enabled, onClick = onClick) { Text(label) }
    }
}

// Material defaults tint text actions with primary, which in this mapping is a fill.
@Composable
internal fun TodoTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        contentPadding = contentPadding,
        colors = ButtonDefaults.textButtonColors(contentColor = LocalD0.current.colorTextStrong),
        content = content
    )
}

@Composable
internal fun TodoOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val tokens = LocalD0.current
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        border = BorderStroke(1.dp, tokens.colorStrokeControl),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.colorTextStrong),
        content = content
    )
}
