import { test } from 'node:test'
import assert from 'node:assert/strict'
import { DatabaseSync } from 'node:sqlite'
import { randomUUID } from 'node:crypto'
import { TodoStore, merge, normalize, data } from '../sync.mjs'
import {
  newList,
  newTask,
  changeTask,
  changeList,
  arrange,
  reorder,
  moveTasks,
  markTasks,
} from '../../web/model.mjs'
const copy = structuredClone
const fixture = () => {
  const first = newList('工作', { completionMode: 1 }),
    second = newList('生活')
  const a = newTask(first.id, '材料'),
    b = newTask(second.id, '取件')
  return { lists: [first, second], tasks: [a, b], reminders: [] }
}
function setup(t) {
  const sql = new DatabaseSync(':memory:')
  t.after(() => sql.close())
  const store = new TodoStore(sql)
  const save = (base, next, id = randomUUID()) => store.apply({ id, base, next }, 'web', 100)
  const initial = save(store.read(), fixture()).snapshot
  return { store, save, initial }
}
test('flag, mixed reorder, mode changes and Android completion order', () => {
  const db = fixture()
  const [a, b] = db.tasks
  changeTask(db, b, { isFlagged: true })
  assert.deepEqual(db.tasks, [b, a])
  reorder(db.tasks, a.id, b.id)
  assert.deepEqual(db.tasks, [a, b])
  changeTask(db, b, { isCompleted: true })
  assert.equal(b.isFlagged, true)
  changeTask(db, a, { isFlagged: true })
  changeTask(db, a, { isCompleted: true })
  assert.equal(a.isFlagged, false)
  assert.deepEqual(db.tasks, [b, a])
  assert.throws(() => changeTask(db, a, { isFlagged: true }))
  changeList(db, db.lists[1], { completionMode: 1 })
  assert.deepEqual(db.tasks, [a, b])
  assert.equal(b.isFlagged, false)
  changeTask(db, b, { isCompleted: false })
  assert.deepEqual(db.tasks, [b, a])
})
test('bottom completion cannot be bypassed by an offline move or flag, independent edits survive review', (t) => {
  for (const action of ['move', 'flag']) {
    const { store, initial, save } = setup(t)
    const phone = copy(initial)
    phone.tasks[0].content = '离线正文'
    if (action === 'move') phone.tasks[0].listId = initial.lists[1].id
    else phone.tasks[0].isFlagged = true
    const done = copy(initial)
    changeTask(done, done.tasks[0], { isCompleted: true, title: '已核对' })
    const cloud = save(initial, done).snapshot
    const attempt = (prefer) =>
      store.apply(
        {
          id: randomUUID(),
          base: initial,
          next: phone,
          resolution: { revision: cloud.revision, prefer },
        },
        'device:1'
      )
    assert.throws(
      () => save(initial, phone),
      (e) => {
        const [conflict] = e.detail.conflicts
        assert.equal(conflict.field, 'completionMode')
        assert.equal(conflict.cloudLocked, true)
        assert.equal(conflict.base.isCompleted, false)
        assert.equal(conflict.remote.isCompleted, true)
        assert.equal(conflict.local.isFlagged, action === 'flag')
        assert.equal(conflict.local.listId, phone.tasks[0].listId)
        return e.status === 409
      }
    )
    assert.throws(() => attempt('local'), /conflict/)
    assert.deepEqual(store.read(), cloud)
    const applied = attempt('remote').snapshot
    assert.deepEqual(applied.tasks, [cloud.tasks[0], { ...cloud.tasks[1], content: '离线正文' }])
    assert.equal(applied.revision, cloud.revision + 1)
  }
})

test('phone completion against a new cloud flag requires an explicit choice, stay-in-place lists still merge', () => {
  const base = fixture()
  const done = copy(base)
  changeTask(done, done.tasks[0], { isCompleted: true, content: '手机备注' })
  const cloud = copy(base)
  cloud.tasks[0].isFlagged = true
  assert.throws(() => merge(base, done, cloud), /conflict/)
  assert.deepEqual(merge(base, done, cloud, 'local').tasks, done.tasks)
  assert.deepEqual(merge(base, done, cloud, 'remote').tasks, [
    { ...cloud.tasks[0], content: '手机备注' },
    cloud.tasks[1],
  ])
  const phone = copy(base)
  phone.tasks[1].isFlagged = true
  const other = copy(base)
  other.tasks[1].isCompleted = true
  assert.deepEqual(merge(base, phone, other).tasks[1], { ...other.tasks[1], isFlagged: true })
})

test('a concurrent list mode change must be reviewed before applying an incompatible completed flag', () => {
  const base = fixture()
  base.tasks[1].isCompleted = true
  const phone = copy(base)
  changeList(phone, phone.lists[1], { completionMode: 1 })
  const cloud = copy(base)
  changeTask(cloud, cloud.tasks[1], { isFlagged: true })
  for (const choice of [undefined, 'local', 'remote']) {
    assert.throws(
      () => merge(base, phone, cloud, choice),
      (e) => e.status === 409 && e.detail.conflicts.some((c) => c.field === 'incompatible')
    )
  }
  changeList(phone, phone.lists[1], { completionMode: 0 })
  assert.deepEqual(merge(base, phone, cloud).tasks, cloud.tasks)
})

test('batch moves keep relative flag order and preserve a mixed shared scope', () => {
  const db = fixture()
  const [a, b] = db.tasks
  const flagged = [
    newTask(a.listId, '甲', { isFlagged: true }),
    newTask(a.listId, '乙', { isFlagged: true }),
  ]
  db.tasks = [flagged[0], a, flagged[1], b]
  const before = db.tasks.slice()
  moveTasks(
    db,
    flagged.map((t) => t.id),
    b.listId
  )
  assert.deepEqual(db.tasks, before)
  const target = newList('独立', { showInSummary: false })
  db.lists.push(target)
  const c = newTask(target.id, '留在原位')
  db.tasks.push(c)
  moveTasks(db, [flagged[1].id, b.id, flagged[0].id], target.id)
  assert.deepEqual(db.tasks, [a, ...flagged, c, b])
})
test('retry after pairing again or renewing a browser session cannot duplicate or change a request', (t) => {
  const { store, initial } = setup(t)
  const next = copy(initial)
  next.tasks[0].title = '重试'
  const request = { id: randomUUID(), base: initial, next }
  store.apply(request, 'device:A')
  assert.equal(store.apply(request, 'device:B').replay, true)
  assert.throws(() => store.apply(request, 'browser:A'))
  request.next.tasks[1].title = '不同内容'
  assert.throws(() => store.apply(request, 'device:B'))
})
test('joining summary puts flags ahead and moves unflagged to end', () => {
  const db = fixture(),
    [a, b] = db.tasks
  const c = newTask(b.listId, '三', { isFlagged: true })
  changeList(db, db.lists[1], { showInSummary: false })
  changeTask(db, c, {})
  assert.deepEqual(db.tasks, [a, c, b])
  changeList(db, db.lists[1], { showInSummary: true })
  assert.deepEqual(db.tasks, [c, a, b])
})
test('field merge accepts same value, conflict retains both and prevents partial commit', (t) => {
  const { store, initial, save } = setup(t)
  const left = copy(initial),
    right = copy(initial)
  left.tasks[0].title = '新标题'
  right.tasks[0].content = '离线备注'
  save(initial, left)
  const result = save(initial, right)
  assert.equal(result.snapshot.tasks[0].content, '离线备注')
  assert.equal(result.snapshot.tasks[0].title, '新标题')
  right.tasks[0].title = '新标题'
  save(initial, right)
  right.tasks[0].title = '另一标题'
  right.tasks[1].isFlagged = true
  assert.throws(
    () => save(initial, right),
    (e) => e.status === 409 && e.detail.conflicts[0].field === 'title'
  )
  assert.equal(store.read().tasks[1].isFlagged, false)
})
test('duplicate delivery after lost response survives subsequent edits, forged base or reuse rejected', (t) => {
  const { store, initial, save } = setup(t)
  const left = copy(initial),
    request = randomUUID()
  left.tasks.push(newTask(left.lists[0].id, '新任务'))
  const first = save(initial, left, request)
  const right = copy(first.snapshot)
  right.tasks[2].title = '已改'
  save(first.snapshot, right)
  const replay = save(initial, left, request)
  assert.equal(replay.accepted, first.accepted)
  assert.equal(replay.replay, true)
  assert.equal(replay.snapshot.tasks.length, 3)
  assert.equal(replay.snapshot.tasks[2].title, '已改')
  assert.throws(() => save(initial, right, request), /request_id_reused/)
  assert.throws(() => save({ ...initial, lists: [] }, right))
  assert.throws(() => save({ ...initial, revision: 123 }, right), /unknown_base/)
  assert.throws(() => save({ ...initial, store: randomUUID() }, right), /wrong_store/)
  assert.equal(store.read().revision, 3)
})
test('concurrent independent inserts survive, order disagreements fail closed', (t) => {
  const { initial, save } = setup(t)
  const left = copy(initial),
    right = copy(initial)
  left.tasks.push(newTask(left.lists[0].id, '新条目'))
  right.tasks.unshift(newTask(right.lists[0].id, '插旗', { isFlagged: true }))
  save(initial, left)
  const db = save(initial, right).snapshot
  assert.deepEqual(
    db.tasks.map((t) => t.title),
    ['插旗', '材料', '取件', '新条目']
  )
  const a = copy(db),
    b = copy(db)
  a.tasks.reverse()
  b.tasks.push(b.tasks.shift())
  save(db, a)
  assert.throws(() => save(db, b), /conflict/)
})
test('delete never resurrects on stale update, group restore and expiry are transactional', (t) => {
  const { store, initial, save } = setup(t)
  const deleted = copy(initial),
    offline = copy(initial)
  deleted.lists.shift()
  deleted.tasks.shift()
  const after = save(initial, deleted).snapshot
  offline.tasks[0].title = '未发送'
  assert.throws(() => save(initial, offline), /conflict/)
  assert.throws(() => save(after, offline), /retired_id/)
  const [entry] = store.trash(101)
  assert.equal(entry.tasks.length, 1)
  const restore = { id: randomUUID(), restore: entry.id, revision: after.revision }
  const back = store.apply(restore, 'web', 102).snapshot
  assert.deepEqual(data(back), data(initial))
  assert.equal(store.apply(restore, 'web', 103).replay, true)
  save(back, deleted)
  assert.equal(store.trash(100 + 30 * 86400000).length, 0)
  assert.throws(() => save(store.read(), initial), /retired_id/)
})
test('reminders require unique future minutes, explicit channels and a live task', (t) => {
  const { initial, save, store } = setup(t)
  const next = copy(initial)
  const one = { id: randomUUID(), taskId: next.tasks[0].id, at: 60000, phone: true, ntfy: true }
  next.reminders.push(one)
  const done = copy(initial)
  done.tasks[0].isCompleted = true
  save(initial, arrange(done))
  assert.throws(() => save(initial, next), /conflict/)
  assert.equal(store.read().reminders.length, 0)
  assert.throws(() => normalize({ ...next, reminders: [one, { ...one, id: randomUUID() }] }))
  assert.throws(() => normalize({ ...next, reminders: [{ ...one, ntfy: false, phone: false }] }))
})
test('submitted snapshot is a valid rebase point for edits made during a push', (t) => {
  const { initial, save } = setup(t)
  const a = copy(initial),
    b = copy(initial)
  a.tasks[0].title = '电脑'
  b.tasks[0].content = '手机'
  save(initial, a)
  const ack = save(initial, b)
  const more = copy(b)
  more.tasks[0].content = '手机再编辑'
  const result = save({ ...b, revision: ack.accepted }, more)
  assert.equal(result.snapshot.tasks[0].title, '电脑')
  assert.equal(result.snapshot.tasks[0].content, '手机再编辑')
})
test('conflict review never replaces newer changes or unrelated fields', (t) => {
  const { initial, store, save } = setup(t)
  const local = copy(initial),
    cloud = copy(initial)
  local.tasks[0].title = '手机改名'
  cloud.tasks[0].title = '电脑改名'
  cloud.tasks[0].content = '电脑备注'
  save(initial, cloud)
  const resolve = (revision) =>
    store.apply(
      { id: randomUUID(), base: initial, next: local, resolution: { revision, prefer: 'local' } },
      'device'
    )
  assert.throws(() => resolve(initial.revision), /stale/)
  const merged = resolve(store.read().revision)
  assert.equal(merged.snapshot.tasks[0].title, '手机改名')
  assert.equal(merged.snapshot.tasks[0].content, '电脑备注')
})
test('initial upload stops if the cloud changed after preview', (t) => {
  const { store, initial } = setup(t)
  const empty = { ...initial, revision: 0, lists: [], tasks: [] }
  assert.throws(
    () => store.apply({ id: randomUUID(), base: empty, next: fixture(), initial: true }, 'device'),
    /initial_changed/
  )
  assert.deepEqual(store.read(), initial)
})

test('choosing the cloud keeps a group when a local deletion missed a new child', (t) => {
  const { initial, store, save } = setup(t)
  const deleted = copy(initial),
    changed = copy(initial)
  deleted.lists.shift()
  deleted.tasks.shift()
  changed.tasks.push(newTask(initial.lists[0].id, '同步之后新增'))
  const latest = save(initial, changed).snapshot
  assert.throws(
    () => save(initial, deleted),
    (e) => e.detail.conflicts.some((c) => c.field === 'parent' && c.id === changed.tasks[2].id)
  )
  const accepted = store.apply(
    {
      id: randomUUID(),
      base: initial,
      next: deleted,
      resolution: { revision: latest.revision, prefer: 'remote' },
    },
    'device:1'
  ).snapshot
  assert.deepEqual(data(accepted), data(latest))
  assert.deepEqual(store.trash(), [])
})

test('a deleted list never comes back through offline work, copies have new identities', (t) => {
  const { initial, store, save } = setup(t)
  const deleted = copy(initial),
    edited = copy(initial)
  deleted.lists.shift()
  deleted.tasks.shift()
  const cloud = save(initial, deleted).snapshot
  edited.tasks[0].content = '离线内容'
  edited.tasks.push(newTask(initial.lists[0].id, '新建'))
  edited.reminders.push({
    id: randomUUID(),
    taskId: edited.tasks[0].id,
    phone: true,
    ntfy: true,
    at: 60000,
  })
  assert.throws(() => save(initial, edited), /conflict/)
  const saved = newTask(initial.lists[1].id, edited.tasks[0].title, { content: '离线内容' })
  edited.tasks.push(saved)
  const result = store.apply(
    {
      id: randomUUID(),
      base: initial,
      next: edited,
      resolution: { revision: cloud.revision, prefer: 'remote' },
    },
    'device:1',
    105
  ).snapshot
  assert.deepEqual(result.tasks, [initial.tasks[1], saved])
  assert.deepEqual(result.reminders, [])
  assert.equal(store.trash(105).length, 1)
})

test('an offline alarm cannot silently reopen a completed task', (t) => {
  const { initial, store, save } = setup(t)
  const done = copy(initial),
    offline = copy(initial)
  done.tasks[0].isCompleted = true
  const cloud = save(initial, arrange(done)).snapshot
  offline.tasks[0].content = '保留正文'
  offline.reminders.push({
    id: randomUUID(),
    taskId: offline.tasks[0].id,
    at: 60000,
    ntfy: true,
    phone: false,
  })
  assert.throws(
    () => save(initial, offline),
    (e) => e.detail.conflicts[0].at === 60000
  )
  const result = store.apply(
    {
      id: randomUUID(),
      base: initial,
      next: offline,
      resolution: { revision: cloud.revision, prefer: 'remote' },
    },
    'device:1'
  ).snapshot
  assert.equal(result.tasks[1].content, '保留正文')
  assert.equal(result.tasks[1].isCompleted, true)
  assert.deepEqual(result.reminders, [])
})

test('restore needs the reviewed store, revision and destination, future alarms are opt-in', (t) => {
  const { initial, store, save } = setup(t)
  const next = copy(initial)
  next.reminders = [60000, 120000].map((at) => ({
    id: randomUUID(),
    taskId: next.tasks[0].id,
    at,
    phone: true,
    ntfy: true,
  }))
  const before = save(initial, next).snapshot
  const removed = copy(before)
  removed.tasks.shift()
  removed.reminders = []
  const after = save(before, removed).snapshot
  const [entry] = store.trash(102)
  const orphan = copy(after)
  orphan.lists.shift()
  const last = save(after, orphan).snapshot
  const restore = {
    id: randomUUID(),
    restore: entry.id,
    store: last.store,
    revision: last.revision,
    enable: true,
  }
  const retry = (patch = {}) => store.apply({ ...restore, ...patch }, 'device:1', 60000)
  assert.throws(() => retry({ store: randomUUID() }), /wrong_store/)
  assert.throws(() => retry({ revision: after.revision }), /stale/)
  assert.throws(() => retry({ enable: 1 }), /invalid_request/)
  assert.throws(() => retry(), /choose_list/)
  assert.deepEqual(store.read(), last)
  const destination = { listId: last.lists[0].id }
  const restored = retry(destination).snapshot
  assert.equal(restored.tasks[0].id, initial.tasks[0].id)
  assert.equal(restored.tasks[0].listId, last.lists[0].id)
  assert.deepEqual(
    restored.reminders.map((r) => r.at),
    [120000]
  )
  assert.equal(retry(destination).replay, true)
  assert.throws(() => retry({ ...destination, enable: false }), /request_id_reused/)
  assert.equal(store.read().revision, last.revision + 1)
  assert.equal(store.trash(60000).length, 1)
})

test('a move to a deleted list can be resolved without losing the edited text', (t) => {
  const { initial, store, save } = setup(t)
  const deleted = copy(initial)
  deleted.lists.shift()
  deleted.tasks.shift()
  const cloud = save(initial, deleted).snapshot
  const phone = copy(initial)
  phone.tasks[1].listId = initial.lists[0].id
  phone.tasks[1].content = '离线移动后补写'
  assert.throws(() => save(initial, phone), /conflict/)
  const accepted = store.apply(
    {
      id: randomUUID(),
      base: initial,
      next: phone,
      resolution: { revision: cloud.revision, prefer: 'remote' },
    },
    'device:1'
  ).snapshot
  assert.deepEqual(accepted.lists, cloud.lists)
  assert.deepEqual(accepted.tasks, [{ ...cloud.tasks[0], content: '离线移动后补写' }])
  assert.equal(phone.tasks[1].listId, initial.lists[0].id)
  // A response may arrive after another edit. The original submitted digest
  // must still be usable as the rebase point for the next request.
  const more = copy(phone)
  more.tasks[1].content = '又一处修改'
  const result = save({ ...phone, revision: accepted.revision }, more)
  assert.equal(result.snapshot.tasks[0].content, '又一处修改')
})

test('moving selected rows leaves the destination mix in place and rejects a missing or bottom row', () => {
  const db = fixture()
  const [a, b] = db.tasks
  const own = newList('独立', { showInSummary: false, completionMode: 1 })
  db.lists.push(own)
  const head = newTask(own.id, '原普通'),
    middle = newTask(own.id, '原插旗', { isFlagged: true }),
    end = newTask(own.id, '尾部'),
    done = newTask(own.id, '完成', { isCompleted: true })
  db.tasks.push(head, middle, end, done)
  a.isFlagged = true
  const before = copy(db)
  moveTasks(db, [middle.id, head.id], own.id)
  assert.deepEqual(db, before)
  assert.throws(() => moveTasks(db, [a.id, randomUUID()], own.id))
  assert.throws(() => moveTasks(db, [a.id, done.id], b.listId))
  assert.deepEqual(db, before)
  moveTasks(db, [b.id, middle.id, a.id], own.id)
  assert.deepEqual(db.tasks, [a, head, middle, end, b, done])
  assert.ok(db.tasks.every((t) => t.listId === own.id))
})

test('switching back to title and detail trims only blank boundary lines on the affected list', () => {
  const db = fixture()
  const [a, b] = db.tasks
  const list = db.lists[0]
  a.content = b.content = ' \n  正文  \n\n中间\n\t\n'
  changeList(db, list, { contentMode: 1 })
  assert.equal(a.content, b.content)
  changeList(db, list, { contentMode: 0 })
  assert.equal(a.content, '  正文  \n\n中间')
  assert.equal(b.content, ' \n  正文  \n\n中间\n\t\n')
})

test('a version-bound command can be replayed after a newer change but cannot be reused or merged', (t) => {
  const { store, initial, save } = setup(t)
  const next = copy(initial)
  changeTask(next, next.tasks[1], { isFlagged: true })
  const request = { id: randomUUID(), base: initial, next, requireCurrent: true }
  const accepted = store.apply(request, 'browser:one')
  const later = copy(accepted.snapshot)
  later.tasks[1].content = '另一端有输入'
  const latest = save(accepted.snapshot, later).snapshot
  const replay = store.apply(request, 'browser:two')
  assert.equal(replay.accepted, accepted.accepted)
  assert.deepEqual(replay.snapshot, latest)
  assert.equal(replay.replay, true)
  const undo = { ...request, id: randomUUID(), base: accepted.snapshot, next: initial }
  assert.throws(() => store.apply(undo, 'browser:two'), { status: 409, message: 'stale' })
  assert.throws(() => store.apply({ ...request, requireCurrent: false }, 'browser:one'), {
    status: 409,
    message: 'request_id_reused',
  })
  assert.throws(() => store.apply({ ...undo, requireCurrent: 1 }, 'browser:two'), { status: 400 })
  assert.deepEqual(store.read(), latest)
  assert.deepEqual(store.trash(), [])
})

test('an offline cleanup is stale when the cloud changed its bottom rule or summary membership', () => {
  for (const patch of [{ completionMode: 0 }, { showInSummary: false }]) {
    const base = fixture()
    const task = base.tasks[0]
    changeTask(base, task, { isCompleted: true })
    base.reminders.push({ id: randomUUID(), taskId: task.id, at: 60000, phone: true, ntfy: false })
    const offline = copy(base)
    offline.tasks.pop()
    offline.reminders = []
    offline.tasks[0].content = '独立修改'
    const remote = copy(base)
    changeList(remote, remote.lists[0], patch)
    for (const choice of [undefined, 'local']) {
      assert.throws(
        () => merge(base, offline, remote, choice),
        (e) =>
          e.status === 409 &&
          e.detail.conflicts.some(
            (c) => c.field === 'existence' && c.staleScope && c.id === task.id
          )
      )
    }
    const result = merge(base, offline, remote, 'remote')
    assert.deepEqual(result.reminders, base.reminders)
    assert.deepEqual(result.tasks.at(-1), task)
    assert.equal(result.tasks[0].content, '独立修改')
  }
})

test('offline sorting cannot silently lose a moved, removed or completed neighbor', () => {
  for (const action of ['moved', 'deleted', 'completed', 'mode', 'flagged']) {
    const base = fixture()
    const [a, b] = base.tasks
    const c = newTask(b.listId, '丙')
    base.tasks.push(c)
    const own = newList('单独', { showInSummary: false })
    base.lists.push(own)
    const offline = copy(base)
    reorder(offline.tasks, a.id, c.id)
    offline.tasks[0].content = '离线改过正文'
    const remote = copy(base)
    if (action === 'moved') moveTasks(remote, [a.id], own.id)
    if (action === 'deleted') remote.tasks.shift()
    if (action === 'completed') changeTask(remote, remote.tasks[0], { isCompleted: true })
    if (action === 'mode') changeList(remote, remote.lists[0], { completionMode: 0 })
    if (action === 'flagged') changeTask(remote, remote.tasks[0], { isFlagged: true })
    for (const choice of [undefined, 'local']) {
      assert.throws(
        () => merge(base, offline, remote, choice),
        (e) =>
          e.status === 409 && e.detail.conflicts.some((x) => x.field === 'order' && x.staleScope),
        action
      )
    }
    const result = merge(base, offline, remote, 'remote')
    remote.tasks.find((t) => t.id === b.id).content = '离线改过正文'
    assert.deepEqual(result, remote)
  }
})

test('an unrelated change in another scope or a new row does not block an offline sort', () => {
  const base = fixture()
  const [a, b] = base.tasks
  const own = newList('单独', { showInSummary: false })
  base.lists.push(own)
  base.tasks.push(newTask(own.id, '独立'))
  const offline = copy(base)
  reorder(offline.tasks, b.id, a.id)
  const remote = copy(base)
  remote.tasks[0].content = '保留正文'
  changeTask(remote, remote.tasks[2], { isCompleted: true })
  changeTask(remote, newTask(a.listId, '新增'), {})
  const result = merge(base, offline, remote)
  assert.deepEqual(
    result.tasks.map((t) => t.title),
    ['取件', '材料', '新增', '独立']
  )
  assert.equal(result.tasks[1].content, '保留正文')
  assert.equal(result.tasks[3].isCompleted, true)
})

test('batch status keeps mixed positions and appends only rows crossing the completed boundary', () => {
  const db = fixture()
  const [a, b] = db.tasks
  a.isFlagged = b.isFlagged = true
  const c = newTask(a.listId, '三')
  const hidden = newList('独立', { showInSummary: false, completionMode: 1 })
  const old = newTask(a.listId, '原完成', { isCompleted: true })
  const h = newTask(hidden.id, '隐藏')
  db.lists.push(hidden)
  db.tasks.push(c, old, h)
  markTasks(db, [c.id, b.id, old.id, a.id], true)
  assert.deepEqual(db.tasks, [b, old, a, c, h])
  assert.ok(db.tasks.slice(0, 4).every((t) => t.isCompleted))
  assert.deepEqual(
    db.tasks.filter((t) => t.isFlagged),
    [b]
  )
  assert.equal(h.isCompleted, false)
  const before = copy(db)
  markTasks(db, [a.id, b.id, c.id], true)
  assert.deepEqual(db, before)
  markTasks(db, [c.id, a.id, b.id], false)
  assert.deepEqual(db.tasks, [b, a, c, old, h])
  assert.deepEqual(
    db.tasks.filter((t) => t.isCompleted),
    [old]
  )
  assert.deepEqual(
    db.tasks.filter((t) => t.isFlagged),
    [b]
  )
  changeTask(db, b, { isCompleted: true })
  const moved = copy(db)
  moveTasks(moved, [b.id], a.listId)
  changeTask(db, b, { listId: a.listId })
  assert.deepEqual(db, moved)
  assert.deepEqual(db.tasks, [a, c, b, old, h])
  assert.equal(b.isFlagged, false)
  assert.equal(b.isCompleted, true)
})

test('a submitted rebase point is not a reviewed snapshot for a strict command', (t) => {
  const { initial, store, save } = setup(t)
  const edit = copy(initial),
    cloud = copy(initial)
  edit.tasks[0].content = '离线输入'
  cloud.tasks[1].title = '网页更名'
  save(initial, cloud)
  const current = save(initial, edit).snapshot
  const base = { ...edit, revision: current.revision }
  const next = copy(base)
  next.tasks.reverse()
  assert.throws(
    () => store.apply({ id: randomUUID(), base, next, requireCurrent: true }, 'device:1'),
    { status: 409, message: 'stale' }
  )
  assert.deepEqual(store.read(), current)
  assert.equal(save(base, next).snapshot.tasks[0].title, '网页更名')
})
