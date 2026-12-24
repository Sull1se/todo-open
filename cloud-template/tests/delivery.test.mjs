import { test } from 'node:test'
import assert from 'node:assert/strict'
import { DatabaseSync } from 'node:sqlite'
import { randomUUID } from 'node:crypto'
import { Delivery, ntfyPublisher } from '../delivery.mjs'
import { TodoStore } from '../sync.mjs'
import { Identity } from '../identity.mjs'
import { newList, newTask } from '../../web/model.mjs'

const minute = 60_000
function setup(t, times = [1], publish) {
  const sql = new DatabaseSync(':memory:')
  t.after(() => sql.close())
  const store = new TodoStore(sql)
  const auth = new Identity(sql, 'http://localhost', randomUUID())
  const id = auth.grant('device', auth.issue('device', 86400000)).id
  const start = Math.floor(Date.now() / minute) * minute
  let now = start,
    sent = 0
  const deliver = () =>
    new Delivery(
      store,
      publish === false
        ? undefined
        : async () => {
            sent++
            return publish ? publish(sent) : 200
          },
      () => now
    )
  const delivery = deliver(),
    list = newList('隐私清单'),
    task = newTask(list.id, '不允许泄露的标题')
  const reminders = times.map((offset) => ({
    id: randomUUID(),
    taskId: task.id,
    phone: true,
    ntfy: true,
    at: start + offset * minute,
  }))
  const save = (change, source = 'browser:1') => {
    const base = store.read(),
      next = structuredClone(base)
    change(next)
    return store.apply({ id: randomUUID(), base, next }, source, now).snapshot
  }
  const initial = save((next) => Object.assign(next, { lists: [list], tasks: [task], reminders }))
  return {
    sql,
    auth,
    id,
    store,
    initial,
    delivery,
    deliver,
    reminders,
    save,
    at: (n) => {
      now = start + n * minute
    },
    sent: () => sent,
  }
}
test('ntfy transport only emits a constant private prompt and generic authenticated URL', async () => {
  const topic = 'a'.repeat(32)
  let calls = 0
  const post = ntfyPublisher(
    { topic, endpoint: 'https://push.example/', origin: 'https://todo.example' },
    async (url, request) => {
      calls++
      assert.equal(url, 'https://push.example/')
      assert.equal(request.method, 'POST')
      assert.equal(request.redirect, 'error')
      assert.deepEqual(JSON.parse(request.body), {
        topic,
        message: '你有一条待办提醒',
        click: 'https://todo.example/reminders',
      })
      return { status: 200 }
    }
  )
  assert.equal(await post({ title: '绝不发送', token: 'private' }), 200)
  assert.equal(calls, 1)
  const config = { topic, endpoint: 'https://push.example/', origin: 'https://todo.example' }
  assert.throws(() => ntfyPublisher({ ...config, topic: 'test' }))
  assert.throws(() => ntfyPublisher({ ...config, topic: topic + '/unexpected' }))
  assert.throws(() => ntfyPublisher({ ...config, endpoint: 'http://push.example/' }))
})
test('schedules are revision-bound and disappear when the device is revoked or reminder changes', (t) => {
  const {
    id,
    sql,
    delivery,
    reminders: [a],
    initial,
    save,
  } = setup(t, [1], false)
  const data = {
    store: initial.store,
    revision: initial.revision,
    items: [{ id: a.id, at: a.at, state: 'exact' }],
  }
  const status = () => delivery.status().items[0]
  assert.equal(status().phone, 'pending')
  assert.equal(status().ntfy, 'disabled')
  delivery.receipt(id, data)
  assert.equal(status().phone, 'exact')
  assert.throws(() =>
    delivery.receipt(id, { ...data, items: [{ ...data.items[0], at: a.at - 1 }] })
  )
  assert.equal(status().phone, 'exact')
  const changed = save((db) => {
    db.reminders[0].at += minute
  })
  assert.throws(
    () => delivery.receipt(id, data),
    (e) => e.status === 409
  )
  assert.equal(status().phone, 'pending')
  delivery.receipt(id, {
    ...data,
    revision: changed.revision,
    items: [{ id: a.id, at: a.at + minute, state: 'blocked' }],
  })
  assert.equal(status().phone, 'blocked')
  sql.prepare('DELETE FROM grants WHERE id=?').run(id)
  assert.equal(status().phone, 'pending')
  delivery.clean()
  assert.equal(sql.prepare('SELECT COUNT(*) AS n FROM schedules').get().n, 0)
})
test('rescheduling, cancellation, phone-only and completion invalidate old work', async (t) => {
  const { delivery, reminders, save, at, sent, deliver } = setup(t, [1, 2, 3, 4])
  await delivery.tick()
  save((db) => {
    db.reminders.find((r) => r.id === reminders[0].id).at += 4 * minute
    db.reminders.find((r) => r.id === reminders[1].id).ntfy = false
    db.reminders = db.reminders.filter((r) => r.id !== reminders[2].id)
  })
  at(3)
  await delivery.tick()
  assert.equal(sent(), 0)
  save((db) => {
    db.tasks[0].isCompleted = true
  })
  at(4)
  await delivery.tick()
  assert.equal(sent(), 0)
  assert.equal(delivery.status().items[0].phone, 'cancelled')
  save((db) => {
    db.tasks[0].isCompleted = false
  })
  await delivery.tick()
  assert.equal(sent(), 0)
  at(5)
  await Promise.all([delivery.tick(), delivery.tick()])
  assert.equal(sent(), 1)
  assert.equal(delivery.status().items.find((r) => r.id === reminders[0].id).ntfy, 'accepted')
  await deliver().tick()
  assert.equal(sent(), 1)
})
test('explicit service failures back off and stop after three attempts, uncertain responses never replay', async (t) => {
  const { delivery, sent, at } = setup(t, [1], (n) => (n === 1 ? 429 : 503))
  const state = () => delivery.status().items[0].ntfy
  at(1)
  await delivery.tick()
  assert.equal(state(), 'retry')
  await delivery.tick()
  assert.equal(sent(), 1)
  at(2)
  await delivery.tick()
  at(3)
  await delivery.tick()
  assert.equal(sent(), 2)
  at(4)
  await delivery.tick()
  assert.equal(state(), 'failed')
  at(90)
  await delivery.tick()
  assert.equal(sent(), 3)
  const failure = setup(t, [1], () => {
    throw new Error('timeout')
  })
  failure.at(1)
  await failure.delivery.tick()
  failure.at(30)
  await failure.deliver().tick()
  assert.equal(failure.sent(), 1)
  assert.equal(failure.delivery.status().items[0].ntfy, 'unknown')
})
test('a restart after claiming an event leaves an uncertain result, stale backlog sends one prompt', async (t) => {
  const { delivery, sent, at, sql, reminders, deliver } = setup(t, [1, 2, 3])
  const a = reminders[0]
  sql.prepare("INSERT INTO deliveries VALUES(?,?,'sending',1,0)").run(a.id, a.at)
  at(21)
  await deliver().tick()
  await delivery.tick()
  assert.equal(sent(), 1)
  assert.equal(delivery.status().items.find((r) => r.id === a.id).ntfy, 'unknown')
  assert.equal(delivery.status().items.filter((r) => r.ntfy === 'accepted').length, 2)
})
test('a phone coming back online after adding an expired reminder still syncs without a late alert', async (t) => {
  const { delivery, save, at, sent, initial } = setup(t, [])
  at(3)
  const change = (db) => {
    db.tasks[0].title = '离线补充'
    db.reminders.push({
      id: randomUUID(),
      at: initial.tasks[0].timestamp - (initial.tasks[0].timestamp % minute),
      taskId: db.tasks[0].id,
      phone: true,
      ntfy: true,
    })
  }
  assert.throws(
    () => save(change),
    (e) => e.status === 422
  )
  assert.equal(save(change, 'device:1').tasks[0].title, '离线补充')
  await delivery.tick()
  assert.equal(sent(), 0)
  assert.equal(delivery.status().items[0].ntfy, 'missed')
})
