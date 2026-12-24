package com.example.ui

import java.util.concurrent.atomic.AtomicInteger

// Keep reminder navigation from discarding a draft in another window.
internal object OpenEditors {
    private val count = AtomicInteger()
    fun hasOpenEdit() = count.get() > 0
    fun beginEdit() { count.incrementAndGet() }
    fun endEdit() { count.decrementAndGet() }
}
