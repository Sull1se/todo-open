import { arrange, byId, newList } from './model.mjs'

const retention = 30 * 24 * 60 * 60 * 1000

export function emptyState() {
  return {
    snapshot: {
      store: crypto.randomUUID(),
      revision: 0,
      lists: [newList('待办')],
      tasks: [],
      reminders: [],
    },
    items: [],
  }
}

function archive(before, next, items, now) {
  const lists = byId(next.lists)
  const tasks = byId(next.tasks)
  const groups = new Map()
  for (const [position, list] of before.lists.entries()) {
    if (!lists.has(list.id)) groups.set(list.id, { list, position, tasks: [] })
  }
  for (const [position, task] of before.tasks.entries()) {
    if (tasks.has(task.id)) continue
    const group = groups.get(task.listId) ?? { tasks: [] }
    group.tasks.push({ position, task })
    if (!group.list) groups.set(task.id, group)
  }
  const removed = new Map()
  for (const group of groups.values()) {
    group.id = crypto.randomUUID()
    group.expires = now + retention
    group.reminders = []
    for (const { task } of group.tasks) removed.set(task.id, group)
    items.unshift(group)
  }
  for (const reminder of before.reminders) removed.get(reminder.taskId)?.reminders.push(reminder)
}

function restore(next, items, request, now) {
  const index = items.findIndex((item) => item.id === request.restore)
  if (index < 0) throw Object.assign(new Error('expired'), { status: 404 })
  const [group] = items.splice(index, 1)
  if (group.list) next.lists.splice(group.position, 0, group.list)
  const lists = byId(next.lists)
  const pending = new Set()
  for (const { task, position } of group.tasks) {
    if (!lists.has(task.listId)) task.listId = request.listId
    if (!lists.has(task.listId)) throw Object.assign(new Error('choose_list'), { status: 409 })
    next.tasks.splice(position, 0, task)
    if (!task.isCompleted) pending.add(task.id)
  }
  for (const r of group.reminders) {
    if (r.at <= now || (request.enable && pending.has(r.taskId))) next.reminders.push(r)
  }
  arrange(next)
}

// Apply a command to an isolated copy. A stale tab may never replace newer data.
export function applyChange(state, command, now = Date.now()) {
  const { snapshot: previous } = state
  const base = command.base ?? command
  if (base.store !== previous.store || base.revision !== previous.revision) {
    const error = base.store !== previous.store ? 'wrong_store' : 'stale'
    throw Object.assign(new Error(error), { status: 409, snapshot: previous })
  }
  const items = structuredClone(state.items.filter((item) => item.expires > now))
  const { lists, tasks, reminders } = structuredClone(command.restore ? previous : command.next)
  const snapshot = {
    store: previous.store,
    revision: previous.revision + 1,
    lists,
    tasks,
    reminders,
  }
  if (command.restore) restore(snapshot, items, command, now)
  else archive(previous, snapshot, items, now)
  return { snapshot, items }
}

let connection
function openDatabase() {
  return new Promise((resolve, reject) => {
    const open = indexedDB.open('todo-local', 1)
    open.onupgradeneeded = () => open.result.createObjectStore('data')
    open.onerror = () => reject(open.error)
    open.onsuccess = () => {
      connection = open.result
      connection.onversionchange = () => {
        connection.close()
        connection = null
      }
      resolve(connection)
    }
  })
}

async function access(command) {
  const db = connection ?? (await openDatabase())
  return new Promise((resolve, reject) => {
    const tx = db.transaction('data', 'readwrite')
    const table = tx.objectStore('data')
    const read = table.get('current')
    let result, failure
    read.onsuccess = () => {
      try {
        const state = read.result ?? emptyState()
        const now = Date.now()
        result = command ? applyChange(state, command, now) : state
        const count = result.items.length
        result.items = result.items.filter((item) => item.expires > now)
        if (!read.result || command || count !== result.items.length) table.put(result, 'current')
      } catch (error) {
        failure = error
        tx.abort()
      }
    }
    tx.onabort = () => reject(failure ?? tx.error ?? new Error('offline'))
    tx.oncomplete = () => resolve(result)
  })
}

// Storage boundary for the UI. All calls are asynchronous and use complete snapshots.
export const store = {
  async snapshot(since) {
    const { snapshot } = await access()
    return snapshot.revision === since ? null : snapshot
  },
  async commit(command) {
    const { snapshot } = await access(command)
    return { snapshot, accepted: snapshot.revision }
  },
  async trash() {
    const { snapshot, items } = await access()
    return { items, store: snapshot.store, revision: snapshot.revision }
  },
}
