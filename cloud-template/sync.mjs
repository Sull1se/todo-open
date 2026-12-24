import { createHash, randomUUID } from 'node:crypto'
import { isDeepStrictEqual as equal } from 'node:util'
import { arrange, byId, groups } from '../web/model.mjs'

export class Problem extends Error {
  constructor(status, code, detail = {}) {
    super(code)
    this.status = status
    this.detail = detail
  }
}
export function requireThat(ok, status = 400, code = 'invalid_request', detail) {
  if (!ok) throw new Problem(status, code, detail)
}
export const uuid = (v) =>
  typeof v === 'string' && /^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/.test(v)
export const hash = (value) => createHash('sha256').update(value).digest('base64url')
const integer = (v) => Number.isSafeInteger(v) && v >= 0
const bool = (v) => typeof v === 'boolean'
const text = (v) => typeof v === 'string' && v.length <= 262144 && v.isWellFormed()
const label = (v) => text(v) && v.trim().length > 0
const mode = (v) => v === 0 || v === 1
const schemas = {
  lists: {
    id: uuid,
    name: label,
    themeColor: (v) => integer(v) && v <= 0xffffffff,
    completionMode: mode,
    contentMode: mode,
    showInSummary: bool,
    timestamp: integer,
  },
  tasks: {
    id: uuid,
    listId: uuid,
    title: label,
    content: text,
    isCompleted: bool,
    isFlagged: bool,
    timestamp: integer,
  },
  reminders: {
    id: uuid,
    taskId: uuid,
    at: (v) => integer(v) && v % 60000 === 0 && v < 8640000000000000,
    phone: bool,
    ntfy: bool,
  },
}
export const kinds = Object.keys(schemas)
export const data = ({ lists, tasks, reminders }) => ({ lists, tasks, reminders })
export function normalize(input) {
  const ids = new Set(),
    db = {}
  for (const [kind, schema] of Object.entries(schemas)) {
    requireThat(Array.isArray(input?.[kind]) && input[kind].length <= 30000)
    db[kind] = input[kind].map((row) => {
      const priority = kind === 'reminders' && Object.hasOwn(row ?? {}, 'priority')
      requireThat(
        row &&
          Object.keys(row).length === Object.keys(schema).length + Number(priority) &&
          !ids.has(row.id)
      )
      ids.add(row.id)
      const result = {}
      for (const [key, test] of Object.entries(schema)) {
        requireThat(test(row[key]))
        result[key] = row[key]
      }
      // Keep v1 field order and omit the default so old receipt digests still match.
      if (priority) {
        requireThat(integer(row.priority) && row.priority >= 1 && row.priority <= 5)
        if (row.priority !== 3) result.priority = row.priority
      }
      return result
    })
  }
  const lists = byId(db.lists),
    tasks = byId(db.tasks),
    times = new Set()
  for (const t of db.tasks) {
    const list = lists.get(t.listId)
    requireThat(list && !(t.isCompleted && t.isFlagged && list.completionMode === 1))
  }
  for (const a of db.reminders) {
    const key = a.taskId + '/' + a.at
    requireThat(tasks.has(a.taskId) && (a.phone || a.ntfy) && !times.has(key))
    times.add(key)
  }
  db.reminders.sort((a, b) => (a.id < b.id ? -1 : 1))
  return arrange(db)
}

// Merge relative order only inside one Android scope. A simultaneous reorder of
// shared items must be reviewed. Inserts from the other side keep their anchors.
function mergeOrder(base, local, remote, index, area, conflicts, prefer, keepCloudOrder = false) {
  const original = byId(base),
    left = byId(local),
    right = byId(remote)
  const common = (rows) =>
    rows
      .filter((r) => original.has(r.id) && left.has(r.id) && right.has(r.id) && index.has(r.id))
      .map((t) => t.id)
  const before = common(base),
    a = common(local),
    b = common(remote)
  let moved = !keepCloudOrder && !equal(before, a)
  if (moved && !equal(before, b) && !equal(a, b)) {
    if (prefer) moved = prefer === 'local'
    else conflicts.push({ area, field: 'order', base: before, local: a, remote: b })
  }
  const first = moved ? local : remote,
    other = moved ? remote : local
  const anchors = byId(first)
  const out = [],
    inserts = new Map()
  let pending = []
  for (const { id } of other) {
    if (!index.has(id)) continue
    if (anchors.has(id)) {
      if (pending.length) inserts.set(id, pending)
      pending = []
    } else pending.push(index.get(id))
  }
  for (const { id } of first)
    if (index.has(id)) {
      if (inserts.has(id)) out.push(...inserts.get(id))
      out.push(index.get(id))
    }
  out.push(...pending)
  for (const row of out) index.delete(row.id)
  if (index.size) conflicts.push({ area, field: 'scope' })
  return out
}

// If a local group deletion conflicts with edits or new descendants in the
// cloud, accepting the cloud keeps the whole group, not just the edited row.
function keepChangedGroups(base, local, remote, retained) {
  const original = Object.fromEntries(kinds.map((k) => [k, byId(base[k])]))
  const left = Object.fromEntries(kinds.map((k) => [k, byId(local[k])]))
  const keepLists = new Set(),
    keepTasks = new Set(retained)
  for (const alarm of remote.reminders)
    if (!left.tasks.has(alarm.taskId) && !equal(original.reminders.get(alarm.id), alarm))
      keepTasks.add(alarm.taskId)
  for (const task of remote.tasks) {
    if (
      (!left.tasks.has(task.id) || !left.lists.has(task.listId)) &&
      !equal(original.tasks.get(task.id), task)
    )
      keepTasks.add(task.id)
    if (!left.lists.has(task.listId) && keepTasks.has(task.id)) keepLists.add(task.listId)
  }
  for (const list of remote.lists)
    if (!left.lists.has(list.id) && !equal(original.lists.get(list.id), list))
      keepLists.add(list.id)
  for (const task of remote.tasks)
    if (keepLists.has(task.listId) && !left.tasks.has(task.id)) keepTasks.add(task.id)
  return {
    lists: keepLists,
    tasks: keepTasks,
    reminders: new Set(remote.reminders.filter((r) => keepTasks.has(r.taskId)).map((r) => r.id)),
  }
}

// A concurrent completion in a bottom section locks both the destination and
// the flag. Treat these three fields together, leaving independent text intact.
function reconcilePlacement(base, local, remote, merged, conflicts, prefer) {
  const resolved = new Set()
  const states = [base, local, remote].map((db) => ({
    tasks: byId(db.tasks),
    lists: byId(db.lists),
  }))
  const lists = byId(merged.lists)
  const locked = (task, index) => task.isCompleted && index.get(task.listId)?.completionMode === 1
  const placement = ({ listId, isCompleted, isFlagged }) => ({ listId, isCompleted, isFlagged })
  merged.tasks = merged.tasks.map((task) => {
    const [before, phone, cloud] = states.map((s) => s.tasks.get(task.id))
    if (!before || !phone || !cloud) return task
    const cloudLocked = locked(cloud, states[2].lists)
    const movedOrFlagged = (edit, other) =>
      (edit.listId !== before.listId && edit.listId !== other.listId) ||
      (edit.isFlagged && !before.isFlagged)
    const clash =
      !locked(before, states[0].lists) &&
      ((cloudLocked && movedOrFlagged(phone, cloud)) ||
        (locked(phone, states[1].lists) && movedOrFlagged(cloud, phone)))
    if (!clash && !(task.isFlagged && locked(task, lists))) return task
    // A newly edited list rule can invalidate a completed flag. Choosing just
    // the task must never silently undo a list-wide setting.
    const needsListReview = [phone, cloud].some((side) => side.isFlagged && locked(side, lists))
    // An old offline move must not reopen an already completed cloud task.
    const chosen = prefer === 'remote' ? cloud : prefer === 'local' && !cloudLocked ? phone : null
    if (!needsListReview && chosen && lists.has(chosen.listId)) {
      resolved.add(task.id)
      return { ...task, ...placement(chosen) }
    }
    conflicts.push({
      area: 'tasks',
      id: task.id,
      field: needsListReview ? 'incompatible' : 'completionMode',
      cloudLocked,
      base: placement(before),
      local: placement(phone),
      remote: placement(cloud),
    })
    return task
  })
  return resolved
}

// Offline devices send snapshots, not drag coordinates. Only rows whose
// membership and state were unchanged locally can express a manual reorder.
// Check both sides of each crossing before the ordinary merge drops missing IDs.
function changedScopes(base, local, remote) {
  const [original, edited, cloud] = [base, local, remote].map((db) => ({
    lists: byId(db.lists),
    tasks: byId(db.tasks),
    scopes: groups(db),
  }))
  const retained = new Set(),
    keepOrder = new Set(),
    conflicts = []
  const sameRules = (a, b) =>
    a?.completionMode === b?.completionMode && a?.showInSummary === b?.showInSummary
  const unchanged = (task, state) => {
    const row = state.tasks.get(task.id)
    return (
      row &&
      row.listId === task.listId &&
      row.isCompleted === task.isCompleted &&
      row.isFlagged === task.isFlagged &&
      sameRules(original.lists.get(task.listId), state.lists.get(row.listId))
    )
  }
  for (const [area, rows] of original.scopes) {
    const before = []
    for (const task of rows) {
      const list = original.lists.get(task.listId)
      if (task.isCompleted && list.completionMode === 1) {
        // An offline cleanup cannot be distinguished from deleting this bottom
        // row by hand. A changed list rule requires review in either case.
        const latest = cloud.tasks.get(task.id)
        if (
          latest &&
          !edited.tasks.has(task.id) &&
          edited.lists.has(list.id) &&
          !sameRules(list, cloud.lists.get(latest.listId))
        ) {
          retained.add(task.id)
          conflicts.push({
            area: 'tasks',
            id: task.id,
            field: 'existence',
            staleScope: true,
            base: task,
            local: null,
            remote: latest,
          })
        }
      } else if (unchanged(task, edited)) before.push(task.id)
    }
    if (before.length < 2) continue
    const ranks = new Map(before.map((id, i) => [id, i]))
    const after = edited.scopes.get(area).filter((t) => ranks.has(t.id))
    let highest = -1
    const stale = after.some((task, index) => {
      const rank = ranks.get(task.id)
      // An item can keep its index even when two other rows crossed over it.
      const crossed = index !== rank || rank < highest
      highest = Math.max(highest, rank)
      return crossed && !unchanged(task, cloud)
    })
    if (stale) {
      keepOrder.add(area)
      conflicts.push({
        area,
        field: 'order',
        staleScope: true,
        base: before,
        local: after.map((t) => t.id),
        remote: (cloud.scopes.get(area) || []).map((t) => t.id),
      })
    }
  }
  return { retained, keepOrder, conflicts }
}

export function merge(base, local, remote, prefer) {
  if (equal(base, remote)) return local
  const { retained, keepOrder, conflicts: staleScopes } = changedScopes(base, local, remote)
  const keep = prefer === 'remote' ? keepChangedGroups(base, local, remote, retained) : null
  const conflicts = [],
    merged = {}
  for (const area of kinds) {
    const original = byId(base[area]),
      left = byId(local[area]),
      right = byId(remote[area])
    const result = new Map(right)
    for (const id of new Set([...original.keys(), ...left.keys()])) {
      const prev = original.get(id),
        a = left.get(id),
        b = right.get(id)
      if (equal(prev, a) || equal(a, b) || (!a && keep?.[area].has(id))) continue
      if (equal(prev, b)) {
        if (a) result.set(id, { ...a })
        else result.delete(id)
      } else if (!a || !b || !prev) {
        if (prefer === 'remote') continue
        if (prefer === 'local' && !a && b) {
          result.delete(id)
          continue
        }
        conflicts.push({
          area,
          id,
          field: 'existence',
          base: prev ?? null,
          local: a ?? null,
          remote: b ?? null,
        })
      } else {
        const row = { ...b }
        for (const key of new Set([...Object.keys(prev), ...Object.keys(a)]))
          if (prev[key] !== a[key] && a[key] !== b[key]) {
            if (prev[key] !== b[key] && prefer === 'remote') continue
            if (prev[key] !== b[key] && !prefer)
              conflicts.push({
                area,
                id,
                field: key,
                base: prev[key],
                local: a[key],
                remote: b[key],
              })
            else if (Object.hasOwn(a, key)) row[key] = a[key]
            else delete row[key]
          }
        result.set(id, row)
      }
    }
    merged[area] =
      area === 'lists'
        ? mergeOrder(base.lists, local.lists, remote.lists, result, area, conflicts, prefer)
        : [...result.values()]
  }
  // A new child can outlive the other side's deletion of its parent. Report the
  // affected row, even when the parent itself had no field-level conflict.
  for (const [area, parent, key] of [
    ['tasks', 'lists', 'listId'],
    ['reminders', 'tasks', 'taskId'],
  ]) {
    const parents = byId(merged[parent]),
      cloud = byId(remote[area]),
      cloudParents = byId(remote[parent])
    merged[area] = merged[area].filter((row) => {
      if (parents.has(row[key])) return true
      if (prefer === 'remote' && !cloudParents.has(row[key])) {
        const previous = cloud.get(row.id)
        if (!previous) return false
        // The phone moved an existing row into a now-deleted destination. Keep
        // its live cloud parent without losing independent edits to the text.
        if (parents.has(previous[key])) {
          row[key] = previous[key]
          return true
        }
      }
      conflicts.push({ area, id: row.id, field: 'parent', parentId: row[key] })
      return true
    })
  }
  const resolved = reconcilePlacement(base, local, remote, merged, conflicts, prefer)
  const tasks = byId(merged.tasks)
  if (!conflicts.length) {
    // A rejected flag or completion also moved its row. Use the selected
    // side's anchors for that row without discarding unrelated reordering.
    const orderedGroups = (snapshot, side) =>
      groups(
        resolved.size && side !== prefer
          ? { ...snapshot, tasks: snapshot.tasks.filter((t) => !resolved.has(t.id)) }
          : snapshot
      )
    const oldGroups = groups(base),
      a = orderedGroups(local, 'local'),
      b = orderedGroups(remote, 'remote')
    const ordered = []
    for (const [area, rows] of groups(merged)) {
      ordered.push(
        ...mergeOrder(
          oldGroups.get(area) || [],
          a.get(area) || [],
          b.get(area) || [],
          byId(rows),
          area,
          conflicts,
          prefer,
          keepOrder.has(area)
        )
      )
    }
    merged.tasks = ordered
    // Concurrent completion and reminder edits must not silently arm or drop a reminder.
    const original = byId(base.reminders)
    const cloudTasks = byId(remote.tasks),
      cloudAlarms = byId(remote.reminders)
    merged.reminders = merged.reminders.flatMap((alarm) => {
      if (!tasks.get(alarm.taskId).isCompleted || equal(original.get(alarm.id), alarm))
        return [alarm]
      const other = cloudAlarms.get(alarm.id)
      if (prefer === 'remote' && cloudTasks.get(alarm.taskId)?.isCompleted)
        return other ? [other] : []
      conflicts.push({
        area: 'reminders',
        id: alarm.id,
        field: 'completed',
        taskId: alarm.taskId,
        at: alarm.at,
      })
      return [alarm]
    })
  }
  if (prefer !== 'remote') conflicts.push(...staleScopes)
  requireThat(!conflicts.length, 409, 'conflict', { conflicts })
  try {
    return normalize(merged)
  } catch {
    throw new Problem(409, 'conflict', { conflicts: [{ field: 'incompatible' }] })
  }
}

// Android 3.7 checks its reserialized snapshot byte for byte. Keep a verified
// projection for it so an old phone can sync without clearing a custom priority.
export function legacySnapshot(snapshot) {
  return {
    ...snapshot,
    reminders: snapshot.reminders.map((r) => {
      const copy = { ...r }
      delete copy.priority
      return copy
    }),
  }
}
const digest = (db) => hash(JSON.stringify(data(db)))
const month = 30 * 86400000
export class TodoStore {
  constructor(sql) {
    this.sql = sql
    sql.exec(`
      PRAGMA foreign_keys=ON;
      PRAGMA busy_timeout=3000;
      PRAGMA secure_delete=ON;
      CREATE TABLE IF NOT EXISTS current_state(id INTEGER PRIMARY KEY CHECK(id=1), snapshot TEXT NOT NULL);
      CREATE TABLE IF NOT EXISTS revisions(rev INTEGER PRIMARY KEY, digest TEXT NOT NULL, submitted TEXT NOT NULL);
      CREATE TABLE IF NOT EXISTS legacy_revisions(rev INTEGER PRIMARY KEY, digest TEXT NOT NULL);
      CREATE TABLE IF NOT EXISTS receipts(id TEXT PRIMARY KEY, digest TEXT NOT NULL, revision INTEGER NOT NULL, source TEXT NOT NULL, at INTEGER NOT NULL);
      CREATE TABLE IF NOT EXISTS used_ids(id TEXT PRIMARY KEY);
      CREATE TABLE IF NOT EXISTS trash(id TEXT PRIMARY KEY, expires INTEGER NOT NULL, entry TEXT NOT NULL);
    `)
    this.transaction(() => {
      const empty = { store: randomUUID(), revision: 0, lists: [], tasks: [], reminders: [] }
      sql.prepare('INSERT OR IGNORE INTO current_state VALUES(1,?)').run(JSON.stringify(empty))
      sql.prepare('INSERT OR IGNORE INTO revisions VALUES(0,?,?)').run(digest(empty), digest(empty))
    })
  }
  transaction(fn) {
    this.sql.exec('BEGIN IMMEDIATE')
    try {
      const result = fn()
      this.sql.exec('COMMIT')
      return result
    } catch (e) {
      this.sql.exec('ROLLBACK')
      throw e
    }
  }
  read() {
    return JSON.parse(this.sql.prepare('SELECT snapshot FROM current_state').get().snapshot)
  }
  trash(now = Date.now()) {
    this.sql.prepare('DELETE FROM trash WHERE expires<=?').run(now)
    return this.sql
      .prepare('SELECT entry FROM trash ORDER BY expires DESC')
      .all()
      .map((r) => JSON.parse(r.entry))
  }
  archive(current, next, now) {
    const tasks = byId(next.tasks),
      lists = byId(next.lists)
    const removed = current.tasks.filter((t) => !tasks.has(t.id))
    const save = (list, rows) => {
      const ids = new Set(rows.map((t) => t.id))
      const entry = {
        id: randomUUID(),
        expires: now + month,
        list,
        position: current.lists.indexOf(list),
        tasks: rows.map((t) => ({ task: t, position: current.tasks.indexOf(t) })),
        reminders: current.reminders.filter((a) => ids.has(a.taskId)),
      }
      this.sql
        .prepare('INSERT INTO trash VALUES (?,?,?)')
        .run(entry.id, entry.expires, JSON.stringify(entry))
    }
    for (const list of current.lists)
      if (!lists.has(list.id))
        save(
          list,
          removed.filter((t) => t.listId === list.id)
        )
    for (const t of removed) if (lists.has(t.listId)) save(null, [t])
  }
  apply(request, source, now = Date.now()) {
    return this.transaction(() => {
      requireThat(uuid(request?.id))
      const current = this.read()
      const restoring = !!request.restore
      requireThat(
        request.requireCurrent === undefined || (!restoring && bool(request.requireCurrent))
      )
      if (restoring) {
        requireThat(uuid(request.restore) && integer(request.revision))
        requireThat(
          request.store === undefined || request.store === current.store,
          409,
          'wrong_store'
        )
        requireThat(request.enable === undefined || bool(request.enable))
        requireThat(request.listId == null || uuid(request.listId))
      }
      const base = restoring ? null : normalize(request.base)
      const submitted = restoring ? null : normalize(request.next)
      const key = hash(
        JSON.stringify(
          restoring
            ? [request.restore, request.revision, request.listId, request.enable]
            : [
                request.base.store,
                request.base.revision,
                base,
                submitted,
                request.initial === true,
                request.resolution,
                // Preserve the exact v1 receipt digest for legacy commands.
                ...(request.requireCurrent ? [true] : []),
              ]
        )
      )
      const receipt = this.sql.prepare('SELECT * FROM receipts WHERE id=?').get(request.id)
      if (receipt) {
        // One owner may have reauthenticated since the request was accepted. A new session
        // may retry the same complete envelope within the same client class.
        const sameKind = ['device:', 'browser:'].some(
          (kind) => source.startsWith(kind) && receipt.source.startsWith(kind)
        )
        requireThat(
          receipt.digest === key && (receipt.source === source || sameKind),
          409,
          'request_id_reused'
        )
        return { snapshot: current, accepted: receipt.revision, replay: true }
      }
      let next
      if (restoring) {
        requireThat(request.revision === current.revision, 409, 'stale')
        const entry = this.trash(now).find((r) => r.id === request.restore)
        requireThat(entry, 404, 'expired')
        next = structuredClone(data(current))
        if (entry.list) next.lists.splice(entry.position, 0, entry.list)
        for (const { task, position } of entry.tasks) {
          if (!entry.list && request.listId) task.listId = request.listId
          requireThat(
            next.lists.some((l) => l.id === task.listId),
            409,
            'choose_list'
          )
          next.tasks.splice(position, 0, task)
        }
        if (request.enable === true) {
          const active = new Set(
            entry.tasks.filter(({ task }) => !task.isCompleted).map(({ task }) => task.id)
          )
          next.reminders.push(...entry.reminders.filter((r) => r.at > now && active.has(r.taskId)))
        }
        next = normalize(arrange(next))
        this.sql.prepare('DELETE FROM trash WHERE id=?').run(entry.id)
      } else {
        requireThat(
          request.base.store === current.store && integer(request.base.revision),
          409,
          'wrong_store'
        )
        // A replay above still returns its original receipt. A new command on
        // a reviewed selection may not borrow permission from a later version.
        if (request.requireCurrent)
          requireThat(
            request.base.revision === current.revision && equal(base, data(current)),
            409,
            'stale'
          )
        const record = this.sql
          .prepare('SELECT * FROM revisions WHERE rev=?')
          .get(request.base.revision)
        const baseDigest = digest(base)
        const legacy =
          source.startsWith('device:') &&
          this.sql
            .prepare('SELECT digest FROM legacy_revisions WHERE rev=?')
            .get(request.base.revision)?.digest === baseDigest
        requireThat(
          record && (legacy || [record.digest, record.submitted].includes(baseDigest)),
          409,
          'unknown_base'
        )
        if (request.initial)
          requireThat(current.revision === 0 && request.base.revision === 0, 409, 'initial_changed')
        if (request.resolution) {
          requireThat(request.resolution.revision === current.revision, 409, 'stale')
          requireThat(['local', 'remote'].includes(request.resolution.prefer))
        }
        next = merge(base, submitted, data(current), request.resolution?.prefer)
        for (const kind of kinds) {
          const old = byId(current[kind])
          for (const row of next[kind]) {
            if (!old.has(row.id)) {
              requireThat(
                this.sql.prepare('INSERT OR IGNORE INTO used_ids VALUES(?)').run(row.id).changes ===
                  1,
                409,
                'retired_id'
              )
            }
            if (kind === 'reminders' && !equal(row, old.get(row.id))) {
              requireThat(
                source.startsWith('device:') ||
                  (row.at > now && !next.tasks.find((t) => t.id === row.taskId).isCompleted),
                422,
                row.at <= now ? 'expired_reminder' : 'completed_reminder'
              )
            }
          }
        }
        this.archive(current, next, now)
      }
      const snapshot = { store: current.store, revision: current.revision + 1, ...next }
      this.beforeCommit?.(current, snapshot, now)
      const serialized = JSON.stringify(snapshot)
      requireThat(Buffer.byteLength(serialized) <= 6 * 1024 * 1024, 413, 'too_large')
      this.sql.prepare('UPDATE current_state SET snapshot=? WHERE id=1').run(serialized)
      this.sql
        .prepare('INSERT INTO revisions VALUES(?,?,?)')
        .run(snapshot.revision, digest(next), digest(submitted || next))
      if (next.reminders.some((r) => r.priority !== undefined))
        this.sql
          .prepare('INSERT INTO legacy_revisions VALUES(?,?)')
          .run(snapshot.revision, digest(legacySnapshot(next)))
      this.sql
        .prepare('INSERT INTO receipts VALUES(?,?,?,?,?)')
        .run(request.id, key, snapshot.revision, source, now)
      return { snapshot, accepted: snapshot.revision, replay: false }
    })
  }
}
