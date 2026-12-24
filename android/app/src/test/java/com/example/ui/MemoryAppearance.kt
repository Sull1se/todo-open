package com.example.ui

import kotlinx.coroutines.flow.MutableStateFlow

/** Deterministic fixture for screens unrelated to preference I/O. File-backed tests cover migration. */
internal class MemoryAppearance(initial: Appearance = Appearance(ThemeMode.SYSTEM)) : AppearanceSource {
    override val states = MutableStateFlow(initial)
    var writeFailure: Exception? = null
    override suspend fun save(mode: ThemeMode) {
        writeFailure?.let { throw it }
        states.value = Appearance(mode)
    }
    override fun retryRead() { states.value = states.value.copy(readFailed = false) }
}
