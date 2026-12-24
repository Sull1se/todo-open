import { byId } from '../web/model.mjs'
import { requireThat } from './sync.mjs'

const minute = 60000
const day = 24 * 60 * minute

// No task-bearing fields or identifiers are accepted by the external transport.
export function ntfyPublisher({ endpoint, topic, origin }, post = fetch) {
  const target = new URL(endpoint)
  const app = new URL(origin)
  requireThat(target.protocol === 'https:' && !target.username && !target.password && !target.hash)
  requireThat(app.protocol === 'https:' && app.origin === origin)
  requireThat(
    typeof topic === 'string' && /^[a-zA-Z0-9_-]{32,64}$/.test(topic),
    400,
    'invalid_topic'
  )
  return async ({ priority = 3 } = {}) => {
    requireThat(Number.isInteger(priority) && priority >= 1 && priority <= 5)
    const response = await post(target.href, {
      method: 'POST',
      redirect: 'error',
      signal: AbortSignal.timeout(10000),
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        topic,
        ...(priority === 3 ? {} : { priority }),
        message: '你有一条待办提醒',
        click: origin + '/reminders',
      }),
    })
    await response.body?.cancel()
    return response.status
  }
}

export class Delivery {
  constructor(store, publish, now = Date.now) {
    this.store = store
    this.sql = store.sql
    this.publish = publish
    this.now = now
    this.pending = null
    store.beforeCommit = (old, next, time) => this.changed(old, next, time)
    this.sql.exec(`
     CREATE TABLE IF NOT EXISTS deliveries (
       id TEXT NOT NULL, at INTEGER NOT NULL, state TEXT NOT NULL, attempts INTEGER NOT NULL,
       retry INTEGER NOT NULL, PRIMARY KEY(id,at)
     );
     CREATE TABLE IF NOT EXISTS schedules (
       device TEXT NOT NULL, id TEXT NOT NULL, at INTEGER NOT NULL, state TEXT NOT NULL,
       reported INTEGER NOT NULL, PRIMARY KEY(device,id)
     );
     CREATE TABLE IF NOT EXISTS snoozes (
       device TEXT NOT NULL, id TEXT NOT NULL, due INTEGER NOT NULL, PRIMARY KEY(device,id)
     );
     CREATE TRIGGER IF NOT EXISTS discard_snooze AFTER DELETE ON schedules
       BEGIN DELETE FROM snoozes WHERE device=OLD.device AND id=OLD.id; END;
   `)
    // A crash in the transport may have followed a successful POST. Never resend blindly.
    this.sql.prepare("UPDATE deliveries SET state='unknown' WHERE state='sending'").run()
  }
  changed(old, next, now) {
    const oldTasks = byId(old.tasks),
      oldAlarms = byId(old.reminders),
      current = byId(next.reminders),
      tasks = byId(next.tasks)
    const cancel = this.sql.prepare('DELETE FROM schedules WHERE id=?')
    for (const row of old.reminders) {
      const active = current.get(row.id)
      if (
        !active?.phone ||
        active.at !== row.at ||
        active.taskId !== row.taskId ||
        tasks.get(active.taskId).isCompleted
      )
        cancel.run(row.id)
    }
    // Offline edits arrive after the event. Keep the data but never issue a new past alert.
    const missed = this.sql.prepare("INSERT OR IGNORE INTO deliveries VALUES(?,?,'missed',0,0)")
    for (const row of next.reminders) {
      const prior = oldAlarms.get(row.id)
      if (
        row.ntfy &&
        row.at <= now &&
        (!prior?.ntfy ||
          prior.at !== row.at ||
          prior.taskId !== row.taskId ||
          oldTasks.get(row.taskId)?.isCompleted)
      ) {
        missed.run(row.id, row.at)
      }
    }
  }
  receipt(device, body) {
    const current = this.store.read()
    requireThat(body.store === current.store && body.revision === current.revision, 409, 'stale')
    const records = byId(current.reminders)
    requireThat(Array.isArray(body.items) && body.items.length <= records.size)
    const insert = this.sql.prepare('INSERT INTO schedules VALUES(?,?,?,?,?)')
    const snooze = this.sql.prepare('INSERT INTO snoozes VALUES(?,?,?)')
    const tasks = byId(current.tasks)
    this.store.transaction(() => {
      this.sql.prepare('DELETE FROM schedules WHERE device=?').run(device)
      const seen = new Set()
      for (const item of body.items) {
        const r = records.get(item?.id)
        requireThat(
          r?.phone &&
            r.at === item.at &&
            !tasks.get(r.taskId).isCompleted &&
            !seen.has(r.id) &&
            ['exact', 'approximate', 'blocked', 'posted', 'missed', 'snoozed'].includes(item.state)
        )
        if (item.due !== undefined) {
          requireThat(
            ['snoozed', 'posted', 'blocked', 'missed'].includes(item.state) &&
              Number.isSafeInteger(item.due) &&
              item.due > r.at &&
              item.due < 8640000000000000
          )
          snooze.run(device, r.id, item.due)
        }
        seen.add(r.id)
        insert.run(device, r.id, r.at, item.state, this.now())
      }
    })
    return { ok: true }
  }
  status() {
    const now = this.now(),
      snapshot = this.store.read()
    const tasks = byId(snapshot.tasks)
    const latest = this.sql
      .prepare(
        `SELECT s.id,s.at,s.state,s.reported,s.device,z.due FROM schedules s JOIN grants g ON s.device=g.id
     LEFT JOIN snoozes z ON s.device=z.device AND s.id=z.id
     WHERE g.kind='device' AND g.expires>? ORDER BY s.reported`
      )
      .all(now)
    const active = byId(snapshot.reminders)
    const phones = Map.groupBy(
      latest.filter((item) => active.get(item.id)?.at === item.at),
      (row) => row.id
    )
    const sent = this.sql.prepare('SELECT state FROM deliveries WHERE id=? AND at=?')
    return {
      revision: snapshot.revision,
      ntfyEnabled: !!this.publish,
      items: snapshot.reminders.map((r) => {
        const reports = phones.get(r.id) ?? [],
          device = reports.at(-1),
          done = tasks.get(r.taskId).isCompleted
        const android = device?.at === r.at ? device.state : 'pending'
        const ntfy = sent.get(r.id, r.at)?.state ?? (this.publish ? 'queued' : 'disabled')
        return {
          id: r.id,
          at: r.at,
          phone: r.phone ? (done ? 'cancelled' : android) : null,
          devices:
            !done && r.phone
              ? reports.map(({ device, state, due, reported }) => ({
                  device: device.slice(0, 8),
                  state,
                  ...(due === null ? {} : { due }),
                  reported,
                }))
              : [],
          ntfy: r.ntfy ? (done ? 'cancelled' : ntfy) : null,
        }
      }),
    }
  }
  async tick() {
    if (!this.publish || this.pending) return this.pending
    this.pending = this.deliver()
    try {
      await this.pending
    } finally {
      this.pending = null
    }
  }
  async deliver() {
    const now = this.now(),
      snapshot = this.store.read(),
      tasks = byId(snapshot.tasks)
    const lookup = this.sql.prepare(
      'SELECT state,attempts,retry FROM deliveries WHERE id=? AND at=?'
    )
    const due = snapshot.reminders
      .filter((r) => {
        if (!r.ntfy || r.at > now || tasks.get(r.taskId).isCompleted) return false
        const prior = lookup.get(r.id, r.at)
        return !prior || (prior.state === 'retry' && prior.retry <= now)
      })
      .sort((a, b) => a.at - b.at)
    if (!due.length) return
    // Batch stale backlog; a fresh notification still corresponds to just one occurrence.
    const batch =
      now - due[0].at > 15 * minute ? due.filter((r) => now - r.at > 15 * minute) : [due[0]]
    const claim = this.sql.prepare(`INSERT INTO deliveries VALUES(?,?,'sending',1,0)
     ON CONFLICT(id,at) DO UPDATE SET state='sending',attempts=attempts+1 WHERE state='retry' AND retry<=?`)
    this.store.transaction(() => {
      for (const r of batch) requireThat(claim.run(r.id, r.at, now).changes === 1, 409, 'claimed')
    })
    let status
    try {
      // Coalesced overdue alerts use the most urgent selected level.
      status = await this.publish({
        priority: batch.reduce((highest, r) => Math.max(highest, r.priority ?? 3), 1),
      })
    } catch {
      status = 0
    }
    this.store.transaction(() => {
      for (const r of batch) {
        const attempts = lookup.get(r.id, r.at).attempts
        const temporary = status === 429 || status >= 500
        const state =
          status === 0
            ? 'unknown'
            : status >= 200 && status < 300
              ? 'accepted'
              : temporary && attempts < 3
                ? 'retry'
                : 'failed'
        this.sql
          .prepare('UPDATE deliveries SET state=?,retry=? WHERE id=? AND at=?')
          .run(state, this.now() + attempts * minute, r.id, r.at)
      }
    })
  }
  clean() {
    const threshold = this.now() - 30 * day
    this.sql
      .prepare(
        "DELETE FROM schedules WHERE device NOT IN (SELECT id FROM grants) OR (at<? AND id NOT IN (SELECT json_extract(value,'$.id') FROM current_state,json_each(snapshot,'$.reminders')))"
      )
      .run(threshold)
    // Retain deduplication markers while a record can still be read from the active store.
    this.sql
      .prepare(
        "DELETE FROM deliveries WHERE at<? AND id NOT IN (SELECT json_extract(value,'$.id') FROM current_state,json_each(snapshot,'$.reminders'))"
      )
      .run(threshold)
  }
}
