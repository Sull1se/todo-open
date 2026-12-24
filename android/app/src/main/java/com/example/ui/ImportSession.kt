package com.example.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.R
import com.example.data.transfer.BackupData
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun importErrorMessage(error: Throwable): Int = when (error) {
    is android.util.MalformedJsonException, is java.io.EOFException -> R.string.import_invalid
    is SecurityException, is IOException -> R.string.import_read_failed
    else -> R.string.import_invalid
}

internal data class ImportPreview(
    val backup: BackupData,
    val file: File,
    val lists: Int,
    val tasks: Int
)

internal sealed interface ImportState {
    data object Idle : ImportState
    data object Reading : ImportState
    data class Ready(val preview: ImportPreview) : ImportState
    data object Writing : ImportState
    data class Result(val message: Int, val lists: Int = 0, val tasks: Int = 0) : ImportState
}

/** 仅主线程接收 UI 事件。状态在发起协程前切换，配置重建不会启动第二份写入。 */
internal class ImportSession(
    private val scope: CoroutineScope,
    private val counts: suspend () -> Pair<Int, Int>,
    private val commit: suspend (BackupData, Boolean) -> Unit
) {
    var state by mutableStateOf<ImportState>(ImportState.Idle)
        private set

    private var reading: Job? = null

    fun prepare(read: suspend () -> Pair<BackupData, File>) {
        if (state != ImportState.Idle) return
        state = ImportState.Reading
        reading = scope.launch {
            var temp: File? = null
            try {
                val (backup, file) = read()
                temp = file
                ensureActive()
                val (lists, tasks) = counts()
                ensureActive()
                state = ImportState.Ready(ImportPreview(backup, file, lists, tasks))
            } catch (e: CancellationException) {
                temp?.delete()
                throw e
            } catch (e: Exception) {
                temp?.delete()
                if (!isActive) return@launch
                state = ImportState.Result(if (temp == null) importErrorMessage(e) else R.string.import_preview_failed)
            }
        }
    }

    fun dismiss() {
        when (val current = state) {
            ImportState.Reading -> reading?.cancel()
            is ImportState.Ready -> current.preview.file.delete()
            is ImportState.Result -> Unit
            else -> return
        }
        state = ImportState.Idle
    }

    fun submit(preview: ImportPreview, overwrite: Boolean) {
        if ((state as? ImportState.Ready)?.preview !== preview) return
        state = ImportState.Writing
        scope.launch {
            // 先使临时文件失效。即使进程重建时只找回旧预览路径，也不能重放已提交的内容。
            try {
                withContext(Dispatchers.IO) {
                    if (preview.file.exists() && !preview.file.delete()) throw IOException()
                }
                commit(preview.backup, overwrite)
                state = ImportState.Result(
                    if (overwrite) R.string.import_overwrite_done else R.string.import_append_done,
                    preview.backup.lists.size, preview.backup.tasks.size
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 事务外还有应用状态收尾，无法凭异常断言一定未写入。
                state = ImportState.Result(R.string.import_failed)
            }
        }
    }
}

/** 导出期间由 ViewModel 保存写入状态，配置重建不丢失完成或失败通知。 */
internal class ExportSession(private val scope: CoroutineScope) {
    var busy by mutableStateOf(false)
        private set
    var result by mutableStateOf<ImportState.Result?>(null)
        private set

    fun start(write: suspend () -> Pair<Int, Int>) {
        if (busy || result != null) return
        busy = true
        scope.launch {
            try {
                val (lists, tasks) = write()
                result = ImportState.Result(R.string.export_success, lists, tasks)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                result = ImportState.Result(R.string.export_failed)
            } finally {
                busy = false
            }
        }
    }

    fun consume(notice: ImportState.Result) {
        if (result === notice) result = null
    }
}
