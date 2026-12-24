const $ = (id) => document.getElementById(id)
const rail = $('rail'),
  pop = $('pop'),
  panel = $('detail')
const narrow = matchMedia('(max-width:48rem)')
const drawer = matchMedia('(max-width:65rem)')
const esc = (value) =>
  String(value).replace(
    /[&<>"']/g,
    (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c]
  )
const paths = {
  grid: 'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
  bell: 'M18 9a6 6 0 0 0-12 0c0 5-2.5 6-2.5 8h17C20.5 15 18 14 18 9M10 20a2.4 2.4 0 0 0 4 0',
  flag: 'M5 21V4c5-4 9 4 15 0v10c-6 4-10-4-15 0',
  check: 'M4 12l5 5L20 6',
  trash: 'M3 6h18M9 6V3h6v3M5 6l1 14q0 1 1 1h10q1 0 1-1l1-14M10 10v7M14 10v7',
  plus: 'M12 4v16M4 12h16',
  x: 'M6 6l12 12M18 6 6 18',
  next: 'm9 6 6 6-6 6',
  phone: 'M7 2h10q1 0 1 2v16q0 2-1 2H7q-1 0-1-2V4q0-2 1-2M11 18h2',
  clock: 'M12 3a9 9 0 1 1 0 18 9 9 0 1 1 0-18M12 7v5l3 2',
  list: 'M8 6h13M8 12h13M8 18h13M3 6h.1M3 12h.1M3 18h.1',
  panel: 'M4 4h16q1 0 1 1v14q0 1-1 1H4q-1 0-1-1V5q0-1 1-1ZM9 4v16',
  demo: 'M3 5h18v12H3zM8 21h8M12 17v4',
  send: 'M21 3 9 15M21 3l-7 18-5-6-6-5Z',
}
const icon = (name) =>
  paths[name]
    ? '<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.85" stroke-linejoin="round" stroke-linecap="round"><path d="' +
      paths[name] +
      '"/></svg>'
    : '<img alt="" class="asset" src="/d0/icons/md/' + name + '.svg">'
const logo = '<img class="logo" src="/todo.svg" alt="">'
const btn = (a, text, style = '', title = '') =>
  '<button type="button" data-act="' +
  a +
  '" class="' +
  style +
  '" ' +
  (title ? 'title="' + esc(title) + '" aria-label="' + esc(title) + '"' : '') +
  '>' +
  text +
  '</button>'
const ib = (a, i, title, c = '') => btn(a, icon(i), 'icon ' + c, title)
let noticeTimer
export let undo
function notify(msg, fn) {
  clearTimeout(noticeTimer)
  undo = fn
  $('notice').innerHTML = esc(msg) + (fn ? btn('undo', '撤销') : '')
  noticeTimer = setTimeout(() => {
    $('notice').textContent = ''
    undo = null
  }, 5000)
}
function modal(title, body, label, submit, negative = '取消', keepOpen = false) {
  pop.oncancel = null
  pop.back = null
  pop.innerHTML =
    '<form><div class="between"><h2 id="caption">' +
    title +
    '</h2>' +
    ib('dismiss', 'x', '关闭') +
    '</div><div class="dialog-body">' +
    body +
    '</div><footer>' +
    (negative ? btn('dismiss', negative, 'secondary') : '') +
    '<button class="primary" type="submit">' +
    label +
    '</button></footer></form>'
  pop.querySelector('form').onsubmit = (e) => {
    e.preventDefault()
    if (e.target.querySelector('[type=submit]').disabled) return
    const data = new FormData(e.target)
    if (!keepOpen) pop.close()
    submit(data)
  }
  if (!pop.open) pop.showModal()
  const first =
    pop.querySelector('[autofocus], input[type=radio]:checked') ||
    pop.querySelector('footer [data-act=dismiss], footer [type=submit]')
  first.focus()
}
function confirmAction(title, explanation, label, fn) {
  modal(title, '<p>' + esc(explanation) + '</p>', label, fn)
  pop.querySelector('button[type=submit]').className = 'danger destructive'
}
function adapt() {
  const shown = rail.classList.contains('shown')
  document.querySelector('[data-act=rail]')?.setAttribute('aria-expanded', String(shown))
  document.querySelector('main').inert = (!panel.hidden && narrow.matches) || shown
  panel.inert = shown
  rail.inert = !shown && narrow.matches && !panel.hidden
  $('notice').inert = shown || (!panel.hidden && narrow.matches)
}
function showRail(show) {
  const wasShown = rail.classList.contains('shown')
  rail.classList.toggle('shown', show)
  $('shade').hidden = !show
  adapt()
  if (show) rail.querySelector('.nav-close').focus()
  else if (wasShown) document.querySelector('[data-act=rail]')?.focus()
}
function size(el) {
  if (CSS.supports('field-sizing', 'content')) return
  el.style.height = 'auto'
  el.style.height = el.scrollHeight + 2 + 'px'
}
// Browsers without intrinsic textarea sizing still need to reflow on a width change.
if (!CSS.supports('field-sizing', 'content')) {
  new ResizeObserver(() => panel.querySelectorAll('textarea').forEach(size)).observe(panel)
}

export {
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
}
