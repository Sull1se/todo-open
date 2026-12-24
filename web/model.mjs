// Wire order is the Room display order. Only the bottom section is reversed for display.
export const byId = (rows) => new Map(rows.map((row) => [row.id, row]))
export const listOf = (db, task) => db.lists.find((l) => l.id === task.listId)
export const bottom = (db, task) => task.isCompleted && listOf(db, task)?.completionMode === 1
export const scope = (list) => (list.showInSummary ? 'summary' : list.id)
export function groups(db) {
  const lists = byId(db.lists)
  const groups = new Map([['summary', []]])
  for (const l of db.lists) if (!l.showInSummary) groups.set(l.id, [])
  for (const task of db.tasks) groups.get(scope(lists.get(task.listId))).push(task)
  return groups
}

export function arrange(db) {
  const lists = byId(db.lists)
  db.tasks = Array.from(groups(db).values()).flatMap((rows) => {
    const main = [],
      done = []
    for (const t of rows) {
      if (t.isCompleted && lists.get(t.listId).completionMode === 1) {
        t.isFlagged = false
        done.push(t)
      } else main.push(t)
    }
    return main.concat(done)
  })
  return db
}
export function newList(name, fields = {}) {
  return {
    id: crypto.randomUUID(),
    name,
    themeColor: 0xffd3e3fd,
    completionMode: 0,
    contentMode: 0,
    showInSummary: true,
    timestamp: Date.now(),
    ...fields,
  }
}
export function newTask(listId, title, fields = {}) {
  return {
    id: crypto.randomUUID(),
    listId,
    title,
    content: '',
    isCompleted: false,
    isFlagged: false,
    timestamp: Date.now(),
    ...fields,
  }
}

export function changeList(db, list, fields) {
  if (list.contentMode === 1 && fields.contentMode === 0) {
    for (const task of db.tasks) {
      if (task.listId !== list.id) continue
      const lines = task.content.split(/\r\n?|\n/)
      const first = lines.findIndex((line) => line.trim())
      const last = lines.findLastIndex((line) => line.trim())
      task.content = first < 0 ? '' : lines.slice(first, last + 1).join('\n')
    }
  }
  if (fields.completionMode !== undefined && fields.completionMode !== list.completionMode) {
    const moving = db.tasks.filter((t) => t.listId === list.id && t.isCompleted)
    db.tasks = db.tasks.filter((t) => t.listId !== list.id || !t.isCompleted)
    for (const t of moving) t.isFlagged = false
    db.tasks.push(...moving)
    list.completionMode = fields.completionMode
    arrange(db)
  }
  if (!list.showInSummary && fields.showInSummary) {
    const moved = db.tasks.filter((t) => t.listId === list.id)
    db.tasks = [
      ...moved.filter((t) => t.isFlagged),
      ...db.tasks.filter((t) => t.listId !== list.id),
      ...moved.filter((t) => !t.isFlagged),
    ]
  }
  Object.assign(list, fields)
  arrange(db)
}

export function changeTask(db, task, patch) {
  const wasBottom = bottom(db, task)
  const flagChange = patch.isFlagged !== undefined && patch.isFlagged !== task.isFlagged
  if (wasBottom && flagChange) throw new Error('底部已完成待办不能插旗')
  const isNew = !db.tasks.includes(task)
  const oldScope = scope(listOf(db, task))
  if (wasBottom && patch.listId && patch.listId !== task.listId)
    throw new Error('请先取消完成再移动')
  const moving = patch.listId && patch.listId !== task.listId
  Object.assign(task, patch)
  if (
    isNew ||
    flagChange ||
    (!moving && wasBottom !== bottom(db, task)) ||
    oldScope !== scope(listOf(db, task))
  ) {
    db.tasks = db.tasks.filter((t) => t !== task)
    if (task.isFlagged && !bottom(db, task)) db.tasks.unshift(task)
    else db.tasks.push(task)
  }
  arrange(db)
}

// Cross-scope moves insert a block of flags at the head and a block of ordinary
// tasks at the tail. Repeated unshift would silently reverse the selected flags.
export function moveTasks(db, ids, listId) {
  const chosen = new Set(ids),
    moved = db.tasks.filter((t) => chosen.has(t.id)),
    target = db.lists.find((l) => l.id === listId)
  if (!target || moved.length !== chosen.size) throw new Error('待办或目标清单已改变')
  if (moved.some((t) => bottom(db, t))) throw new Error('请先取消完成再移动')
  const lists = byId(db.lists)
  const arriving = moved.filter((t) => scope(lists.get(t.listId)) !== scope(target))
  for (const task of moved) task.listId = listId
  if (arriving.length) {
    const incoming = new Set(arriving)
    const head = arriving.filter((t) => t.isFlagged && !bottom(db, t)),
      tail = arriving.filter((t) => !t.isFlagged || bottom(db, t))
    db.tasks = [...head, ...db.tasks.filter((t) => !incoming.has(t)), ...tail]
  }
  return arrange(db)
}

// Only items crossing the bottom boundary are appended. Reindex once, in
// storage order, including when the user selected rows in reverse order.
export function markTasks(db, ids, completed) {
  const selected = new Set(ids),
    lists = byId(db.lists)
  const kept = [],
    appended = []
  for (const task of db.tasks) {
    if (!selected.has(task.id) || task.isCompleted === completed) {
      kept.push(task)
      continue
    }
    task.isCompleted = completed
    if (lists.get(task.listId).completionMode === 1) {
      task.isFlagged = false
      appended.push(task)
    } else kept.push(task)
  }
  db.tasks = kept.concat(appended)
  return arrange(db)
}
export function pendingOnReopen(db, ids, now = Date.now()) {
  const tasks = byId(db.tasks)
  const chosen = new Set(ids)
  return db.reminders.filter(
    (r) => r.at > now && chosen.has(r.taskId) && tasks.get(r.taskId)?.isCompleted
  )
}
export function reorder(rows, from, to) {
  const i = rows.findIndex((t) => t.id === from),
    j = rows.findIndex((t) => t.id === to)
  if (i === -1 || j === -1 || i === j) return
  rows.splice(j, 0, rows.splice(i, 1)[0])
}
