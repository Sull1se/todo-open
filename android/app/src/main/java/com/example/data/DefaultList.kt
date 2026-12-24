package com.example.data

import android.content.SharedPreferences
import androidx.core.content.edit

private const val DEFAULT_LIST_KEY = "default_task_list_id"

/** 缺省时跟随清单排序，不把首项固化为偏好。仅在 Room 给出完整清单后校验。 */
internal fun SharedPreferences.readDefaultListId(lists: List<TaskList>): Int? {
    val id = getInt(DEFAULT_LIST_KEY, 0)
    if (id == 0) return null
    if (lists.any { it.id == id }) return id
    saveDefaultListId(null)
    return null
}

internal fun SharedPreferences.saveDefaultListId(id: Int?) {
    edit {
        if (id == null) remove(DEFAULT_LIST_KEY) else putInt(DEFAULT_LIST_KEY, id)
    }
}

/** 页面与卡片都传入按显示顺序排列的全部清单。仅在打开弹窗时预选。 */
internal fun resolveQuickAddDefaultListId(lists: List<TaskList>, pageId: Int, fixedId: Int?): Int? =
    lists.firstOrNull { it.id == pageId }?.id
        ?: lists.firstOrNull { it.id == fixedId }?.id
        ?: lists.firstOrNull()?.id
