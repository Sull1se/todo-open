package com.example.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

internal val TaskRowGap = 12.dp

/** 手势属于列表。自动滚动时，单行离开组合不能结束拖动。 */
internal class TaskDragState(private val list: LazyListState) {
    private class Held(val id: Int, val token: Long, val grip: Float, val height: Int, startY: Float) {
        var y by mutableFloatStateOf(startY)
        var moved = false
        fun top(viewport: Int) = (y - grip).coerceIn(0f, (viewport - height).coerceAtLeast(0).toFloat())
    }

    private var held by mutableStateOf<Held?>(null)
    val draggingId get() = held?.id

    fun translationY(id: Int): Float {
        val card = held?.takeIf { it.id == id } ?: return 0f
        val layout = list.layoutInfo
        val row = layout.visibleItemsInfo.firstOrNull { it.key == id } ?: return 0f
        return card.top(layout.viewportSize.height) - (row.offset - layout.viewportStartOffset)
    }

    @Composable
    fun Modifier.taskDragGestures(
        pageId: Int,
        enabled: Boolean,
        mainCount: Int,
        session: () -> DragSession?,
        start: (Int) -> Long?,
        move: (Int, Int) -> Unit,
        save: (Long) -> Unit,
        cancel: (Long) -> Unit
    ): Modifier {
        val count by rememberUpdatedState(mainCount)
        val current by rememberUpdatedState(session)
        val begin by rememberUpdatedState(start)
        val reorder by rememberUpdatedState(move)
        val finish by rememberUpdatedState(save)
        val abort by rememberUpdatedState(cancel)
        val haptics = LocalHapticFeedback.current
        val gap = with(LocalDensity.current) { TaskRowGap.roundToPx() }
        val edge = with(LocalDensity.current) { 48.dp.toPx() }

        // 手指停住后仍按帧推进。返回、换页或数据冲突使令牌失效，不能再换位或保存。
        LaunchedEffect(held) {
            val card = held ?: return@LaunchedEffect
            var previous = withFrameNanos { it }
            while (held === card) {
                val now = withFrameNanos { it }
                val active = current()?.takeIf { it.token == card.token }
                if (active == null || held !== card) {
                    if (held === card) held = null
                    break
                }
                if (card.moved) {
                    val seconds = (now - previous).coerceAtMost(32_000_000L) / 1_000_000_000f
                    val distance = scrollDistance(card, active.orderedMIds.size, edge, seconds)
                    if (distance != 0f) list.scrollBy(distance)
                    if (held === card && current()?.token == card.token) moveIfNeeded(card, active, reorder)
                }
                previous = now
            }
        }

        if (!enabled) return this
        return pointerInput(this@TaskDragState, pageId, gap) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val layout = list.layoutInfo
                val y = down.position.y + layout.viewportStartOffset
                val initial = layout.visibleItemsInfo.firstOrNull {
                    it.index < count && y >= it.offset && y < it.offset + it.size - gap
                } ?: return@awaitEachGesture
                val id = initial.key as? Int ?: return@awaitEachGesture
                val press = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                val row = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id && it.index < count }
                    ?: return@awaitEachGesture
                val token = begin(id) ?: return@awaitEachGesture
                val card = Held(id, token, y - row.offset, row.size - gap, press.position.y)
                held = card
                var released = false
                try {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    // 长按成立后先于列表滚动、左滑和点击处理；系统取消会送来已消费的抬起。
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.singleOrNull() ?: break
                        if (change.id != press.id || change.isConsumed) break
                        released = change.changedToUp()
                        change.consume()
                        if (released) break
                        card.y = change.position.y
                        card.moved = true
                        current()?.takeIf { it.token == token }?.let { moveIfNeeded(card, it, reorder) }
                    }
                } finally {
                    if (held === card) held = null
                    if (released) finish(token) else abort(token)
                }
            }
        }
    }

    private fun scrollDistance(card: Held, count: Int, edge: Float, seconds: Float): Float {
        val layout = list.layoutInfo
        val height = layout.viewportSize.height
        val band = minOf(edge, height / 2f)
        if (band <= 0f) return 0f
        val speed = when {
            card.y < band -> card.y / band - 1f
            card.y > height - band -> (card.y - height + band) / band
            else -> return 0f
        }
        val delta = speed.coerceIn(-1f, 1f) * height * 2.5f * seconds
        // 到主区末项就停止，不把卡片拖进已完成区。
        val last = layout.visibleItemsInfo.firstOrNull { it.index == count - 1 } ?: return delta
        return minOf(delta, (last.offset + last.size - layout.viewportEndOffset).coerceAtLeast(0).toFloat())
    }

    private fun moveIfNeeded(card: Held, session: DragSession, move: (Int, Int) -> Unit) {
        val layout = list.layoutInfo
        val ids = session.orderedMIds
        val from = ids.indexOf(card.id)
        if (from < 0) return
        val top = card.top(layout.viewportSize.height) + layout.viewportStartOffset
        val bottom = top + card.height
        fun LazyListItemInfo.center() = offset + size / 2f
        val rows = layout.visibleItemsInfo
        // 等上一轮重排完成布局，避免用旧索引重复换位。
        if (rows.any { it.index < ids.size && ids[it.index] != it.key }) return
        val target = rows.lastOrNull { it.index in (from + 1) until ids.size && it.center() <= bottom }
            ?: rows.firstOrNull { it.index < from && it.center() >= top }
            ?: return
        if (from == list.firstVisibleItemIndex || target.index == list.firstVisibleItemIndex) {
            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        }
        move(card.id, ids[target.index])
    }
}
