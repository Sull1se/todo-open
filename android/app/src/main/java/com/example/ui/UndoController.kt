package com.example.ui

import androidx.annotation.StringRes
import com.example.R
import com.example.data.UndoNeighbors
import com.example.data.UndoOrigin
import com.example.data.TaskPlacement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/** 撤销提示的动作类型；[labelRes] 为提示中显示的动作文字（字符串资源）。 */
enum class UndoActionType(@StringRes val labelRes: Int) {
    FLAG(R.string.undo_flagged),
    UNFLAG(R.string.undo_unflagged),
    COMPLETE(R.string.undo_completed)
}

data class UndoRecord(
    val eventId: Long,
    val taskId: Int,
    val taskTitle: String,
    val listId: Int,
    val originalMIndex: Int,
    val originalFlagged: Boolean,
    val originalCompleted: Boolean,
    val actionType: UndoActionType,
    val createdAt: Long = System.currentTimeMillis(),
    val expected: TaskPlacement? = null
)

class UndoController {
    private val idGenerator = AtomicLong(1)
    private val _undoRecords = MutableStateFlow<List<UndoRecord>>(emptyList())
    val undoRecords: StateFlow<List<UndoRecord>> = _undoRecords.asStateFlow()

    fun nextEventId(): Long = idGenerator.getAndIncrement()

    // 汇总页及其投影共用一个顺序；每个隐藏清单单独维护。只在有撤销机会时保留 ID。
    private val orders = mutableMapOf<Int, UndoOrder>()

    fun pushRecord(record: UndoRecord, origin: UndoOrigin) {
        invalidateTask(record.taskId)
        orders.getOrPut(origin.scopeId) { UndoOrder() }.move(origin.mainIds, record)
        _undoRecords.value = listOf(record.copy(expected = origin.expected)) + _undoRecords.value
    }

    internal fun pushCompletions(records: List<UndoRecord>, origin: UndoOrigin) {
        if (records.isEmpty()) return
        orders.getOrPut(origin.scopeId) { UndoOrder() }.complete(origin.mainIds, records)
        _undoRecords.value = records.asReversed() + _undoRecords.value
    }

    /** 先消费提示以防连点，事务成功后才将原位变回实际任务。 */
    suspend fun applyUndo(
        eventId: Long,
        write: suspend (UndoRecord, UndoNeighbors) -> Unit
    ): Boolean {
        val record = take(eventId) ?: return false
        val order = orders.values.first { it.contains(eventId) }
        var applied = false
        try {
            write(record, order.neighbors(record))
            applied = true
            return true
        } finally {
            retire(record, applied)
        }
    }

    private fun take(eventId: Long): UndoRecord? {
        val target = _undoRecords.value.find { it.eventId == eventId } ?: return null
        _undoRecords.value = _undoRecords.value.filterNot { it.eventId == eventId }
        return target
    }

    private fun retire(record: UndoRecord, restored: Boolean) {
        orders.entries.removeAll { (_, order) ->
            order.retire(record, restored)
            order.isEmpty()
        }
    }

    fun removeRecord(eventId: Long): UndoRecord? =
        take(eventId)?.also { retire(it, restored = false) }

    fun invalidateTask(taskId: Int) {
        _undoRecords.value.find { it.taskId == taskId }?.let { removeRecord(it.eventId) }
    }

    fun invalidateList(listId: Int) {
        _undoRecords.value.filter { it.listId == listId }.forEach { removeRecord(it.eventId) }
    }

    fun clearAll() {
        orders.clear()
        _undoRecords.value = emptyList()
    }
}

/**
 * 只保留一份主区 ID 顺序。移动时留下占位，原位相邻的两项即使先后移走也能按任意顺序还原。
 * 例如 A B C → B A [B] C → C B A [B] [C]。先撤 B 时 C 保持在首位。
 * 占位仅用于寻找相邻 ID，不把旧列表覆盖回数据库。
 */
private class UndoOrder {
    private data class Slot(val id: Int, val eventId: Long? = null)
    private var slots = mutableListOf<Slot>()

    fun contains(eventId: Long) = slots.any { it.eventId == eventId }
    fun isEmpty() = slots.none { it.eventId != null }

    fun move(before: List<Int>, record: UndoRecord) {
        align(before)
        val index = slots.indexOf(Slot(record.taskId))
        slots[index] = Slot(record.taskId, record.eventId)
        when (record.actionType) {
            UndoActionType.FLAG -> slots.add(0, Slot(record.taskId))
            UndoActionType.UNFLAG -> slots.add(Slot(record.taskId))
            UndoActionType.COMPLETE -> Unit
        }
    }

    // Keep one set of original positions for the whole transaction. Every
    // completion can still be undone independently, in either order.
    fun complete(before: List<Int>, records: List<UndoRecord>) {
        align(before)
        val events = records.associate { it.taskId to it.eventId }
        for ((i, slot) in slots.withIndex()) {
            val event = events[slot.id] ?: continue
            if (slot.eventId == null) slots[i] = Slot(slot.id, event)
        }
    }

    // 新增、删除或手动调整顺序时，沿用仍存在的相邻 ID，保留同一间隙内各占位的先后关系。
    private fun align(before: List<Int>) {
        if (slots.isEmpty()) {
            slots = before.mapTo(mutableListOf()) { Slot(it) }
            return
        }
        if (slots.mapNotNull { if (it.eventId == null) it.id else null } == before) return
        val live = before.toHashSet()
        val after = mutableMapOf<Int?, MutableList<Slot>>()
        var previous: Int? = null
        for (slot in slots) {
            if (slot.eventId != null) {
                after.getOrPut(previous) { mutableListOf() }.add(slot)
            } else if (slot.id in live) {
                previous = slot.id
            }
        }
        slots = mutableListOf()
        slots.addAll(after[null].orEmpty())
        for (id in before) {
            slots.add(Slot(id))
            slots.addAll(after[id].orEmpty())
        }
    }

    fun neighbors(record: UndoRecord): UndoNeighbors {
        val index = slots.indexOfFirst { it.eventId == record.eventId }
        fun adjacent(step: Int): Int? {
            var i = index + step
            while (i in slots.indices) {
                val slot = slots[i]
                if (slot.eventId == null && slot.id != record.taskId) return slot.id
                i += step
            }
            return null
        }
        return UndoNeighbors(adjacent(-1), adjacent(1))
    }

    fun retire(record: UndoRecord, restored: Boolean) {
        if (!contains(record.eventId)) return
        if (restored) {
            slots.remove(Slot(record.taskId))
            slots[slots.indexOfFirst { it.eventId == record.eventId }] = Slot(record.taskId)
        } else {
            slots.removeAll { it.eventId == record.eventId }
        }
    }
}
