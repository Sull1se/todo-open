package com.example.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 卡片和提醒改变待办后，同进程的 ViewModel 使受影响的旧撤销记录失效。
 */
object ExternalTaskChanges {
    private val _taskIds = MutableSharedFlow<Int>(extraBufferCapacity = 64)
    val taskIds: SharedFlow<Int> = _taskIds.asSharedFlow()

    fun notifyChanged(taskId: Int) {
        _taskIds.tryEmit(taskId)
    }
}
