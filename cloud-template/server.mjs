import { createServer } from 'node:http'
import { readFile } from 'node:fs/promises'
import { pathToFileURL } from 'node:url'
import { DatabaseSync } from 'node:sqlite'
import { TodoStore, Problem, requireThat, legacySnapshot } from './sync.mjs'
import { Identity } from './identity.mjs'
import { Authorization } from './oauth.mjs'
import { Mcp } from './mcp.mjs'
import { Delivery, ntfyPublisher } from './delivery.mjs'
export { ntfyPublisher }

const simpleWebAuthnLicense = await readFile(new URL('./LICENSE.simplewebauthn.txt', import.meta.url), 'utf8')
const allowed = new Set([
  'd0/theme.js',
  'd0/tokens.css',
  'model.mjs',
  'style.css',
  'layout.css',
  'licenses.txt',
  'todo.svg',
  'ui.mjs',
])
const pages = ['/', '/reminders', '/reminders/web', '/authorize', '/confirm']
const mime = {
  txt: 'text/plain; charset=utf-8',
  html: 'text/html',
  svg: 'image/svg+xml',
  js: 'text/javascript',
  mjs: 'text/javascript',
  css: 'text/css',
}
async function asset(res, path) {
  const file = pages.includes(path) ? 'index.html' : path.slice(1)
  let uri
  if (['index.html', 'app.mjs', 'service.css'].includes(file))
    uri = new URL('./client/' + file, import.meta.url)
  else if (allowed.has(file) || /^d0\/icons\/md\/[a-z0-9-]+\.svg$/.test(file))
    uri = new URL('../web/' + file, import.meta.url)
  else if (file === 'passkeys.js')
    uri = new URL(
      './node_modules/@simplewebauthn/browser/dist/bundle/index.umd.min.js',
      import.meta.url
    )
  else return false
  const bytes = await readFile(uri).catch(() => {
    throw new Problem(404, 'not_found')
  })
  res.setHeader('Content-Type', mime[file.split('.').at(-1)])
  if (file === 'passkeys.js') {
    res.write('/*! @simplewebauthn/browser\n' + simpleWebAuthnLicense + '*/\n')
  }
  if (file === 'licenses.txt') {
    res.write(bytes)
    res.end('\nSimpleWebAuthn (browser and server)\n\n' + simpleWebAuthnLicense)
    return true
  }
  res.end(bytes)
  return true
}
async function read(req, form = false) {
  const type = req.headers['content-type']?.split(';')[0]
  requireThat(
    type === (form ? 'application/x-www-form-urlencoded' : 'application/json'),
    415,
    'content_type'
  )
  let size = 0
  const chunks = []
  for await (const chunk of req) {
    size += chunk.length
    requireThat(
      size <= (req.url === '/api/v1/sync' ? 16 * 1024 * 1024 : 256 * 1024),
      413,
      'too_large'
    )
    chunks.push(chunk)
  }
  try {
    const body = new TextDecoder('utf-8', { fatal: true }).decode(Buffer.concat(chunks))
    const value = form ? new URLSearchParams(body) : JSON.parse(body)
    requireThat(value && typeof value === 'object' && !Array.isArray(value))
    return value
  } catch {
    throw new Problem(400, 'invalid_request')
  }
}
export function createTodo({ database, origin, bootstrap, publish, clients = [] }) {
  const target = new URL(origin)
  requireThat(
    target.origin === origin &&
      (target.protocol === 'https:' || /^http:\/\/(localhost|127\.0\.0\.1):\d+$/.test(origin))
  )
  requireThat(database)
  const sql = new DatabaseSync(database)
  sql.exec('PRAGMA journal_mode=WAL')
  const store = new TodoStore(sql),
    auth = new Identity(sql, origin, bootstrap)
  const oauth = new Authorization(auth, clients),
    mcp = new Mcp(store, auth)
  const delivery = new Delivery(store, publish)
  async function route(req, res) {
    const post = req.method === 'POST',
      get = req.method === 'GET'
    const url = new URL(req.url, origin)
    const path = url.pathname
    requireThat(req.headers.host === target.host && url.origin === origin, 403, 'host')
    requireThat(!req.headers.origin || req.headers.origin === origin, 403, 'origin')
    if (get && (await asset(res, path))) return
    if (
      get &&
      [
        '/.well-known/oauth-protected-resource',
        '/.well-known/oauth-protected-resource/mcp',
      ].includes(path)
    )
      return oauth.protectedResource()
    if (get && path === '/.well-known/oauth-authorization-server') return oauth.metadata()
    if (post && path === '/oauth/token') {
      const form = await read(req, true)
      try {
        return oauth.token(form, req.headers.authorization)
      } catch (e) {
        throw new Problem(400, e.status === 401 ? 'invalid_grant' : e.message)
      }
    }
    if (path === '/mcp') {
      requireThat(post, 405, 'method_not_allowed')
      const header = req.headers.authorization
      res.setHeader('WWW-Authenticate', oauth.challenge())
      requireThat(header?.startsWith('Bearer '), 401, 'unauthorized')
      const body = await read(req)
      const access = auth.grant('access', header.slice(7))
      res.removeHeader('WWW-Authenticate')
      const version = req.headers['mcp-protocol-version']
      requireThat(!version || ['2025-11-25', '2025-06-18', '2025-03-26'].includes(version))
      const result = mcp.rpc(body, access)
      if (result === null) {
        res.writeHead(202)
        res.end()
        return
      }
      return result
    }
    requireThat(path.startsWith('/api/v1/'), 404, 'not_found')
    const action = path.slice(8)
    if (get && action === 'session') {
      let signedIn = false
      try {
        auth.browser(req)
        signedIn = true
      } catch (e) {
        if (e.status !== 401) throw e
      }
      return { signedIn, registered: auth.registered() }
    }
    if (post && action === 'pair') return auth.pair(await read(req))
    if (post && !req.headers.authorization)
      requireThat(req.headers.origin === origin, 403, 'origin')
    if (post && action === 'options') return auth.options(await read(req))
    if (post && action === 'verify') return auth.verify(await read(req), res)
    const body = post ? await read(req) : null
    const actor = auth.actor(req)
    const project =
      actor.kind === 'device' && req.headers['todo-priority'] !== '1'
        ? legacySnapshot
        : (snapshot) => snapshot
    if (get && action === 'snapshot') {
      const rev = url.searchParams.get('since')
      if (
        rev !== null &&
        rev === String(sql.prepare('SELECT max(rev) AS rev FROM revisions').get().rev) &&
        url.searchParams.get('store') === storeId
      ) {
        res.writeHead(204)
        res.end()
        return
      }
      return project(store.read())
    }
    if (get && action === 'delivery') return delivery.status()
    if (post && action === 'schedule') {
      requireThat(actor.kind === 'device', 403, 'device_only')
      return delivery.receipt(actor.id, body)
    }
    if (post && action === 'sync') {
      try {
        const result = store.apply(body, actor.kind + ':' + actor.id)
        return { ...result, snapshot: project(result.snapshot) }
      } catch (e) {
        if (e.status === 409) e.detail.snapshot = project(store.read())
        throw e
      }
    }
    if (get && action === 'trash') {
      const { store: id, revision } = store.read()
      return { store: id, revision, items: store.trash() }
    }
    if (post && action === 'logout') {
      if (actor.kind === 'browser') auth.setSession(res, '')
      return auth.revoke(actor.id)
    }
    requireThat(
      (actor.kind === 'browser' && req.headers.origin === origin) ||
        (actor.kind === 'browser' && get),
      403,
      'browser_only'
    )
    if (post && action === 'code') return auth.pairCode()
    if (get && action === 'devices') return { devices: auth.devices() }
    if (post && action === 'revoke') return auth.revoke(body.id)
    if (post && action === 'consent-info') return oauth.inspect(body.query)
    if (post && action === 'consent') return oauth.consent(body)
    if (post && action === 'confirm') return mcp.confirm(body)
    throw new Problem(404, 'not_found')
  }
  const storeId = store.read().store
  const server = createServer(async (req, res) => {
    res.setHeader('Cache-Control', 'no-store')
    res.setHeader('X-Content-Type-Options', 'nosniff')
    res.setHeader('Referrer-Policy', 'no-referrer')
    res.setHeader(
      'Content-Security-Policy',
      "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; connect-src 'self'; img-src 'self'; font-src 'none'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'"
    )
    res.setHeader('Content-Type', 'application/json; charset=utf-8')
    try {
      const result = await route(req, res)
      if (!res.writableEnded) res.end(JSON.stringify(result))
    } catch (e) {
      if (res.headersSent) {
        res.destroy()
        return
      }
      const problem = e instanceof Problem ? e : new Problem(500, 'server_error')
      res.statusCode = problem.status
      if (problem.status === 405) res.setHeader('Allow', 'POST')
      res.end(JSON.stringify({ error: problem.message, ...problem.detail }))
    }
  })
  const timer = setInterval(
    () => delivery.tick().catch(() => console.error('Todo delivery check failed')),
    3000
  )
  timer.unref()
  const cleanup = setInterval(() => {
    store.trash()
    delivery.clean()
    sql.prepare('DELETE FROM grants WHERE expires<=?').run(Date.now())
  }, 60000)
  cleanup.unref()
  server.on('close', () => {
    clearInterval(cleanup)
    clearInterval(timer)
    if (delivery.pending)
      delivery.pending.then(
        () => sql.close(),
        () => sql.close()
      )
    else sql.close()
  })
  return { server, auth, store, delivery }
}
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const port = Number(process.env.TODO_PORT || 4317)
  const origin = process.env.TODO_ORIGIN || 'http://localhost:' + port
  const { TODO_DB, TODO_SETUP, TODO_MCP_CLIENTS, TODO_NTFY_ENDPOINT, TODO_NTFY_TOPIC } = process.env
  if (!TODO_DB) throw Error('Set TODO_DB to a SQLite path or :memory:')
  const publish =
    TODO_NTFY_ENDPOINT || TODO_NTFY_TOPIC
      ? ntfyPublisher({ endpoint: TODO_NTFY_ENDPOINT, topic: TODO_NTFY_TOPIC, origin })
      : undefined
  const { server } = createTodo({
    origin,
    database: TODO_DB,
    bootstrap: TODO_SETUP,
    clients: JSON.parse(TODO_MCP_CLIENTS ?? '[]'),
    publish,
  })
  server.listen(port, '127.0.0.1', () => console.log('Todo listening on loopback at port ' + port))
}
