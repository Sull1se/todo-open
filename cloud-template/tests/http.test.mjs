import { test } from 'node:test'
import assert from 'node:assert/strict'
import { randomUUID } from 'node:crypto'
import { start, authorizeMcp } from './fixture.mjs'
import { newList, newTask } from '../../web/model.mjs'

test('isolated owner, one-use device grant, polling, access separation and revocation', async (t) => {
  const { send, cookie, bootstrap } = await start(t)
  const web = { cookie: cookie() }
  assert.equal((await send('/api/v1/options', { setup: 'guess' })).status, 403)
  const {
    value: { ticket, register },
  } = await send('/api/v1/options', { setup: bootstrap })
  assert.equal(register, true)
  assert.equal((await send('/api/v1/verify', { ticket, response: {} })).status, 403)
  assert.equal((await send('/api/v1/verify', { ticket, response: {} })).status, 401)
  assert.equal((await send('/api/v1/snapshot')).status, 401)
  assert.equal(
    (await send('/api/v1/code', {}, { ...web, origin: 'https://foreign.example' })).status,
    403
  )
  const { code } = (await send('/api/v1/code', {}, web)).value
  const pair = await send('/api/v1/pair', { code })
  assert.equal(pair.status, 200)
  assert.equal((await send('/api/v1/pair', { code })).status, 401)
  const device = { authorization: 'Bearer ' + pair.value.token }
  assert.equal((await send('/api/v1/code', {}, device)).status, 403)
  assert.equal((await send('/mcp', { id: 1 }, device)).status, 401)
  const base = (await send('/api/v1/snapshot', undefined, device)).value
  const list = newList('工作')
  const next = { lists: [list], tasks: [newTask(list.id, '验收')], reminders: [] }
  assert.equal((await send('/api/v1/sync', { id: randomUUID(), base, next }, web)).status, 200)
  const receipt = { store: base.store, revision: 1, items: [] }
  assert.equal((await send('/api/v1/delivery')).status, 401)
  assert.equal((await send('/api/v1/schedule', receipt, web)).status, 403)
  assert.equal((await send('/api/v1/schedule', receipt, device)).status, 200)
  assert.equal((await send('/api/v1/delivery', undefined, web)).value.ntfyEnabled, false)
  const request = '/api/v1/snapshot?since=0&store=' + base.store
  assert.equal((await send(request, undefined, device)).value.tasks[0].title, '验收')
  assert.equal((await send(request.replace('since=0', 'since=1'), undefined, device)).status, 204)
  const { devices } = (await send('/api/v1/devices', undefined, web)).value
  await send('/api/v1/revoke', { id: devices[0].id }, web)
  assert.equal((await send('/api/v1/snapshot', undefined, device)).status, 401)
  await send('/api/v1/logout', {}, web)
  assert.equal((await send('/api/v1/snapshot', undefined, web)).status, 401)
})

async function link(t, scope) {
  return authorizeMcp(await start(t), scope)
}
test('OAuth + MCP round trip, confirmation invalidation and token rotation', async (t) => {
  const { call, rpc, web, send, refresh } = await link(t)
  assert.equal(
    (await rpc('initialize', { protocolVersion: '2025-06-18' })).value.result.protocolVersion,
    '2025-06-18'
  )
  assert.equal((await rpc('tools/list')).value.result.tools.length, 6)
  const first = (await call('todo_preview', { revision: 0, action: 'create_list', name: '工作' }))
    .structuredContent
  const ticket = new URL(first.confirmation).hash.slice(1)
  assert.equal((await call('todo_list', {})).structuredContent.lists.length, 0)
  assert.equal(
    (await send('/api/v1/confirm', { ticket, decision: 'apply' }, web)).value.accepted,
    1
  )
  const { lists, revision } = (await call('todo_list', {})).structuredContent
  const args = {
    requestId: randomUUID(),
    revision,
    listId: lists[0].id,
    title: '交材料',
    reminders: [{ at: '2090-01-03 09:00' }],
  }
  const created = (await call('todo_create', args)).structuredContent
  assert.equal(created.task.reminders[0].at, '2090-01-03 09:00')
  assert.equal((await call('todo_create', args)).structuredContent.replay, true)
  assert.equal((await call('todo_list', {})).structuredContent.count, 1)
  const taskId = created.task.id
  const preview = async (revision) =>
    (await call('todo_preview', { revision, action: 'delete', taskIds: [taskId] }))
      .structuredContent
  const old = await preview(2)
  assert.equal(old.applied, false)
  const change = await call('todo_update', {
    taskId,
    revision: 2,
    requestId: randomUUID(),
    content: '改了',
  })
  assert.equal(change.structuredContent.revision, 3)
  const apply = (p) =>
    send(
      '/api/v1/confirm',
      { ticket: new URL(p.confirmation).hash.slice(1), decision: 'apply' },
      web
    )
  assert.equal((await apply(old)).status, 409)
  assert.equal((await call('todo_get', { taskId })).structuredContent.task.content, '改了')
  const current = await preview(3)
  assert.equal((await apply(current)).status, 200)
  assert.equal((await apply(current)).status, 401)
  assert.equal((await call('todo_list', {})).structuredContent.count, 0)
  assert.equal((await send('/api/v1/trash', undefined, web)).value.items.length, 1)
  assert.equal((await send('/oauth/token', refresh)).status, 200)
  assert.equal((await send('/oauth/token', refresh)).status, 400)
  assert.equal((await rpc('tools/list')).status, 401)
})
test('MCP handles Beijing reminders by ID and requires a choice before re-enabling them', async (t) => {
  const { call, web, send } = await link(t)
  const first = (await call('todo_preview', { revision: 0, action: 'create_list', name: '测试' }))
    .structuredContent
  await send(
    '/api/v1/confirm',
    { ticket: new URL(first.confirmation).hash.slice(1), decision: 'apply' },
    web
  )
  const lists = (await call('todo_list', {})).structuredContent
  assert.match(lists.beijingTime, /^\d{4}-\d\d-\d\d \d\d:\d\d$/)
  const make = () => ({
    revision: 1,
    listId: lists.lists[0].id,
    title: '同名',
    requestId: randomUUID(),
    reminders: [{ at: '2099-08-18 08:00' }, { at: '2099-08-18 10:00', phone: false }],
  })
  const created = (await call('todo_create', make())).structuredContent.task
  const taskId = created.id
  assert.equal(created.reminders[0].ntfy, true)
  const firstId = created.reminders[0].id
  assert.equal(
    (await call('todo_create', { ...make(), revision: 2 })).structuredContent.revision,
    3
  )
  const rows = (await call('todo_list', { query: '同名' })).structuredContent
  assert.equal(rows.count, 2)
  const edit = (revision, fields) =>
    call('todo_reminder', { taskId, revision, requestId: randomUUID(), ...fields })
  const updated = (await edit(3, { reminderId: firstId, reminder: { at: '2099-08-18 09:00' } }))
    .structuredContent
  assert.equal(updated.task.reminders.find((r) => r.id === firstId).at, '2099-08-18 09:00')
  assert.equal((await edit(3, { reminderId: firstId, cancel: true })).isError, true)
  assert.equal(
    (await edit(4, { reminderId: firstId, cancel: true })).structuredContent.task.reminders.length,
    1
  )
  const mark = (revision, completed, fields = {}) =>
    call('todo_update', { revision, completed, taskId, requestId: randomUUID(), ...fields })
  await mark(5, true)
  assert.equal((await mark(6, false)).isError, true)
  assert.equal(
    (await mark(6, false, { enableReminders: false })).structuredContent.task.reminders.length,
    0
  )
  const other = (await call('todo_get', { taskId: rows.tasks.find((t) => t.id !== taskId).id }))
    .structuredContent
  assert.equal(other.task.reminders.length, 2)
})
test('read scope has no write capability, no permanent deletion tool', async (t) => {
  const { call } = await link(t, 'todo.read')
  assert.equal(
    (await call('todo_preview', { revision: 0, action: 'create_list', name: '无权' })).isError,
    true
  )
  assert.equal((await call('todo_purge', {})).isError, true)
  assert.equal((await call('todo_list', {})).structuredContent.lists.length, 0)
})

test('MCP batch previews preserve order and cannot be applied after cancellation or revocation', async (t) => {
  const { call, send, web, store } = await link(t)
  const list = newList('日用', { completionMode: 1 })
  const a = newTask(list.id, '同名', { isFlagged: true })
  const b = newTask(list.id, '同名')
  const c = newTask(list.id, '保留')
  const done = newTask(list.id, '原完成', { isCompleted: true })
  const alarm = {
    id: randomUUID(),
    taskId: b.id,
    at: Date.UTC(2099, 0, 1),
    phone: true,
    ntfy: false,
  }
  const next = { lists: [list], tasks: [a, b, c, done], reminders: [alarm] }
  const initial = store.apply(
    { id: randomUUID(), base: store.read(), next },
    'device:test'
  ).snapshot
  const args = { action: 'complete', revision: initial.revision, taskIds: [b.id, a.id] }
  const make = async (args) => (await call('todo_preview', args)).structuredContent
  const decide = (preview, decision) =>
    send(
      '/api/v1/confirm',
      {
        ticket: new URL(preview.confirmation).hash.slice(1),
        decision,
      },
      web
    )
  const cancel = await make(args)
  assert.deepEqual(
    cancel.changes.map(({ before }) => before.id),
    [a.id, b.id]
  )
  assert.equal(cancel.changes[1].before.reminders[0].at, '2099-01-01 08:00')
  assert.ok(cancel.changes.every(({ after }) => after.isCompleted && !after.isFlagged))
  assert.equal((await decide(cancel, 'cancel')).value.cancelled, true)
  assert.equal((await decide(cancel, 'apply')).status, 401)
  assert.deepEqual(store.read(), initial)
  const preview = await make(args)
  assert.equal((await decide(preview, 'apply')).value.accepted, initial.revision + 1)
  assert.equal((await decide(preview, 'apply')).status, 401)
  const current = store.read()
  assert.deepEqual(
    current.tasks.map((row) => row.id),
    [c.id, done.id, a.id, b.id]
  )
  const reopen = { ...args, revision: current.revision, action: 'reopen' }
  assert.equal((await call('todo_preview', reopen)).isError, true)
  const approved = await make({ ...reopen, enableReminders: false })
  assert.deepEqual(approved.changes[1].after.reminders, [])
  const { devices } = (await send('/api/v1/devices', undefined, web)).value
  const parent = devices.find((item) => item.kind === 'refresh')
  assert.equal((await send('/api/v1/revoke', { id: parent.id }, web)).status, 200)
  assert.equal((await decide(approved, 'apply')).status, 403)
  assert.deepEqual(store.read(), current)
})
