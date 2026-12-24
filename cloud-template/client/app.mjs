import {
  $,
  rail,
  panel,
  pop,
  narrow,
  drawer,
  esc,
  logo,
  btn,
  ib,
  icon,
  notify,
  modal,
  confirmAction,
  adapt,
  showRail,
  size,
  undo,
} from './ui.mjs'
import {
  byId,
  bottom,
  newTask,
  newList,
  changeTask,
  moveTasks,
  markTasks,
  pendingOnReopen,
  changeList,
  arrange,
  reorder,
} from './model.mjs'

const names = { all: '汇总', flags: '已插旗', bells: '提醒', search: '搜索结果', bin: '回收站' }
const palette = [0xffe53935, 0xff1e88e5, 0xff43a047, 0xffffb300, 0xff8e24aa, 0xff00acc1]
const colors = ['红色', '蓝色', '绿色', '黄色', '紫色', '青色']
const copy = structuredClone
const date = (at) => new Date(at + 28800000).toISOString().slice(0, 16).replace('T', ' ')
const day = (offset = 0) => date(Date.now() + offset * 86400000).slice(0, 10)
const when = (at) => date(at).replace(day(), '今天').replace(day(1), '明天')
const tomorrowMorning = () => Date.parse(day(1) + 'T09:00:00+08:00')
const dot = (list) =>
  '<span class="dot" style="--tone:#' +
  list.themeColor.toString(16).padStart(8, '0').slice(-6) +
  '"></span>'
const option = (id, label, selected) =>
  '<option value="' + esc(id) + '" ' + (selected ? 'selected' : '') + '>' + esc(label) + '</option>'
const join = (rows, fn) => rows.map(fn).join('')
const field = (name, label, value = '') =>
  '<label>' +
  label +
  '<input name="' +
  name +
  '" required autofocus value="' +
  esc(value) +
  '"></label>'
let db,
  trash = [],
  trashRevision = -1,
  view = ['/reminders', '/reminders/web'].includes(location.pathname) ? 'bells' : 'all',
  query = '',
  expanded = false
let draft,
  rawInfo,
  editing,
  original,
  busy = false,
  savingCard = false,
  polling = false,
  online = true,
  selection = null,
  uncertain,
  sessionLost = false
let index, lists, alarms, lastFocus, lastReminder
let delivery = new Map(),
  readingDelivery = false
const deliveryText = {
  pending: '等待手机同步',
  exact: '已定时',
  approximate: '已定时，可能延迟',
  blocked: '通知未获授权',
  posted: '已发出',
  snoozed: '已稍后提醒',
  missed: '已错过',
  cancelled: '已停用',
  disabled: '未配置',
  queued: '等待发送',
  sending: '发送中',
  retry: '等待重试',
  failed: '发送失败',
  accepted: '服务已受理',
  unknown: '结果不确定',
}
function channelStatus(a) {
  const record = delivery.get(a.id)
  const saved = db.reminders.find((r) => r.id === a.id)
  if (!saved || a.at !== saved.at || a.phone !== saved.phone || a.ntfy !== saved.ntfy)
    return '保存后生效'
  if (!record || record.at !== a.at) return '正在核对排程'
  return [
    a.phone
      ? record.devices?.length
        ? record.devices
            .map((device) => {
              const prefix =
                'Android' + (record.devices.length > 1 ? ' ' + device.device : '') + ' · '
              if (!device.due) return prefix + deliveryText[device.state]
              const sameDay = date(a.at).slice(0, 10) === date(device.due).slice(0, 10)
              const label = sameDay
                ? '原定 ' + date(a.at).slice(11) + ' · 已稍后至 ' + date(device.due).slice(11)
                : '原定 ' + when(a.at) + ' · 已稍后至 ' + when(device.due)
              return (
                prefix +
                label +
                (device.state === 'snoozed' ? '' : ' · ' + deliveryText[device.state])
              )
            })
            .join('　')
        : 'Android · ' + deliveryText[record.phone]
      : '',
    a.ntfy ? 'ntfy · ' + deliveryText[record.ntfy] + ' · ' + (a.priority ?? 3) + ' 级' : '',
  ]
    .filter(Boolean)
    .join('　')
}
function statusNote(a) {
  return (
    '<small class="delivery" data-delivery="' + a.id + '">' + esc(channelStatus(a)) + '</small>'
  )
}
async function refreshDelivery() {
  if (readingDelivery || !db?.reminders.length) return
  readingDelivery = true
  try {
    const report = await api('delivery')
    if (report.revision !== db.revision) return
    delivery = byId(report.items)
    const saved = byId(db.reminders),
      edits = byId(draft?.alarms ?? [])
    for (const el of document.querySelectorAll('[data-delivery]')) {
      const alarm = (el.closest('#detail') ? edits : saved).get(el.dataset.delivery)
      if (alarm) el.textContent = channelStatus(alarm)
    }
  } catch {
    for (const el of document.querySelectorAll('[data-delivery]'))
      el.textContent = '暂时无法核对投递状态'
  } finally {
    readingDelivery = false
  }
}

async function api(path, body) {
  const response = await fetch('/api/v1/' + path, {
    method: body ? 'POST' : 'GET',
    headers: { 'Content-Type': 'application/json' },
    body: body ? JSON.stringify(body) : undefined,
    cache: 'no-store',
    signal: AbortSignal.timeout(15000),
  })
  if (response.status === 204) return null
  const json = await response.json()
  if (!response.ok) throw Object.assign(new Error(json.error), { status: response.status, ...json })
  return json
}
function report(error) {
  const errors = {
    setup_required: '初始验证码无效',
    passkey_failed: '未能验证通行密钥',
    slow_down: '请稍后重试',
    stale: '内容已改变，请重新核对',
    conflict: '与另一端的操作冲突，未保存。请核对最新状态和清单设置后重试。',
    invalid_reminder: '请检查提醒时间与完成状态',
    expired_reminder: '提醒时间已过，请重新选择',
    completed_reminder: '已完成的待办不能添加提醒',
    offline: '离线时无法提交，当前输入已保留。联网后请重试。',
    changed_reminder: '这条提醒已在其他地方更改，请关闭并重新核对。',
    choose_list: '请选择要恢复到的清单',
    expired: '已过恢复期限',
    invalid_request: '请核对输入内容',
    too_large: '数据超出当前容量',
    unauthorized: '登录已过期，请重新登录',
    wrong_store: '服务数据源已更换，请重新核对',
  }
  if (error.status === 401 && db) {
    sessionLost = true
    online = false
    syncLabel()
  }
  if (!error.status && db) {
    online = false
    syncLabel()
  }
  const message =
    errors[error.message] || (error.status ? '未能完成操作，请重试' : '连接中断，已保留当前输入')
  if (pop.open) {
    let warning = $('warning')
    if (!warning) {
      warning = document.createElement('p')
      warning.id = 'warning'
      warning.className = 'danger'
      warning.setAttribute('role', 'alert')
      pop.querySelector('.dialog-body').prepend(warning)
    }
    warning.textContent = message
  } else notify(message)
}
async function during(button, label, run) {
  if (button.disabled) return
  const parts = [...button.childNodes]
  button.disabled = true
  button.setAttribute('aria-busy', 'true')
  button.textContent = label
  try {
    return await run()
  } finally {
    button.replaceChildren(...parts)
    button.removeAttribute('aria-busy')
    button.disabled = false
  }
}
function entry(title, body, button, submit) {
  $('entry').innerHTML =
    '<form>' +
    logo +
    '<h1>' +
    title +
    '</h1>' +
    body +
    '<button class="primary" type="submit">' +
    button +
    '</button><p id="error" role="alert" class="danger"></p></form>'
  const form = $('entry').querySelector('form')
  form.onsubmit = async (event) => {
    event.preventDefault()
    const button = form.querySelector('[type=submit]')
    try {
      await during(button, '正在处理…', () => submit(new FormData(form)))
    } catch (e) {
      $('error').textContent =
        e.name === 'NotAllowedError'
          ? '已取消验证'
          : e.message === 'setup_required'
            ? '初始验证码无效'
            : e.status === 409
              ? '内容已改变，请回到对应客户端重新预览'
              : '操作未完成，请检查连接或重新验证。'
    }
  }
}
async function passkey(setup) {
  const { ticket, options, register } = await api('options', { setup })
  const client = window.SimpleWebAuthnBrowser
  const response = register
    ? await client.startRegistration({ optionsJSON: options })
    : await client.startAuthentication({ optionsJSON: options })
  await api('verify', { ticket, response })
}
async function boot() {
  const { signedIn, registered } = await api('session')
  if (!signedIn) {
    entry(
      registered ? '登录 Todo' : '设置 Todo',
      registered
        ? '<p>使用通行密钥打开你的私人清单。</p>'
        : '<label>初始验证码<input type="password" name="setup" autocomplete="off" required></label>',
      registered ? '使用通行密钥登录' : '创建通行密钥',
      async (data) => {
        await passkey(data.get('setup'))
        await boot()
      }
    )
    return
  }
  if (location.pathname === '/authorize') {
    const query = location.search
    const { platform, scope, callbackOrigin } = await api('consent-info', { query })
    const canWrite = scope.split(' ').includes('todo.write')
    let sending = false
    const authorize = async (allow) => {
      if (sending) return
      sending = true
      try {
        const readOnly = !canWrite || !$('writeAccess').checked
        location.assign((await api('consent', { query, allow, readOnly })).location)
      } catch (error) {
        sending = false
        throw error
      }
    }
    entry(
      '授权 ' + esc(platform),
      '<p>允许 ' +
        esc(platform) +
        ' 读取你的清单、待办和提醒。使用工具时，相关内容会传给该平台。</p>' +
        '<p>授权结果将返回 ' +
        esc(callbackOrigin) +
        '。请核对是否由你刚才发起连接。</p>' +
        (canWrite
          ? '<label class="choice"><input id="writeAccess" type="checkbox">同时允许修改待办，删除和批量操作仍需在网页确认</label>'
          : '') +
        btn('deny', '拒绝授权', 'secondary'),
      '允许访问',
      () => authorize(true)
    )
    const deny = $('entry').querySelector('[data-act=deny]')
    deny.onclick = () => during(deny, '正在返回…', () => authorize(false)).catch(report)
    deny.focus()
    return
  }
  if (location.pathname === '/confirm') {
    const ticket = location.hash.slice(1)
    async function review(decision) {
      try {
        return await api('confirm', { ticket, decision })
      } catch (error) {
        if (![401, 403, 409].includes(error.status)) throw error
        const message =
          error.status === 409
            ? '内容已改变，请回到对应客户端重新预览'
            : '链接已处理、已过期或授权已失效。请先核对清单，再回到对应客户端重新预览。'
        entry('此确认已失效', '<p>' + message + '</p>', '回到首页', () => location.replace('/'))
        return null
      }
    }
    const summary = await review()
    if (!summary) return
    const actions = {
      delete: '移入回收站',
      complete: '标记完成',
      reopen: '取消完成',
      move: '移动到清单',
      create_list: '新建清单',
      rename_list: '重命名清单',
      delete_list: '删除清单',
    }
    const describeChange = (task) => {
      if (!task) return '移至回收站，提醒停用'
      const channels = (r) =>
        [r.phone ? 'Android' : '', r.ntfy ? 'ntfy · ' + (r.priority ?? 3) + ' 级' : '']
          .filter(Boolean)
          .join(' + ')
      const times = task.reminders.map((a) => a.at + ' ' + channels(a)).join('、')
      return [
        task.listName,
        task.isCompleted ? '已完成' : '待办',
        task.isFlagged ? '已插旗' : '未插旗',
        times ? (task.isCompleted ? '已停用 ' : '') + times : '无提醒',
      ].join(' · ')
    }
    let submitting = false
    const decide = async (decision) => {
      if (submitting) return
      submitting = true
      const buttons = $('entry').querySelectorAll('button')
      for (const button of buttons) button.disabled = true
      try {
        if (!(await review(decision))) return
        history.replaceState(null, '', '/')
        await boot()
        notify(decision === 'apply' ? '已执行修改' : '已取消')
      } finally {
        submitting = false
        for (const button of buttons) button.disabled = false
      }
    }
    entry(
      '确认来自 ' + esc(summary.platform) + ' 的修改',
      '<p>' +
        actions[summary.action] +
        ' · ' +
        esc([summary.from, summary.name].filter(Boolean).join(' → ')) +
        '</p><p>涉及 ' +
        summary.count +
        ' 条待办</p>' +
        join(
          summary.changes,
          ({ before, after }) =>
            '<div class="change"><b>' +
            esc(before.title) +
            '</b><p>' +
            esc(before.content) +
            '</p><small>' +
            '原来　' +
            esc(describeChange(before)) +
            '</small><br><small>改为　' +
            esc(describeChange(after)) +
            '</small></div>'
        ) +
        btn('decline', '取消修改', 'secondary'),
      '确认修改',
      () => decide('apply')
    )
    if (['delete', 'delete_list'].includes(summary.action))
      $('entry').querySelector('[type=submit]').className = 'danger destructive'
    const decline = $('entry').querySelector('[data-act=decline]')
    decline.onclick = () => during(decline, '正在取消…', () => decide('cancel')).catch(report)
    decline.focus()
    return
  }
  const snapshot = await api('snapshot')
  $('entry').hidden = true
  $('entry').replaceChildren()
  $('app').hidden = false
  accept(snapshot)
}
function accept(snapshot) {
  if (db && db.store !== snapshot.store)
    throw Object.assign(new Error('wrong_store'), { status: 409 })
  if (db && snapshot.revision < db.revision) return
  if (drag && drag.revision !== snapshot.revision) {
    endDrag()
    notify('数据已变更，请重新排序')
  }
  if (!db || db.revision !== snapshot.revision) delivery.clear()
  db = snapshot
  index = byId(db.tasks)
  lists = byId(db.lists)
  refreshDefaultList()
  alarms = new Map()
  for (const r of db.reminders.toSorted((a, b) => a.at - b.at)) {
    if (!alarms.has(r.taskId)) alarms.set(r.taskId, [])
    alarms.get(r.taskId).push(r)
  }
  if (!names[view] && !lists.has(view)) {
    view = 'all'
    selection = null
    expanded = false
  }
  if (selection) {
    const current = new Set(visible().map((t) => t.id))
    selection = new Set([...selection].filter((id) => current.has(id)))
  }
  online = true
  if (!busy) reconcileEditor()
  render()
  void refreshDelivery()
}
function syncLabel() {
  const label = $('syncLabel')
  if (label)
    label.textContent = sessionLost
      ? '重新登录'
      : uncertain
        ? '保存结果待确认'
        : !online
          ? '离线 · 重试'
          : busy
            ? '正在保存…'
            : '已同步'
  if ($('saveStatus')) {
    $('saveStatus').innerHTML = sessionLost
      ? btn('sync', '重新登录', 'link')
      : uncertain
        ? btn('sync', '确认保存结果', 'link')
        : !online
          ? dirty()
            ? '草稿未同步'
            : '当前离线'
          : !validDraft()
            ? draft.title.trim()
              ? '请检查内容'
              : '请输入内容'
            : draft.id && !dirty()
              ? '暂无修改'
              : ''
  }
  const saveButton = panel.querySelector('[data-act=save]')
  if (saveButton) {
    saveButton.disabled =
      busy || !online || !!uncertain || !validDraft() || (!!draft.id && !dirty())
    saveButton.setAttribute('aria-busy', String(savingCard))
    saveButton.textContent = savingCard ? '正在保存…' : draft.id ? '保存' : '创建'
  }
  for (const el of panel.querySelectorAll('#alarms button')) el.disabled = busy || !!uncertain
  const unavailable = busy || !online || !!uncertain
  for (const button of document.querySelectorAll('.batch [data-act^=bulk]'))
    button.disabled = !selection?.size || unavailable
  for (const button of document.querySelectorAll(
    '[data-act^="done:"], [data-act^="flag:"], [data-act^="restore:"], [data-act=remove], [data-act=addList]'
  ))
    button.setAttribute('aria-disabled', String(unavailable))
  if (draft?.id && panel.querySelector('[data-act=up]')) {
    const rows = visible().filter((task) => !bottom(db, task))
    const at = rows.findIndex((task) => task.id === draft.id)
    for (const button of panel.querySelectorAll('[data-act=up],[data-act=down],[data-act=first]'))
      button.disabled =
        unavailable || at < 0 || (button.dataset.act === 'down' ? at === rows.length - 1 : at === 0)
  }
}
async function poll() {
  if (!db || busy || polling || document.hidden || sessionLost) return
  polling = true
  try {
    const next = await api('snapshot?since=' + db.revision + '&store=' + db.store)
    if (busy) return
    online = true
    if (next) {
      accept(next)
      if (view === 'bin') await loadTrash()
    } else if (
      view === 'bin' &&
      (trashRevision !== db.revision || trash.some((e) => e.expires <= Date.now()))
    ) {
      await loadTrash()
    } else if (view === 'bells' || draft?.alarms.length) void refreshDelivery()
  } catch (e) {
    if (e.status === 401 || e.status === 409) report(e)
    online = false
  } finally {
    polling = false
    syncLabel()
  }
}
async function send(request, after, card = false) {
  if (busy) return
  if (!online) {
    notify('离线时无法提交，当前输入已保留')
    return
  }
  if (uncertain && request !== uncertain.request) {
    notify('请先在同步状态中确认上次保存结果')
    return
  }
  busy = true
  savingCard = card
  syncLabel()
  try {
    const result = await api('sync', request)
    uncertain = null
    accept(result.snapshot)
    after?.(result)
  } catch (e) {
    if (!e.status || e.status >= 500) uncertain = { request, after, card }
    else uncertain = null
    if (e.snapshot) accept(e.snapshot)
    if (request.restore && [404, 409].includes(e.status)) loadTrash().catch(report)
    if (e.error === 'conflict' && draft) conflict()
    else report(e)
  } finally {
    busy = false
    savingCard = false
    reconcileEditor()
    syncLabel()
  }
}
// Drafts and simple single-row actions can merge by field. Ordering, bulk
// changes, cleanup and undo depend on the exact reviewed view.
function write(next, after, base = db, { merge = false, card = false } = {}) {
  arrange(next)
  const tasks = byId(next.tasks)
  next.reminders = next.reminders.filter((r) => tasks.has(r.taskId))
  return send(
    {
      id: crypto.randomUUID(),
      base,
      ...(merge ? {} : { requireCurrent: true }),
      next: { lists: next.lists, tasks: next.tasks, reminders: next.reminders },
    },
    after,
    card
  )
}
function visible(v = view) {
  if (v === 'bin') return []
  return db.tasks.filter((t) => {
    if (v === 'all') return lists.get(t.listId).showInSummary
    if (v === 'flags') return t.isFlagged
    if (v === 'bells') return !t.isCompleted && alarms.has(t.id)
    if (v === 'search')
      return (t.title + '\n' + t.content).toLowerCase().includes(query.toLowerCase())
    return t.listId === v
  })
}
function nav(id, name, symbol) {
  const n = id === 'bin' ? trash.length : visible(id).filter((t) => !t.isCompleted).length
  return btn(
    'view:' + id,
    symbol +
      '<span class="cut">' +
      esc(name) +
      '</span><span class="count">' +
      (n || '') +
      '</span>',
    'nav ' + (view === id ? 'active' : '')
  )
}
function focusAction(action, selector = '') {
  if (!action) return false
  const button = document.querySelector(selector + '[data-act="' + CSS.escape(action) + '"]')
  if (!button) return false
  button.focus({ preventScroll: true })
  return document.activeElement === button
}
function render() {
  const active = document.activeElement
  const navScroll = rail.querySelector('nav')?.scrollTop || 0
  rail.innerHTML =
    '<div class="brand">' +
    logo +
    '<b class="grow">Todo</b>' +
    ib('closeRail', 'x', '关闭导航', 'nav-close') +
    '</div><nav>' +
    nav('all', '汇总', icon('grid')) +
    nav('bells', '提醒', icon('bell')) +
    nav('flags', '已插旗', icon('flag')) +
    '<div class="lists between"><strong class="muted">我的清单</strong>' +
    ib('addList', 'plus', '新建清单') +
    '</div>' +
    join(db.lists, (l) => nav(l.id, l.name, dot(l))) +
    '</nav><footer>' +
    nav('bin', '回收站', icon('trash')) +
    btn('settings', icon('settings') + '设置', 'nav') +
    btn('sync', icon('demo') + '<span id="syncLabel"></span>', 'nav mini') +
    '</footer>'
  rail.querySelector('.active')?.setAttribute('aria-current', 'page')
  rail.querySelector('nav').scrollTop = navScroll
  for (const item of rail.querySelectorAll('nav .nav:nth-of-type(n+4)')) {
    item.draggable = true
    item.dataset.list = item.dataset.act.split(':')[1]
  }
  const items = visible(),
    list = lists.get(view)
  const label = names[view] ?? list.name
  const controls =
    view === 'bin'
      ? ''
      : ib('search', 'search', '搜索待办') +
        ib('options', 'ellipsis', list ? '清单设置与更多操作' : '更多操作') +
        btn('new', icon('plus') + '<span class="new-label">新建待办</span>', 'primary', '新建待办')
  $('heading').innerHTML =
    '<div class="between top"><div class="h grow">' +
    ib('rail', 'menu', '清单导航', 'mobile') +
    '<h1 class="cut" tabindex="-1">' +
    esc(label) +
    '</h1><span class="total">' +
    (view === 'bin' ? trash.length : items.filter((t) => !t.isCompleted).length) +
    '</span></div><div class="controls">' +
    controls +
    '</div></div>' +
    (view === 'search'
      ? '<div class="muted cut">关键词「' + esc(query) + '」</div>'
      : view === 'bin'
        ? '<p class="muted">删除后保留 30 天，恢复时可选择重新启用未来的提醒。</p>'
        : view === 'bells'
          ? '<p class="muted">北京时间 · 各渠道需单独接入，服务受理不代表已读</p>'
          : '') +
    (selection
      ? '<div class="batch">' +
        btn('selectAll', selection.size && selection.size === items.length ? '取消全选' : '全选') +
        '<span>已选 ' +
        selection.size +
        '</span>' +
        btn('bulkDone', '完成') +
        btn('bulkOpen', '取消完成') +
        btn('bulkMove', '移动') +
        btn('bulkDelete', '删除', 'danger') +
        btn('cancelSelect', '取消') +
        '</div>'
      : '')
  renderRows()
  syncLabel()
  adapt()
  if (!active.isConnected && document.activeElement === document.body) {
    const action = active.dataset.act
    if (!focusAction(action, active.classList.contains('open') ? '.open' : '')) {
      if (!focusAction('expand')) $('heading').querySelector('h1').focus()
    }
  }
}
function canSort() {
  return !selection && (view === 'all' || lists.get(view)?.showInSummary === false)
}
function nextReminder(id) {
  const upcoming = alarms.get(id)?.filter((r) => r.at > Date.now()) ?? []
  return upcoming.length
    ? icon('bell') +
        when(upcoming[0].at) +
        (upcoming.length > 1 ? ' +' + (upcoming.length - 1) : '')
    : ''
}
let minute = Math.floor(Date.now() / 60000)
function refreshTimes() {
  const now = Math.floor(Date.now() / 60000)
  if (minute === now || document.hidden || !db) return
  minute = now
  for (const el of document.querySelectorAll('[data-next]'))
    el.innerHTML = nextReminder(el.dataset.next)
  for (const el of document.querySelectorAll('[data-at]'))
    el.textContent = when(Number(el.dataset.at))
  if (view === 'bells' && db.reminders.length) {
    const active = document.activeElement
    const alarm = active.closest('[data-reminder]')?.dataset.reminder
    renderRows()
    if (alarm) focusAction(active.dataset.act, '[data-reminder="' + alarm + '"] ')
  }
}
function row(t, r) {
  const list = lists.get(t.listId),
    selected = selection?.has(t.id)
  const meta =
    '<span>' +
    dot(list) +
    '<span class="cut">' +
    esc(list.name) +
    '</span></span>' +
    (selection && t.isFlagged ? '<span>' + icon('flag') + '已插旗</span>' : '') +
    (t.isCompleted
      ? ''
      : r
        ? '<span data-alarm>' + icon('bell') + when(r.at) + '</span>'
        : alarms.has(t.id)
          ? '<span data-next="' + t.id + '">' + nextReminder(t.id) + '</span>'
          : '')
  const action = selection ? 'select:' : 'edit:'
  const draggable = canSort() && !bottom(db, t)
  // Reserve both preview lines for the note itself. The editor keeps its paragraph breaks.
  const info = t.content
    .split('\n')
    .filter((line) => line.trim())
    .join('\n')
  return (
    '<div data-id="' +
    t.id +
    '" class="row ' +
    (draft?.id === t.id || selected ? 'selected ' : '') +
    (t.isCompleted ? (selection ? 'completed' : 'done') : '') +
    '" ' +
    (r ? 'data-reminder="' + r.id + '" ' : '') +
    (draggable ? 'draggable="true"' : '') +
    '>' +
    (selection
      ? btn(
          'select:' + t.id,
          '<span class="ring">' + (selected ? icon('check') : '') + '</span>',
          'check ' + (selected ? 'done' : ''),
          '选择 ' + t.title + (t.isCompleted ? '，已完成' : '')
        )
      : btn(
          'done:' + t.id,
          '<span class="ring">' + (t.isCompleted ? icon('check') : '') + '</span>',
          'check',
          (t.isCompleted ? '取消完成 ' : '完成 ') + t.title
        )) +
    btn(
      action + t.id,
      '<span class="name">' +
        esc(t.title) +
        '</span>' +
        (info ? '<span class="notes">' + esc(info) + '</span>' : '') +
        '<span class="meta">' +
        meta +
        '</span>' +
        (view === 'bells' && r ? statusNote(r) : ''),
      'open'
    ) +
    (selection || bottom(db, t)
      ? ''
      : ib(
          'flag:' + t.id,
          'flag',
          t.isFlagged ? '取消插旗' : '插旗',
          'flag ' + (t.isFlagged ? 'on' : '')
        )) +
    '</div>'
  )
}
function renderRows() {
  const items = visible()
  let html = ''
  if (view === 'bin') {
    html = join(
      trash,
      (e) =>
        '<div class="row"><div class="open grow"><strong>' +
        esc(e.list ? e.list.name + ' · ' + e.tasks.length + ' 条待办' : e.tasks[0].task.title) +
        '</strong><p class="muted">' +
        date(e.expires) +
        ' 到期</p></div>' +
        btn('restore:' + e.id, '恢复', 'link') +
        '</div>'
    )
  } else if (view === 'bells') {
    let last
    for (const r of db.reminders.toSorted((a, b) => a.at - b.at)) {
      const t = index.get(r.taskId)
      if (t.isCompleted) continue
      const label = r.at < Date.now() ? '已到时间' : when(r.at).split(' ')[0]
      if (label !== last) html += '<h3 class="group">' + label + '</h3>'
      last = label
      html += row(t, r)
    }
  } else {
    const render = (t) => row(t)
    html = join(
      items.filter((t) => !bottom(db, t)),
      render
    )
    const done = items.filter((t) => bottom(db, t)).reverse()
    if (done.length)
      html +=
        btn(
          'expand',
          icon(expanded ? 'chevron-up' : 'chevron-down') + '已完成 (' + done.length + ')',
          'fold'
        ) + (expanded ? join(done, render) : '')
  }
  $('rows').innerHTML =
    html ||
    '<div class="empty">' +
      (view === 'bin'
        ? '回收站为空'
        : view === 'bells'
          ? '暂无提醒'
          : view === 'search'
            ? '没有匹配的待办'
            : !db.lists.length
              ? '创建第一份清单，开始记录待办。<p>' + btn('addList', '新建清单', 'link') + '</p>'
              : '这里还没有待办') +
      '</div>'
  if (selection)
    for (const button of $('rows').querySelectorAll('[data-act^="select:"]'))
      button.setAttribute(
        'aria-pressed',
        String(selection.has(button.closest('[data-id]').dataset.id))
      )
}

function validDraft() {
  return (
    draft?.title.trim() &&
    [draft.title, draft.content].every((text) => text.length <= 262144 && text.isWellFormed())
  )
}
function dirty() {
  if (!draft) return false
  if (!draft.id) return JSON.stringify(draft) !== original
  const saved = editing.tasks.find((r) => r.id === draft.id)
  return (
    !saved || ['title', 'content', 'isFlagged', 'listId'].some((key) => draft[key] !== saved[key])
  )
}
function guard(fn) {
  if (busy) return
  if (uncertain) return notify('请先确认上次保存结果')
  if (dirty())
    confirmAction('放弃未保存的修改？', '当前输入还未保存。', '放弃修改', () => {
      closeEditor()
      fn()
    })
  else fn()
}
// Discarding a draft can leave a second action waiting while polling
// changes its source row, list, or the set of eligible bottom completions.
function guardCurrent(fn) {
  const revision = db.revision
  guard(() => {
    if (revision !== db.revision) return notify('内容已改变，请重新核对')
    fn()
  })
}
// A phone editor covers the list. Give Back one same-page step, without
// putting a task ID or draft in the URL or browser history.
let detailEntry = false
function enterDetail() {
  if (detailEntry || !narrow.matches) return
  if (!history.state?.todoDetail) history.pushState({ todoDetail: true }, '')
  detailEntry = true
}
window.addEventListener('popstate', () => {
  if (!detailEntry || !draft) return
  detailEntry = false
  if (pop.open) {
    if (!busy) {
      if (pop.back) pop.back()
      else pop.close()
    }
  } else guard(closeEditor)
  if (draft) enterDetail()
})
function closeEditor() {
  if (!draft) return
  if (detailEntry) {
    detailEntry = false
    history.back()
  }
  draft = null
  rawInfo = null
  panel.hidden = true
  panel.innerHTML = ''
  renderRows()
  adapt()
  if (lastReminder && focusAction(lastFocus, '[data-reminder="' + lastReminder + '"] ')) return
  if (!focusAction(lastFocus) && !focusAction('expand')) focusAction('new')
}
// The preference belongs to this browser and store, never to the sync snapshot.
const defaultListKey = () => 'todo.defaultList.' + db.store
function refreshDefaultList() {
  let fixed = ''
  try {
    const id = localStorage.getItem(defaultListKey())
    if (lists.has(id)) fixed = id
    else if (id) localStorage.removeItem(defaultListKey())
  } catch {
    // Storage can be disabled. Automatic selection still works.
  }
  const select = pop.querySelector('select[name=defaultList]')
  const first = db.lists[0]
  if (select && pop.open) {
    select.disabled = !first
    select.innerHTML =
      option('', first ? '跟随排序第一项（' + first.name + '）' : '请先创建清单', !fixed) +
      join(db.lists, (l) => option(l.id, l.name, l.id === fixed))
  }
  return fixed || first?.id
}
function open(t, occurrence, editTime = false) {
  enterDetail()
  if (!undo) $('notice').textContent = ''
  rawInfo = null
  lastFocus = t ? 'edit:' + t.id : 'new'
  lastReminder = occurrence
  editing = db
  draft = t
    ? { ...t, alarms: copy(alarms.get(t.id) || []) }
    : { ...newTask(lists.has(view) ? view : refreshDefaultList(), ''), id: '', alarms: [] }
  original = JSON.stringify(draft)
  paintEditor()
  if (editTime) {
    const i = draft.alarms.findIndex((r) => (occurrence ? r.id === occurrence : r.at > Date.now()))
    if (i >= 0) {
      focusAction('alarm:' + i)
      reminder(i)
    }
  }
}
function loadSavedTask() {
  const saved = index.get(draft.id)
  if (!saved) {
    if (pop.open) pop.close()
    closeEditor()
    notify('这条待办已在其他设备删除')
    return
  }
  const active = document.activeElement
  const focus = panel.contains(active)
  const start = active.selectionStart,
    end = active.selectionEnd
  const scroll = panel.querySelector('.editor')?.scrollTop ?? 0
  rawInfo = null
  editing = db
  draft = { ...saved, alarms: copy(alarms.get(saved.id) ?? []) }
  original = JSON.stringify(draft)
  paintEditor(false)
  panel.querySelector('.editor').scrollTop = scroll
  if (focus && !pop.open) {
    const input = active.id && $(active.id)
    if (input?.setSelectionRange) {
      input.focus({ preventScroll: true })
      input.setSelectionRange(start, end)
    } else if (!focusAction(active.dataset.act) || document.activeElement === document.body)
      $('title').focus({ preventScroll: true })
  }
}
function reconcileEditor() {
  if (!draft || !editing || uncertain) return
  if (!draft.id && editing.revision !== db.revision && !dirty() && !pop.open) {
    if (!db.lists.length) {
      closeEditor()
      notify('请先创建清单')
      return
    }
    const target = lists.get(view) ?? lists.get(refreshDefaultList())
    const prior = editing.lists.find((l) => l.id === draft.listId)
    editing = db
    if (target.id !== draft.listId || JSON.stringify(target) !== JSON.stringify(prior)) {
      draft.listId = target.id
      original = JSON.stringify(draft)
      paintEditor(panel.contains(document.activeElement))
    }
  }
  if (draft.id && (editing.review || db.revision !== editing.revision)) {
    const saved = index.get(draft.id)
    const prior = editing.tasks.find((t) => t.id === draft.id)
    const rows = alarms.get(draft.id) ?? []
    const changes = JSON.stringify(draft.alarms) !== JSON.stringify(rows)
    if (!dirty()) {
      if (
        !saved ||
        changes ||
        JSON.stringify(prior) !== JSON.stringify(saved) ||
        JSON.stringify(editing.lists) !== JSON.stringify(db.lists)
      )
        return loadSavedTask()
      editing = db
    } else if (changes) {
      draft.alarms = copy(rows)
      paintReminders()
    }
  }
  showRemoteUpdate()
}
function editorChanged() {
  if (!busy) reconcileEditor()
  syncLabel()
}
// Compare with the reviewed snapshot, not the draft. Reminders shown in a
// dirty editor may already have refreshed independently of the text.
function editorDataChanged() {
  if (!editing.review && editing.revision === db.revision) return false
  const listChanged = (id) => {
    const old = editing.lists.find((list) => list.id === id)
    const current = lists.get(id)
    return (
      !current ||
      (old &&
        ['name', 'contentMode', 'completionMode', 'showInSummary'].some(
          (key) => old[key] !== current[key]
        ))
    )
  }
  if (listChanged(draft.listId)) return true
  if (!draft.id) return false
  const old = editing.tasks.find((task) => task.id === draft.id)
  const current = index.get(draft.id)
  if (!old || !current || listChanged(old.listId)) return true
  if (
    ['title', 'content', 'listId', 'isCompleted', 'isFlagged'].some(
      (key) => old[key] !== current[key]
    )
  )
    return true
  const reminders = (snapshot) =>
    snapshot.reminders
      .filter((r) => r.taskId === draft.id)
      .map((r) => [r.id, r.at, r.phone, r.ntfy, r.priority ?? 3])
      .sort(([a], [b]) => a.localeCompare(b))
  return JSON.stringify(reminders(editing)) !== JSON.stringify(reminders(db))
}
function showRemoteUpdate() {
  if (!draft) return
  const banner = $('remote')
  banner.hidden = !dirty() || !editorDataChanged()
  banner.textContent = banner.hidden
    ? ''
    : '云端数据已更新，保存时将核对差异。当前输入未被覆盖，尚未保存。'
}
function splitInfo(value) {
  const lines = value.split('\n')
  const first = lines.findIndex((line) => line.trim())
  const last = lines.findLastIndex((line) => line.trim())
  draft.title = lines[first] ?? ''
  draft.content = lines.slice(first + 1, last + 1).join('\n')
}
function paintEditor(focus = true) {
  const list = lists.get(draft.listId),
    merged = list?.contentMode === 1
  const locked = !!draft.id && bottom(editing, draft)
  panel.hidden = false
  panel.innerHTML =
    '<header class="between"><strong>' +
    (draft.id ? '待办详情' : '新建待办') +
    '</strong><div class="controls">' +
    (locked
      ? ''
      : ib(
          'draftFlag',
          'flag',
          draft.isFlagged ? '取消插旗' : '插旗',
          'flag ' + (draft.isFlagged ? 'on' : '')
        )) +
    ib('close', 'x', '关闭详情') +
    '</div></header>' +
    '<div class="editor"><p class="muted" id="remote" hidden></p><textarea rows="1" aria-label="' +
    (merged ? '信息' : '标题') +
    '" id="title" placeholder="' +
    (merged ? '输入信息' : '待办标题') +
    '"></textarea>' +
    (merged
      ? ''
      : '<textarea aria-label="详细信息" id="notes" rows="2" placeholder="添加详细信息…"></textarea>') +
    '<div class="property between"><span class="sub">' +
    icon('list') +
    '所属清单</span><div id="pick">' +
    btn(
      'choose',
      (list ? dot(list) + '<span class="cut">' + esc(list.name) + '</span>' : '选择清单') +
        icon('next')
    ) +
    '</div></div>' +
    '<div class="property"><div class="between"><span class="sub">' +
    icon('bell') +
    '提醒</span><small>北京时间</small></div></div><div id="alarms"></div>' +
    (draft.id && canSort() && !locked
      ? '<div class="property controls">' +
        btn('up', '上移') +
        btn('down', '下移') +
        btn('first', '移到顶部') +
        '</div>'
      : '') +
    '</div>' +
    '<footer class="between">' +
    (draft.id ? ib('remove', 'trash', '删除待办', 'danger') : '<span></span>') +
    '<small id="saveStatus"></small><div class="controls">' +
    btn('close', '取消', 'secondary') +
    btn('save', draft.id ? '保存' : '创建', 'primary') +
    '</div></footer>'
  panel.querySelector('[data-act=save]').title = 'Ctrl + Enter 或 ⌘ + Enter'
  // Leave the draft untouched on a round trip through a different list format.
  $('title').value = merged
    ? (rawInfo ?? (draft.content.trim() ? draft.title + '\n' + draft.content : draft.title))
    : draft.title
  if (!merged) $('notes').value = draft.content
  for (const el of panel.querySelectorAll('textarea')) {
    el.oninput = () => {
      // A browser may send another input event to the detached textarea after
      // reverting to a clean value caused a newer cloud row to replace it.
      if (!el.isConnected || !draft) return
      if (merged) {
        rawInfo = el.value
        splitInfo(rawInfo)
      } else {
        rawInfo = null
        draft[el.id === 'title' ? 'title' : 'content'] = el.value
      }
      size(el)
      el.setCustomValidity('')
      editorChanged()
    }
    size(el)
  }
  $('pick').querySelector('button').disabled = locked
  panel.querySelector('[data-act=draftFlag]')?.setAttribute('aria-keyshortcuts', 'Alt+P')
  showRemoteUpdate()
  paintReminders()
  renderRows()
  syncLabel()
  adapt()
  if (focus) $('title').focus()
}
function paintReminders() {
  $('alarms').innerHTML = draft.isCompleted
    ? '<p class="muted">已完成，提醒已停用。</p>'
    : join(
        draft.alarms,
        (a, i) =>
          '<div class="alarm h">' +
          btn(
            'alarm:' + i,
            '<span data-at="' +
              a.at +
              '">' +
              when(a.at) +
              '</span>' +
              '<small>' +
              [a.phone ? icon('phone') + 'Android' : '', a.ntfy ? icon('send') + 'ntfy' : '']
                .filter(Boolean)
                .join(' · ') +
              '</small>' +
              statusNote(a),
            'grow'
          ) +
          ib('drop:' + i, 'x', '移除 ' + when(a.at) + ' 的提醒', 'danger') +
          '</div>'
      ) +
      btn('alarm', icon('plus') + '添加提醒', 'link add') +
      '<small class="service-note">北京时间。Android 需接入配对客户端，ntfy 需单独配置，仅发送通用提示。</small>'
}
function choose(callback) {
  modal(
    '选择清单',
    join(
      db.lists,
      (l) =>
        '<label class="choice"><input type="radio" required name="list" value="' +
        l.id +
        '" ' +
        (draft?.listId === l.id ? 'checked' : '') +
        '>' +
        dot(l) +
        esc(l.name) +
        '</label>'
    ),
    '选择清单',
    (data) => callback(data.get('list'))
  )
}
function reminder(i) {
  let a = draft.alarms[i]
  if (!a) {
    let at = (Math.floor(Date.now() / 60000) + 1) * 60000
    const occupied = new Set(draft.alarms.map((r) => r.at))
    while (occupied.has(at)) at += 60000
    a = { id: crypto.randomUUID(), phone: true, ntfy: true, at }
  }
  const channel = (key, label) =>
    '<label class="choice"><input type="checkbox" name="' +
    key +
    '" ' +
    (a[key] ? 'checked' : '') +
    '>' +
    label +
    '</label>'
  modal(
    '提醒时间',
    '<div class="shortcuts"><button type="button" data-minutes="10">10 分钟后</button>' +
      '<button type="button" data-minutes="60">1 小时后</button>' +
      '<button type="button" data-minutes="tomorrow">明早 9 点</button></div>' +
      '<div class="alarm-time"><label>日期 · 北京时间<input type="date" name="date" value="' +
      date(a.at).slice(0, 10) +
      '" required></label><label>时间<input type="time" name="time" required value="' +
      date(a.at).slice(11) +
      '"></label></div>' +
      channel('phone', 'Android 原生通知') +
      channel('ntfy', 'ntfy 通用提示') +
      '<label id="priority">ntfy 优先级<select name="priority">' +
      join([1, 2, 3, 4, 5], (level) =>
        option(level, level + (level === 3 ? ' 级（默认）' : ' 级'), level === (a.priority ?? 3))
      ) +
      '</select></label>',
    draft.id ? '保存提醒' : '加入草稿',
    (data) => {
      const r = {
        id: a.id,
        at: Date.parse(data.get('date') + 'T' + data.get('time') + ':00+08:00'),
        phone: data.has('phone'),
        ntfy: data.has('ntfy'),
      }
      if (r.ntfy && Number(data.get('priority')) !== 3) r.priority = Number(data.get('priority'))
      void commitAlarm(form, i == null ? null : a, r)
    },
    '取消',
    true
  )
  const form = pop.querySelector('form')
  form.querySelector('.shortcuts').onclick = (event) => {
    const preset = event.target.dataset.minutes
    if (!preset) return
    const choice = date(
      preset === 'tomorrow' ? tomorrowMorning() : Date.now() + Number(preset) * 60000
    )
    form.elements.date.value = choice.slice(0, 10)
    form.elements.time.value = choice.slice(11)
    form.oninput()
  }
  form.oninput = () => {
    const f = form.elements,
      at = Date.parse(f.date.value + 'T' + f.time.value + ':00+08:00')
    $('priority').hidden = !f.ntfy.checked
    f.time.setCustomValidity(
      draft.alarms.some((x) => x.id !== a.id && x.at === at)
        ? '已有相同的提醒时间'
        : at <= Date.now()
          ? '提醒时间已过，请重新选择'
          : ''
    )
    f.phone.setCustomValidity(f.phone.checked || f.ntfy.checked ? '' : '请至少选择一个通知渠道')
  }
  form.addEventListener(
    'submit',
    (event) => {
      form.oninput()
      if (!form.reportValidity()) {
        event.preventDefault()
        event.stopImmediatePropagation()
      }
    },
    true
  )
  form.oninput()
}
async function commitAlarm(form, previous, replacement) {
  if (busy || !draft) return
  const id = (previous ?? replacement).id
  const update = (rows) =>
    rows
      .filter((r) => r.id !== id)
      .concat(replacement ? [replacement] : [])
      .sort((x, y) => x.at - y.at)
  const finish = () => {
    if (!form.isConnected || !pop.open) return
    pop.close()
    const position = draft?.alarms.findIndex((r) => r.id === id)
    focusAction(previous && position >= 0 ? 'alarm:' + position : 'alarm')
  }
  if (
    previous &&
    replacement &&
    ['at', 'ntfy', 'phone', 'priority'].every((k) => previous[k] === replacement[k])
  )
    return finish()
  if (!draft.id) {
    draft.alarms = update(draft.alarms)
    paintReminders()
    editorChanged()
    finish()
    return
  }
  if (!online) return report(new Error('offline'))
  const taskId = draft.id
  const old = db.reminders.find((r) => r.id === id)
  if (!index.has(taskId) || JSON.stringify(old ?? null) !== JSON.stringify(previous))
    return report(Object.assign(new Error('changed_reminder'), { status: 409 }))
  if (index.get(taskId).isCompleted)
    return report(Object.assign(new Error('completed_reminder'), { status: 422 }))
  if (replacement) replacement.taskId = taskId
  const base = db
  const unchanged = !editorDataChanged()
  const next = copy(base)
  next.reminders = update(next.reminders)
  const button = form.querySelector('[type=submit]')
  const label = button.textContent
  for (const field of form.elements) field.disabled = true
  button.setAttribute('aria-busy', 'true')
  button.textContent = replacement ? '正在保存…' : '正在移除…'
  pop.oncancel = (event) => event.preventDefault()
  try {
    await write(
      next,
      (result) => {
        // Refresh the reminder alone. Never include unsaved card fields in this command.
        if (draft?.id === taskId) {
          if (
            !editing.review &&
            unchanged &&
            result.accepted === base.revision + 1 &&
            result.accepted === db.revision
          )
            editing = db
          draft.alarms = copy(alarms.get(taskId) ?? [])
          paintReminders()
          finish()
        }
        notify(replacement ? '提醒已保存' : '提醒已移除')
      },
      base
    )
  } finally {
    if (form.isConnected) {
      pop.oncancel = null
      for (const field of form.elements) field.disabled = false
      button.removeAttribute('aria-busy')
      button.textContent = label
      if (uncertain) {
        for (const field of form.elements) field.disabled = field.dataset.act !== 'dismiss'
        const retry = document.createElement('button')
        retry.type = 'button'
        retry.textContent = '核对保存结果'
        retry.className = 'primary'
        retry.onclick = async () => {
          try {
            await during(retry, '正在核对…', () => action('sync'))
          } finally {
            if (!uncertain) {
              for (const field of form.elements) field.disabled = false
              retry.remove()
            }
          }
        }
        form.querySelector('footer').append(retry)
      }
    }
  }
}
function save() {
  if (!draft || busy || (draft.id && !dirty())) return
  if (!$('notes') && !draft.title.trim()) splitInfo($('title').value)
  if (!draft.title.trim()) {
    $('title').setCustomValidity('请输入待办内容')
    $('title').reportValidity()
    return
  }
  if (!validDraft()) return notify('请输入有效的标题和详细信息')
  if ((draft.id && !index.has(draft.id)) || !db.lists.length) return saveDeletedDraft()
  const current = index.get(draft.id)
  if (current && blockedByCompletion(current)) return conflict()
  if (!lists.has(draft.listId))
    return choose((id) => {
      draft.listId = id
      paintEditor()
      save()
    })
  if (!editing.lists.some((l) => l.id === draft.listId)) {
    // The destination was added after opening the editor. An existing task
    // must reconcile its original fields before adopting the newer base.
    if (draft.id) return conflict()
    editing = db
  }
  const next = copy(editing)
  const { alarms: times, ...fields } = draft
  const task = draft.id
    ? next.tasks.find((t) => t.id === draft.id)
    : newTask(draft.listId, draft.title)
  const submitted = JSON.stringify(draft),
    editor = draft
  fields.id = task.id
  changeTask(next, task, fields)
  if (!draft.id) {
    if (times.some((r) => r.at <= Date.now())) return notify('提醒时间已过，请重新选择')
    next.reminders.push(...times.map((a) => ({ ...a, taskId: task.id })))
  }
  write(
    next,
    (result) => {
      if (draft !== editor) return notify('前一次修改已保存')
      if (submitted !== JSON.stringify(draft)) {
        // Preserve keystrokes made while waiting for a response or retrying an uncertain save.
        // The server accepts the submitted state as the base of the next edit.
        const direct =
          !editing.review &&
          result.accepted === editing.revision + 1 &&
          db.revision === result.accepted
        editing = direct ? db : { ...copy(next), revision: result.accepted, review: true }
        draft.id = task.id
        draft.alarms = copy(alarms.get(task.id) ?? [])
        paintReminders()
        original = JSON.stringify({ ...JSON.parse(submitted), id: task.id })
        const saveButton = panel.querySelector('[data-act=save]')
        if (saveButton) saveButton.textContent = '保存'
        panel.querySelector('header strong').textContent = '待办详情'
        notify('上次提交已保存，新输入仍在草稿中')
        return
      }
      if (editor.id) {
        loadSavedTask()
        notify('已保存')
        return
      }
      closeEditor()
      if (!visible().some((t) => t.id === task.id)) go(task.listId)
      if (!editor.id) {
        const row = $('rows').querySelector('[data-id="' + task.id + '"]')
        row?.scrollIntoView({ block: 'nearest' })
      }
      notify('已保存')
    },
    editing,
    { merge: true, card: true }
  )
}
function saveDeletedDraft() {
  const reviewed = db
  const missing = !lists.has(draft.listId)
  const choose = !missing
    ? ''
    : db.lists.length
      ? '<label>目标清单<select required name="list"><option value="">请选择清单</option>' +
        join(db.lists, (l, i) => option(l.id, i + 1 + ' · ' + l.name, false)) +
        '</select></label>'
      : field('name', '新清单名称', '')
  modal(
    draft.id ? '原待办已被删除' : '原清单已被删除',
    '<p>将保留正文，另存为未完成的待办。已删除的记录不会恢复，旧提醒不会启用。</p>' + choose,
    '另存为新待办',
    (data) => {
      if (reviewed.revision !== db.revision) return notify('数据已变化，请重新核对')
      const next = copy(reviewed)
      let listId = data.get('list') || draft.listId
      if (!next.lists.length) {
        const name = data.get('name').trim()
        if (!name) return notify('请输入清单名称，草稿已保留')
        const list = newList(name)
        next.lists.push(list)
        listId = list.id
      }
      const task = newTask(listId, draft.title, {
        content: draft.content,
        isFlagged: draft.isFlagged,
      })
      changeTask(next, task, {})
      const submitted = JSON.stringify(draft)
      send(
        {
          id: crypto.randomUUID(),
          base: reviewed,
          next,
          resolution: { revision: reviewed.revision, prefer: 'remote' },
        },
        (result) => {
          if (submitted !== JSON.stringify(draft)) {
            editing = { ...copy(next), revision: result.accepted }
            draft = {
              ...draft,
              id: task.id,
              listId,
              alarms: [],
              isCompleted: false,
              timestamp: task.timestamp,
            }
            original = JSON.stringify({ ...task, alarms: [] })
            paintEditor()
            notify('已另存，新输入仍在草稿中')
            return
          }
          go(listId)
          notify('已另存为新待办')
        }
      )
    },
    '保留草稿'
  )
}
function blockedByCompletion(current) {
  return bottom(db, current) && (draft.listId !== current.listId || draft.isFlagged)
}
function conflict() {
  const current = index.get(draft.id)
  if (!current) return saveDeletedDraft()
  const old = editing.tasks.find((t) => t.id === draft.id)
  if (!old) {
    notify('数据已更新，请重新核对')
    return
  }
  const fields = {
    title: '标题',
    content: '详细信息',
    isFlagged: '插旗',
    isCompleted: '完成状态',
    listId: '所属清单',
  }
  const locked = blockedByCompletion(current)
  const changes = Object.keys(fields).filter(
    (k) =>
      !(locked && (k === 'listId' || k === 'isFlagged')) &&
      old[k] !== current[k] &&
      draft[k] !== old[k] &&
      current[k] !== draft[k]
  )
  const describe = (value) =>
    typeof value === 'boolean' ? (value ? '是' : '否') : esc(lists.get(value)?.name ?? value)
  let html = join(
    changes,
    (key) =>
      '<strong>' +
      fields[key] +
      '</strong><small>原值 · ' +
      describe(old[key]) +
      '</small><label class="choice"><input required type="radio" name="' +
      key +
      '" value="mine">本次 · ' +
      describe(draft[key]) +
      '</label><label class="choice"><input type="radio" name="' +
      key +
      '" value="cloud">云端 · ' +
      describe(current[key]) +
      '</label>'
  )
  if (locked)
    html +=
      '<p>另一端已将待办收至底部。合并后保留完成状态和所属清单「' +
      esc(lists.get(current.listId).name) +
      '」，放弃本次移动或插旗。标题和正文仍可编辑。</p>'
  if (!html) {
    const target = lists.get(draft.listId)
    html =
      target && !editing.lists.some((l) => l.id === target.id)
        ? '<p>「' +
          esc(target.name) +
          '」是在编辑期间新建的清单。合并后请核对待办内容和所属清单，再保存。</p>'
        : '<p>清单或待办状态已更新，请重新核对。草稿会保留。</p>'
  }
  const latest = db
  modal(
    '处理同步冲突',
    html,
    '合并到草稿',
    (data) => {
      const { title, content } = draft
      for (const k of Object.keys(fields))
        if (old[k] === draft[k] || data.get(k) === 'cloud') draft[k] = current[k]
      if (draft.title !== title || draft.content !== content) rawInfo = null
      if (locked) {
        draft.listId = current.listId
        draft.isFlagged = current.isFlagged
        draft.isCompleted = true
      }
      draft.alarms = copy(alarms.get(draft.id) ?? [])
      editing = latest
      paintEditor()
      notify('请核对后保存')
    },
    '保留草稿'
  )
}
function settings() {
  const selected = window.design0Theme.get()
  modal(
    '设置',
    '<label>外观<select name="theme">' +
      join(
        Object.entries({ system: '跟随系统', light: '浅色', dark: '深色', oled: 'OLED 纯黑' }),
        ([id, l]) => option(id, l, selected === id)
      ) +
      '</select></label>' +
      '<label>默认归属清单<select name="defaultList"></select></label>' +
      '<small class="muted" id="defaultListHint" role="status">仅保存在此浏览器。具体清单内新建时优先使用当前清单。</small>' +
      '<a class="muted" href="/licenses.txt" target="_blank" rel="noopener">开源许可</a>' +
      btn('pair', icon('phone') + '配对兼容设备', 'secondary') +
      btn('devices', '管理设备和 MCP 授权', 'secondary') +
      btn('logout', '退出登录', 'danger'),
    '关闭',
    () => {},
    null
  )
  pop.querySelector('[name=theme]').onchange = (event) =>
    window.design0Theme.set(event.target.value)
  refreshDefaultList()
  pop.querySelector('[name=defaultList]').onchange = (event) => {
    const id = event.target.value
    try {
      if (lists.has(id)) localStorage.setItem(defaultListKey(), id)
      else localStorage.removeItem(defaultListKey())
    } catch {
      refreshDefaultList()
      $('defaultListHint').textContent = '浏览器无法保存默认清单'
    }
  }
}
function returnToSettings(action) {
  pop.back = () => {
    settings()
    pop.querySelector('[data-act="' + action + '"]').focus()
  }
  pop.oncancel = (event) => {
    event.preventDefault()
    pop.back()
  }
}
async function devices() {
  const caller = pop.querySelector('form')
  const fromModal = pop.open
  const { devices } = await api('devices')
  if (caller !== pop.querySelector('form') || fromModal !== pop.open) return
  modal(
    '授权管理',
    '<details class="mcp-guide"><summary>连接 MCP 客户端</summary>' +
      '<p>选择远程 MCP 和 OAuth，使用下方服务地址。授权默认只读，可按需允许修改。</p>' +
      '<label>服务地址与资源<input readonly value="' +
      esc(location.origin) +
      '/mcp"></label>' +
      '<p>使用服务端预先登记的客户端 ID 和回调地址，选择 PKCE S256。仅读取用 <code>todo.read</code>，读写用 <code>todo.read todo.write</code>。</p>' +
      '<p>请在对应平台的连接设置中完成登录。不要将登录信息、配对码或令牌粘贴到对话中。</p></details>' +
      (join(
        devices,
        (d) =>
          '<div class="between"><div>' +
          (d.kind === 'refresh'
            ? esc(d.platform ?? 'MCP client') +
              (d.scope?.split(' ').includes('todo.write') ? ' · 可读写' : ' · 只读')
            : 'Android') +
          ' · ' +
          esc(d.id.slice(0, 8)) +
          '<br><small>' +
          date(d.expires) +
          ' 到期</small></div>' +
          btn('revoke:' + d.id, '撤销', 'danger') +
          '</div>'
      ) || '<p>没有已连接的设备或 MCP 授权</p>'),
    '返回设置',
    settings,
    null
  )
  returnToSettings('devices')
}
function editList(list) {
  const add = !list
  const preset = list || newList('', { themeColor: palette[db.lists.length % 6] })
  const base = db
  const choices = palette.includes(preset.themeColor) ? palette : [...palette, preset.themeColor]
  modal(
    add ? '新建清单' : '清单设置',
    field('name', '清单名称', preset.name) +
      '<label>清单颜色<select name="color">' +
      join(choices, (color, i) =>
        option(color, colors[i] || '原颜色', preset.themeColor === color)
      ) +
      '</select></label>' +
      '<label>待办格式<select name="format">' +
      option(0, '标题和详细信息', !preset.contentMode) +
      option(1, '合并为信息', preset.contentMode) +
      '</select></label>' +
      '<label>完成后<select name="mode">' +
      option(0, '保持原位', !preset.completionMode) +
      option(1, '收至底部', preset.completionMode) +
      '</select></label>' +
      '<label class="choice"><input type="checkbox" name="summary" ' +
      (preset.showInSummary ? 'checked' : '') +
      '>参与汇总</label>' +
      (add
        ? ''
        : '<div class="controls">' +
          btn('listUp:' + preset.id + ':' + base.revision, '上移') +
          btn('listDown:' + preset.id + ':' + base.revision, '下移') +
          btn('listDelete:' + preset.id + ':' + base.revision, '删除清单', 'danger') +
          '</div>'),
    add ? '创建' : '保存',
    (form) => {
      const next = copy(base),
        fields = {
          name: form.get('name').trim(),
          themeColor: Number(form.get('color')),
          contentMode: Number(form.get('format')),
          completionMode: Number(form.get('mode')),
          showInSummary: form.has('summary'),
        }
      if (!fields.name) return notify('请输入清单名称')
      if (add) next.lists.push({ ...preset, ...fields })
      else
        changeList(
          next,
          next.lists.find((l) => l.id === preset.id),
          fields
        )
      write(
        next,
        () => {
          go(preset.id)
          notify(add ? '清单已创建' : '已保存')
        },
        base
      )
    }
  )
  if (!add) {
    pop.querySelector('[data-act^="listUp:"]').disabled = db.lists[0].id === list.id
    pop.querySelector('[data-act^="listDown:"]').disabled = db.lists.at(-1).id === list.id
  }
}
async function loadTrash() {
  const { items, store, revision } = await api('trash')
  if (store !== db.store || revision !== db.revision) return
  trashRevision = revision
  trash = items
  if (view === 'bin') render()
}
function restore(id) {
  const entry = trash.find((e) => e.id === id)
  if (!entry) return
  if (trashRevision !== db.revision) return notify('回收站已更新，请重新核对')
  const chooseList = !entry.list && !lists.has(entry.tasks[0].task.listId)
  if (chooseList && !db.lists.length) return notify('先恢复原清单，或新建一份清单')
  const revision = db.revision
  const active = new Set(
    entry.tasks.filter(({ task }) => !task.isCompleted).map(({ task }) => task.id)
  )
  const pending = entry.reminders.filter((a) => a.at > Date.now() && active.has(a.taskId))
  modal(
    '恢复到清单',
    (chooseList
      ? '<label>目标清单<select required name="list"><option value="">请选择清单</option>' +
        join(db.lists, (l, i) => option(l.id, i + 1 + ' · ' + l.name, false)) +
        '</select></label>'
      : '<p>恢复原来的完成状态和顺序。</p>') +
      (pending.length
        ? '<p>北京时间 · ' +
          pending.map((a) => date(a.at)).join('、') +
          '</p><label class="choice"><input type="checkbox" name="enable">重新启用未来提醒</label>'
        : ''),
    '恢复',
    (form) => {
      send(
        {
          id: crypto.randomUUID(),
          store: db.store,
          revision,
          restore: id,
          listId: form.get('list'),
          enable: form.has('enable'),
        },
        () => {
          loadTrash().catch(report)
          notify('已恢复')
        }
      )
    }
  )
}
function go(id) {
  showRail(false)
  closeEditor()
  expanded = false
  selection = null
  view = id
  $('scroll').scrollTop = 0
  render()
  if (drawer.matches) $('heading').querySelector('h1').focus()
  if (id === 'bin') loadTrash().catch(report)
}

function remove(ids, listId) {
  const base = db
  const target = new Set(ids)
  confirmAction(
    listId ? '删除清单？' : '移到回收站？',
    '涉及 ' + ids.length + ' 条待办，将取消对应提醒。30 天内可恢复。',
    '移到回收站',
    () => {
      const next = copy(base)
      next.tasks = next.tasks.filter((t) => !target.has(t.id))
      if (listId) next.lists = next.lists.filter((l) => l.id !== listId)
      write(
        next,
        () => {
          selection = null
          closeEditor()
          render()
          notify('已移到回收站')
        },
        base
      )
    }
  )
}
function mutate(ids, patch, message, enableReminders) {
  if (ids.some((id) => !index.has(id))) return notify('待办已更新，请重新选择')
  const pending = patch.isCompleted === false ? pendingOnReopen(db, ids) : []
  if (pending.length && enableReminders === undefined) {
    const version = db.revision
    return modal(
      '取消完成',
      '<p>有 ' +
        pending.length +
        ' 个未来提醒，最近一次是北京时间 ' +
        date(Math.min(...pending.map((a) => a.at))) +
        '。未勾选时会移除这些提醒。</p><label class="choice"><input type="checkbox" name="enable">重新启用未来提醒</label>',
      '确认',
      (form) => {
        if (version !== db.revision) return notify('待办已更新，请重新确认')
        mutate(ids, patch, message, form.has('enable'))
      }
    )
  }
  const base = db,
    next = copy(db),
    byTask = byId(next.tasks)
  const removePending = pending.length && !enableReminders
  if (removePending) {
    const removed = new Set(pending.map((r) => r.id))
    next.reminders = next.reminders.filter((r) => !removed.has(r.id))
  }
  if (patch.listId) moveTasks(next, ids, patch.listId)
  else if (patch.isCompleted !== undefined) markTasks(next, ids, patch.isCompleted)
  else for (const id of ids) changeTask(next, byTask.get(id), patch)
  const merge = !selection && !patch.listId && !pending.length
  write(
    next,
    (result) => {
      selection = null
      if (draft && ids.includes(draft.id)) closeEditor()
      render()
      if (removePending) return notify(message + '，未来提醒已移除')
      if (result.accepted !== base.revision + 1 || result.accepted !== db.revision)
        return notify(message + '，其他修改已同步')
      notify(message, () => {
        if (db.revision !== result.accepted) return notify('数据已变化，无法撤销')
        write(copy(base), () => notify('已撤销'), { ...next, revision: result.accepted })
      })
    },
    base,
    { merge }
  )
}
function move(a, b, list = false) {
  if (busy || !a || !b || a === b) return
  const next = copy(db)
  if (list) reorder(next.lists, a, b)
  else {
    if (!canSort() || ![a, b].every((id) => visible().some((t) => t.id === id && !bottom(db, t))))
      return
    reorder(next.tasks, a, b)
  }
  write(next, () => notify('已调整顺序'))
}
function step(id, offset, list = false) {
  const rows = list ? db.lists : visible().filter((t) => !bottom(db, t))
  const at = rows.findIndex((t) => t.id === id)
  move(id, rows[offset === 0 ? 0 : at + offset]?.id, list)
}
async function action(code, target) {
  const [act, id, revision] = code.split(':')
  const t = index?.get(id)
  if (act === 'dismiss') {
    if (pop.back) return pop.back()
    pop.close()
    return
  }
  if (act === 'sync') {
    if (sessionLost) {
      await passkey()
      sessionLost = false
    }
    await poll()
    if (uncertain && online) await send(uncertain.request, uncertain.after, uncertain.card)
    else if (online) notify('已同步')
    return
  }
  if (act === 'rail' || act === 'closeRail') {
    showRail(act === 'rail')
    return
  }
  if (act === 'view') {
    guard(() => go(id))
    return
  }
  if (act === 'close') {
    guard(closeEditor)
    return
  }
  if (act === 'expand') {
    expanded = !expanded
    renderRows()
    focusAction('expand')
    return
  }
  if (act === 'edit') {
    const occurrence = target?.closest('[data-reminder]')?.dataset.reminder
    const editTime = !!target?.closest('[data-alarm], [data-next]')
    guardCurrent(() => open(t, occurrence, editTime))
    return
  }
  if (act === 'search') {
    modal('搜索待办', field('query', '标题或详细信息', query), '搜索', (data) =>
      guard(() => {
        query = data.get('query').trim()
        go('search')
      })
    )
    return
  }
  if (act === 'settings') {
    settings()
    return
  }
  if (act === 'logout') {
    pop.close()
    guard(() =>
      api('logout', {})
        .then(() => location.replace('/'))
        .catch(report)
    )
    return
  }
  if (act === 'devices') {
    await devices()
    return
  }
  if (act === 'revoke') {
    confirmAction('撤销此授权？', '此连接将不能继续访问待办。其他连接不受影响。', '撤销授权', () =>
      api('revoke', { id }).then(devices).catch(report)
    )
    pop.back = () => devices().catch(report)
    pop.oncancel = (event) => {
      event.preventDefault()
      pop.back()
    }
    return
  }
  if (act === 'pair') {
    const caller = pop.querySelector('form')
    const { code } = await api('code', {})
    if (!pop.open || caller !== pop.querySelector('form')) return
    modal(
      '配对兼容设备',
      '<p>在支持配对的客户端中输入以下一次性配对码。本地离线版不支持配对。5 分钟内有效。</p><output id="pairCode">' +
        code.match(/.{4}/g).join(' ') +
        '</output>',
      '返回设置',
      settings
    )
    returnToSettings('pair')
    return
  }
  if (act === 'new') {
    guard(() => (db.lists.length ? open() : editList()))
    return
  }
  if (act === 'choose') {
    choose((value) => {
      draft.listId = value
      paintEditor()
      editorChanged()
    })
    return
  }
  if (act === 'draftFlag') {
    draft.isFlagged = !draft.isFlagged
    const button = panel.querySelector('[data-act=draftFlag]')
    button.classList.toggle('on', draft.isFlagged)
    button.title = draft.isFlagged ? '取消插旗' : '插旗'
    button.setAttribute('aria-label', button.title)
    editorChanged()
    return
  }
  if (act === 'drop') {
    const row = draft.alarms[id]
    if (!row) return
    modal(
      '移除这条提醒？',
      '<p>将取消 ' + when(row.at) + ' 的提醒，待办和其他提醒不变。</p>',
      '移除',
      () => void commitAlarm(pop.querySelector('form'), row, null),
      '取消',
      true
    )
    pop.querySelector('[type=submit]').className = 'danger destructive'
    return
  }
  if (act === 'alarm') {
    reminder(id)
    return
  }
  if (act === 'cancelSelect') {
    const row = document.activeElement.closest('[data-id]')
    selection = null
    render()
    if (!row || !focusAction('edit:' + row.dataset.id)) focusAction('options')
    return
  }
  if (act === 'select') {
    if (selection.has(id)) selection.delete(id)
    else selection.add(id)
    render()
    return
  }
  if (act === 'selectAll') {
    const rows = visible()
    selection = selection.size === rows.length ? new Set() : new Set(rows.map((t) => t.id))
    if (selection.size && rows.some((t) => bottom(db, t))) expanded = true
    render()
    return
  }
  if (act === 'options') {
    modal(
      '更多操作',
      (lists.has(view) ? btn('listEdit', '清单设置') : '') +
        btn('multi', '多选待办') +
        btn('clean', '清理已完成', 'danger'),
      '关闭',
      () => {},
      null
    )
    pop.querySelector('[data-act=multi]').disabled = visible().length === 0
    pop.querySelector('[data-act=clean]').disabled =
      !online || busy || !!uncertain || !visible().some((t) => bottom(db, t))
    const listEdit = pop.querySelector('[data-act=listEdit]')
    if (listEdit) listEdit.disabled = !online || busy || !!uncertain
    return
  }
  if (!online || busy || uncertain) {
    notify('请先确认同步状态')
    return
  }
  if (act === 'save') {
    save()
    return
  }
  if (act === 'undo') {
    guard(() => undo?.())
    return
  }
  if (act === 'restore') {
    restore(id)
    return
  }
  if (act === 'remove') {
    if (editing.review || editing.revision !== db.revision)
      return notify('内容已改变，请关闭详情后重新核对')
    remove([draft.id])
    return
  }
  if (act === 'flag') {
    guardCurrent(() =>
      mutate([id], { isFlagged: !t.isFlagged }, t.isFlagged ? '已取消插旗' : '已插旗')
    )
    return
  }
  if (act === 'done') {
    guardCurrent(() =>
      mutate([id], { isCompleted: !t.isCompleted }, t.isCompleted ? '已取消完成' : '已完成')
    )
    return
  }
  if (['up', 'down', 'first'].includes(act)) {
    const key = draft.id
    guardCurrent(() => step(key, { up: -1, down: 1, first: 0 }[act]))
    return
  }
  if (pop.open) pop.close()
  if (act === 'listEdit' || act === 'addList') {
    guardCurrent(() => editList(act === 'listEdit' ? lists.get(view) : null))
    return
  }
  if (['listUp', 'listDown', 'listDelete'].includes(act)) {
    if (id !== view || !lists.has(id) || Number(revision) !== db.revision)
      return notify('清单已改变，请重新核对')
    if (act === 'listDelete')
      remove(
        visible(id).map((t) => t.id),
        id
      )
    else step(id, act === 'listUp' ? -1 : 1, true)
    return
  }
  if (act === 'clean') {
    const ids = visible()
      .filter((t) => bottom(db, t))
      .map((t) => t.id)
    if (!ids.length) {
      notify('没有收至底部的已完成项')
      return
    }
    guardCurrent(() => remove(ids))
    return
  }
  if (act === 'multi') {
    guard(() => {
      closeEditor()
      selection = new Set()
      render()
      focusAction('selectAll')
    })
    return
  }
  if (act.startsWith('bulk')) {
    const ids = visible()
      .map((t) => t.id)
      .filter((id) => selection.has(id))
    if (!ids.length) {
      notify('请先选择待办')
      return
    }
    if (act === 'bulkMove') {
      if (ids.some((id) => bottom(db, index.get(id)))) {
        notify('收至底部的已完成项不能移动')
        return
      }
      const version = db.revision
      choose((listId) => {
        if (version !== db.revision) return notify('待办已改变，请重新选择')
        mutate(ids, { listId }, '已移动')
      })
      return
    }
    if (act === 'bulkDelete') {
      remove(ids)
      return
    }
    mutate(ids, { isCompleted: act === 'bulkDone' }, '已更新 ' + ids.length + ' 条待办')
  }
}
document.addEventListener('click', (event) => {
  const target = event.target.closest('[data-act]')
  if (target && !target.disabled && target.getAttribute('aria-disabled') !== 'true') {
    if (['pair', 'devices', 'sync'].includes(target.dataset.act)) {
      const label = target.dataset.act === 'sync' ? '正在同步…' : '正在加载…'
      during(target, label, () => action(target.dataset.act, event.target))
        .catch(report)
        .finally(syncLabel)
    } else action(target.dataset.act, event.target).catch(report)
  }
  if (event.target === $('shade')) showRail(false)
})
document.addEventListener('keydown', (e) => {
  if (pop.open || !db || e.isComposing || e.defaultPrevented) return
  if (rail.classList.contains('shown') && e.key !== 'Escape' && !e.altKey) return
  if (e.key === 'Escape') {
    // Otherwise Chrome cancels the discard prompt opened by this same keystroke.
    e.preventDefault()
    if (rail.classList.contains('shown')) showRail(false)
    else if (draft) guard(closeEditor)
    else if (selection) action('cancelSelect').catch(report)
  } else if ((e.ctrlKey || e.metaKey) && e.key === 'Enter' && draft) {
    e.preventDefault()
    action('save').catch(report)
  } else if (
    draft &&
    e.altKey &&
    !e.ctrlKey &&
    !e.metaKey &&
    !e.shiftKey &&
    (e.code === 'KeyP' || e.key.toLowerCase() === 'p')
  ) {
    const button = panel.querySelector('[data-act=draftFlag]')
    const current = index.get(draft.id)
    if (!button || (current && bottom(db, current))) return
    e.preventDefault()
    if (!e.repeat) button.click()
  } else if (e.altKey && ['ArrowUp', 'ArrowDown'].includes(e.key)) {
    const target = e.target.closest('[data-id],[data-list]')
    if (!target) return
    e.preventDefault()
    guardCurrent(() =>
      step(
        target.dataset.id || target.dataset.list,
        e.key === 'ArrowUp' ? -1 : 1,
        !!target.dataset.list
      )
    )
  } else if (
    !e.target.closest('input,textarea,select') &&
    !e.metaKey &&
    !e.ctrlKey &&
    !e.altKey &&
    !e.repeat &&
    ['n', '/'].includes(e.key)
  ) {
    e.preventDefault()
    action(e.key === 'n' ? 'new' : 'search').catch(report)
  }
})
let drag
document.addEventListener('dragstart', (e) => {
  const item = e.target.closest('[draggable=true]')
  if (!item || (item.dataset.list && dirty()) || busy || uncertain || !online) {
    e.preventDefault()
    return
  }
  endDrag()
  drag = { ...item.dataset, source: item, revision: db.revision }
  // Keep the browser's native edge scrolling from competing with the frame loop.
  if (drag.id) $('scroll').classList.add('dragging')
  e.dataTransfer.setData('text/plain', 'Todo')
  e.dataTransfer.effectAllowed = 'move'
})
function dragTarget(x, y) {
  return document
    .elementFromPoint(x, y)
    ?.closest(drag.id ? '[data-id][draggable=true]' : '[data-list]')
}
function highlight(target) {
  if (drag.id && target === drag.source) target = null
  if (target === drag.target) return
  drag.target?.classList.remove('drop-target', 'drop-after')
  drag.target = target
  target?.classList.add('drop-target')
  if (
    target &&
    drag.id &&
    drag.source.compareDocumentPosition(target) & Node.DOCUMENT_POSITION_FOLLOWING
  )
    target.classList.add('drop-after')
}
function stopScrolling() {
  cancelAnimationFrame(drag.frame)
  drag.frame = null
}
function endDrag() {
  if (!drag) return
  stopScrolling()
  highlight(null)
  $('scroll').classList.remove('dragging')
  drag = null
}
function scrollDuringDrag(now) {
  const box = $('scroll')
  const previous = box.scrollTop
  const elapsed = Math.min(50, Math.max(0, now - drag.time))
  drag.time = now
  drag.frame = null
  drag.position += (drag.speed * elapsed) / 1000
  box.scrollTop = drag.position
  if (box.scrollTop !== previous) highlight(dragTarget(drag.x, drag.y))
  if (drag.speed < 0 ? box.scrollTop > 0 : box.scrollTop + box.clientHeight < box.scrollHeight)
    drag.frame = requestAnimationFrame(scrollDuringDrag)
}
function updateScroll(x, y) {
  const { left, right, top, bottom, height } = $('scroll').getBoundingClientRect()
  const edge = Math.min(80, height / 4)
  const distance = Math.min(y - top, bottom - y)
  if (x < left || x >= right || distance < 0 || distance >= edge) return stopScrolling()
  drag.x = x
  drag.y = y
  drag.speed = (y - top < edge ? -1 : 1) * (90 + 810 * (1 - distance / edge) ** 2)
  if (!drag.frame) {
    drag.position = $('scroll').scrollTop
    drag.time = performance.now()
    drag.frame = requestAnimationFrame(scrollDuringDrag)
  }
}
function trackDrag(e) {
  if (!drag) return
  const target = dragTarget(e.clientX, e.clientY)
  if (target || (drag.id && $('scroll').contains(e.target))) e.preventDefault()
  highlight(target)
  if (drag.id) updateScroll(e.clientX, e.clientY)
}
document.addEventListener('dragenter', trackDrag)
document.addEventListener('dragover', trackDrag)
document.addEventListener('dragleave', (e) => {
  if (!drag || e.relatedTarget) return
  stopScrolling()
  highlight(null)
})
document.addEventListener('drop', (e) => {
  if (!drag) return
  e.preventDefault()
  const target = dragTarget(e.clientX, e.clientY)
  const source = drag
  endDrag()
  if (source.revision !== db.revision) notify('数据已变更，请重新排序')
  else if (target)
    move(source.id || source.list, target.dataset.id || target.dataset.list, !!source.list)
})
document.addEventListener('dragend', endDrag)
window.addEventListener('blur', endDrag)
window.addEventListener('beforeunload', (e) => {
  if (dirty() || uncertain || busy || (pop.open && pop.querySelector('.alarm-time'))) {
    e.preventDefault()
    e.returnValue = true
  }
})
window.addEventListener('offline', () => {
  endDrag()
  online = false
  syncLabel()
})
window.addEventListener('online', poll)
function refresh() {
  if (document.hidden) endDrag()
  refreshTimes()
  return poll()
}
document.addEventListener('visibilitychange', refresh)
narrow.addEventListener('change', adapt)
drawer.addEventListener('change', () => showRail(false))
setInterval(refresh, 2000)
boot().catch(() =>
  entry('无法打开 Todo', '<p>请检查网络、登录状态或确认链接是否仍然有效。</p>', '回到首页', () =>
    location.replace('/')
  )
)
