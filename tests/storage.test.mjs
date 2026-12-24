import assert from 'node:assert/strict'
import test from 'node:test'
import { newTask } from '../web/model.mjs'
import { emptyState, applyChange } from '../web/storage.mjs'

const now = 1800000000000
function sample() {
  const state = emptyState()
  const task = newTask(state.snapshot.lists[0].id, 'Buy tea')
  state.snapshot.tasks.push(task)
  state.snapshot.reminders.push({ id: 'tea', taskId: task.id, at: now + 60000 })
  return state
}

function remove(state, deleteList = false) {
  const base = state.snapshot
  return applyChange(
    state,
    {
      base,
      next: { lists: deleteList ? [] : base.lists, tasks: [], reminders: [] },
    },
    now
  )
}

function recover(state, options = {}, time = now) {
  const { revision, store } = state.snapshot
  return applyChange(state, { store, revision, restore: state.items[0].id, ...options }, time)
}

test('a stale tab cannot overwrite a newer revision or another store', () => {
  const state = sample()
  const changed = remove(state)
  assert.throws(() => applyChange(changed, { base: state.snapshot, next: state.snapshot }), /stale/)
  assert.throws(() => applyChange(state, { base: emptyState().snapshot }), /wrong_store/)
  assert.equal(changed.snapshot.tasks.length, 0)
  assert.equal(state.snapshot.tasks.length, 1)
})

test('restoring a list brings back its tasks and only reactivates reminders on request', () => {
  const before = sample()
  const deleted = remove(before, true)
  assert.equal(deleted.items.length, 1)
  assert.equal(recover(deleted).snapshot.reminders.length, 0)
  const restored = recover(deleted, { enable: true })
  assert.deepEqual(restored.snapshot, { ...before.snapshot, revision: 2 })
  assert.equal(restored.items.length, 0)
})

test('a task can move to a new list when its original list is gone', () => {
  const deleted = remove(sample())
  const other = emptyState().snapshot.lists[0]
  deleted.snapshot.lists = [other]
  assert.throws(() => recover(deleted), /choose_list/)
  assert.equal(recover(deleted, { listId: other.id }).snapshot.tasks[0].listId, other.id)
})

test('trash expires after 30 days', () => {
  const deleted = remove(sample())
  const expiry = now + 30 * 86400000
  assert.equal(recover(deleted, {}, expiry - 1).snapshot.tasks.length, 1)
  assert.throws(() => recover(deleted, {}, expiry), /expired/)
})
